package com.blur.notch.notificationbar

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.IslandFamilyGeometry
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.components.usesCompanionBubble
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.io.File
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Every expanded state keeps its text and controls off the shell's edges and rounded corners. */
@RunWith(AndroidJUnit4::class)
class IslandSafeAreaInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    @Before fun isolate() { com.blur.notch.notificationbar.service.IslandStateManager.setPaywallActive(true) }
    @After fun restore() { com.blur.notch.notificationbar.service.IslandStateManager.setPaywallActive(false) }

    @Test fun expandedContentStaysInsideShellSafeArea() {
        val states = IslandDemoState.entries.filter {
            it != IslandDemoState.Idle && it != IslandDemoState.Minimal &&
                !it.isCompactPresentation() && !it.usesCompanionBubble()
        }
        val current = mutableStateOf(states.first())
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { screenWidthDp = 393; screenHeightDp = 850 }
            CompositionLocalProvider(LocalConfiguration provides config, LocalDensity provides Density(1f, 1f),
                LocalReducedMotion provides true) {
                AppTheme(darkTheme = true) {
                    Box(Modifier.requiredWidth(393.dp).background(Color(0xFF243044)).padding(vertical = 16.dp)
                        .testTag("fixture"), contentAlignment = Alignment.TopCenter) {
                        BlurNotchPill(
                            state = current.value,
                            // Test-only samples so the gallery shows realistic layouts (never shipped).
                            notifications = listOf(
                                com.blur.notch.notificationbar.data.model.NotificationInfo("s1", "com.whatsapp", "WhatsApp", "Ava Patel",
                                    "Running 10 minutes late, can you grab me a flat white?"),
                                com.blur.notch.notificationbar.data.model.NotificationInfo("s2", "com.google.android.gm", "Gmail", "Design review",
                                    "Notes from today's island review are attached.")),
                            musicTrack = com.blur.notch.notificationbar.data.model.MusicTrack("Heat Waves", "Glass Animals", durationMs = 241000L, positionMs = 50000L),
                            callContact = com.blur.notch.notificationbar.data.model.ContactInfo("Ava Patel", "+1 555 0100"),
                            callDurationSeconds = 83L,
                        )
                    }
                }
            }
        }
        val failures = mutableListOf<String>()
        for (state in states) {
            compose.runOnIdle { current.value = state }
            compose.waitForIdle()
            val surface = compose.onNodeWithTag("island_surface", useUnmergedTree = true).fetchSemanticsNode()
            val shell = surface.boundsInRoot
            val radius = IslandFamilyGeometry.resolve(state, 393f, contentHeight = shell.height).radius
                .coerceAtMost(minOf(shell.height, shell.width) / 2f)
            val bad = descendants(surface).mapNotNullTo(mutableListOf()) { node ->
                val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
                val clickable = node.config.contains(SemanticsActions.OnClick)
                if (text == null && !clickable) return@mapNotNullTo null
                val b = node.boundsInRoot
                if (b.width <= 0f || b.height <= 0f) return@mapNotNullTo null
                // Touch boxes are larger than their glyph; judge the central 60% of a control.
                val r = if (text == null) b.deflate(minOf(b.width, b.height) * 0.2f) else b
                // Text layout boxes span wider than their glyphs, so only controls get the corner test.
                val why = violation(r, shell, radius, MARGIN, checkCorners = text == null)
                why?.let { "${text ?: "control"} $it" }
            }
            val contract = contractViolations(surface, shell)
            bad.addAll(contract)
            // D-28: every control keeps a 48 touch target.
            descendants(surface).filter { it.config.contains(SemanticsActions.OnClick) }.forEach { n ->
                val b = n.boundsInRoot
                if (b.width > 0f && minOf(b.width, b.height) < TOUCH - 0.5f)
                    bad += "${n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() ?: "control"} touch ${minOf(b.width, b.height).toInt()} < 48"
            }
            save("state_${state.name}")
            if (bad.isNotEmpty()) failures += "$state: ${bad.joinToString("; ")}"
        }
        assertTrue("Island layout contract violations:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    /** R4: top inset = bottom inset around the content; R2: content fills the shell (no empty band). */
    private fun contractViolations(surface: SemanticsNode, shell: Rect): List<String> {
        val parts = descendants(surface).filter {
            it.config.contains(SemanticsProperties.Text) || it.config.contains(SemanticsActions.OnClick)
        }.map { n ->
            val b = n.boundsInRoot
            // Same glyph approximation as the safe-area check: a 48 touch box is larger than what is drawn.
            if (n.config.contains(SemanticsProperties.Text) || b.width > b.height * 1.5f) b else b.deflate(minOf(b.width, b.height) * 0.2f)
        }.filter { it.width > 0f && it.height > 0f }
        if (parts.isEmpty()) return emptyList() // drawing-only cards (flashlight)
        val top = parts.minOf { it.top } - shell.top
        val bottom = shell.bottom - parts.maxOf { it.bottom }
        val fill = (shell.height - top - bottom) / shell.height
        return buildList {
            if (kotlin.math.abs(top - bottom) > BALANCE) add("unbalanced top=${top.toInt()} bottom=${bottom.toInt()}")
            // Single-row capsules (≤ 100) are vendor-sized; the empty-band rule targets tall cards.
            if (shell.height > 100f && fill < MIN_FILL) add("empty band, content fills ${(fill * 100).toInt()}%")
        }
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        node.children.flatMap { listOf(it) + descendants(it) }

    private fun violation(r: Rect, shell: Rect, radius: Float, m: Float, checkCorners: Boolean): String? {
        if (r.left < shell.left + m) return "left inset ${r.left - shell.left}"
        if (r.right > shell.right - m) return "right inset ${shell.right - r.right}"
        if (r.top < shell.top + m) return "top inset ${r.top - shell.top}"
        if (r.bottom > shell.bottom - m) return "bottom inset ${shell.bottom - r.bottom}"
        if (!checkCorners) return null
        // Controls are round or capsule glyphs: test each cap circle against the concentric corner arc.
        val capR = minOf(r.width, r.height) / 2f
        val caps = listOf(Offset(r.left + capR, r.center.y), Offset(r.right - capR, r.center.y))
        val corners = listOf(Offset(shell.left + radius, shell.top + radius), Offset(shell.right - radius, shell.top + radius),
            Offset(shell.left + radius, shell.bottom - radius), Offset(shell.right - radius, shell.bottom - radius))
        for (c in caps) for (k in corners) {
            val outward = (c.x - k.x) * (k.x - shell.center.x) >= 0f && (c.y - k.y) * (k.y - shell.center.y) >= 0f
            if (outward && hypot(c.x - k.x, c.y - k.y) + capR > radius - m) return "clipped by corner near $c"
        }
        return null
    }

    private fun save(name: String) {
        val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "island-layout-qa").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use {
            compose.onNodeWithTag("fixture").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private companion object { const val MARGIN = 4f; const val BALANCE = 10f; const val MIN_FILL = 0.6f; const val TOUCH = 48f }
}
