package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.analytics.AnalyticsEvent
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.model.CameraAlignmentPolicy
import com.blur.notch.notificationbar.data.model.CameraCutoutKind
import com.blur.notch.notificationbar.data.model.IslandPlacementPolicy
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.ui.dialogs.CalibrateIslandWhileVisible
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.platform.rememberDisplayGeometry
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class Placement(val x: Int, val y: Int)
private data class IdleFit(val width: Float?, val height: Float?)

private val PRESETS = listOf(
    CameraCutoutKind.CENTRE_HOLE to R.string.w4s_centre_hole_2,
    CameraCutoutKind.LEFT_HOLE to R.string.w4s_left_hole,
    CameraCutoutKind.RIGHT_HOLE to R.string.w4s_right_hole,
    CameraCutoutKind.WIDE_NOTCH to R.string.w4s_wide_notch_2,
)

/** D-90: confirm or fine-tune the island over the camera. Free, no ads; every change is live on the real island. */
@Composable
fun CameraAlignmentScreen(source: String, onDone: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val styles = remember { IslandStyleRepository.getInstance(context) }
    val tracker = remember { FirebaseAnalyticsTracker(context) }
    val display = rememberDisplayGeometry()
    val kind = remember(display) {
        CameraAlignmentPolicy.classify(display.cutouts, display.widthPx, display.statusBarBottomPx, display.density)
    }
    val hole = remember(display) { IslandPlacementPolicy.topCutout(display.cutouts, display.widthPx, display.statusBarBottomPx) }
    val followCamera by preferences.cameraCutoutMode.collectAsState(initial = false)
    val anchorX = IslandPlacementPolicy.automaticCenterX(display.cutouts, display.widthPx, display.statusBarBottomPx, followCamera)
        ?.let { it / display.density } ?: (display.widthDp / 2)
    val sideCamera = kind == CameraCutoutKind.LEFT_HOLE || kind == CameraCutoutKind.RIGHT_HOLE

    CalibrateIslandWhileVisible()
    LaunchedEffect(Unit) { tracker.logEvent(AnalyticsEvent.CameraAlignmentShown(source)) }

    var placement by remember { mutableStateOf<Placement?>(null) }
    var initialPlacement by remember { mutableStateOf<Placement?>(null) }
    var fit by remember { mutableStateOf<IdleFit?>(null) }
    var initialFit by remember { mutableStateOf<IdleFit?>(null) }
    var baseWidth by remember { mutableStateOf(1f) }
    var baseHeight by remember { mutableStateOf(1f) }
    var adjusting by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf<CameraCutoutKind?>(null) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(display.key) {
        val loaded = Placement(preferences.horizontalOffsetFor(display.key).first(), preferences.verticalOffsetFor(display.key).first())
        initialPlacement = loaded
        placement = loaded
        snapshotFlow { placement }.filterNotNull().drop(1).conflate()
            .collect { preferences.setOffsets(it.x, it.y, display.key) }
    }
    LaunchedEffect(Unit) {
        val doc = styles.document.first()
        val idle = doc.overrides[StyleFamily.IDLE]
        baseWidth = doc.global.widthScale ?: 1f
        baseHeight = doc.global.pillHeightScale ?: 1f
        val loaded = IdleFit(idle?.widthScale, idle?.pillHeightScale)
        initialFit = loaded
        fit = loaded
        snapshotFlow { fit }.filterNotNull().drop(1).conflate().collect { styles.setIdleFit(it.width, it.height) }
    }

    val widthScale = fit?.width ?: baseWidth
    val heightScale = fit?.height ?: baseHeight
    val xRange = CameraAlignmentPolicy.xOffsetRange(display.widthDp, anchorX, PillIslandSpec.idleWidth * widthScale, PillIslandSpec.sideInset)

    fun move(x: Int, y: Int) {
        val current = placement ?: return
        val next = Placement(x.coerceIn(xRange), y.coerceIn(CameraAlignmentPolicy.MIN_Y, CameraAlignmentPolicy.MAX_Y))
        if (next == current) return
        placement = next
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun finish(confirm: Boolean) {
        if (finished) return
        finished = true
        val changed = placement != initialPlacement || fit != initialFit
        val result = when {
            changed -> "adjusted"
            confirm -> "confirmed"
            else -> "skipped"
        }
        tracker.logEvent(AnalyticsEvent.CameraAlignmentResult(result, kind.analyticsName))
        val finalPlacement = placement
        val finalFit = fit
        // Outlives this screen: the conflated writers above are cancelled when it leaves.
        scope.launch(NonCancellable) {
            if (changed) {
                finalPlacement?.let { preferences.setOffsets(it.x, it.y, display.key) }
                finalFit?.let { styles.setIdleFit(it.width, it.height) }
            }
            preferences.finishCameraAlignment(confirmed = result != "skipped")
        }
        onDone()
    }

    BackHandler { finish(confirm = false) }

    val defaultY = AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP
    val statusTop = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    // Keep every control below the real island: its bottom is the window top + pill height.
    val islandBottom = ((initialPlacement?.y ?: defaultY) + PillIslandSpec.pillHeight * CameraAlignmentPolicy.MAX_HEIGHT_SCALE).dp
    val clearance = (islandBottom + AppTheme.spacing.md - statusTop).coerceAtLeast(0.dp)

    AppScreen(
        topBar = {
            Column {
                Spacer(Modifier.height(clearance))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    AppTextButton(text = stringResource(R.string.onb_skip), onClick = { finish(confirm = false) }, color = AppTheme.colors.textSecondary)
                }
            }
        }
    ) {
        AppText(text = stringResource(R.string.w4s_is_the_island_on_your_camera), style = AppTheme.typography.h1, color = AppTheme.colors.textPrimary)
        Spacer(Modifier.height(AppTheme.spacing.sm))
        AppText(
            text = stringResource(if (sideCamera) R.string.w4s_the_island_stays_centred_use_adjust else R.string.w4s_the_island_is_see_through_with),
            style = AppTheme.typography.body,
            color = AppTheme.colors.textSecondary
        )
        Spacer(Modifier.height(AppTheme.spacing.xl))
        if (!sideCamera) {
            AlignmentDiagram(Modifier.fillMaxWidth())
            Spacer(Modifier.height(AppTheme.spacing.xl))
        }
        if (kind == CameraCutoutKind.NONE) {
            AppStatusPill(text = stringResource(R.string.w4s_no_camera_cutout_detected), color = AppTheme.colors.warning)
            AppFootnote(stringResource(R.string.w4s_the_island_stays_centred_use_adjust))
        } else {
            AppStatusPill(text = stringResource(R.string.w4s_camera_found_automatically, kindLabel(kind)), color = AppTheme.colors.success)
        }
        Spacer(Modifier.height(AppTheme.spacing.xxl))
        AppButton(text = stringResource(R.string.w4s_looks_right), glyph = PillGlyph.Check, onClick = { finish(confirm = true) })
        Spacer(Modifier.height(AppTheme.spacing.sm))
        AppButton(
            text = if (adjusting) stringResource(R.string.w4s_hide_adjustments) else stringResource(R.string.w4s_adjust),
            glyph = PillGlyph.Controls,
            style = AppButtonStyle.Secondary,
            onClick = { adjusting = !adjusting }
        )

        AnimatedVisibility(visible = adjusting) {
            Column {
                Spacer(Modifier.height(AppTheme.spacing.xl))
                AdjustPanel(
                    placement = placement,
                    defaultY = defaultY,
                    widthScale = widthScale,
                    heightScale = heightScale,
                    selectedPreset = selectedPreset,
                    onMove = ::move,
                    onFit = { w, h -> fit = IdleFit(w, h) },
                    onPreset = { preset ->
                        selectedPreset = preset
                        val p = CameraAlignmentPolicy.preset(
                            preset, kind, display.widthDp, anchorX, PillIslandSpec.idleWidth,
                            hole?.let { (it.right - it.left) / display.density }, defaultY,
                            hole?.let { (it.left + it.right) / 2f / display.density }
                        )
                        fit = IdleFit(p.widthScale, p.heightScale)
                        val range = CameraAlignmentPolicy.xOffsetRange(
                            display.widthDp, anchorX, PillIslandSpec.idleWidth * (p.widthScale ?: baseWidth), PillIslandSpec.sideInset)
                        placement = Placement(p.x.coerceIn(range), p.y)
                    },
                    onReset = {
                        selectedPreset = null
                        fit = IdleFit(null, null)
                        placement = Placement(AuroraPreferences.DEFAULT_HORIZONTAL_OFFSET_DP, defaultY)
                    }
                )
            }
        }
    }
}

