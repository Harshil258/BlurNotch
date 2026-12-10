package com.blur.notch.notificationbar.ui.callend

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.blur.notch.notificationbar.MainActivity
import com.blur.notch.notificationbar.data.callend.CallBlocklist
import com.blur.notch.notificationbar.data.callend.CallNumbers
import com.blur.notch.notificationbar.data.callend.CallReminder
import com.blur.notch.notificationbar.data.callend.CallReminders
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.repository.CallHistoryRepository
import com.blur.notch.notificationbar.service.CallActionLauncher
import com.blur.notch.notificationbar.service.CallScreeningRole
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.QuietNativePlacement
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonSize
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppTile
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Tabs = listOf("Actions", "History", "Replies", "Reminders", "More")

private val QuickReplies = listOf(
    "Can't talk right now. I'll call you back.",
    "In a meeting, will call you shortly.",
    "Driving right now. I'll call when I stop.",
    "Can I call you later?"
)

@Composable
fun CallEndScreen(record: CallRecord, onClose: () -> Unit, showAd: Boolean = true) {
    val context = LocalContext.current
    val number = record.phoneNumber.trim()
    val dialable = CallNumbers.isDialable(number)
    val who = record.displayName()
    val pager = rememberPagerState(pageCount = { Tabs.size })
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(pager.currentPage) { keyboard?.hide() }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = AppTheme.layout.screenGutter, end = AppTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                if (record.isFollowUp()) "Follow up" else "Call ended",
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.weight(1f)
            )
            AppIconButton(glyph = PillGlyph.Close, onClick = onClose, contentDescription = "Close")
        }

        CallerHeader(
            record = record,
            dialable = dialable,
            onCallBack = { if (CallActionLauncher.openCall(context, number)) onClose() },
            onMessage = { context.launchOrToast(smsIntent(number, ""), "No messaging app found") },
            modifier = Modifier.padding(horizontal = AppTheme.layout.screenGutter)
        )

        Spacer(Modifier.height(AppTheme.spacing.lg))
        AppSegmented(
            options = Tabs,
            selectedIndex = pager.currentPage,
            onOptionSelected = { scope.launch { pager.animateScrollToPage(it) } },
            modifier = Modifier.padding(horizontal = AppTheme.layout.screenGutter)
        )
        Spacer(Modifier.height(AppTheme.spacing.md))

        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTheme.layout.screenGutter, vertical = AppTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                when (page) {
                    0 -> ActionsTab(record, dialable, who)
                    1 -> HistoryTab(record)
                    2 -> RepliesTab(number, dialable)
                    3 -> RemindersTab(record, who)
                    else -> MoreTab(record, dialable, who)
                }
            }
        }

        if (showAd) {
            QuietNativePlacement(
                placement = AdPlacements.CALL_END_NATIVE,
                size = NativeAdSize.Medium,
                modifier = Modifier.padding(horizontal = AppTheme.layout.screenGutter, vertical = AppTheme.spacing.sm)
            )
        }
    }
}

