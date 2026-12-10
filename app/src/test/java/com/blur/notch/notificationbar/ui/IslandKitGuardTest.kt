package com.blur.notch.notificationbar.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** D-28: island content uses the element kit; retired one-off assets and raw type never come back. */
class IslandKitGuardTest {
    private val root = listOf("src/main/java/com/blur/notch/notificationbar/ui", "app/src/main/java/com/blur/notch/notificationbar/ui")
        .map(::File).first { it.isDirectory }
    private val islandFiles = listOf("components", "island").flatMap { File(root, it).walkTopDown().filter { f -> f.extension == "kt" }.toList() }

    @Test fun noRetiredCloseOrTimerAssetsInIsland() {
        val banned = Regex("""R\.drawable\.(close_ic|close_weather|ic_close_dashboard|ic_map_close|ref_dismiss_icon|ref_snooze_icon|ref_lap_icon|ref_timer_\w+)""")
        val hits = islandFiles.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (banned.containsMatchIn(l)) "${f.name}:${i + 1}" else null } }
        assertTrue("Use IslandCloseButton / IslandRoundControl instead: $hits", hits.isEmpty())
    }

    @Test fun kitAndScaffoldUseOnlyIslandType() {
        val kit = File(root, "island/kit").walkTopDown().filter { it.extension == "kt" } + File(root, "island/expanded/IslandExpandedScaffold.kt")
        val hits = kit.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if ("fontSize =" in l) "${f.name}:${i + 1}" else null } }.toList()
        assertTrue("Raw fontSize in the kit; add a role to IslandType: $hits", hits.isEmpty())
    }

    private fun hits(re: Regex, files: List<File> = islandFiles) =
        files.flatMap { f -> f.readLines().mapIndexedNotNull { i, l -> if (re.containsMatchIn(l)) "${f.name}:${i + 1}" else null } }

    // D-31: identity, controls and toggles are circles or capsules; artwork uses IslandLayout.artworkRadius.
    @Test fun noSquircleRadiiInIsland() {
        val h = hits(Regex("""RoundedCornerShape\(1[0-3](\.dp|\))"""))
        assertTrue("Use CircleShape / capsule / IslandLayout.artworkRadius: $h", h.isEmpty())
    }

    @Test fun actionAdaptersHaveNoBorders() {
        val h = hits(Regex("""\.border\("""), listOf(File(root, "components/IslandActionSystem.kt")))
        assertTrue("Island buttons are borderless kit IslandButtons: $h", h.isEmpty())
    }

    // Lottie frames rendered stray glyphs ("ʊ)"); only the music bars keep it.
    @Test fun lottieOnlyForMusicBars() {
        val allowed = setOf("CompactMusicPill.kt", "BlurNotchPill.kt", "PillSystemCards.kt") // + Face unlock reference Lottie (D-34)
        val h = hits(Regex("""LottieAnimation\(""")).filter { it.substringBefore(':') !in allowed }
        assertTrue("Draw the glyph with PillIcon/Canvas instead of Lottie: $h", h.isEmpty())
    }

    @Test fun premiumDismissIsNeverACallSummaryAction() {
        val src = File(root, "components/BlurNotchPill.kt").readText()
        val paywall = Regex("""IslandPaywallCard\([\s\S]*?\n\s*\)""").findAll(src).map { it.value }.toList()
        assertTrue("paywall must exist", paywall.isNotEmpty())
        assertTrue("paywall dismiss must be PremiumDismiss", paywall.none { "CallSummaryDismiss" in it })
    }
}
