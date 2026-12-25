package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.ui.platform.LocalContext
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonSize
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.util.Date
import java.util.Locale
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource

enum class CallLogType {
    INCOMING,
    OUTGOING,
    MISSED
}

data class CallLogItem(
    val id: String,
    val contactName: String,
    val phoneNumber: String,
    val durationFormatted: String,
    val timestamp: String,
    val type: CallLogType
)

@Composable
fun CallHistorySheet(
    onDismiss: () -> Unit,
    onCallClick: (String) -> Unit = {},
    records: List<CallRecord> = emptyList(),
    onClearHistory: () -> Unit = {}
) {
    val callLogs = LocalContext.current.let { context -> records.map { it.toLogItem(context) } }
    var confirmClear by remember { mutableStateOf(false) }

    AppSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_calls_title),
        subtitle = if (callLogs.isEmpty()) stringResource(R.string.w4m_calls_no_records) else pluralStringResource(R.plurals.w4m_calls_recent_count, callLogs.size, callLogs.size),
        showClose = true
    ) {
        if (callLogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AppTheme.spacing.xxxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                AppGlyphBadge(glyph = PillGlyph.Phone, tint = AppTheme.colors.success, size = AppTheme.size.touchTarget)
                AppText(
                    text = stringResource(R.string.w4m_calls_empty_title),
                    style = AppTheme.typography.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = stringResource(R.string.w4m_calls_empty_body),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
            return@AppSheet
        }

        AppListCard {
            callLogs.forEachIndexed { index, item ->
                if (index > 0) AppRowDivider()
                CallLogRow(
                    item = item,
                    onCallClick = { onCallClick(item.phoneNumber) },
                    modifier = Modifier.appReveal(index.coerceAtMost(8))
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.xl))

        if (confirmClear) {
            AppText(
                text = pluralStringResource(R.plurals.w4m_calls_confirm_clear, callLogs.size, callLogs.size),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            AppDialogActions(
                primary = stringResource(R.string.live_clear),
                primaryStyle = AppButtonStyle.Destructive,
                onPrimary = {
                    confirmClear = false
                    onClearHistory()
                },
                secondary = stringResource(R.string.backup_cancel),
                onSecondary = { confirmClear = false }
            )
        } else {
            AppButton(
                text = stringResource(R.string.home_health_clear),
                style = AppButtonStyle.DestructiveTonal,
                size = AppButtonSize.Dialog,
                onClick = { confirmClear = true }
            )
        }
    }
}

private fun CallRecord.toLogItem(context: android.content.Context): CallLogItem = CallLogItem(
    id = id,
    contactName = contactName,
    phoneNumber = phoneNumber,
    durationFormatted = if (direction == CallDirection.MISSED) "—" else formatDuration(durationSeconds),
    timestamp = DateUtils.formatDateTime(
        context, startedAtMillis, DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    ),
    type = when (direction) {
        CallDirection.INCOMING -> CallLogType.INCOMING
        CallDirection.OUTGOING -> CallLogType.OUTGOING
        CallDirection.MISSED -> CallLogType.MISSED
    }
)

private fun formatDuration(seconds: Long): String =
    "%02d:%02d".format(seconds / 60L, seconds % 60L)

@Composable
private fun CallLogRow(
    item: CallLogItem,
    onCallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (item.type) {
        CallLogType.INCOMING -> AppTheme.colors.success
        CallLogType.OUTGOING -> AppTheme.colors.accent
        CallLogType.MISSED -> AppTheme.colors.error
    }
    val label = when (item.type) {
        CallLogType.INCOMING -> stringResource(R.string.w4m_calls_incoming)
        CallLogType.OUTGOING -> stringResource(R.string.w4m_calls_outgoing)
        CallLogType.MISSED -> stringResource(R.string.w4m_calls_missed)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = AppTheme.layout.cardPadding, end = AppTheme.spacing.xs, top = AppTheme.spacing.sm, bottom = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppGlyphBadge(glyph = PillGlyph.Phone, tint = accent)
        Spacer(modifier = Modifier.width(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = item.contactName,
                style = AppTheme.typography.body,
                fontWeight = FontWeight.Medium,
                color = if (item.type == CallLogType.MISSED) AppTheme.colors.error else AppTheme.colors.textPrimary,
                maxLines = 1
            )
            AppText(
                text = stringResource(R.string.w4m_calls_meta, label, item.timestamp),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
                maxLines = 1
            )
        }
        if (item.type != CallLogType.MISSED) {
            AppText(
                text = item.durationFormatted,
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textTertiary,
                fontFamily = FontFamily.Monospace
            )
        }
        AppIconButton(
            glyph = PillGlyph.Phone,
            onClick = onCallClick,
            contentDescription = stringResource(R.string.w4m_calls_call_cd, item.contactName),
            tint = AppTheme.colors.success
        )
    }
}