@Composable
private fun AdjustPanel(
    placement: Placement?,
    defaultY: Int,
    widthScale: Float,
    heightScale: Float,
    selectedPreset: CameraCutoutKind?,
    onMove: (Int, Int) -> Unit,
    onFit: (Float?, Float?) -> Unit,
    onPreset: (CameraCutoutKind) -> Unit,
    onReset: () -> Unit,
) {
    val x = placement?.x ?: 0
    val y = placement?.y ?: defaultY
    val latestPlacement by rememberUpdatedState(placement)
    val latestMove by rememberUpdatedState(onMove)
    val nudge = { dx: Int, dy: Int -> latestPlacement?.let { latestMove(it.x + dx, it.y + dy) } }

    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppText(text = stringResource(R.string.w4s_move), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
            AppText(
                text = stringResource(R.string.w4s_x_dp_y_dp, signed(x), signed(y - defaultY)),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.lg))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NudgeButton(rotation = -90f, label = stringResource(R.string.w4s_move_up_1_dp)) { nudge(0, -1) }
            Row(horizontalArrangement = Arrangement.spacedBy(52.dp)) {
                NudgeButton(rotation = 180f, label = stringResource(R.string.w4s_move_left_1_dp)) { nudge(-1, 0) }
                NudgeButton(rotation = 0f, label = stringResource(R.string.w4s_move_right_1_dp)) { nudge(1, 0) }
            }
            NudgeButton(rotation = 90f, label = stringResource(R.string.w4s_move_down_1_dp)) { nudge(0, 1) }
        }
        Spacer(Modifier.height(AppTheme.spacing.lg))
        DragPad(placement = placement, onMove = onMove)
    }

    AppSectionTitle(stringResource(R.string.style_section_size))
    AppCard {
        AppSlider(
            title = stringResource(R.string.style_field_width),
            value = widthScale,
            valueRange = CameraAlignmentPolicy.MIN_WIDTH_SCALE..CameraAlignmentPolicy.MAX_WIDTH_SCALE,
            valueFormatter = { "${(it * 100).roundToInt()}%" },
            onValueChange = { onFit((it * 100).roundToInt() / 100f, heightScale) }
        )
        Spacer(Modifier.height(AppTheme.spacing.md))
        AppSlider(
            title = stringResource(R.string.w4s_height),
            value = heightScale,
            valueRange = CameraAlignmentPolicy.MIN_HEIGHT_SCALE..CameraAlignmentPolicy.MAX_HEIGHT_SCALE,
            valueFormatter = { "${(it * 100).roundToInt()}%" },
            onValueChange = { onFit(widthScale, (it * 100).roundToInt() / 100f) }
        )
    }

    AppSectionTitle(stringResource(R.string.w4s_quick_presets))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        PRESETS.forEach { (preset, label) ->
            AppChip(label = stringResource(label), selected = selectedPreset == preset, onClick = { onPreset(preset) })
        }
    }
    Spacer(Modifier.height(AppTheme.spacing.lg))
    AppButton(text = stringResource(R.string.w4s_reset_to_automatic), glyph = PillGlyph.Reset, style = AppButtonStyle.Secondary, onClick = onReset)
}

