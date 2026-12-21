package com.blur.notch.notificationbar.ui.callend

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.service.IslandOverlayService
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import java.lang.ref.WeakReference

/** Full-screen follow-up shown after a call ends (D-73). */
class CallEndActivity : ComponentActivity() {
    private var record by mutableStateOf<CallRecord?>(null)
    private var autoLaunched by mutableStateOf(false)

    // W4: the call-end screen follows the in-app language, not the system locale.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        record = recordFrom(intent) ?: run { finish(); return }
        autoLaunched = intent.getBooleanExtra(EXTRA_AUTO_LAUNCHED, false)
        current = WeakReference(this)
        setContent {
            CallEndTheme {
                record?.let { key(it.id) { CallEndScreen(record = it, onClose = ::finish, showAd = !autoLaunched) } }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recordFrom(intent)?.let {
            record = it
            autoLaunched = intent.getBooleanExtra(EXTRA_AUTO_LAUNCHED, false)
        }
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_ID = "call_record_id"
        private const val EXTRA_NAME = "call_contact_name"
        private const val EXTRA_NUMBER = "call_phone_number"
        private const val EXTRA_DURATION = "call_duration_seconds"
        private const val EXTRA_DIRECTION = "call_direction"
        private const val EXTRA_STARTED = "call_started_at"
        // Policy: no ad on a screen the user didn't open themselves.
        private const val EXTRA_AUTO_LAUNCHED = "auto_launched"
        private const val LAUNCH_DELAY_MS = 700L

        @Volatile
        private var current: WeakReference<CallEndActivity>? = null

        fun intent(context: Context, record: CallRecord): Intent =
            Intent(context, CallEndActivity::class.java)
                .putExtra(EXTRA_ID, record.id)
                .putExtra(EXTRA_NAME, record.contactName)
                .putExtra(EXTRA_NUMBER, record.phoneNumber)
                .putExtra(EXTRA_DURATION, record.durationSeconds)
                .putExtra(EXTRA_DIRECTION, record.direction.name)
                .putExtra(EXTRA_STARTED, record.startedAtMillis)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        /** Opens the screen for a number without a finished call, e.g. from a reminder. */
        fun intent(context: Context, phone: String, name: String): Intent = intent(
            context,
            CallRecord(
                id = "reminder-$phone",
                contactName = name.ifBlank { phone },
                phoneNumber = phone,
                startedAtMillis = System.currentTimeMillis(),
                durationSeconds = 0L,
                direction = CallDirection.OUTGOING
            )
        ).putExtra(EXTRA_DURATION, -1L)

        /**
         * Starting an activity from the background is only allowed while the island's accessibility
         * service is bound or overlay permission is granted; otherwise the caller keeps its fallback.
         */
        fun launchAfterCall(context: Context, record: CallRecord): Boolean {
            val app = context.applicationContext
            if (!IslandOverlayService.isServiceReallyConnected() && !Settings.canDrawOverlays(app)) return false
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { app.startActivity(intent(app, record).putExtra(EXTRA_AUTO_LAUNCHED, true)) }
            }, LAUNCH_DELAY_MS)
            return true
        }

        /** A new call takes over, like the system in-call UI. */
        fun dismissIfShowing() {
            current?.get()?.let { activity -> activity.runOnUiThread { activity.finish() } }
        }

        private fun recordFrom(intent: Intent?): CallRecord? {
            val number = intent?.getStringExtra(EXTRA_NUMBER) ?: return null
            return CallRecord(
                id = intent.getStringExtra(EXTRA_ID) ?: "call-$number",
                contactName = intent.getStringExtra(EXTRA_NAME).orEmpty().ifBlank { number },
                phoneNumber = number,
                startedAtMillis = intent.getLongExtra(EXTRA_STARTED, System.currentTimeMillis()),
                durationSeconds = intent.getLongExtra(EXTRA_DURATION, 0L),
                direction = runCatching { CallDirection.valueOf(intent.getStringExtra(EXTRA_DIRECTION).orEmpty()) }
                    .getOrDefault(CallDirection.MISSED)
            )
        }
    }
}

@Composable
private fun CallEndTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AuroraPreferences(context) }
    val themeUnlocked by remember { Entitlements.getInstance(context).canUseFlow(Feature.THEME_SETTINGS) }
        .collectAsState(initial = false)
    val saved by preferences.themeMode.collectAsState(initial = AppThemeMode.System.storageValue)
    val mode = if (!themeUnlocked) AppThemeMode.System
    else AppThemeMode.fromStorage(saved)
    val dark = when (mode) {
        AppThemeMode.System -> isSystemInDarkTheme()
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }
    AppTheme(darkTheme = dark, content = content)
}
