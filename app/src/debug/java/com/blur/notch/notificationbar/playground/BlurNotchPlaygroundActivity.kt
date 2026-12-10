package com.blur.notch.notificationbar.playground

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** Compiled only into debug. No dependency from the production navigation graph. */
class BlurNotchPlaygroundActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            AppTheme(darkTheme = true) {
                val galleryState = intent.getStringExtra("gallery_state")
                if (intent.getBooleanExtra("scenario_sheet", false)) IslandScenarioSheet()
                else if (galleryState != null) PlaygroundGallery(com.blur.notch.notificationbar.ui.components.IslandDemoState.entries.firstOrNull { it.name == galleryState } ?: com.blur.notch.notificationbar.ui.components.IslandDemoState.Idle, onBack = { finish() })
                else BlurNotchPlayground(onBack = { finish() }, onPhysicalOverlay = {
                    if (!Settings.canDrawOverlays(this)) {
                        PlaygroundSession.controller.message("Grant Android overlay access, then tap Start physical overlay again")
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    } else {
                        ContextCompat.startForegroundService(this, Intent(this, PlaygroundOverlayService::class.java))
                    }
                }, onStopOverlay = { stopService(Intent(this, PlaygroundOverlayService::class.java)) })
            }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val startOverlay = intent.getBooleanExtra("start_overlay", false)
        if (startOverlay && Settings.canDrawOverlays(this)) {
            ContextCompat.startForegroundService(this, Intent(this, PlaygroundOverlayService::class.java))
        }
        val runBenchmark = intent.getBooleanExtra("run_benchmark", false) || intent.action == "com.blur.notch.notificationbar.BENCHMARK"
        val cycles = intent.getIntExtra("benchmark_cycles", 12)
        if (runBenchmark) {
            window.decorView.postDelayed({
                PlaygroundSession.controller.runLayeredAnimationBenchmark(cycles)
            }, 600)
        }
    }
    override fun onResume() { super.onResume(); PlaygroundSession.activity(true) }
    override fun onPause() { PlaygroundSession.activity(false); super.onPause() }
    override fun onDestroy() {
        if (!isChangingConfigurations && !PlaygroundSession.overlayRunning.value) PlaygroundSession.controller.cancelSequence()
        super.onDestroy()
    }
}
