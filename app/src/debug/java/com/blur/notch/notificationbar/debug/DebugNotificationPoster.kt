package com.blur.notch.notificationbar.debug

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import com.blur.notch.notificationbar.R
import java.io.File

private const val TAG = "D85Poster"
private const val NOTIFICATION_ID = 85
private const val KEY_REPLY = "d85_reply"
private const val EXTRA_TAG = "d85_tag"
private const val EXTRA_DISMISS = "d85_dismiss"
private const val SPACING_MS = 250L

private val KINDS = listOf(
    "bigtext", "bigpicture", "inbox", "messaging", "messaging_group", "messaging_image", "media",
    "call_incoming", "call_ongoing", "call_screening", "progress", "progress_indeterminate",
    "custom_remoteviews", "secret", "private_public_version", "low_importance", "foreground_service_like",
    "actions3", "actions5", "otp", "chat_false_payment", "long_text", "burst", "flood", "cancel_all",
)
private val MESSAGING_KINDS = setOf("messaging", "messaging_group", "messaging_image")

private val handler = Handler(Looper.getMainLooper())
private var mediaSession: MediaSession? = null

class D85FileProvider : FileProvider()

// adb shell am broadcast -a com.blur.notch.DEBUG_POST -p <pkg> --es kind <kind> [--ei count N] [--es pkgTag X]
class DebugNotificationPoster : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind")
        if (kind == null || kind !in KINDS) {
            Log.w(TAG, "unknown kind=$kind; known=$KINDS")
            return
        }
        val ctx = context.applicationContext
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (kind == "cancel_all") return cancelAll(nm)
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "grant first: adb shell pm grant ${ctx.packageName} android.permission.POST_NOTIFICATIONS")
            return
        }
        val count = intent.getIntExtra("count", 0)
        val posts = D85Posts(ctx, nm, intent.getStringExtra("pkgTag") ?: "app")
        when (kind) {
            "burst" -> posts.burst(if (count > 0) count else 8)
            "flood" -> posts.flood(if (count > 0) count else 50)
            "progress" -> posts.progress()
            in MESSAGING_KINDS -> posts.single(kind, 0, count.coerceAtLeast(1))
            else -> repeat(count.coerceIn(1, 20)) { i -> handler.postDelayed({ posts.single(kind, i) }, i * SPACING_MS) }
        }
    }

    private fun cancelAll(nm: NotificationManager) {
        handler.removeCallbacksAndMessages(null)
        mediaSession?.release()
        mediaSession = null
        nm.activeNotifications.filter { it.tag?.startsWith("d85:") == true }.forEach { nm.cancel(it.tag, it.id) }
    }
}

class DebugActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tag = intent.getStringExtra(EXTRA_TAG) ?: return
        val replyLength = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.length
        Log.i(TAG, "action=${intent.action} tag=$tag replyLength=$replyLength")
        if (intent.getBooleanExtra(EXTRA_DISMISS, true)) {
            context.getSystemService(NotificationManager::class.java)?.cancel(tag, NOTIFICATION_ID)
        }
    }
}

@Suppress("DEPRECATION")
private enum class D85Channel(val id: String, val label: String, val importance: Int, val priority: Int) {
    HIGH("d85_high", "D85 high", NotificationManager.IMPORTANCE_HIGH, Notification.PRIORITY_HIGH),
    DEFAULT("d85_default", "D85 default", NotificationManager.IMPORTANCE_DEFAULT, Notification.PRIORITY_DEFAULT),
    LOW("d85_low", "D85 low", NotificationManager.IMPORTANCE_LOW, Notification.PRIORITY_LOW),
    BURST_A("d85_burst_a", "D85 burst app A", NotificationManager.IMPORTANCE_HIGH, Notification.PRIORITY_HIGH),
    BURST_B("d85_burst_b", "D85 burst app B", NotificationManager.IMPORTANCE_HIGH, Notification.PRIORITY_HIGH),
    BURST_C("d85_burst_c", "D85 burst app C", NotificationManager.IMPORTANCE_DEFAULT, Notification.PRIORITY_DEFAULT),
}

private data class D85Message(val sender: String?, val text: String, val color: Int)

private class D85Posts(private val ctx: Context, private val nm: NotificationManager, private val pkgTag: String) {

