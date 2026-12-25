package com.blur.notch.notificationbar.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// =============================================================================
// 1. DEVICE ADAPTIVE WINDOW SIZE CLASSIFICATION
// =============================================================================
enum class AppWindowSize {
    Compact,   // Phones < 380dp width (e.g. Small / standard devices)
    Medium,    // Phones 380dp - 600dp (e.g. Pixel, Galaxy S series, Pro Max)
    Expanded   // Tablets / Foldables unfolded > 600dp
}

/** User-selectable appearance mode. The system option follows Android settings. */
enum class AppThemeMode(val storageValue: String, val label: String) {
    System("system", "System"),
    Light("light", "Light"),
    Dark("dark", "Dark");

    companion object {
        fun fromStorage(value: String): AppThemeMode = entries.firstOrNull {
            it.storageValue == value
        } ?: System
    }
}

// =============================================================================
// 2. DESIGN TOKEN DATA STRUCTURES
// =============================================================================

@Immutable
data class AppColorTokens(
    val background: Color,
    val surface: Color,
    /** Fill for tiles, tracks, inputs and secondary buttons. */
    val surfaceVariant: Color,
    /** Sheets, dialogs, dock. */
    val surfaceElevated: Color,
    val fillPressed: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val pro: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** 0.5 dp separator and card hairline. */
    val border: Color,
    val borderSubtle: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val disabled: Color,
    val controlTrack: Color,
    val controlThumb: Color,
    val scrim: Color,
    val shadow: Color,
    val shadowStrong: Color,
    val glassTint: Color,
    val glassEdge: Color,
    val stageTop: Color,
    val stageBottom: Color,
    val stageStroke: Color,
    val stageGlowA: Color,
    val stageGlowB: Color
)

/** Meaning-bearing colour. Icons and badges default to [Neutral]; colour is never decoration. */
enum class Tone { Neutral, Accent, Success, Warning, Error, Pro }

fun AppColorTokens.toneColor(tone: Tone): Color = when (tone) {
    Tone.Neutral -> textPrimary
    Tone.Accent -> accent
    Tone.Success -> success
    Tone.Warning -> warning
    Tone.Error -> error
    Tone.Pro -> pro
}

/** Fixed tile fill per tone: neutral uses the fill, tones use a 16% wash. */
fun AppColorTokens.toneFill(tone: Tone): Color =
    if (tone == Tone.Neutral) surfaceVariant else toneColor(tone).copy(alpha = 0.16f)

/** The only gradient in the app chrome: a restrained gold sheen for Pro marks. */
fun AppColorTokens.proGradient(): Brush = Brush.linearGradient(listOf(pro, pro.copy(alpha = 0.78f)))

/** Font roles shared by every app-owned surface. */
@Immutable
data class AppFontTokens(
    val display: FontFamily = FontFamily.SansSerif,
    val body: FontFamily = FontFamily.SansSerif,
    val mono: FontFamily = FontFamily.Monospace
)

@Immutable
data class AppStrokeTokens(
    val hairline: Dp = 0.5.dp,
    val focus: Dp = 1.5.dp
)

@Immutable
data class AppSizeTokens(
    val buttonLarge: Dp = 52.dp,
    val buttonMedium: Dp = 44.dp,
    val buttonSmall: Dp = 34.dp,
    val touchTarget: Dp = 44.dp,
    val rowMin: Dp = 52.dp,
    val chip: Dp = 32.dp,
    val segmented: Dp = 36.dp,
    val field: Dp = 44.dp,
    val iconTile: Dp = 30.dp,
    val iconTileGlyph: Dp = 17.dp,
    val icon: Dp = 20.dp,
    val iconSmall: Dp = 16.dp,
    val chevron: Dp = 12.dp,
    val glassBlur: Dp = 24.dp,
    val hero: Dp = 128.dp,
    val heroArt: Dp = 88.dp,
    val dayDot: Dp = 28.dp,
    val buttonDialog: Dp = 48.dp,
    val dialogMaxWidth: Dp = 340.dp,
    val dialogIcon: Dp = 48.dp,
    val dialogClose: Dp = 32.dp
)

@Immutable
data class AppElevationTokens(
    val none: Dp = 0.dp,
    val card: Dp = 3.dp,
    val raised: Dp = 8.dp,
    val dialog: Dp = 18.dp,
    val sheet: Dp = 14.dp,
    val stage: Dp = 6.dp
)

