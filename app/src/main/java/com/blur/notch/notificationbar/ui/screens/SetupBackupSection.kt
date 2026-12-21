package com.blur.notch.notificationbar.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.preferences.SetupBackupCodec
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.service.AutoBackupJobService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_BACKUP_BYTES = 1_000_000

/** D-122: Settings › Backup. Free; a restore always asks first because it replaces every setting. */
@Composable
fun SetupBackupSection(modifier: Modifier = Modifier, onNavigateToPremium: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    var pendingRestore by remember { mutableStateOf<Map<String, Any>?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = SetupBackupCodec.encode(preferences.exportSetup(), System.currentTimeMillis())
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) } }.isSuccess
            }
            context.toast(if (ok) R.string.backup_saved else R.string.backup_error_folder)
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { context.readBounded(uri) }
            when (val result = text?.let(SetupBackupCodec::decode)) {
                is SetupBackupCodec.Result.Ok -> pendingRestore = result.values
                SetupBackupCodec.Result.NewerVersion -> context.toast(R.string.backup_error_newer)
                else -> context.toast(R.string.backup_error_not_backup)
            }
        }
    }

    AppSectionTitle(stringResource(R.string.backup_section))
    AppListCard(modifier = modifier) {
        AppNavRow(
            title = stringResource(R.string.backup_save),
            subtitle = stringResource(R.string.backup_save_subtitle),
            glyph = PillGlyph.Archive,
            onClick = { save.launch(SetupBackupCodec.FILE_NAME) }
        )
        AppRowDivider()
        AppNavRow(
            title = stringResource(R.string.backup_restore),
            subtitle = stringResource(R.string.backup_restore_subtitle),
            glyph = PillGlyph.History,
            onClick = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
        )
        AppRowDivider()
        AutoBackupRow(onNavigateToPremium)
    }

    pendingRestore?.let { values ->
        AppDialog(
            onDismiss = { pendingRestore = null },
            title = stringResource(R.string.backup_restore_confirm_title),
            subtitle = stringResource(R.string.backup_restore_confirm_body),
            glyph = PillGlyph.History,
            actions = {
                AppDialogActions(
                    primary = stringResource(R.string.backup_restore_confirm),
                    onPrimary = {
                        pendingRestore = null
                        scope.launch {
                            preferences.restoreSetup(values)
                            context.toast(R.string.backup_restored)
                        }
                    },
                    secondary = stringResource(R.string.backup_cancel),
                    onSecondary = { pendingRestore = null }
                )
            }
        )
    }
}

/**
 * D-137: "Back up automatically" (Pro). On: Pro gate → folder picker → first backup now, then daily. Off releases the
 * folder grant. The subtitle states the folder state and the last good backup.
 */
@Composable
private fun AutoBackupRow(onNavigateToPremium: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val entitlements = remember { com.blur.notch.notificationbar.data.premium.Entitlements.getInstance(context) }
    val feature = com.blur.notch.notificationbar.data.premium.Feature.AUTO_BACKUP
    val canUse by remember { entitlements.canUseFlow(feature) }.collectAsState(initial = entitlements.canUse(feature))
    var on by remember { mutableStateOf(AutoBackupJobService.folder(context) != null) }
    var lastAt by remember { mutableStateOf(AutoBackupJobService.lastBackupAt(context)) }
    var lost by remember { mutableStateOf(AutoBackupJobService.folderLost(context)) }
    var showLock by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                tree, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        AutoBackupJobService.enable(context, tree)
        on = true
        lost = false
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { AutoBackupJobService.runBackup(context) }.getOrDefault(false) }
            if (ok) lastAt = AutoBackupJobService.lastBackupAt(context) else context.toast(R.string.backup_error_folder)
            lost = AutoBackupJobService.folderLost(context)
            on = AutoBackupJobService.folder(context) != null
        }
    }
    AppToggleRow(
        title = stringResource(R.string.auto_backup_title),
        subtitle = when {
            !canUse -> stringResource(R.string.auto_backup_subtitle_pro)
            lost -> stringResource(R.string.auto_backup_folder_lost)
            on && lastAt > 0 -> stringResource(
                R.string.auto_backup_last,
                android.text.format.DateUtils.getRelativeTimeSpanString(lastAt, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS)
            )
            else -> stringResource(R.string.auto_backup_subtitle)
        },
        glyph = PillGlyph.Archive,
        checked = on && canUse,
        trailingLabel = if (canUse) null else stringResource(R.string.pro_mark),
        onCheckedChange = { turnOn ->
            when {
                !turnOn -> { AutoBackupJobService.disable(context); on = false; lost = false }
                !canUse -> showLock = true
                else -> pick.launch(null)
            }
        }
    )
    if (lost && canUse) {
        AppRowDivider()
        AppNavRow(
            title = stringResource(R.string.auto_backup_choose_again),
            subtitle = stringResource(R.string.auto_backup_choose_again_subtitle),
            glyph = PillGlyph.Archive,
            onClick = { pick.launch(null) }
        )
    }
    if (showLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = feature,
            surface = "auto_backup",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}

private fun Context.toast(res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

/** Reads at most [MAX_BACKUP_BYTES]; anything larger is not one of ours. */
private fun Context.readBounded(uri: Uri): String? = runCatching {
    contentResolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (out.size() + n > MAX_BACKUP_BYTES) return@runCatching null
            out.write(buffer, 0, n)
        }
        out.toString(Charsets.UTF_8.name())
    }
}.getOrNull()
