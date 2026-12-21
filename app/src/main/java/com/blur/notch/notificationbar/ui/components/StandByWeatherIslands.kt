package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import kotlin.math.cos
import kotlin.math.sin

/**
 * =============================================================================
 * STANDBY, WEATHER, FLASHLIGHT, FACE-UNLOCK, ASK-AI & VOLUME ALERT ISLANDS
 *
 * Faithfully mirrors the reference layout 6.61:
 * - layout_notch_big_stand_by_digital_clock.xml
 * - layout_notch_big_stand_by_analog_clock.xml
 * - layout_notch_big_weather.xml & relSmallWeatherLayout
 * - layout_notch_big_flash.xml & relSmallFlashLayout
 * - layout_notch_big_facelock.xml & relSmallFaceCheckLayout
 * - layout_notch_big_volume_alert.xml & layoutSilentAlert
 * - layout_notch_big_ask_ai.xml & relSmallAskAILayout
 * =============================================================================
 */

// -----------------------------------------------------------------------------
// STANDBY DIGITAL CLOCK — layout_notch_big_stand_by_digital_clock.xml (150sdp)
// -----------------------------------------------------------------------------
@Composable
fun StandByDigitalClockExpanded(
    timeText: String? = null,
    cityName: String? = null,
    temperatureText: String? = null,
    conditionText: String? = null,
    stepsText: String? = null,
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(java.time.LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L - System.currentTimeMillis() % 60_000L)
            now = java.time.LocalDateTime.now()
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val locale = java.util.Locale.getDefault()
    val clock = timeText?.takeIf { it.isNotBlank() } ?: now.format(
        java.time.format.DateTimeFormatter.ofPattern(if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", locale)
    )
    val weekday = now.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", locale))
    val date = now.format(java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale))
    val weather = listOfNotNull(cityName, temperatureText, conditionText).filter { it.isNotBlank() }
    val details = (weather + listOfNotNull(stepsText?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.w4i_c_steps, it) })).joinToString(" · ").ifBlank { null }
    IslandExpandedScaffold(
        title = weekday,
        subtitle = listOfNotNull(date, details).joinToString(" · "),
        onClose = onClose,
        modifier = modifier,
        // Text leading: start on the 24 text inset, not the 16 control inset.
        leading = { IslandLine(clock, IslandType.hero, Modifier.padding(start = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.textInset - com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.controlInset)) }
    )
}