@Immutable
data class AppMotionTokens(
    val fastMillis: Int = 160,
    val standardMillis: Int = 240,
    val emphasisMillis: Int = 320
)

@Immutable
data class AppTypographyTokens(
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val button: TextStyle,
    val caption: TextStyle,
    val islandTitle: TextStyle,
    val islandSubtitle: TextStyle,
    val islandTime: TextStyle,
    val islandBadge: TextStyle,
    val islandAction: TextStyle = button,
    val badge: TextStyle
)

@Immutable
data class AppSpacingTokens(
    val zero: Dp = 0.dp,
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp
)

@Immutable
data class AppRadiusTokens(
    val none: Dp = 0.dp,
    val xs: Dp = 6.dp,
    val sm: Dp = 10.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val card: Dp = 16.dp,
    val sheet: Dp = 24.dp,
    val pill: Dp = 999.dp,
    val dialog: Dp = 28.dp
)

@Immutable
data class AppLayoutTokens(
    val windowSize: AppWindowSize,
    val screenGutter: Dp,
    val sectionGap: Dp,
    val cardPadding: Dp,
    val compactCardPadding: Dp,
    val iconSmall: Dp,
    val iconMedium: Dp,
    val iconLarge: Dp,
    val bottomBarHeight: Dp
)

/**
 * Physical geometry of the Blur notch notification bar, measured 1:1 against the
 * this phone 15 Pro (393 x 852 pt) reference used by the system 17 Blur notch notification bar
 * component library.
 *
 * Every number below is a real system point value — do NOT round them to
 * "nice" numbers, the authenticity of the island depends on them:
 *
 * Shell sizes (widths, pill height, split gap, bubble) live only in PillIslandSpec.
 */
