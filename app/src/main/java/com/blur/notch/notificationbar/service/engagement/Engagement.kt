package com.blur.notch.notificationbar.service.engagement

import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.blur.notch.notificationbar.BuildConfig
import com.blur.notch.notificationbar.MainActivity
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.analytics.AnalyticsEvent
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.engagement.EngagementConfig
import com.blur.notch.notificationbar.data.engagement.EngagementPolicy
import com.blur.notch.notificationbar.data.engagement.IslandNudge
import com.blur.notch.notificationbar.data.engagement.NudgeRule
import com.blur.notch.notificationbar.data.engagement.Shown
import com.blur.notch.notificationbar.data.engagement.UserFacts
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.localization.AppLocaleContext
import com.blur.notch.notificationbar.ui.navigation.AppKey
import com.google.android.gms.tasks.Task
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local engagement engine and FCM campaign receiver for BlurNotch.
 * Opt-in switch defaults to OFF for Play consent compliance.
 * A single [deliveryMutex] prevents the periodic job and an FCM message from double-delivering.
 */
object Engagement {
    private const val PREFS = "engagement"
    private const val ON = "offers_tips_on"
    private const val ASKED = "offers_tips_asked"
    private const val HISTORY = "history"
    private const val PENDING = "pending_campaign"
    private const val LAST_OPEN = "last_open"
    private const val VISITED = "visited"
    private const val TOPICS = "topics"
    private const val TOKEN_DELETE_PENDING = "token_delete_pending"
    private const val CHANNEL = "offers_tips"
    private const val NOTIFICATION_ID = 47_200
    private const val JOB_ID = 47_201
    private const val PENDING_TTL = 2 * EngagementPolicy.DAY
    const val EXTRA_DEST = "nudge_dest"
    const val EXTRA_ID = "nudge_id"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val deliveryMutex = Mutex()
    private val loggedDismissals = mutableSetOf<String>()
    private var on: MutableStateFlow<Boolean>? = null
    private var asked: MutableStateFlow<Boolean>? = null

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Default OFF (explicit deviation from source for Play consent compliance).
    private fun onFlow(c: Context): MutableStateFlow<Boolean> =
        on ?: MutableStateFlow(prefs(c).getBoolean(ON, false)).also { on = it }

    private fun askedFlow(c: Context): MutableStateFlow<Boolean> =
        asked ?: MutableStateFlow(prefs(c).getBoolean(ASKED, false)).also { asked = it }

    fun enabled(c: Context): StateFlow<Boolean> = onFlow(c)

    fun hasAsked(c: Context): StateFlow<Boolean> = askedFlow(c)

    fun markAsked(c: Context) {
        val app = c.applicationContext
        prefs(app).edit().putBoolean(ASKED, true).apply()
        askedFlow(app).value = true
    }

    fun setEnabled(c: Context, value: Boolean) {
        val app = c.applicationContext
        prefs(app).edit()
            .putBoolean(ON, value)
            .putBoolean(TOKEN_DELETE_PENDING, !value)
            .remove(PENDING)
            .apply()
        onFlow(app).value = value
        runCatching { FirebaseMessaging.getInstance().isAutoInitEnabled = value }
        if (!value) NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
        FirebaseAnalyticsTracker(app).logEvent(AnalyticsEvent.OffersSwitchChanged(value))
        scope.launch {
            if (!value) {
                cleanupOptOut(app)
            } else {
                syncTopics(app, facts(app))
            }
        }
    }

    /**
     * Unsubscribes topics and deletes the FCM token independently so an offline unsubscribe timeout
     * never skips token deletion. Failed steps stay flagged and retry from [runScheduled] / [syncTopics].
     */
    private suspend fun cleanupOptOut(app: Context) {
        val store = prefs(app)
        val had = store.getStringSet(TOPICS, emptySet()).orEmpty()
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        val remaining = had.toMutableSet()
        for (topic in had) {
            val ok = runCatching {
                messaging.unsubscribeFromTopic(topic).completes(4_000L)
            }.getOrDefault(false)
            if (ok) remaining.remove(topic)
        }
        val deleted = runCatching {
            messaging.deleteToken().completes(10_000L)
        }.getOrDefault(false)
        store.edit().apply {
            if (remaining.isEmpty()) remove(TOPICS) else putStringSet(TOPICS, remaining)
            putBoolean(TOKEN_DELETE_PENDING, !deleted)
        }.apply()
    }