// -----------------------------------------------------------------------------
// STANDBY ANALOG CLOCK (150sdp height)
// -----------------------------------------------------------------------------
@Composable
fun StandByAnalogClockExpanded(
    hour: Int = 10,
    minute: Int = 10,
    second: Int = 30,
    dateText: String = "TUE 14",
    cityName: String = "London",
    temperatureText: String = "",
    onClockClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Analog Clock Dial
        Box(
            modifier = Modifier
                .size(110.dp)
                .clickable(role = Role.Button, onClick = onClockClick),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 4.dp.toPx()

                // Dial background
                drawCircle(
                    color = Color(0xFF1C1C1E),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color(0x33FFFFFF),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Hour tick marks
                for (i in 0 until 12) {
                    val angle = Math.toRadians((i * 30.0) - 90.0)
                    val isMajor = i % 3 == 0
                    val tickLen = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                    val p1 = Offset(
                        (center.x + (radius - tickLen) * cos(angle)).toFloat(),
                        (center.y + (radius - tickLen) * sin(angle)).toFloat()
                    )
                    val p2 = Offset(
                        (center.x + (radius - 2.dp.toPx()) * cos(angle)).toFloat(),
                        (center.y + (radius - 2.dp.toPx()) * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) Color.White else Color(0x88FFFFFF),
                        start = p1,
                        end = p2,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Hour Hand
                val hourAngle = Math.toRadians(((hour % 12 + minute / 60f) * 30.0) - 90.0)
                val hourEnd = Offset(
                    (center.x + radius * 0.50f * cos(hourAngle)).toFloat(),
                    (center.y + radius * 0.50f * sin(hourAngle)).toFloat()
                )
                drawLine(
                    color = Color.White,
                    start = center,
                    end = hourEnd,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minute Hand
                val minAngle = Math.toRadians((minute * 6.0) - 90.0)
                val minEnd = Offset(
                    (center.x + radius * 0.72f * cos(minAngle)).toFloat(),
                    (center.y + radius * 0.72f * sin(minAngle)).toFloat()
                )
                drawLine(
                    color = Color.White,
                    start = center,
                    end = minEnd,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Second Hand (Orange)
                val secAngle = Math.toRadians((second * 6.0) - 90.0)
                val secEnd = Offset(
                    (center.x + radius * 0.82f * cos(secAngle)).toFloat(),
                    (center.y + radius * 0.82f * sin(secAngle)).toFloat()
                )
                drawLine(
                    color = Color(0xFFFF9F0A),
                    start = center,
                    end = secEnd,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center pivot cap
                drawCircle(color = Color(0xFFFF9F0A), radius = 3.dp.toPx(), center = center)
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Right Column: Date + Weather
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = dateText,
                    color = Color(0xFFFF3B30),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.w4i_c_calendar),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.w4i_c_no_events_today),
                    color = IslandColors.Gray,
                    fontSize = 12.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PillIcon(glyph = PillGlyph.Sparkles, tint = Color(0xFFFF9F0A), size = 16.dp)
                Text(
                    text = "$cityName  $temperatureText",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = IslandReferenceFonts.Text
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// WEATHER ISLAND — layout_notch_big_weather.xml (145sdp height)
// Lottie background + left icon/temp column + city/hourly-forecast right column.
// -----------------------------------------------------------------------------
@Composable
fun WeatherIslandExpanded(
    cityName: String? = null,
    temperatureText: String? = null,
    conditionText: String? = null,
    highLowText: String? = null,
    humidityText: String? = null,
    onWeatherClick: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val temperature = temperatureText?.takeIf { it.isNotBlank() }
    IslandExpandedScaffold(
        title = cityName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.w4i_c_weather),
        // Temperature leads the subtitle: in the trailing slot it starved the city at 200 % font.
        subtitle = listOfNotNull(temperature, conditionText, highLowText, humidityText).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
        modifier = modifier.clickable(role = Role.Button, onClick = onWeatherClick),
        trailing = {
            IslandRoundControl(PillGlyph.Reset, onRefresh, stringResource(R.string.w4i_c_refresh_weather), size = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.closeVisual)
        },
        onClose = onClose
    )
}

@Composable
fun WeatherIslandCompact(
    temperatureText: String = "",
    modifier: Modifier = Modifier
) {
    // relSmallWeatherLayout: imgSmallCurrentWeather marginStart 8sdp,
    // marginVertical 2sdp, height match_parent / width wrap (useHeight);
    // txtSmallWeatherTemperature 13sdp pill_reg white, paddingEnd 8sdp,
    // alignParentEnd. Small weather Lottie is autoPlay=false (static).
    val painter = painterResource(id = R.drawable.ic_weather_small_clear_day)
    val ratio = painter.intrinsicSize.width / painter.intrinsicSize.height
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp, top = 2.dp, bottom = 2.dp)
                .fillMaxHeight()
                .aspectRatio(ratio)
        )
        Text(
            text = temperatureText,
            color = Color.White,
            fontSize = 13.sp,
            fontFamily = IslandReferenceFonts.PillFontRegular,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
        )
    }
}

// -----------------------------------------------------------------------------
// FLASHLIGHT ISLAND (matches layout_notch_big_flash.xml & relSmallTorchLayout)
// -----------------------------------------------------------------------------
@Composable
fun FlashlightIslandExpanded(
    isOn: Boolean = true,
    onToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable(role = Role.Button, onClick = onToggle),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Glowing cone of light beam radiating from notch (matches reference iv_flash_shadow)
        Image(
            painter = painterResource(id = R.drawable.ic_flash_shadow),
            contentDescription = null,
            modifier = Modifier
                .width(96.dp)
                .height(115.dp)
                .graphicsLayer { alpha = if (isOn) 1f else 0.15f },
            contentScale = ContentScale.FillBounds
        )
        // Torch toggle button (matches reference iv_torch & ic_big_flash)
        Image(
            painter = painterResource(id = R.drawable.ic_big_flash),
            contentDescription = if (isOn) stringResource(R.string.w4i_c_flashlight_off) else stringResource(R.string.w4i_c_flashlight_on),
            modifier = Modifier.size(46.dp),
            colorFilter = ColorFilter.tint(if (isOn) Color(0xFFFFD60A) else Color.White)
        )
    }
}

@Composable
fun FlashlightIslandCompact(
    isOn: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_big_flash),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(if (isOn) Color(0xFFFFD60A) else Color.White)
        )
        Text(
            text = if (isOn) stringResource(R.string.w4i_c_on_caps) else stringResource(R.string.w4i_c_off_caps),
            color = if (isOn) Color(0xFFFFD60A) else IslandColors.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// -----------------------------------------------------------------------------
// FACE UNLOCK ISLAND (matches layout_notch_big_facelock.xml)
// -----------------------------------------------------------------------------
@Composable
fun FaceUnlockIslandExpanded(
    verified: Boolean = true,
    title: String = if (verified) stringResource(R.string.w4i_c_face_unlock_verified) else stringResource(R.string.w4i_c_scanning_face),
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "face_id_scan")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "face_id_scan_line"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp),
        contentAlignment = Alignment.Center
    ) {
        // Authentic vendor Face unlock Squircle Box (matches reference 90sdp x 90sdp)
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0x18FFFFFF))
                .border(
                    width = 2.dp,
                    color = if (verified) Color(0xFF34C759) else Color(0xFF007AFF).copy(alpha = 0.8f),
                    shape = RoundedCornerShape(22.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (verified) {
                PillIcon(
                    glyph = PillGlyph.Check,
                    tint = Color(0xFF34C759),
                    size = 38.dp
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    PillIcon(
                        glyph = PillGlyph.FaceCheck,
                        tint = Color.White.copy(alpha = 0.85f),
                        size = 42.dp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(2.dp)
                            .graphicsLayer {
                                translationY = (scanProgress - 0.5f) * 60.dp.toPx()
                            }
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color(0xFF5AC8FA), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// EXPIRY / TRIAL UPGRADE CARD (matches layout_notch_big_expiry.xml)
// -----------------------------------------------------------------------------
// -----------------------------------------------------------------------------
// VOLUME ALERT / RINGER MODE ISLAND (layout_notch_big_volume_alert.xml)
// -----------------------------------------------------------------------------
enum class ReferenceRingerMode {
    Silent,
    Vibrate,
    Ring
}

@Composable
fun VolumeAlertIslandExpanded(
    mode: ReferenceRingerMode = ReferenceRingerMode.Silent,
    modifier: Modifier = Modifier
) {
    val modeColor = when (mode) {
        ReferenceRingerMode.Silent -> Color(0xFFFF3B30)
        ReferenceRingerMode.Vibrate -> Color(0xFFFF9500)
        ReferenceRingerMode.Ring -> Color(0xFF34C759)
    }

    val modeTitle = when (mode) {
        ReferenceRingerMode.Silent -> stringResource(R.string.w4i_c_silent)
        ReferenceRingerMode.Vibrate -> stringResource(R.string.w4i_c_vibrate)
        ReferenceRingerMode.Ring -> stringResource(R.string.w4i_c_ring)
    }

    val glyph = when (mode) {
        ReferenceRingerMode.Silent -> PillGlyph.BellSlash
        ReferenceRingerMode.Vibrate -> PillGlyph.Waveform
        ReferenceRingerMode.Ring -> PillGlyph.Bell
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        PillIcon(
            glyph = glyph,
            tint = modeColor,
            size = 18.dp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = modeTitle,
            color = modeColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun VolumeAlertIslandCompact(
    mode: ReferenceRingerMode = ReferenceRingerMode.Silent,
    modifier: Modifier = Modifier
) {
    val modeColor = when (mode) {
        ReferenceRingerMode.Silent -> Color(0xFFFF3B30)
        ReferenceRingerMode.Vibrate -> Color(0xFFFF9500)
        ReferenceRingerMode.Ring -> Color(0xFF34C759)
    }

    val modeTitle = when (mode) {
        ReferenceRingerMode.Silent -> stringResource(R.string.w4i_c_silent)
        ReferenceRingerMode.Vibrate -> stringResource(R.string.w4i_c_vibrate)
        ReferenceRingerMode.Ring -> stringResource(R.string.w4i_c_ring)
    }

    val glyph = when (mode) {
        ReferenceRingerMode.Silent -> PillGlyph.BellSlash
        ReferenceRingerMode.Vibrate -> PillGlyph.Waveform
        ReferenceRingerMode.Ring -> PillGlyph.Bell
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PillIcon(glyph = glyph, tint = modeColor, size = 13.dp)
        Text(
            text = modeTitle,
            color = modeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// -----------------------------------------------------------------------------
// ASK AI ISLAND (layout_notch_big_ask_ai.xml)
// -----------------------------------------------------------------------------
@Composable
fun AskAIIslandExpanded(
    promptText: String = stringResource(R.string.w4i_c_ask_anything),
    onSendQuery: (String) -> Unit = {},
    onMicClick: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    IslandExpandedScaffold(
        title = stringResource(R.string.w4i_c_assistant),
        subtitle = promptText,
        modifier = modifier,
        leading = { IslandGlyphTile(PillGlyph.Sparkles, IslandAccent.purple, brand = true) },
        trailing = {
            IslandRoundControl(PillGlyph.Microphone, onMicClick, stringResource(R.string.w4i_c_dictate))
            IslandRoundControl(PillGlyph.NavigationStraight, { onSendQuery(promptText) }, stringResource(R.string.w4i_c_send), fill = IslandAccent.blue)
        },
        onClose = onClose
    )
}

@Composable
fun AskAIIslandCompact(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PillIcon(
            glyph = PillGlyph.Sparkles,
            tint = Color(0xFFA855F7),
            size = 14.dp
        )
        Text(
            text = stringResource(R.string.w4i_c_ask_ai),
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