@Immutable
data class AppIslandTokens(
    // Reference compact cluster measures 34sdp tall (102px @480dpi).
    val compactHeight: Dp = 34.dp,
    val compactCorner: Dp = 17.dp,
    /** Content insets: never used as a substitute for physical camera clearance. */
    val compactHorizontalInset: Dp = 12.dp,
    val compactContentGap: Dp = 8.dp,
    val expandedContentInset: Dp = 14.dp,
    val expandedContentGap: Dp = 10.dp,
    val expandedMinHeight: Dp = 48.dp,
    val cameraClearance: Dp = 4.dp,
    val expandedCardCorner: Dp = 20.dp,
    val expandedIconSize: Dp = 32.dp,
    val minimumActionTarget: Dp = 48.dp,
    /** Island-native action control dimensions (authentic pill button). */
    val actionControlHeight: Dp = 32.dp,
    val actionControlCorner: Dp = 16.dp,
    val actionControlIconSize: Dp = 15.dp,
    val actionControlPaddingHorizontal: Dp = 12.dp,
    /** System alert capsule height (battery, charging, ringer, bluetooth). */
    val alertHeight: Dp = 54.dp,
    /** Utility circular buttons (dismiss close X, collapse chevron). */
    val utilityButtonSize: Dp = 24.dp,
    val utilityButtonCorner: Dp = 12.dp,
    /** Satellite mini-island dimensions (subordinate layered capsule). */
    val satelliteHeight: Dp = 32.dp,
    val satelliteCorner: Dp = 16.dp,
    val satelliteIconSize: Dp = 16.dp,
    val satelliteWidthMin: Dp = 260.dp,
    val satelliteWidthMax: Dp = 312.dp,
    /** Overflow affordance pill (+N more). */
    val overflowHeight: Dp = 24.dp,
    val overflowCorner: Dp = 12.dp,
    /** True system idle capsule width — never stretch this to the screen. */
    val compactWidth: Dp = 126.dp,
    val compactMaxWidth: Dp = 250.dp,
    /** Figma27:1021 compact notification: icon and count occupy opposite ends. */
    val recordingLeadingInset: Dp = 30.dp,
    val recordingTrailingInset: Dp = 22.dp,
    val recordingVerticalInset: Dp = 16.dp,
    val recordingControlSize: Dp = 54.dp,
    val recordingStopSize: Dp = 24.dp,
    val notificationCompactInset: Dp = 8.dp,
    val notificationContentInset: Dp = 20.dp,
    val notificationImageWidth: Dp = 103.dp,
    val notificationImageHeight: Dp = 86.dp,
    val notificationImageCorner: Dp = 24.dp,
    val notificationImageTextGap: Dp = 16.dp,
    val notificationRailReserve: Dp = 70.dp,
    val notificationPagerMinHeight: Dp = 126.dp,
    val notificationCountTop: Dp = 21.dp,
    val notificationCountEnd: Dp = 29.dp,
    val notificationCountSize: Dp = 20.dp,
    val notificationCountToDotsGap: Dp = 27.dp,
    val notificationDotGap: Dp = 8.dp,
    val notificationDotSize: Dp = 4.dp,
    val audioCallTopInset: Dp = 24.dp,
    val audioCallBottomInset: Dp = 20.dp,
    val audioCallControlGap: Dp = 24.dp,
    /** Android does not expose exact status-icon bounds; preserve a central budget. */
    val compactStatusSideReserve: Dp = 72.dp,
    val compactIconSize: Dp = 18.dp,
    /** Distance from the top edge of the display to the island (Figma: 10-11pt). */
    val topInset: Dp = 11.dp,
    /** Expanded sheet corner radius (Figma uses 42pt for sheets, 43-44pt for capsules). */
    val expandedCorner: Dp = 42.dp,
    /** Maximum expanded width from Pro Max 430px-2.svg (408pt on 430pt screen). */
    val expandedMaxWidth: Dp = 408.dp,
    /** Maximum shell margin: 11pt on both device frames; some content states are narrower. */
    val expandedSideMargin: Dp = 12.dp,
    /** Repeated notification/call capsule height in BlurNotch-0...10.svg. */
    val standardExpandedHeight: Dp = 86.dp,
    /** Mathematical 50% corner radius for 86dp standard contextual alert capsules (86 / 2 = 43). */
    val standardExpandedCorner: Dp = 43.dp,
    /** User-confirmed Minimal capsule silhouette (108 × 32, radius ≈ 16). */
    val minimalCapsuleWidth: Dp = 108.dp,
    val minimalCapsuleHeight: Dp = 32.dp,
    val minimalCapsuleCorner: Dp = 16.dp,
    /** Contextual full-width CTA (335 × 43, radius 21.5 in 367-wide surface). */
    val ctaFullWidth: Dp = 335.dp,
    val ctaHeight: Dp = 43.dp,
    val ctaCorner: Dp = 21.5.dp,
    /** Side-by-side CTA option (161.5 × 43 each, radius 21.5, gap 12). */
    val ctaSplitWidth: Dp = 161.5.dp,
    val ctaSplitGap: Dp = 12.dp,
    /** Expanded media album artwork (53 × 53, radius 8, left inset 24). */
    val mediaAlbumArtSize: Dp = 53.dp,
    val mediaAlbumArtCorner: Dp = 8.dp,
    val mediaAlbumArtLeftInset: Dp = 24.dp,
    val mediaTopInset: Dp = 32.dp,
    val mediaBottomInset: Dp = 10.dp,
    val mediaRegionGap: Dp = 4.dp,
    val mediaTitleGap: Dp = 20.dp,
    val mediaTransportLeadingInset: Dp = 74.dp,
    val mediaTransportSafeWidth: Dp = 293.dp,
    val callControlSize: Dp = 49.73.dp,
    val callVideoControlSize: Dp = 51.73.dp,
    val sharedCallControlSize: Dp = 50.64.dp,
    val sharedCallContentInset: Dp = 24.dp,
    val sharedCallTopInset: Dp = 32.dp,
    val sharedCallRegionGap: Dp = 13.dp,
    val callControlGlyph: Dp = 22.dp,
    val callContentInset: Dp = 29.dp,
    val callTopInset: Dp = 34.dp,
    val callBottomInset: Dp = 24.dp,
    val callAvatarSize: Dp = 44.27.dp,
    /** Turn-by-turn route surface canonical height from Expanded.svg (185.3dp). */
    val navigationExpandedHeight: Dp = 185.3.dp,
    /** Music expanded height (full sheet with scrubber and controls). */
    val musicExpandedHeight: Dp = 177.dp,
    /** Call expanded height (full sheet with action buttons). */
    val callExpandedHeight: Dp = 166.dp,
    /** Reference device the geometry above was measured on (this phone 15 Pro). */
    val referenceScreenWidth: Dp = 393.dp
) {
    val splitMainWidth: Dp get() = com.blur.notch.notificationbar.ui.components.PillIslandSpec.splitMainWidth.dp
    /** Companion bubble: a circle exactly the pill height. */
    val sideSize: Dp get() = com.blur.notch.notificationbar.ui.components.PillIslandSpec.pillHeight.dp
    val splitGap: Dp get() = com.blur.notch.notificationbar.ui.components.PillIslandSpec.splitGap.dp

    /**
     * Expanded width for the current display.
     *
     * The island grows to the current window width minus the system side margins,
     * but is hard-capped at [expandedMaxWidth] so it never becomes an
     * edge-to-edge banner on tablets or foldables. There is deliberately no
     * minimum width: a minimum wider than a small window would clip the island.
     */
    fun expandedWidth(screenWidth: Dp): Dp {
        return com.blur.notch.notificationbar.data.model.IslandGeometryConstraints.expandedWidth(
            screenWidth.value, expandedSideMargin.value, expandedMaxWidth.value
        ).dp
    }
}