    fun single(kind: String, i: Int, messages: Int = 1) {
        val tag = "d85:$pkgTag:$kind:$i"
        if (kind.startsWith("call_")) return call(kind, tag)
        val b: Notification.Builder = when (kind) {
            "bigtext" -> base(D85Channel.HIGH, "Weekly report", "Revenue is up 12% this week")
                .setStyle(Notification.BigTextStyle().bigText(REPORT).setSummaryText("Reports"))
            "bigpicture" -> base(D85Channel.HIGH, "Sam", "Sent a photo")
                .setLargeIcon(avatar("Sam", TEAL))
                .setStyle(Notification.BigPictureStyle().bigPicture(swatch(1024, 512, TEAL, "D85 photo")).also {
                    if (Build.VERSION.SDK_INT >= 31) it.showBigPictureWhenCollapsed(true)
                })
            "inbox" -> base(D85Channel.HIGH, "5 new emails", "alice@example.com")
                .setCategory(Notification.CATEGORY_EMAIL)
                .setNumber(5)
                .setStyle(Notification.InboxStyle().setBigContentTitle("5 new emails").setSummaryText("inbox@example.com").also { s ->
                    INBOX_LINES.forEach { s.addLine(it) }
                })
            "messaging" -> conversation(null, false, List(messages) { D85Message("Alice", CHAT[it % CHAT.size], INDIGO) })
                .addAction(action("Reply", android.R.drawable.ic_menu_send, tag, Notification.Action.SEMANTIC_ACTION_REPLY, replyInput(choices = false)))
            "messaging_group" -> conversation(
                "Family", true,
                List(messages.coerceAtLeast(3)) { val s = FAMILY[it % FAMILY.size]; D85Message(s.first, CHAT[it % CHAT.size], s.second) },
            ).addAction(action("Reply", android.R.drawable.ic_menu_send, tag, Notification.Action.SEMANTIC_ACTION_REPLY, replyInput(choices = true)))
            "messaging_image" -> conversation(
                null, false, List(messages) { D85Message("Alice", if (it == messages - 1) "Look at this 📷" else CHAT[it % CHAT.size], INDIGO) },
                imageUri(),
            )
            "media" -> media(tag)
            "progress_indeterminate" -> base(D85Channel.DEFAULT, "Preparing backup", "Scanning files…", android.R.drawable.stat_sys_upload)
                .setProgress(0, 0, true).setOngoing(true).setAutoCancel(false).setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_PROGRESS)
            "custom_remoteviews" -> {
                val rv = RemoteViews(ctx.packageName, R.layout.d85_custom_notification).apply {
                    setTextViewText(R.id.d85_custom_title, "Gate B7 · Boarding 12:30")
                    setTextViewText(R.id.d85_custom_text, "Flight AI 101 to Mumbai is boarding")
                }
                base(D85Channel.HIGH, null, null, withSubText = false)
                    .setStyle(Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(rv)
                    .setCustomBigContentView(rv)
            }
            "secret" -> base(D85Channel.HIGH, "Private journal", "Therapist at 6 pm on Friday")
                .setVisibility(Notification.VISIBILITY_SECRET)
            "private_public_version" -> base(D85Channel.HIGH, "Alice", "The surprise party is at Sam's place")
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(base(D85Channel.HIGH, "Messages", "New message").build())
            "low_importance" -> base(D85Channel.LOW, "Weather", "Light rain expected at 5 pm")
            "foreground_service_like" -> base(D85Channel.LOW, "Syncing photos", "128 of 512 uploaded", android.R.drawable.stat_sys_upload)
                .setOngoing(true).setAutoCancel(false).setCategory(Notification.CATEGORY_SERVICE)
            "actions3" -> conversation(null, false, listOf(D85Message("Alex", "Can you send the slides?", ORANGE)))
                .addAction(action("Reply", android.R.drawable.ic_menu_send, tag, Notification.Action.SEMANTIC_ACTION_REPLY, replyInput(choices = true)))
                .addAction(action("Mark read", android.R.drawable.ic_menu_view, tag, Notification.Action.SEMANTIC_ACTION_MARK_AS_READ))
                .addAction(action("Archive", android.R.drawable.ic_menu_save, tag, Notification.Action.SEMANTIC_ACTION_ARCHIVE))
            "actions5" -> base(D85Channel.HIGH, "Team standup", "Notes from today's standup")
                .setStyle(Notification.BigTextStyle().bigText(REPORT))
                .addAction(action("Reply", android.R.drawable.ic_menu_send, tag, Notification.Action.SEMANTIC_ACTION_REPLY, replyInput(choices = true)))
                .addAction(action("Mark read", android.R.drawable.ic_menu_view, tag, Notification.Action.SEMANTIC_ACTION_MARK_AS_READ))
                .addAction(action("Archive", android.R.drawable.ic_menu_save, tag, Notification.Action.SEMANTIC_ACTION_ARCHIVE))
                .addAction(action("Snooze", android.R.drawable.ic_popup_reminder, tag))
                .addAction(action("Delete", android.R.drawable.ic_menu_delete, tag, Notification.Action.SEMANTIC_ACTION_DELETE))
            "otp" -> base(D85Channel.HIGH, "VM-ACMEBK", "Your code is 482913").setCategory(Notification.CATEGORY_MESSAGE)
            "chat_false_payment" -> conversation(null, false, listOf(D85Message("Riya", "see you in 2 hours, sent to mom", PINK)))
            "long_text" -> base(D85Channel.HIGH, "Long message · رسالة طويلة", LONG_TEXT.take(80))
                .setStyle(Notification.BigTextStyle().bigText(LONG_TEXT))
            else -> {
                Log.w(TAG, "kind=$kind is not a single post")
                return
            }
        }
        notify(tag, b.build())
    }