    /** A successful Task<Void> awaits to null, so success is "finished in time", not "non-null". */
    internal suspend fun Task<*>.completes(timeoutMs: Long): Boolean =
        withTimeoutOrNull(timeoutMs) { await(); true } == true

    fun registerDismissListener(c: Context) {
        val app = c.applicationContext
        IslandStateManager.setOnNudgeDismissed { dismissed(app, it.id) }
    }

    fun start(c: Context) {
        val app = c.applicationContext
        registerDismissListener(app)
        val scheduler = app.getSystemService(JobScheduler::class.java) ?: return
        if (scheduler.getPendingJob(JOB_ID) != null) return
        scheduler.schedule(
            JobInfo.Builder(JOB_ID, ComponentName(app, EngagementJobService::class.java))
                .setPeriodic(6 * 60 * 60 * 1000L)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()
        )
    }

    fun noteOpened(c: Context) {
        val app = c.applicationContext
        prefs(app).edit().putLong(LAST_OPEN, System.currentTimeMillis()).apply()
        NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
        scope.launch { syncTopics(app, facts(app)) }
    }

    fun noteVisited(c: Context, key: AppKey) {
        val dest = EngagementPolicy.DESTINATIONS.firstOrNull { keyFor(it) == key } ?: return
        val seen = prefs(c).getStringSet(VISITED, emptySet()).orEmpty()
        if (dest !in seen) prefs(c).edit().putStringSet(VISITED, seen + dest).apply()
    }

    fun keyFor(dest: String): AppKey? = when (dest) {
        "premium" -> AppKey.Premium
        "quick_control" -> AppKey.QuickControl
        "call_settings" -> AppKey.CallSettings
        "sound_settings" -> AppKey.SoundSettings
        "music_settings" -> AppKey.MusicSettings
        "notification_settings" -> AppKey.NotificationSettings
        "style_studio" -> AppKey.StyleStudio
        "feedback" -> AppKey.Feedback
        else -> null
    }

    fun openIntent(c: Context, nudge: IslandNudge): Intent = Intent(c, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(EXTRA_DEST, nudge.dest)
        .putExtra(EXTRA_ID, nudge.id)

    fun opened(c: Context, id: String) {
        val app = c.applicationContext
        NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID)
        FirebaseAnalyticsTracker(app).logEvent(AnalyticsEvent.NudgeOpened(id))
    }

    fun dismissed(c: Context, id: String) {
        if (id.isBlank()) return
        val first = synchronized(loggedDismissals) { loggedDismissals.add(id) }
        if (!first) return
        FirebaseAnalyticsTracker(c.applicationContext).logEvent(AnalyticsEvent.NudgeDismissed(id))
    }

    private suspend fun facts(c: Context): UserFacts {
        val now = System.currentTimeMillis()
        val store = prefs(c)
        val installed = runCatching {
            c.packageManager.getPackageInfo(c.packageName, 0).firstInstallTime
        }.getOrDefault(now)
        val resolvedEntitlement = withTimeoutOrNull(5_000L) {
            EntitlementManager.getInstance(c).entitlement.filter { it.isResolved }.first()
        }
        val setupDone = AuroraPreferences(c).onboardingCompleted.first() &&
            PermissionUtils.areCorePermissionsGranted(c)
        val resolved = resolvedEntitlement != null
        return UserFacts(
            daysInstalled = ((now - installed) / EngagementPolicy.DAY).toInt(),
            daysSinceOpen = ((now - store.getLong(LAST_OPEN, installed)) / EngagementPolicy.DAY).toInt(),
            setupDone = setupDone,
            // Treat unresolved entitlement as Pro for sales messages so paying users never see offers.
            isPro = if (resolved) resolvedEntitlement.isActive else true,
            visited = store.getStringSet(VISITED, emptySet()).orEmpty(),
            entitlementResolved = resolved
        )
    }