// =============================================================================
// 3. COLOR PALETTES (DARK OBSIDIAN LUXURY AS DEFAULT)
// =============================================================================

// D-147 Cloud, Cobalt and Gold: tinted neutrals (about 60 / 30), cobalt only for action, selection and on-state,
// gold only for Pro. Every text pair is at least 4.5:1, also on its own 14% tint.
private val CobaltDark = Color(0xFF9DB4FF)
private val CobaltLight = Color(0xFF1F3FBF)

val DarkColorTokens = AppColorTokens(
    background = Color(0xFF0E1116),
    surface = Color(0xFF1A1E26),
    surfaceVariant = Color(0xFF272C36),
    surfaceElevated = Color(0xFF272C36),
    fillPressed = Color(0xFF343A46),
    accent = CobaltDark,
    accentSoft = CobaltDark.copy(alpha = 0.16f),
    onAccent = Color(0xFF0B1642),
    pro = Color(0xFFE5B75A),
    textPrimary = Color(0xFFF2F4F7),
    textSecondary = Color(0xFFA0A6B2),
    textTertiary = Color(0xFF737B8C),
    border = Color(0xFF343A46),
    borderSubtle = Color(0xFF272C36),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFFB454),
    error = Color(0xFFFF7A85),
    disabled = Color(0xFF343A46),
    controlTrack = Color(0xFF3A414E),
    controlThumb = Color.White,
    scrim = Color(0x99000000),
    shadow = Color(0x00000000),
    shadowStrong = Color(0x66000000),
    glassTint = Color(0xB81A1E26),
    glassEdge = Color(0x14FFFFFF),
    stageTop = Color(0xFF2B3142),
    stageBottom = Color(0xFF1C202B),
    stageStroke = Color(0x1FFFFFFF),
    stageGlowA = Color(0x2E9DB4FF),
    stageGlowB = Color(0x2EE5B75A)
)

val LightColorTokens = AppColorTokens(
    background = Color(0xFFF4F5F7),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EAEF),
    surfaceElevated = Color.White,
    fillPressed = Color(0xFFDADDE5),
    accent = CobaltLight,
    accentSoft = CobaltLight.copy(alpha = 0.10f),
    onAccent = Color.White,
    pro = Color(0xFF7E5814),
    textPrimary = Color(0xFF14181F),
    textSecondary = Color(0xFF5A6170),
    textTertiary = Color(0xFF7F8595),
    border = Color(0xFFC5C9D3),
    borderSubtle = Color(0xFFE2E5EB),
    success = Color(0xFF1D6E31),
    warning = Color(0xFFB32E00),
    error = Color(0xFFBD0012),
    disabled = Color(0xFFD0D4DC),
    controlTrack = Color(0xFFDDE0E7),
    controlThumb = Color.White,
    scrim = Color(0x5914181F),
    shadow = Color(0x0F14181F),
    shadowStrong = Color(0x1F14181F),
    glassTint = Color(0xC7F9FAFC),
    glassEdge = Color(0x0F14181F),
    stageTop = Color(0xFFFFFFFF),
    stageBottom = Color(0xFFE9ECF5),
    stageStroke = Color(0x1414181F),
    stageGlowA = Color(0x1A1F3FBF),
    stageGlowB = Color(0x14A8771F)
)

// =============================================================================
// 4. ADAPTIVE TYPOGRAPHY BUILDER (DEVICE-SCALED)
// =============================================================================