/** Relative 1:1 drag: the island moves as far as the finger, in whole dp, clamped by the caller. */
@Composable
private fun DragPad(placement: Placement?, onMove: (Int, Int) -> Unit) {
    val latestPlacement by rememberUpdatedState(placement)
    val latestMove by rememberUpdatedState(onMove)
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(AppTheme.radius.lg))
            .background(AppTheme.colors.surfaceVariant)
            .pointerInput(Unit) {
                var start = Placement(0, 0)
                var total = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        start = latestPlacement ?: start
                        total = Offset.Zero
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        total += amount
                        latestMove(start.x + (total.x / density).roundToInt(), start.y + (total.y / density).roundToInt())
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = stringResource(R.string.w4s_drag_here_to_move_the_island),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/** One step on tap; hold repeats after 400 ms every 60 ms (about 16 dp/s). */
@Composable
private fun NudgeButton(rotation: Float, label: String, onStep: () -> Unit) {
    val latestStep by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.surfaceVariant)
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick { latestStep(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val repeat = scope.launch {
                        latestStep()
                        delay(400)
                        while (true) {
                            latestStep()
                            delay(60)
                        }
                    }
                    waitForUpOrCancellation()
                    repeat.cancel()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        PillIcon(PillGlyph.ChevronRight, tint = AppTheme.colors.textPrimary, size = 20.dp, modifier = Modifier.rotate(rotation))
    }
}

@Composable
private fun kindLabel(kind: CameraCutoutKind) = when (kind) {
    CameraCutoutKind.CENTRE_HOLE -> stringResource(R.string.w4s_centre_hole)
    CameraCutoutKind.LEFT_HOLE -> stringResource(R.string.w4s_left_2)
    CameraCutoutKind.RIGHT_HOLE -> stringResource(R.string.w4s_right)
    CameraCutoutKind.WIDE_NOTCH -> stringResource(R.string.w4s_wide_notch)
    CameraCutoutKind.NONE -> ""
}

private fun signed(value: Int) = when {
    value > 0 -> "+$value"
    value < 0 -> "−${-value}"
    else -> "0"
}

/** Phone top edge with the camera sitting inside the outlined island: what "right" looks like. */
@Composable
private fun AlignmentDiagram(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val frame = colors.textTertiary
    val gold = colors.pro
    val camera = colors.textPrimary
    androidx.compose.foundation.Canvas(modifier.height(112.dp).clipToBounds()) {
        val w = size.width
        val phoneW = minOf(w * 0.72f, 260.dp.toPx())
        val left = (w - phoneW) / 2
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = frame,
            topLeft = Offset(left, stroke),
            size = androidx.compose.ui.geometry.Size(phoneW, size.height + 40.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(36.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
        )
        val pillW = 96.dp.toPx()
        val pillH = 30.dp.toPx()
        val pillTop = 14.dp.toPx()
        val pillLeft = (w - pillW) / 2
        val radius = androidx.compose.ui.geometry.CornerRadius(pillH / 2)
        drawRoundRect(gold.copy(alpha = 0.18f), Offset(pillLeft, pillTop), androidx.compose.ui.geometry.Size(pillW, pillH), radius)
        drawRoundRect(gold, Offset(pillLeft, pillTop), androidx.compose.ui.geometry.Size(pillW, pillH), radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        drawCircle(camera, radius = 5.dp.toPx(), center = Offset(w / 2, pillTop + pillH / 2))
    }
}
