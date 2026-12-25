package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.kit.AppRowPlaceholders

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInstalledAppRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class BlacklistMode {
    NOTIFICATIONS,
    MUSIC
}

private data class BlacklistAppItem(
    val packageName: String,
    val appName: String,
    val iconBitmap: androidx.compose.ui.graphics.ImageBitmap?
)

@Composable
fun AppBlacklistScreen(
    mode: BlacklistMode = BlacklistMode.NOTIFICATIONS,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<BlacklistAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val preferences = remember { AuroraPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val savedFlow = remember(mode) {
        if (mode == BlacklistMode.NOTIFICATIONS) preferences.blockedNotificationPackages else preferences.ignoredMusicPackages
    }
    val saved by savedFlow.collectAsState(initial = emptySet())
    fun setBlocked(pkg: String, blocked: Boolean) = scope.launch {
        if (mode == BlacklistMode.NOTIFICATIONS) preferences.setNotificationPackageBlocked(pkg, blocked)
        else preferences.setMusicPackageIgnored(pkg, blocked)
    }
    fun clearAll() = scope.launch {
        if (mode == BlacklistMode.NOTIFICATIONS) preferences.clearAllBlockedNotificationPackages()
        else preferences.clearIgnoredMusicPackages()
    }

    val screenTitle = if (mode == BlacklistMode.NOTIFICATIONS) {
        stringResource(R.string.w4s_muted_notification_apps)
    } else {
        stringResource(R.string.w4s_ignored_music_apps)
    }

    val subtitle = if (mode == BlacklistMode.NOTIFICATIONS) {
        stringResource(R.string.w4s_selected_apps_never_show_alerts_in)
    } else {
        stringResource(R.string.w4s_selected_apps_never_show_the_music)
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val list = packages.filter {
                (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || pm.getLaunchIntentForPackage(it.packageName) != null
            }.map { appInfo ->
                val label = pm.getApplicationLabel(appInfo).toString()
                val icon = try {
                    pm.getApplicationIcon(appInfo).toBitmap(64, 64).asImageBitmap()
                } catch (e: Exception) {
                    null
                }
                BlacklistAppItem(appInfo.packageName, label, icon)
            }.sortedBy { it.appName.lowercase() }

            installedApps = list
            isLoading = false
        }
    }

    val filteredApps = remember(searchQuery, installedApps) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
            it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    AppScreen(
        scrollable = false,
        topBar = { AppTopBar(title = screenTitle, onBack = onBack) }
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(vertical = AppTheme.spacing.sm)) {
        AppSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.gesture_search_apps)
        )
        Spacer(Modifier.height(AppTheme.spacing.sm))
        AppFootnote(subtitle)
        AppSectionSpacer()
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppSectionTitle(text = stringResource(R.string.w4s_installed_apps), modifier = Modifier.weight(1f))
            if (saved.isNotEmpty()) {
                com.blur.notch.notificationbar.ui.kit.AppTextButton(text = stringResource(R.string.w4s_clear_all), color = AppTheme.colors.error, onClick = { clearAll() })
            }
        }
        when {
            isLoading -> AppListCard { AppRowPlaceholders() }
            filteredApps.isEmpty() -> AppFootnote(stringResource(R.string.gesture_no_apps))
            // Lazy: a phone with 300 apps composed them all at once and stuttered on open.
            else -> AppListCard(modifier = Modifier.weight(1f, fill = false)) { LazyColumn {
                itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                    if (index > 0) AppRowDivider()
                    AppInstalledAppRow(
                        name = app.appName,
                        packageName = app.packageName,
                        icon = app.iconBitmap,
                        checked = app.packageName in saved,
                        onCheckedChange = { setBlocked(app.packageName, it) }
                    )
                }
            } }
        }
      }
    }
}