private fun typographyFor(windowSize: AppWindowSize, fonts: AppFontTokens): AppTypographyTokens {
    val scaleFactor = when (windowSize) {
        AppWindowSize.Compact -> 0.94f
        AppWindowSize.Medium -> 1.0f
        AppWindowSize.Expanded -> 1.08f
    }

    return AppTypographyTokens(
        h1 = TextStyle(
            fontFamily = fonts.display,
            fontWeight = FontWeight.Bold,
            fontSize = (30f * scaleFactor).sp,
            lineHeight = (36f * scaleFactor).sp,
            letterSpacing = (-0.4).sp
        ),
        h2 = TextStyle(
            fontFamily = fonts.display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * scaleFactor).sp,
            lineHeight = (25f * scaleFactor).sp,
            letterSpacing = (-0.2).sp
        ),
        h3 = TextStyle(
            fontFamily = fonts.display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (17f * scaleFactor).sp,
            lineHeight = (22f * scaleFactor).sp,
            letterSpacing = (-0.2).sp
        ),
        body = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * scaleFactor).sp,
            lineHeight = (21f * scaleFactor).sp,
            letterSpacing = (-0.1).sp
        ),
        bodySmall = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * scaleFactor).sp,
            lineHeight = (18f * scaleFactor).sp
        ),
        button = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * scaleFactor).sp,
            lineHeight = (21f * scaleFactor).sp,
            letterSpacing = (-0.1).sp
        ),
        caption = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * scaleFactor).sp,
            lineHeight = (16f * scaleFactor).sp,
            letterSpacing = 0.sp
        ),
        islandTitle = TextStyle(
            fontFamily = fonts.display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14.5f * scaleFactor).sp,
            lineHeight = (19f * scaleFactor).sp
        ),
        islandSubtitle = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.Normal,
            fontSize = (13f * scaleFactor).sp,
            lineHeight = (17f * scaleFactor).sp
        ),
        islandTime = TextStyle(
            fontFamily = fonts.mono,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * scaleFactor).sp,
            lineHeight = (14f * scaleFactor).sp
        ),
        islandBadge = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.Bold,
            fontSize = (9.5f * scaleFactor).sp,
            lineHeight = (12f * scaleFactor).sp
        ),
        islandAction = TextStyle(
            fontFamily = fonts.body,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * scaleFactor).sp,
            lineHeight = (16f * scaleFactor).sp
        ),
        badge = TextStyle(
            fontFamily = fonts.display,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * scaleFactor).sp,
            lineHeight = (13f * scaleFactor).sp,
            letterSpacing = 0.2.sp
        )
    )
}

// =============================================================================
// 5. ADAPTIVE LAYOUT BUILDER (DEVICE-SCALED)
// =============================================================================

private fun layoutFor(windowSize: AppWindowSize): AppLayoutTokens {
    return when (windowSize) {
        AppWindowSize.Compact -> AppLayoutTokens(
            windowSize = windowSize,
            screenGutter = 16.dp,
            sectionGap = 24.dp,
            cardPadding = 14.dp,
            compactCardPadding = 8.dp,
            iconSmall = 16.dp,
            iconMedium = 20.dp,
            iconLarge = 24.dp,
            bottomBarHeight = 60.dp
        )
        AppWindowSize.Medium -> AppLayoutTokens(
            windowSize = windowSize,
            screenGutter = 16.dp,
            sectionGap = 28.dp,
            cardPadding = 16.dp,
            compactCardPadding = 8.dp,
            iconSmall = 18.dp,
            iconMedium = 20.dp,
            iconLarge = 24.dp,
            bottomBarHeight = 64.dp
        )
        AppWindowSize.Expanded -> AppLayoutTokens(
            windowSize = windowSize,
            screenGutter = 24.dp,
            sectionGap = 32.dp,
            cardPadding = 16.dp,
            compactCardPadding = 12.dp,
            iconSmall = 20.dp,
            iconMedium = 24.dp,
            iconLarge = 28.dp,
            bottomBarHeight = 72.dp
        )
    }
}

// =============================================================================
// 6. COMPOSITION LOCALS
// =============================================================================

val LocalAppColors = staticCompositionLocalOf { DarkColorTokens }
val LocalAppFonts = staticCompositionLocalOf { AppFontTokens() }
val LocalAppTypography = staticCompositionLocalOf { typographyFor(AppWindowSize.Medium, AppFontTokens()) }
val LocalAppSpacing = staticCompositionLocalOf { AppSpacingTokens() }
val LocalAppRadius = staticCompositionLocalOf { AppRadiusTokens() }
val LocalAppLayout = staticCompositionLocalOf { layoutFor(AppWindowSize.Medium) }
val LocalAppIsland = staticCompositionLocalOf { AppIslandTokens() }
val LocalAppWindowSize = staticCompositionLocalOf { AppWindowSize.Medium }
val LocalAppElevation = staticCompositionLocalOf { AppElevationTokens() }
val LocalAppMotion = staticCompositionLocalOf { AppMotionTokens() }
val LocalAppDarkTheme = staticCompositionLocalOf { true }
val LocalAppStroke = staticCompositionLocalOf { AppStrokeTokens() }
val LocalAppSize = staticCompositionLocalOf { AppSizeTokens() }

