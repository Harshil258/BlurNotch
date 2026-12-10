package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.StyleTrial
import com.blur.notch.notificationbar.ui.dialogs.ContextualPaywallSheet
import com.blur.notch.notificationbar.ui.dialogs.TRIGGER_TRIAL_ENDED

private const val EXPIRY_SLACK_MS = 1_500L
private const val FRESH_EXPIRY_MS = 5_000L

/** Mounted once at the nav root: offers Pro when a style trial runs out while the app is in front. */
@Composable
fun StyleTrialHost(onUnlockPro: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { IslandStyleRepository.getInstance(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    // Lifecycle-aware: a trial that expired in the background is never reported late.
    val trial by repository.trial.collectAsStateWithLifecycle(initialValue = null)
    var last by remember { mutableStateOf<StyleTrial?>(null) }
    var ended by remember { mutableStateOf<StyleTrial?>(null) }

    LaunchedEffect(trial) {
        val previous = last
        last = trial
        if (trial != null || previous == null) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val expired = now >= previous.expiresAtWallMillis - EXPIRY_SLACK_MS
        val fresh = now - previous.expiresAtWallMillis < FRESH_EXPIRY_MS
        if (expired && fresh && !entitlements.isProActive.value) ended = previous
    }

    ended?.let { expired ->
        ContextualPaywallSheet(
            trigger = TRIGGER_TRIAL_ENDED,
            feature = null,
            previewSheet = expired.document.sheet(),
            previewState = null,
            onTry = null,
            onUnlockPro = onUnlockPro,
            onDismiss = { ended = null },
        )
    }
}