    private fun history(c: Context): List<Shown> = runCatching {
        val array = JSONArray(prefs(c).getString(HISTORY, "[]"))
        List(array.length()) { array.getJSONObject(it).let { o -> Shown(o.getString("id"), o.getLong("at")) } }
    }.getOrDefault(emptyList())

    private fun remember(c: Context, id: String, now: Long) {
        val kept = history(c).filter { now - it.at < EngagementPolicy.KEEP_HISTORY } + Shown(id, now)
        val array = JSONArray()
        kept.forEach { array.put(JSONObject().put("id", it.id).put("at", it.at)) }
        prefs(c).edit().putString(HISTORY, array.toString()).apply()
    }

    private suspend fun config(c: Context): EngagementConfig {
        val provider = AppReleaseRuntimeConfig.provider(c, BuildConfig.DEBUG)
        withTimeoutOrNull(6_000L) { provider.refresh() }
        return EngagementPolicy.parse(provider.config.value.engagementConfigJson)
    }

    private fun allowed(c: Context, config: EngagementConfig, now: Long) = EngagementPolicy.allowed(
        config = config,
        userOn = onFlow(c).value,
        hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        now = now,
        history = history(c)
    )

    suspend fun runScheduled(c: Context) = deliveryMutex.withLock {
        val app = c.applicationContext
        val facts = facts(app)
        syncTopics(app, facts)
        if (!onFlow(app).value) return@withLock
        val config = config(app)
        val now = System.currentTimeMillis()
        if (!allowed(app, config, now)) return@withLock
        val waiting = pending(app, now)
        if (waiting != null) {
            val nudge = EngagementPolicy.campaign(waiting, facts.isPro, history(app))
            if (nudge == null || deliver(app, nudge, config, now)) {
                prefs(app).edit().remove(PENDING).apply()
            }
            if (nudge != null) return@withLock
        }
        val rule = EngagementPolicy.nextRule(config, facts, now, history(app)) ?: return@withLock
        deliver(app, nudgeFor(app, rule), config, now)
    }

    suspend fun receive(c: Context, data: Map<String, String>) = deliveryMutex.withLock {
        val app = c.applicationContext
        if (!data.containsKey("nx_id") || !onFlow(app).value) return@withLock
        val facts = facts(app)
        val nudge = EngagementPolicy.campaign(data, facts.isPro, history(app)) ?: return@withLock
        val config = config(app)
        val now = System.currentTimeMillis()
        if (config.enabled && allowed(app, config, now) && deliver(app, nudge, config, now)) return@withLock
        if (config.enabled) {
            prefs(app).edit().putString(PENDING, JSONObject(data).put("received", now).toString()).apply()
        }
    }

    private fun pending(c: Context, now: Long): Map<String, String>? = runCatching {
        val json = JSONObject(prefs(c).getString(PENDING, null) ?: return null)
        if (now - json.getLong("received") > PENDING_TTL) {
            prefs(c).edit().remove(PENDING).apply()
            return null
        }
        json.keys().asSequence().associateWith { json.getString(it) }
    }.getOrNull()

    private fun nudgeFor(c: Context, rule: NudgeRule): IslandNudge {
        val loc = AppLocaleContext.wrap(c)
        val (title, body, button) = when (rule.condition) {
            "setup_pending" -> Triple(R.string.nudge_setup_title, R.string.nudge_setup_body, R.string.nudge_setup_button)
            "inactive" -> Triple(R.string.nudge_back_title, R.string.nudge_back_body, R.string.nudge_open)
            "offer" -> Triple(R.string.nudge_plans_title, R.string.nudge_plans_body, R.string.nudge_plans_button)
            else -> Triple(R.string.nudge_controls_title, R.string.nudge_controls_body, R.string.nudge_open)
        }
        val type = if (rule.condition == "offer") "offer" else "tip"
        return IslandNudge(
            id = rule.id,
            title = rule.title.ifBlank { loc.getString(title) },
            body = rule.body.ifBlank { loc.getString(body) },
            button = rule.button.ifBlank { loc.getString(button) },
            dest = EngagementPolicy.destination(rule.dest),
            type = type
        )
    }