    fun progress() {
        val tag = "d85:$pkgTag:progress:0"
        val b = base(D85Channel.DEFAULT, "Downloading update.zip", null, android.R.drawable.stat_sys_download)
            .setOnlyAlertOnce(true).setOngoing(true).setAutoCancel(false).setCategory(Notification.CATEGORY_PROGRESS)
        for (step in 0..20) handler.postDelayed({
            val pct = step * 5
            if (pct < 100) {
                b.setContentText("$pct% · ${(20 - step) / 2} s left").setProgress(100, pct, false)
            } else {
                b.setContentText("Download complete").setProgress(0, 0, false).setOngoing(false).setAutoCancel(true)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
            }
            notify(tag, b.build())
        }, step * 500L)
    }

    fun burst(n: Int) {
        val gap = (5_000L / n).coerceAtLeast(200L)
        repeat(n) { i ->
            handler.postDelayed({
                val nth = i / 3 + 1
                when (i % 3) {
                    0 -> notify("d85:$pkgTag:burst:family", conversation(
                        "Family", true,
                        List(nth) { val s = FAMILY[it % FAMILY.size]; D85Message(s.first, CHAT[it % CHAT.size], s.second) },
                        channel = D85Channel.BURST_A,
                    ).build())
                    1 -> notify("d85:$pkgTag:burst:alex", conversation(
                        null, false, List(nth) { D85Message("Alex", CHAT[it % CHAT.size], ORANGE) }, channel = D85Channel.BURST_B,
                    ).build())
                    else -> notify("d85:$pkgTag:burst:promo:$i", base(D85Channel.BURST_C, "Shop", "Deal #$nth: 20% off today")
                        .setCategory(Notification.CATEGORY_PROMO).build())
                }
            }, i * gap)
        }
    }

    // Spaced below the platform's ~5 posts/s per-app enqueue limit; NMS also caps an app at 50 live notifications.
    fun flood(n: Int) = repeat(n) { i ->
        handler.postDelayed({
            notify("d85:$pkgTag:flood:$i", base(D85Channel.LOW, "Sync item ${i + 1}", "Background update").build())
        }, i * 220L)
    }