// =============================================================================
// 7. SINGLE SOURCE OF TRUTH ACCESSOR: AppTheme
// =============================================================================

object AppTheme {
    val colors: AppColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current

    val typography: AppTypographyTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppTypography.current

    val fonts: AppFontTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppFonts.current

    val spacing: AppSpacingTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSpacing.current

    val radius: AppRadiusTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppRadius.current

    val layout: AppLayoutTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppLayout.current

    val island: AppIslandTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppIsland.current

    val windowSize: AppWindowSize
        @Composable
        @ReadOnlyComposable
        get() = LocalAppWindowSize.current

    val elevation: AppElevationTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppElevation.current

    val motion: AppMotionTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppMotion.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAppDarkTheme.current

    val stroke: AppStrokeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppStroke.current

    val size: AppSizeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSize.current
}

// =============================================================================
// 8. ROOT THEME PROVIDER
// =============================================================================

@Composable
fun AppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val windowSize = when {
        screenWidth < 380.dp -> AppWindowSize.Compact
        screenWidth < 600.dp -> AppWindowSize.Medium
        else -> AppWindowSize.Expanded
    }

    val colors = if (darkTheme) DarkColorTokens else LightColorTokens
    val fonts = AppFontTokens()
    val typography = typographyFor(windowSize, fonts)
    val layout = layoutFor(windowSize)
    val spacing = AppSpacingTokens()
    val radius = AppRadiusTokens()
    val island = AppIslandTokens()
    // D-146: the phone's font size never reaches the app; text keeps the designed size everywhere.
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val fixedTextDensity = androidx.compose.runtime.remember(density) { androidx.compose.ui.unit.Density(density, fontScale = 1f) }
    val elevation = AppElevationTokens()
    val motion = AppMotionTokens()

    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides fixedTextDensity,
        LocalAppColors provides colors,
        LocalAppFonts provides fonts,
        LocalAppTypography provides typography,
        LocalAppSpacing provides spacing,
        LocalAppRadius provides radius,
        LocalAppLayout provides layout,
        LocalAppIsland provides island,
        LocalAppWindowSize provides windowSize,
        LocalAppElevation provides elevation,
        LocalAppMotion provides motion,
        LocalAppDarkTheme provides darkTheme,
        LocalAppStroke provides AppStrokeTokens(),
        LocalAppSize provides AppSizeTokens(),
        content = content
    )
}

/** Contextual recipe padding; computed properties keep immutable token instances compatible with hot reload. */
val AppIslandTokens.contextualRadarLeadingInset: Dp get() = 18.dp
val AppIslandTokens.contextualRadarVerticalInset: Dp get() = 15.dp
val AppIslandTokens.deviceBatteryVerticalInset: Dp get() = 14.28.dp

val AppIslandTokens.deviceTransferLeadingInset: Dp get() = 17.dp
val AppIslandTokens.deviceTransferVerticalInset: Dp get() = 19.dp

val AppIslandTokens.deviceBatteryTrailingInset: Dp get() = 18.4.dp

val AppIslandTokens.videoRegionGap: Dp get() = 9.dp
val AppIslandTokens.mediaControlLeadingInset: Dp get() = 30.dp
val AppIslandTokens.mediaControlTrailingInset: Dp get() = 18.dp

/** Figma19:1034 lane guidance.48dp targets retain the41.36dp specimen's visual centers. */
val AppIslandTokens.navigationContentInset: Dp get() = 17.dp
val AppIslandTokens.navigationLaneInset: Dp get() = navigationContentInset - (minimumActionTarget - 41.3605.dp) / 2
val AppIslandTokens.navigationLaneTopInset: Dp get() = 42.dp - (minimumActionTarget - 41.3605.dp) / 2
val AppIslandTokens.navigationBottomInset: Dp get() = 24.dp

val IslandColors.navigationInactiveColor: Color get() = Color(0xFF838388)
val IslandColors.navigationSubtitleColor: Color get() = Color(0xFFA4A4A9)