@Composable
private fun CallerHeader(
    record: CallRecord,
    dialable: Boolean,
    onCallBack: () -> Unit,
    onMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val missed = record.direction == CallDirection.MISSED && !record.isFollowUp()
    val statusColor = if (missed) AppTheme.colors.error else AppTheme.colors.textSecondary
    val time = DateFormat.getTimeFormat(context).format(record.startedAtMillis)
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(record)
            Spacer(Modifier.width(AppTheme.spacing.md))
            Column(Modifier.weight(1f)) {
                AppText(
                    record.displayName(),
                    style = AppTheme.typography.h2,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppText(record.statusLine(), style = AppTheme.typography.bodySmall, color = statusColor, maxLines = 1)
                val sub = listOfNotNull(record.phoneNumber.takeIf { it != record.displayName() }, time).joinToString(" · ")
                AppText(sub, style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary, maxLines = 1)
            }
        }
        if (dialable) {
            Spacer(Modifier.height(AppTheme.spacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                AppButton(
                    text = "Call back",
                    glyph = PillGlyph.Phone,
                    onClick = onCallBack,
                    fillMaxWidth = false,
                    size = AppButtonSize.Medium,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = "Message",
                    glyph = PillGlyph.Chat,
                    style = AppButtonStyle.Secondary,
                    onClick = onMessage,
                    fillMaxWidth = false,
                    size = AppButtonSize.Medium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun Avatar(record: CallRecord) {
    val initials = record.displayName().takeIf { name -> name.any(Char::isLetter) }
        ?.split(' ')?.filter { it.isNotBlank() }?.take(2)?.joinToString("") { it.take(1).uppercase() }
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(AppTheme.colors.accentSoft),
        contentAlignment = Alignment.Center
    ) {
        if (initials.isNullOrBlank()) {
            PillIcon(glyph = PillGlyph.Phone, tint = AppTheme.colors.accent, size = AppTheme.size.icon)
        } else {
            AppText(initials, style = AppTheme.typography.h3, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.accent)
        }
    }
}

@Composable
private fun ColumnScope.ActionsTab(record: CallRecord, dialable: Boolean, who: String) {
    val context = LocalContext.current
    val number = record.phoneNumber.trim()
    var reminderAt by remember { mutableStateOf(CallReminders.all(context).firstOrNull { it.phone == number && it.triggerAtMillis > System.currentTimeMillis() }?.triggerAtMillis) }
    val schedule = rememberReminderScheduler { reminderAt = it.triggerAtMillis }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppGlyphBadge(glyph = PillGlyph.Bell)
            Spacer(Modifier.width(AppTheme.spacing.md))
            Column(Modifier.weight(1f)) {
                AppText("Never miss a call back", style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold)
                AppText(
                    reminderAt?.let { "Reminder set for ${DateFormat.getTimeFormat(context).format(it)}" }
                        ?: "Get a reminder to call $who in 10 minutes",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
            Spacer(Modifier.width(AppTheme.spacing.sm))
            AppButton(
                text = if (reminderAt != null) "Set" else "10 min",
                glyph = if (reminderAt != null) PillGlyph.Check else null,
                style = AppButtonStyle.Secondary,
                size = AppButtonSize.Small,
                fillMaxWidth = false,
                enabled = dialable && reminderAt == null,
                onClick = { schedule(record, "Call back $who", System.currentTimeMillis() + 10 * 60_000L) }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
        AppTile("WhatsApp", PillGlyph.Chat, selected = false, modifier = Modifier.weight(1f), onClick = {
            if (!dialable || !CallActionLauncher.openWhatsApp(context, number)) context.toast("WhatsApp is not available")
        })
        AppTile("SMS", PillGlyph.NavigationStraight, selected = false, modifier = Modifier.weight(1f), onClick = {
            context.launchOrToast(smsIntent(number, ""), "No messaging app found")
        })
        AppTile("Meeting", PillGlyph.Timer, selected = false, modifier = Modifier.weight(1f), onClick = {
            context.launchOrToast(calendarIntent("Meeting with $who", number), "No calendar app found")
        })
    }

    if (dialable) BlockRow(number)
}

@Composable
private fun BlockRow(number: String) {
    val context = LocalContext.current
    val blocklist = remember { CallBlocklist(context) }
    var blocked by remember { mutableStateOf(blocklist.isBlocked(number)) }
    var screening by remember { mutableStateOf(CallScreeningRole.isHeld(context)) }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        screening = CallScreeningRole.isHeld(context)
    }
    AppListCard {
        AppToggleRow(
            title = "Block this number",
            subtitle = when {
                !blocked -> "Reject future calls from this number"
                screening -> "Calls from this number are rejected"
                else -> "Set Blur Notch as your call screening app to reject calls"
            },
            glyph = PillGlyph.Shield,
            checked = blocked,
            onCheckedChange = { checked ->
                blocklist.setBlocked(number, checked)
                blocked = checked
                context.toast(if (checked) "$number blocked" else "$number unblocked")
                if (checked && !screening) CallScreeningRole.requestIntent(context)?.let(roleLauncher::launch)
            }
        )
    }
}

@Composable
private fun ColumnScope.HistoryTab(record: CallRecord) {
    val context = LocalContext.current
    val all by remember { CallHistoryRepository(context).records }.collectAsState(initial = emptyList())
    val key = CallNumbers.key(record.phoneNumber)
    val calls = remember(all, key) {
        if (key.isEmpty()) emptyList() else all.filter { CallNumbers.key(it.phoneNumber) == key }.take(20)
    }
    if (calls.isEmpty()) {
        EmptyNote("No calls with this number yet")
        return
    }
    AppListCard {
        calls.forEachIndexed { index, call ->
            if (index > 0) AppRowDivider()
            AppNavRow(
                title = call.directionLabel(),
                subtitle = DateUtils.getRelativeDateTimeString(
                    context, call.startedAtMillis, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0
                ).toString(),
                value = call.durationLabel(),
                glyph = if (call.direction == CallDirection.MISSED) PillGlyph.EndCall else PillGlyph.Phone,
                onClick = { CallActionLauncher.openCall(context, call.phoneNumber) }
            )
        }
    }
}

@Composable
private fun ColumnScope.RepliesTab(number: String, dialable: Boolean) {
    val context = LocalContext.current
    if (!dialable) {
        EmptyNote("No number to reply to")
        return
    }
    AppSectionTitle("Quick replies")
    AppListCard {
        QuickReplies.forEachIndexed { index, reply ->
            if (index > 0) AppRowDivider()
            AppNavRow(
                title = reply,
                glyph = PillGlyph.Chat,
                onClick = { context.launchOrToast(smsIntent(number, reply), "No messaging app found") }
            )
        }
    }
    AppSectionTitle("Your message")
    var draft by remember { mutableStateOf("") }
    MessageField(
        value = draft,
        onValueChange = { draft = it },
        placeholder = "Write a message",
        onSend = {
            if (context.launchOrToast(smsIntent(number, draft.trim()), "No messaging app found")) draft = ""
        }
    )
    Footnote("Opens your messaging app with the text ready. Nothing is sent until you tap send there.")
}

@Composable
private fun ColumnScope.RemindersTab(record: CallRecord, who: String) {
    val context = LocalContext.current
    var reminders by remember { mutableStateOf(CallReminders.all(context).upcoming()) }
    val schedule = rememberReminderScheduler { reminders = CallReminders.all(context).upcoming() }
    var message by remember { mutableStateOf("Call back $who") }
    val presets = remember { reminderPresets() }
    var preset by remember { mutableStateOf(0) }

    AppCard {
        AppText("Remind me about", style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(AppTheme.spacing.sm))
        MessageField(value = message, onValueChange = { message = it }, placeholder = "Call back $who")
        Spacer(Modifier.height(AppTheme.spacing.md))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
        ) {
            presets.forEachIndexed { index, (label, _) ->
                AppChip(label = label, selected = preset == index, onClick = { preset = index })
            }
        }
        Spacer(Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = "Save reminder",
            glyph = PillGlyph.Bell,
            enabled = CallNumbers.isDialable(record.phoneNumber),
            onClick = { schedule(record, message.trim().ifBlank { "Call back $who" }, presets[preset].second()) }
        )
    }

    if (reminders.isEmpty()) {
        EmptyNote("No reminders yet")
    } else {
        AppSectionTitle("Upcoming")
        AppListCard {
            reminders.forEachIndexed { index, reminder ->
                if (index > 0) AppRowDivider()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = AppTheme.size.rowMin)
                        .padding(start = AppTheme.layout.cardPadding, end = AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGlyphBadge(glyph = PillGlyph.Bell)
                    Spacer(Modifier.width(AppTheme.spacing.md))
                    Column(Modifier.weight(1f).padding(vertical = AppTheme.spacing.sm)) {
                        AppText(reminder.message, style = AppTheme.typography.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        AppText(
                            "${reminder.name.ifBlank { reminder.phone }} · ${formatWhen(context, reminder.triggerAtMillis)}",
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary
                        )
                    }
                    AppIconButton(
                        glyph = PillGlyph.Close,
                        filled = false,
                        contentDescription = "Delete reminder",
                        onClick = {
                            CallReminders.cancel(context, reminder.id)
                            reminders = CallReminders.all(context).upcoming()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.MoreTab(record: CallRecord, dialable: Boolean, who: String) {
    val context = LocalContext.current
    val number = record.phoneNumber.trim()
    var contact by remember { mutableStateOf(ContactLookup()) }
    var showBlocked by remember { mutableStateOf(false) }
    LaunchedEffect(number) { contact = withContext(Dispatchers.IO) { lookupContact(context, number) } }

    AppListCard {
        if (dialable) {
            AppNavRow(
                title = if (contact.uri != null) "Edit contact" else "Save contact",
                glyph = PillGlyph.Info,
                onClick = {
                    val uri = contact.uri
                    if (uri != null) {
                        context.launchOrToast(
                            Intent(Intent.ACTION_EDIT).setDataAndType(uri, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                                .putExtra("finishActivityOnSaveCompleted", true),
                            "No contacts app found"
                        )
                    } else if (!CallActionLauncher.openSaveContact(context, record.contactName, number)) {
                        context.toast("No contacts app found")
                    }
                }
            )
            contact.email?.let { email ->
                AppRowDivider()
                AppNavRow(
                    title = "Send email",
                    subtitle = email,
                    glyph = PillGlyph.Link,
                    onClick = { context.launchOrToast(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email)}")), "No email app found") }
                )
            }
            AppRowDivider()
            AppNavRow(
                title = "Add to calendar",
                glyph = PillGlyph.Timer,
                onClick = { context.launchOrToast(calendarIntent("Call with $who", number), "No calendar app found") }
            )
            AppRowDivider()
            AppNavRow(
                title = "Search this number",
                glyph = PillGlyph.Globe,
                onClick = {
                    context.launchOrToast(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(number)}")),
                        "No browser found"
                    )
                }
            )
            AppRowDivider()
            AppNavRow(
                title = "Copy number",
                glyph = PillGlyph.Link,
                onClick = { if (CallActionLauncher.copyToClipboard(context, number)) context.toast("Number copied") }
            )
            AppRowDivider()
        }
        AppNavRow(title = "Blocked numbers", glyph = PillGlyph.Shield, onClick = { showBlocked = true })
        AppRowDivider()
        AppNavRow(
            title = "Call settings",
            glyph = PillGlyph.Settings,
            onClick = {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_OPEN_CALL_SETTINGS, true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
            }
        )
    }

    if (showBlocked) BlockedNumbersSheet(onDismiss = { showBlocked = false })
}

@Composable
private fun BlockedNumbersSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val blocklist = remember { CallBlocklist(context) }
    var numbers by remember { mutableStateOf(blocklist.all()) }
    AppSheet(onDismiss = onDismiss, title = "Blocked numbers", showClose = true) {
        if (numbers.isEmpty()) {
            EmptyNote("You haven't blocked any numbers")
        } else {
            AppListCard {
                numbers.forEachIndexed { index, blocked ->
                    if (index > 0) AppRowDivider()
                    AppNavRow(
                        title = blocked,
                        value = "Unblock",
                        onClick = {
                            blocklist.setBlocked(blocked, false)
                            numbers = blocklist.all()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSend: (() -> Unit)? = null
) {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.size.field)
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .background(colors.surfaceVariant)
            .padding(start = AppTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(vertical = AppTheme.spacing.sm)) {
            if (value.isEmpty()) AppText(placeholder, style = AppTheme.typography.body, color = colors.textTertiary, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = AppTheme.typography.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (onSend != null) {
            AppIconButton(
                glyph = PillGlyph.NavigationStraight,
                contentDescription = "Send",
                tint = if (value.isBlank()) colors.textTertiary else colors.accent,
                filled = false,
                onClick = { if (value.isNotBlank()) onSend() }
            )
        } else {
            Spacer(Modifier.width(AppTheme.spacing.md))
        }
    }
}

@Composable
private fun EmptyNote(text: String) {
    AppText(
        text,
        style = AppTheme.typography.bodySmall,
        color = AppTheme.colors.textSecondary,
        modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.xl),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

@Composable
private fun Footnote(text: String) {
    AppText(text, style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
}

/** Schedules a reminder, asking for notification permission first on Android 13+. */
@Composable
private fun rememberReminderScheduler(onScheduled: (CallReminder) -> Unit): (CallRecord, String, Long) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<CallReminder?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending?.let { commit(context, it, onScheduled) }
        if (!granted) context.toast("Allow notifications so the reminder can alert you")
        pending = null
    }
    return { record, message, at ->
        val reminder = CallReminder(
            id = System.currentTimeMillis() % Int.MAX_VALUE,
            phone = record.phoneNumber.trim(),
            name = record.displayName(),
            message = message,
            triggerAtMillis = at
        )
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pending = reminder
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            commit(context, reminder, onScheduled)
        }
    }
}

private fun commit(context: Context, reminder: CallReminder, onScheduled: (CallReminder) -> Unit) {
    CallReminders.schedule(context, reminder)
    onScheduled(reminder)
    context.toast("Reminder set for ${formatWhen(context, reminder.triggerAtMillis)}")
}

private fun reminderPresets(): List<Pair<String, () -> Long>> = listOf(
    "10 min" to { System.currentTimeMillis() + 10 * 60_000L },
    "30 min" to { System.currentTimeMillis() + 30 * 60_000L },
    "1 hour" to { System.currentTimeMillis() + 60 * 60_000L },
    "3 hours" to { System.currentTimeMillis() + 3 * 60 * 60_000L },
    "Tomorrow 9 AM" to {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
)

private fun List<CallReminder>.upcoming(): List<CallReminder> {
    val now = System.currentTimeMillis()
    return filter { it.triggerAtMillis > now }
}

private data class ContactLookup(val uri: Uri? = null, val email: String? = null)

private fun lookupContact(context: Context, number: String): ContactLookup {
    if (!CallNumbers.isDialable(number) ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED
    ) return ContactLookup()
    return runCatching {
        val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(
            lookup, arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.LOOKUP_KEY), null, null, null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use ContactLookup()
            val id = cursor.getLong(0)
            val uri = ContactsContract.Contacts.getLookupUri(id, cursor.getString(1))
            val email = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(id.toString()),
                null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
            ContactLookup(uri, email?.takeIf { it.isNotBlank() })
        } ?: ContactLookup()
    }.getOrDefault(ContactLookup())
}

private fun smsIntent(number: String, body: String): Intent =
    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).putExtra("sms_body", body)

private fun calendarIntent(title: String, number: String): Intent =
    Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.DESCRIPTION, number)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, System.currentTimeMillis() + 60 * 60_000L)

private fun Context.launchOrToast(intent: Intent, failure: String): Boolean =
    runCatching { startActivity(intent); true }.getOrElse { toast(failure); false }

private fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

private fun formatWhen(context: Context, millis: Long): String =
    DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)

private fun CallRecord.isFollowUp() = durationSeconds < 0

private fun CallRecord.displayName(): String =
    contactName.trim().takeUnless { it.isBlank() || it.equals("Unknown Caller", ignoreCase = true) }
        ?: phoneNumber.trim().ifBlank { "Unknown caller" }

private fun CallRecord.directionLabel(): String = when (direction) {
    CallDirection.INCOMING -> "Incoming call"
    CallDirection.OUTGOING -> "Outgoing call"
    CallDirection.MISSED -> "Missed call"
}

private fun CallRecord.durationLabel(): String? {
    if (direction == CallDirection.MISSED || durationSeconds <= 0) return null
    val h = durationSeconds / 3600
    val m = (durationSeconds % 3600) / 60
    val s = durationSeconds % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

private fun CallRecord.statusLine(): String =
    if (isFollowUp()) "Call-back reminder" else listOfNotNull(directionLabel(), durationLabel()).joinToString(" · ")