    private fun call(kind: String, tag: String) {
        val answer = pendingIntent("Answer", tag, mutable = false, dismiss = true)
        val hangUp = pendingIntent(if (kind == "call_ongoing") "Hang up" else "Decline", tag, mutable = false, dismiss = true)
        fun builder() = base(
            D85Channel.HIGH, "Mom",
            when (kind) { "call_incoming" -> "Incoming call"; "call_ongoing" -> "Ongoing call"; else -> "Screening call" },
            android.R.drawable.sym_call_incoming,
        ).setCategory(Notification.CATEGORY_CALL).setOngoing(true).setAutoCancel(false)
            .setFullScreenIntent(openApp(), true)
            .also { if (kind == "call_ongoing") it.setUsesChronometer(true).setWhen(System.currentTimeMillis() - 65_000L) }

        if (Build.VERSION.SDK_INT >= 31) {
            val styled = runCatching { nm.notify(tag, NOTIFICATION_ID, builder().setStyle(callStyle(kind, answer, hangUp)).build()) }
            if (styled.isSuccess) return
            Log.w(TAG, "CallStyle rejected; posting category=call fallback", styled.exceptionOrNull())
        }
        val b = builder()
        if (kind != "call_ongoing") b.addAction(Notification.Action.Builder(icon(android.R.drawable.ic_menu_close_clear_cancel), "Decline", hangUp).build())
        if (kind == "call_ongoing") b.addAction(Notification.Action.Builder(icon(android.R.drawable.ic_menu_close_clear_cancel), "Hang up", hangUp).build())
        else b.addAction(Notification.Action.Builder(icon(android.R.drawable.sym_action_call), "Answer", answer).build())
        notify(tag, b.build())
    }

    @RequiresApi(31)
    private fun callStyle(kind: String, answer: PendingIntent, hangUp: PendingIntent): Notification.CallStyle {
        val caller = person("Mom", PINK)
        return when (kind) {
            "call_incoming" -> Notification.CallStyle.forIncomingCall(caller, hangUp, answer)
            "call_ongoing" -> Notification.CallStyle.forOngoingCall(caller, hangUp)
            else -> Notification.CallStyle.forScreeningCall(caller, hangUp, answer)
        }
    }