    /**
     * D-86 safe default: nudges go to a quiet notification unless `engagement_config.islandTipsEnabled` is true.
     * Sales messages (Q5 safe default) are always notification-only.
     */
    private suspend fun deliver(c: Context, shown: IslandNudge, config: EngagementConfig, now: Long): Boolean {
        val loc = AppLocaleContext.wrap(c)
        val nudge = shown.copy(button = shown.button.ifBlank { loc.getString(R.string.nudge_open) })
        synchronized(loggedDismissals) { loggedDismissals.remove(nudge.id) }
        val inSight = config.islandTipsEnabled &&
            !nudge.isSales &&
            c.getSystemService(PowerManager::class.java)?.isInteractive == true &&
            c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false &&
            AuroraPreferences(c).islandEnabled.first() &&
            PermissionUtils.isAccessibilityServiceWorking(c)
        val via = when {
            inSight && withContext(Dispatchers.Main) { IslandStateManager.postNudge(nudge) } -> "island"
            notify(c, nudge) -> "notification"
            else -> return false
        }
        remember(c, nudge.id, now)
        FirebaseAnalyticsTracker(c.applicationContext).logEvent(AnalyticsEvent.NudgeShown(nudge.id, via))
        return true
    }

    private fun notify(c: Context, nudge: IslandNudge): Boolean {
        val manager = NotificationManagerCompat.from(c)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val system = c.getSystemService(NotificationManager::class.java) ?: return false
            system.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    AppLocaleContext.wrap(c).getString(R.string.offers_tips_title),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            if (system.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        val open = PendingIntent.getActivity(
            c,
            NOTIFICATION_ID,
            openIntent(c, nudge),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismiss = PendingIntent.getBroadcast(
            c,
            NOTIFICATION_ID + 1,
            Intent(c, EngagementDismissReceiver::class.java).putExtra(EXTRA_ID, nudge.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_small_notch_quick)
            .setContentTitle(nudge.title)
            .setContentText(nudge.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(nudge.body))
            .setCategory(NotificationCompat.CATEGORY_PROMO)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setDeleteIntent(dismiss)
            .addAction(0, nudge.button, open)
            .build()
        return runCatching { manager.notify(NOTIFICATION_ID, notification) }.isSuccess
    }

    private suspend fun syncTopics(c: Context, facts: UserFacts) {
        val optedIn = onFlow(c).value
        runCatching { FirebaseMessaging.getInstance().isAutoInitEnabled = optedIn }
        val store = prefs(c)
        val had = store.getStringSet(TOPICS, emptySet()).orEmpty()
        if (!optedIn) {
            if (had.isNotEmpty() || store.getBoolean(TOKEN_DELETE_PENDING, false)) {
                cleanupOptOut(c.applicationContext)
            }
            return
        }
        val wanted = EngagementPolicy.topics(facts, true, BuildConfig.DEBUG, currentTopics = had)
        if (wanted == had) return
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            withTimeoutOrNull(20_000L) {
                (had - wanted).forEach { messaging.unsubscribeFromTopic(it).await() }
                (wanted - had).forEach { messaging.subscribeToTopic(it).await() }
                prefs(c).edit().putStringSet(TOPICS, wanted).apply()
            }
        }
    }
}

class EngagementJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            runCatching { Engagement.runScheduled(applicationContext) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

class EngagementMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        runCatching { runBlocking { Engagement.receive(applicationContext, message.data) } }
    }
}

class EngagementDismissReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(Engagement.EXTRA_ID) ?: return
        Engagement.dismissed(context, id)
    }
}
