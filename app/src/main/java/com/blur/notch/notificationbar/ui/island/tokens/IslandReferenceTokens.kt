package com.blur.notch.notificationbar.ui.island.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Exact reference tokens extracted directly from reference application layout resources
 * (`referenceapp/decoded_layouts/layout_floating_small_real.xml` and `layout_notch_big_*.xml`).
 *
 * All Blur notch notification bar surfaces MUST use pure solid black (#000000) with 100% opacity.
 */
object IslandReferenceTokens {
    // 100% Solid Black Reference Surface
    val BackgroundColor: Color = Color(0xFF000000)
    val SurfaceCard: Color = Color(0xFF1C1C1E)
    val SurfaceButton: Color = Color(0xFF2C2C2E)
    val SurfaceButtonActive: Color = Color(0xFF3A3A3C)
    val DividerColor: Color = Color(0x26FFFFFF)

    // Contrast Text & Glyphs
    val ContentPrimary: Color = Color(0xFFFFFFFF)
    val ContentSecondary: Color = Color(0x99FFFFFF)
    /** 40 % white: dividers and icons only, never text (3.7:1, R-34). */
    val ContentTertiary: Color = Color(0x66FFFFFF)

    // Semantic Status Colors
    val CallAcceptGreen: Color = Color(0xFF30D158)
    val CallDeclineRed: Color = Color(0xFFFA3532)
    val ChargingGreen: Color = Color(0xFF30D158)
    val LowBatteryRed: Color = Color(0xFFFF453A)
    val NavigationCyan: Color = Color(0xFF37A3DE)
    val SportsAccent: Color = Color(0xFF0A84FF)
    val WeatherYellow: Color = Color(0xFFFFD60A)
    val RecordingRed: Color = Color(0xFFFF3B30)

    // Music Waveform & Equalizer
    val EqualizerPink: Color = Color(0xFFF84BAB)
    val EqualizerBlue: Color = Color(0xFFB4CDFB)

    // Reference Corner Radii
    val PillCornerRadius: Dp = 50.dp
    val ExpandedCornerRadius: Dp = 42.dp
    val CardCornerRadius: Dp = 20.dp
    val SquircleCornerRadius: Dp = 10.dp
    val AvatarCornerRadius: Dp = 8.dp
    val ButtonCornerRadius: Dp = 24.dp

    // Standard Reference Heights & Widths
    val CompactHeight: Dp = 35.dp
    val CompactMinWidth: Dp = 110.dp
    val CompactDefaultWidth: Dp = 196.dp
    val ExpandedStandardWidth: Dp = 367.dp

    // Exact Reference Heights for Expanded States (from referenceapp exact_reference_specs.json)
    val HeightCharging: Dp = 30.dp
    val HeightVolumeAlert: Dp = 30.dp
    val HeightAskAi: Dp = 50.dp
    val HeightCall: Dp = 61.dp
    val HeightTimer: Dp = 62.dp
    val HeightStopwatch: Dp = 62.dp
    val HeightAlarm: Dp = 62.dp
    val HeightBluetooth: Dp = 70.dp
    val HeightDownload: Dp = 70.dp
    val HeightScreenRecording: Dp = 70.dp
    val HeightVoiceRecording: Dp = 70.dp
    val HeightFaceLock: Dp = 110.dp
    val HeightMap: Dp = 140.dp
    val HeightMultiNotification: Dp = 145.dp
    val HeightWeather: Dp = 145.dp
    val HeightMusic: Dp = 150.dp
    val HeightStandByDigitalClock: Dp = 150.dp
    val HeightStandByAnalogClock: Dp = 150.dp
    val HeightFeatureHighlight: Dp = 156.dp
    val HeightWelcome: Dp = 156.dp
    val HeightExpiry: Dp = 160.dp
    val HeightFlashlight: Dp = 175.dp
    val HeightBasketball: Dp = 190.dp
    val HeightBaseball: Dp = 190.dp
    val HeightFootball: Dp = 200.dp
    val HeightHockey: Dp = 200.dp
    val HeightSingleNotification: Dp = 200.dp
    val HeightBlinkitDelivery: Dp = 210.dp
    val HeightQuickControls: Dp = 230.dp

    // Legacy Fallback Buckets
    val ExpandedSmallHeight: Dp = HeightCall
    val ExpandedMediumHeight: Dp = HeightMusic
    val ExpandedLargeHeight: Dp = HeightSingleNotification
    val ExpandedXLargeHeight: Dp = HeightQuickControls

    // Insets & Spacing
    val CompactHorizontalPadding: Dp = 12.dp
    val CompactContentGap: Dp = 8.dp
    val CompactIconSize: Dp = 20.dp
    val CompactAvatarSize: Dp = 24.dp

    val ExpandedPaddingHorizontal: Dp = 18.dp
    val ExpandedPaddingVertical: Dp = 16.dp
    val ExpandedItemSpacing: Dp = 12.dp
    val ExpandedArtworkSize: Dp = 56.dp

    // Standard Reference Typography
    val CompactTitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = ContentPrimary
    )

    val CompactSubtitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = ContentSecondary
    )

    val ExpandedTitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = ContentPrimary
    )

    val ExpandedSubtitle: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = ContentSecondary
    )

    val ExpandedCaption: TextStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = ContentSecondary
    )
}