    private fun media(tag: String): Notification.Builder {
        val art = swatch(512, 512, PURPLE, "D85")
        val session = mediaSession ?: MediaSession(ctx, "d85").also { mediaSession = it }
        fun state(value: Int) = session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(value, 42_000L, 1f)
                .build(),
        )
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = state(PlaybackState.STATE_PLAYING)
            override fun onPause() = state(PlaybackState.STATE_PAUSED)
        })
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Midnight City")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "D85 Band")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 243_000L)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
                .build(),
        )
        state(PlaybackState.STATE_PLAYING)
        session.isActive = true
        return base(D85Channel.LOW, "Midnight City", "D85 Band", android.R.drawable.ic_media_play)
            .setLargeIcon(art)
            .setOngoing(true).setAutoCancel(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .addAction(action("Previous", android.R.drawable.ic_media_previous, tag, dismiss = false))
            .addAction(action("Pause", android.R.drawable.ic_media_pause, tag, dismiss = false))
            .addAction(action("Next", android.R.drawable.ic_media_next, tag, dismiss = false))
    }

    @Suppress("DEPRECATION")
    private fun conversation(
        title: String?,
        group: Boolean,
        messages: List<D85Message>,
        image: Uri? = null,
        channel: D85Channel = D85Channel.HIGH,
    ): Notification.Builder {
        val now = System.currentTimeMillis()
        val style = if (Build.VERSION.SDK_INT >= 28) {
            Notification.MessagingStyle(Person.Builder().setName("Me").setKey("me").build()).setGroupConversation(group)
        } else {
            Notification.MessagingStyle("Me")
        }
        style.setConversationTitle(title)
        messages.forEachIndexed { i, m ->
            val time = now - (messages.lastIndex - i) * 60_000L
            val message = if (Build.VERSION.SDK_INT >= 28) {
                Notification.MessagingStyle.Message(m.text, time, m.sender?.let { person(it, m.color) })
            } else {
                Notification.MessagingStyle.Message(m.text, time, m.sender)
            }
            if (image != null && i == messages.lastIndex) message.setData("image/png", image)
            style.addMessage(message)
        }
        val last = messages.last()
        return base(channel, title ?: last.sender, last.text)
            .setLargeIcon(avatar(last.sender ?: "Me", last.color))
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setStyle(style)
    }

    @Suppress("DEPRECATION")
    private fun base(
        channel: D85Channel,
        title: CharSequence?,
        text: CharSequence?,
        smallIcon: Int = android.R.drawable.stat_notify_chat,
        withSubText: Boolean = true,
    ): Notification.Builder {
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(channel.id, channel.label, channel.importance))
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, channel.id) else Notification.Builder(ctx).setPriority(channel.priority)
        b.setSmallIcon(smallIcon).setContentIntent(openApp()).setAutoCancel(true).setShowWhen(true).setWhen(System.currentTimeMillis())
        title?.let { b.setContentTitle(it) }
        text?.let { b.setContentText(it) }
        if (withSubText && pkgTag != "app") b.setSubText(pkgTag)
        return b
    }

    private fun action(
        label: String,
        iconRes: Int,
        tag: String,
        semantic: Int = Notification.Action.SEMANTIC_ACTION_NONE,
        input: RemoteInput? = null,
        dismiss: Boolean = true,
    ): Notification.Action {
        val b = Notification.Action.Builder(icon(iconRes), label, pendingIntent(label, tag, mutable = input != null, dismiss = dismiss))
        input?.let { b.addRemoteInput(it) }
        if (Build.VERSION.SDK_INT >= 28) b.setSemanticAction(semantic)
        return b.build()
    }

    private fun pendingIntent(label: String, tag: String, mutable: Boolean, dismiss: Boolean): PendingIntent {
        val intent = Intent(ctx, DebugActionReceiver::class.java)
            .setAction("d85.$label")
            .putExtra(EXTRA_TAG, tag)
            .putExtra(EXTRA_DISMISS, dismiss)
        val mutability = when {
            !mutable -> PendingIntent.FLAG_IMMUTABLE
            Build.VERSION.SDK_INT >= 31 -> PendingIntent.FLAG_MUTABLE
            else -> 0
        }
        return PendingIntent.getBroadcast(ctx, (tag + label).hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or mutability)
    }

    private fun replyInput(choices: Boolean): RemoteInput = RemoteInput.Builder(KEY_REPLY).setLabel("Reply").apply {
        if (choices) setChoices(arrayOf<CharSequence>("On my way", "Call you later", "👍"))
    }.build()

    private fun openApp(): PendingIntent {
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: Intent(Intent.ACTION_MAIN).setPackage(ctx.packageName)
        return PendingIntent.getActivity(ctx, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun imageUri(): Uri {
        val file = File(File(ctx.cacheDir, "d85").apply { mkdirs() }, "photo.png")
        file.outputStream().use { swatch(640, 480, INDIGO, "IMG").compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.d85files", file)
    }

    @RequiresApi(28)
    private fun person(name: String, color: Int): Person =
        Person.Builder().setName(name).setKey(name).setIcon(Icon.createWithBitmap(avatar(name, color))).build()

    private fun avatar(name: String, color: Int) = swatch(128, 128, color, name.take(1))

    private fun icon(res: Int) = Icon.createWithResource(ctx, res)

    private fun notify(tag: String, n: Notification) {
        runCatching { nm.notify(tag, NOTIFICATION_ID, n) }.onFailure { Log.e(TAG, "post failed tag=$tag", it) }
    }

    private companion object {
        val INDIGO = 0xFF3F51B5.toInt()
        val TEAL = 0xFF00897B.toInt()
        val ORANGE = 0xFFF4511E.toInt()
        val PINK = 0xFFD81B60.toInt()
        val PURPLE = 0xFF6A1B9A.toInt()
        val FAMILY = listOf("Mom" to PINK, "Dad" to TEAL, "Riya" to ORANGE)
        val CHAT = listOf(
            "Are we still on for lunch?", "I'm near the cafe", "Running 5 min late", "Got a table by the window",
            "Ordered for you", "Where are you?",
        )
        val INBOX_LINES = listOf(
            "Alice  Project kickoff moved to 3 pm", "Bob  Invoice #4411 attached", "Carol  Re: travel plan",
            "Dan  Lunch on Friday?", "Eve  Your report is ready",
        )
        const val REPORT = "Revenue is up 12% this week. Active users grew to 48,200, churn fell to 2.1%, and the " +
            "new onboarding flow lifted day-1 retention by 6 points. Next: ship the paywall test and fix the two crash spikes."
        val LONG_TEXT: String = buildString {
            val unit = "مرحبا بالعالم שלום עולם Hello world 👋🏽 🇮🇳 नमस्ते "
            while (length < 2000) append(unit)
        }.let { s -> if (Character.isHighSurrogate(s[1999])) s.take(1999) else s.take(2000) }
    }
}

private fun swatch(w: Int, h: Int, color: Int, label: String): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(color)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = h * 0.3f
    }
    canvas.drawText(label, w / 2f, h / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
    return bmp
}
