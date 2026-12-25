package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.ActionSystemTile
import com.blur.notch.notificationbar.data.model.ActionCustomPreset
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.InstalledAppInfo
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.QuickControlSlots
import com.blur.notch.notificationbar.ui.screens.style.ProBadge
import com.blur.notch.notificationbar.data.repository.ActionIslandRepository
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTile
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QuickControlScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember { ActionIslandRepository(context) }
    val premiumGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val scope = rememberCoroutineScope()
    var showLock by remember { mutableStateOf(false) }
    val billingStatus by premiumGateway.status.collectAsState(initial = null)
    // Raw stored list: edits below must start from it, so a free user's edit keeps stored extras (M-17).
    val config by repository.storedConfig.collectAsState(initial = com.blur.notch.notificationbar.data.model.ActionIslandConfig())
    val entitlements = remember { com.blur.notch.notificationbar.data.premium.Entitlements.getInstance(context) }
    val quickControlPro by remember { entitlements.canUseFlow(com.blur.notch.notificationbar.data.premium.Feature.QUICK_CONTROL) }
        .collectAsState(initial = entitlements.canUse(com.blur.notch.notificationbar.data.premium.Feature.QUICK_CONTROL))
    val islandConfig = QuickControlSlots.limit(config, quickControlPro)
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    val effectiveMaxApps = if (quickControlPro) config.maxApps else minOf(config.maxApps, QuickControlSlots.FREE_SLOTS)
    val effectiveMaxContacts = if (quickControlPro) config.maxContacts else minOf(config.maxContacts, 2)
    val effectiveMaxCustomActions = if (quickControlPro) config.maxCustomActions else minOf(config.maxCustomActions, 2)

    // System picker: the user shares one contact at a time, so no READ_CONTACTS for favourites.
    val contactPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) { repository.pickedContact(uri) }?.let { repository.addContact(it) }
        }
    }

    LaunchedEffect(repository) {
        withContext(Dispatchers.IO) { repository.pruneMissingApps() }
        installedApps = withContext(Dispatchers.IO) { repository.installedApps() }
    }

    val selectedPackages = remember(config.apps) { config.apps.map { it.packageName }.toSet() }
    val visibleApps = remember(installedApps, searchQuery, selectedPackages, config.apps.size, effectiveMaxApps) {
        installedApps
            .filter { it.packageName !in selectedPackages }
            .filter { searchQuery.isBlank() || it.appName.contains(searchQuery, ignoreCase = true) }
            .take(if (config.apps.size < effectiveMaxApps) 12 else 0) // full: the note says so, instead of rows that ignore a tap
    }
    val availableCustomActions = remember(config.customActions) {
        ActionCustomPreset.entries.filterNot { preset ->
            config.customActions.any { it.actionId == preset.actionId }
        }
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4m_qc_title),
                onBack = onBack
            )
        }
    ) {

        AppListCard(modifier = Modifier.appReveal(1)) {
            AppToggleRow(
                title = stringResource(R.string.w4m_qc_show_title),
                subtitle = stringResource(R.string.w4m_qc_show_subtitle),
                glyph = PillGlyph.Controls,
                checked = config.isEnabled,
                onCheckedChange = { enabled -> scope.launch { repository.setEnabled(enabled) } }
            )
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.settings_preview))
        AppStage(modifier = Modifier.appReveal(2)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.spacing.xs, vertical = AppTheme.spacing.md),
                contentAlignment = Alignment.TopCenter
            ) {
                var open by remember { mutableStateOf(true) }
                UserIslandStyle { BlurNotchPill(
                    state = if (open) IslandDemoState.ActionControlExpanded else IslandDemoState.ActionControlCompact,
                    onExpandedChange = { open = it },
                    actionApps = islandConfig.apps.filter { it.isEnabled },
                    actionSystemTiles = islandConfig.systemTiles,
                    actionContacts = config.contacts.filter { it.isEnabled },
                    actionCustomActions = config.customActions
                ) }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_qc_system_controls))
        AppCard(modifier = Modifier.appReveal(3)) {
            ActionSystemTile.entries.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    row.forEach { tile ->
                        val selected = tile in config.systemTiles
                        // M-17: past the free slots an unselected control is Pro and opens the unlock sheet.
                        val locked = !selected && !QuickControlSlots.canAdd(config.systemTiles.size, quickControlPro)
                        // A stored extra past the free slots stays saved and selected, shown with a Pro badge.
                        val lockedExtra = selected && QuickControlSlots.isLocked(config.systemTiles.indexOf(tile), quickControlPro)
                        Box(modifier = Modifier.weight(1f)) {
                            AppTile(
                                label = stringResource(tile.titleRes),
                                glyph = tile.toGlyph(),
                                selected = selected,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    if (locked) {
                                        showLock = true
                                    } else {
                                        scope.launch { repository.setSystemTiles(QuickControlSlots.toggle(config.systemTiles, tile)) }
                                    }
                                }
                            )
                            if (locked || lockedExtra) {
                                ProBadge(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(AppTheme.spacing.xs)
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
                if (row != ActionSystemTile.entries.chunked(3).last()) {
                    Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                }
            }
        }
        AppFootnote(
            if (quickControlPro) stringResource(R.string.w4m_qc_tap_control)
            else pluralStringResource(R.plurals.w4m_qc_tap_control_free, QuickControlSlots.FREE_SLOTS, QuickControlSlots.FREE_SLOTS)
        )

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_qc_custom_actions))
        if (config.customActions.isEmpty()) {
            AppFootnote(stringResource(R.string.w4m_qc_custom_actions_empty))
        } else AppListCard(modifier = Modifier.appReveal(4)) {
            run {
                config.customActions.forEachIndexed { index, action ->
                    PinnedCustomActionRow(
                        action = action,
                        order = index + 1,
                        canMoveUp = index > 0,
                        canMoveDown = index < config.customActions.lastIndex,
                        onMoveUp = {
                            scope.launch {
                                repository.reorderCustomActions(config.customActions.moveItem(index, index - 1))
                            }
                        },
                        onMoveDown = {
                            scope.launch {
                                repository.reorderCustomActions(config.customActions.moveItem(index, index + 1))
                            }
                        },
                        onRemove = { scope.launch { repository.removeCustomAction(action.actionId) } }
                    )
                    if (index < config.customActions.lastIndex) AppRowDivider()
                }
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        if (availableCustomActions.isEmpty()) {
            AppFootnote(
                if (!quickControlPro && config.customActions.size >= effectiveMaxCustomActions) {
                    stringResource(R.string.w4m_qc_free_custom_actions)
                } else {
                    stringResource(R.string.w4m_qc_all_custom_added)
                }
            )
        } else AppListCard(modifier = Modifier.appReveal(5)) {
            run {
                availableCustomActions.forEachIndexed { index, preset ->
                    CustomActionOptionRow(
                        preset = preset,
                        enabled = config.customActions.size < effectiveMaxCustomActions,
                        onAdd = {
                            scope.launch {
                                repository.addCustomAction(
                                    ActionCustomShortcut(
                                        actionId = preset.actionId,
                                        label = preset.title,
                                        iconKey = preset.iconKey,
                                        order = config.customActions.size
                                    )
                                )
                            }
                        }
                    )
                    if (index < availableCustomActions.lastIndex) AppRowDivider()
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_qc_pinned_apps))
        if (config.apps.isEmpty()) {
            AppFootnote(stringResource(R.string.w4m_qc_pinned_apps_empty))
        } else AppListCard(modifier = Modifier.appReveal(3)) {
            run {
                config.apps.forEachIndexed { index, app ->
                    PinnedAppRow(
                        packageName = app.packageName,
                        name = app.appName,
                        order = index + 1,
                        locked = QuickControlSlots.isLocked(index, quickControlPro),
                        enabled = app.isEnabled,
                        onEnabledChange = { enabled ->
                            scope.launch { repository.setAppEnabled(app.packageName, enabled) }
                        },
                        onRemove = { scope.launch { repository.removeApp(app.packageName) } },
                        canMoveUp = index > 0,
                        canMoveDown = index < config.apps.lastIndex,
                        onMoveUp = {
                            scope.launch {
                                repository.reorderApps(config.apps.moveItem(index, index - 1))
                            }
                        },
                        onMoveDown = {
                            scope.launch {
                                repository.reorderApps(config.apps.moveItem(index, index + 1))
                            }
                        }
                    )
                    if (index < config.apps.lastIndex) AppRowDivider()
                }
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        run {
            AppSearchField(query = searchQuery, onQueryChange = { searchQuery = it }, placeholder = stringResource(R.string.gesture_search_apps), enabled = config.apps.size < effectiveMaxApps)
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        }
        if (visibleApps.isEmpty()) {
            AppFootnote(
                when {
                    installedApps.isEmpty() -> stringResource(R.string.w4m_qc_loading_apps)
                    !quickControlPro && config.apps.size >= effectiveMaxApps -> pluralStringResource(R.plurals.w4m_qc_free_pinned_apps, QuickControlSlots.FREE_SLOTS, QuickControlSlots.FREE_SLOTS)
                    config.apps.size >= effectiveMaxApps -> stringResource(R.string.qc_apps_full)
                    else -> stringResource(R.string.w4m_qc_no_matching_apps)
                }
            )
        } else AppListCard(modifier = Modifier.appReveal(4)) {
            run {
                visibleApps.forEachIndexed { index, app ->
                    InstalledAppRow(
                        app = app,
                        onAdd = { scope.launch { repository.addApp(app) } }
                    )
                    if (index < visibleApps.lastIndex) AppRowDivider()
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_qc_fav_contacts))
        if (config.contacts.isEmpty()) {
            AppFootnote(stringResource(R.string.w4m_qc_fav_contacts_empty))
        } else AppListCard(modifier = Modifier.appReveal(5)) {
            run {
                config.contacts.forEachIndexed { index, contact ->
                    PinnedContactRow(
                        name = contact.name,
                        number = contact.phoneNumber,
                        avatarUri = contact.photoUri,
                        order = index + 1,
                        enabled = contact.isEnabled,
                        onEnabledChange = { enabled ->
                            scope.launch { repository.setContactEnabled(contact.contactId, enabled) }
                        },
                        onRemove = { scope.launch { repository.removeContact(contact.contactId) } },
                        canMoveUp = index > 0,
                        canMoveDown = index < config.contacts.lastIndex,
                        onMoveUp = {
                            scope.launch {
                                repository.reorderContacts(config.contacts.moveItem(index, index - 1))
                            }
                        },
                        onMoveDown = {
                            scope.launch {
                                repository.reorderContacts(config.contacts.moveItem(index, index + 1))
                            }
                        }
                    )
                    if (index < config.contacts.lastIndex) AppRowDivider()
                }
            }
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = stringResource(R.string.w4m_qc_add_contact),
            glyph = PillGlyph.Phone,
            enabled = config.contacts.size < effectiveMaxContacts,
            onClick = {
                runCatching {
                    contactPicker.launch(
                        android.content.Intent(android.content.Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    )
                }
            }
        )
        if (!quickControlPro && config.contacts.size >= effectiveMaxContacts) {
            AppFootnote(stringResource(R.string.w4m_qc_free_contacts))
        } else {
            AppFootnote(stringResource(R.string.w4m_qc_contacts_footnote))
        }
        AppSectionSpacer()

        if (!quickControlPro) {
            AppButton(
                text = stringResource(R.string.w4m_qc_unlock_all, config.maxApps, config.maxContacts, config.maxCustomActions),
                glyph = PillGlyph.Crown,
                style = com.blur.notch.notificationbar.ui.kit.AppButtonStyle.Secondary,
                onClick = { showLock = true }
            )
            billingStatus?.let { message ->
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                AppText(
                    text = message,
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        AppFootnote(stringResource(R.string.w4m_qc_footer))
    }

    if (showLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = com.blur.notch.notificationbar.data.premium.Feature.QUICK_CONTROL,
            surface = "quick_control",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}

@Composable
private fun PinnedCustomActionRow(
    action: ActionCustomShortcut,
    order: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(AppTheme.size.iconTile)
                .clip(RoundedCornerShape(AppTheme.radius.sm - 2.dp))
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(glyph = action.toGlyph(), tint = AppTheme.colors.textPrimary, size = AppTheme.size.iconTileGlyph)
        }
        Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            AppText(ActionCustomPreset.entries.firstOrNull { it.actionId == action.actionId }?.let { stringResource(it.titleRes) } ?: action.label, style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
            AppText(stringResource(R.string.w4m_qc_custom_action_n, order), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        ReorderButtons(canMoveUp, canMoveDown, onMoveUp, onMoveDown)
        AppIconButton(glyph = PillGlyph.Close, onClick = onRemove, contentDescription = stringResource(R.string.qc_remove), tint = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun CustomActionOptionRow(
    preset: ActionCustomPreset,
    enabled: Boolean,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onAdd)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(
                glyph = preset.toGlyph(),
                tint = if (enabled) AppTheme.colors.accent else AppTheme.colors.textTertiary,
                size = 18.dp
            )
        }
        Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        AppText(
            text = stringResource(preset.titleRes),
            style = AppTheme.typography.body,
            color = if (enabled) AppTheme.colors.textPrimary else AppTheme.colors.textTertiary,
            modifier = Modifier.weight(1f)
        )
        PillIcon(
            glyph = PillGlyph.Expand,
            tint = if (enabled) AppTheme.colors.accent else AppTheme.colors.textTertiary,
            size = 17.dp
        )
    }
}

private fun ActionCustomPreset.toGlyph(): PillGlyph = when (this) {
    ActionCustomPreset.OPEN_SETTINGS -> PillGlyph.Settings
    ActionCustomPreset.OPEN_CAMERA -> PillGlyph.Camera
    ActionCustomPreset.OPEN_NOTIFICATIONS -> PillGlyph.Bell
    ActionCustomPreset.OPEN_CALENDAR -> PillGlyph.History
}

private fun ActionCustomShortcut.toGlyph(): PillGlyph = when (iconKey) {
    "camera" -> PillGlyph.Camera
    "bell" -> PillGlyph.Bell
    "calendar" -> PillGlyph.History
    else -> PillGlyph.Settings
}

@Composable
private fun PinnedAppRow(
    packageName: String,
    name: String,
    order: Int,
    locked: Boolean,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(AppTheme.radius.md))
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            com.blur.notch.notificationbar.ui.components.PackageIcon(
                packageName = packageName,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.md)),
                contentDescription = name
            )
        }
        Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            AppText(name, style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
            AppText(stringResource(R.string.w4m_qc_shortcut_n, order), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        if (locked) ProBadge(modifier = Modifier.padding(end = AppTheme.spacing.xs))
        ReorderButtons(
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown
        )
        AppSwitch(checked = enabled, onCheckedChange = onEnabledChange)
        AppIconButton(glyph = PillGlyph.Close, onClick = onRemove, contentDescription = stringResource(R.string.qc_remove), tint = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun InstalledAppRow(app: InstalledAppInfo, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAdd)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(AppTheme.radius.md))
                .background(AppTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            com.blur.notch.notificationbar.ui.components.PackageIcon(
                packageName = app.packageName,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.md)),
                contentDescription = app.appName
            )
        }
        Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            AppText(app.appName, style = AppTheme.typography.body, fontWeight = FontWeight.Medium, color = AppTheme.colors.textPrimary)
            AppText(stringResource(if (app.isSystemApp) R.string.w4m_qc_system_app else R.string.w4m_qc_installed_app), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        PillIcon(glyph = PillGlyph.Expand, tint = AppTheme.colors.accent, size = 17.dp)
    }
}

@Composable
private fun PinnedContactRow(
    name: String,
    number: String,
    avatarUri: String?,
    order: Int,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.blur.notch.notificationbar.ui.components.ContactAvatar(
            name = name,
            avatarUri = avatarUri,
            modifier = Modifier.size(42.dp),
            contentDescription = name
        )
        Spacer(modifier = Modifier.size(AppTheme.spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            AppText(name, style = AppTheme.typography.body, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
            AppText(stringResource(R.string.w4m_qc_contact_favorite_n, number, order), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
        ReorderButtons(
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown
        )
        AppSwitch(checked = enabled, onCheckedChange = onEnabledChange)
        AppIconButton(glyph = PillGlyph.Close, onClick = onRemove, contentDescription = stringResource(R.string.qc_remove), tint = AppTheme.colors.textSecondary)
    }
}

@Composable
private fun ReorderButtons(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Row {
        MoveButton("↑", stringResource(R.string.qc_move_up), canMoveUp, onMoveUp)
        MoveButton("↓", stringResource(R.string.qc_move_down), canMoveDown, onMoveDown)
    }
}

@Composable
private fun MoveButton(arrow: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 32.dp, height = 44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClickLabel = label, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = androidx.compose.ui.semantics.Role.Button
                if (enabled) onClick { onClick(); true } else disabled()
            },
        contentAlignment = Alignment.Center
    ) {
        AppText(arrow, style = AppTheme.typography.body, color = if (enabled) AppTheme.colors.textPrimary else AppTheme.colors.textTertiary)
    }
}

private fun <T> List<T>.moveItem(from: Int, to: Int): List<T> {
    if (from !in indices || to !in indices) return this
    return toMutableList().also { items ->
        val item = items.removeAt(from)
        items.add(to, item)
    }
}

@Composable
private fun AppInitial(name: String, accent: Color) {
    Box(
        modifier = Modifier
            .size(AppTheme.size.iconTile)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = name.take(1).uppercase(),
            style = AppTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent
        )
    }
}

private fun ActionSystemTile.toGlyph(): PillGlyph = when (this) {
    ActionSystemTile.WIFI -> PillGlyph.Wifi
    ActionSystemTile.BLUETOOTH -> PillGlyph.Bluetooth
    ActionSystemTile.MOBILE_DATA -> PillGlyph.Globe
    ActionSystemTile.TORCH -> PillGlyph.Torch
    ActionSystemTile.LOCATION -> PillGlyph.Location
    ActionSystemTile.ROTATION_LOCK -> PillGlyph.Rotate
    ActionSystemTile.AIRPLANE_MODE -> PillGlyph.Airplane
    ActionSystemTile.DO_NOT_DISTURB -> PillGlyph.Moon
    ActionSystemTile.HOTSPOT -> PillGlyph.PersonalHotspot
    ActionSystemTile.SCREENSHOT -> PillGlyph.Camera
    ActionSystemTile.DARK_MODE -> PillGlyph.Moon
    ActionSystemTile.AUTO_BRIGHTNESS -> PillGlyph.SunMax
    ActionSystemTile.POWER_SAVER -> PillGlyph.Power
    ActionSystemTile.SYNC -> PillGlyph.Reset
    ActionSystemTile.NFC -> PillGlyph.Link
    ActionSystemTile.RINGER_SILENT -> PillGlyph.BellSlash
    ActionSystemTile.RINGER_VIBRATE -> PillGlyph.Waveform
}
