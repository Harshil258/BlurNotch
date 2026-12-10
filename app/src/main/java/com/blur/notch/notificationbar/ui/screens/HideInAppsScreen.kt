package com.blur.notch.notificationbar.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInstalledAppRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val iconBitmap: androidx.compose.ui.graphics.ImageBitmap?
)

@Composable
fun HideInAppsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    val hiddenPackages by preferences.appHideIslandPackages.collectAsState(initial = emptySet())
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            val apps = resolved.mapNotNull { ri ->
                val pkg = ri.activityInfo.packageName
                if (pkg == context.packageName) null
                else {
                    val label = ri.loadLabel(pm).toString()
                    val icon = runCatching { ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                    InstalledAppItem(label, pkg, icon)
                }
            }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
            installedApps = apps
            isLoading = false
        }
    }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else {
            val query = searchQuery.trim().lowercase()
            installedApps.filter { it.label.lowercase().contains(query) || it.packageName.lowercase().contains(query) }
        }
    }

    AppScreen(
        scrollable = false,
        topBar = { AppTopBar(title = "Hide in apps", onBack = onBack) }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(vertical = AppTheme.spacing.sm)) {
            AppSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search apps"
            )
            Spacer(Modifier.height(AppTheme.spacing.sm))
            AppFootnote("The island hides while any selected app is open.")
            Spacer(Modifier.height(AppTheme.spacing.lg))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppSectionTitle(text = "Installed apps", modifier = Modifier.weight(1f))
                if (hiddenPackages.isNotEmpty()) {
                    AppChip(
                        label = "Clear all",
                        selected = false,
                        onClick = { scope.launch { preferences.clearAllAppHideIslandPackages() } }
                    )
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.sm))
            when {
                isLoading -> AppListCard { AppRowPlaceholders() }
                filteredApps.isEmpty() -> AppFootnote("No apps found")
                else -> AppListCard(modifier = Modifier.weight(1f, fill = false)) {
                    LazyColumn {
                        itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                            if (index > 0) AppRowDivider()
                            AppInstalledAppRow(
                                name = app.label,
                                packageName = app.packageName,
                                icon = app.iconBitmap,
                                checked = hiddenPackages.contains(app.packageName),
                                onCheckedChange = { checked ->
                                    scope.launch { preferences.setAppHideIslandPackage(app.packageName, checked) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRowPlaceholders(count: Int = 6) {
    val tone = AppTheme.colors.surfaceVariant
    repeat(count) { index ->
        if (index > 0) AppRowDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(AppTheme.radius.sm)).background(tone))
            Spacer(Modifier.width(AppTheme.spacing.md))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(0.5f).height(AppTheme.spacing.md).clip(RoundedCornerShape(AppTheme.radius.xs)).background(tone))
                Spacer(Modifier.height(AppTheme.spacing.xs))
                Box(Modifier.fillMaxWidth(0.7f).height(AppTheme.spacing.sm).clip(RoundedCornerShape(AppTheme.radius.xs)).background(tone))
            }
        }
    }
}
