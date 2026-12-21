package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens

/**
 * Exact replica of reference application Quick Controls Center (`layout_notch_big_expanded.xml`).
 *
 * Dimensions: 367dp width × 230dp height (`_230sdp`), pure solid black surface, 42dp squircle corners.
 */
@Composable
fun ExpandedControlsCard(
    volumeLevel: Float = 0.65f,
    onVolumeChanged: (Float) -> Unit = {},
    onTileClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentVolume by remember(volumeLevel) { mutableFloatStateOf(volumeLevel) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IslandReferenceTokens.HeightQuickControls)
            .background(IslandReferenceTokens.BackgroundColor)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header / Quick Tools Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionTile(
                    glyph = PillGlyph.Torch,
                    label = stringResource(R.string.w4i_i_torch),
                    isActive = false,
                    onClick = { onTileClick("torch") }
                )
                QuickActionTile(
                    glyph = PillGlyph.Camera,
                    label = stringResource(R.string.island_event_camera),
                    isActive = false,
                    onClick = { onTileClick("camera") }
                )
                QuickActionTile(
                    glyph = PillGlyph.Lock,
                    label = stringResource(R.string.w4i_i_lock),
                    isActive = false,
                    onClick = { onTileClick("lock") }
                )
                QuickActionTile(
                    glyph = PillGlyph.ScreenMirroring,
                    label = stringResource(R.string.w4i_i_capture),
                    isActive = false,
                    onClick = { onTileClick("screenshot") }
                )
                QuickActionTile(
                    glyph = PillGlyph.Settings,
                    label = stringResource(R.string.w4i_i_settings),
                    isActive = false,
                    onClick = { onTileClick("settings") }
                )
            }

            // Quick App Launchers Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLauncherPill(iconGlyph = PillGlyph.Music, label = stringResource(R.string.w4i_i_music), onClick = { onTileClick("app_music") })
                AppLauncherPill(iconGlyph = PillGlyph.Phone, label = stringResource(R.string.w4i_i_phone), onClick = { onTileClick("app_phone") })
                AppLauncherPill(iconGlyph = PillGlyph.Chat, label = stringResource(R.string.w4i_i_messages), onClick = { onTileClick("app_messages") })
                AppLauncherPill(iconGlyph = PillGlyph.Timer, label = stringResource(R.string.w4i_i_timer), onClick = { onTileClick("app_timer") })
            }

            // Volume Control & Sound Mode Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Volume Slider with Icon
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(IslandReferenceTokens.SurfaceButton)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillIcon(
                        glyph = PillGlyph.Speaker,
                        tint = IslandReferenceTokens.ContentPrimary,
                        size = 16.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = currentVolume,
                        onValueChange = {
                            currentVolume = it
                            onVolumeChanged(it)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sound / Silent Mode Toggle Pill
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(IslandReferenceTokens.SurfaceButton)
                        .clickable(role = Role.Button) { onTileClick("sound_mode") }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillIcon(
                            glyph = PillGlyph.Bell,
                            tint = IslandReferenceTokens.ContentPrimary,
                            size = 14.dp
                        )
                        Text(
                            text = stringResource(R.string.w4i_i_ring),
                            color = IslandReferenceTokens.ContentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    glyph: PillGlyph,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isActive) IslandReferenceTokens.SurfaceButtonActive else IslandReferenceTokens.SurfaceButton),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(
                glyph = glyph,
                tint = if (isActive) Color(0xFF0A84FF) else IslandReferenceTokens.ContentPrimary,
                size = 20.dp
            )
        }
        Text(
            text = label,
            color = IslandReferenceTokens.ContentSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppLauncherPill(
    iconGlyph: PillGlyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(IslandReferenceTokens.SurfaceButton)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PillIcon(glyph = iconGlyph, tint = IslandReferenceTokens.ContentPrimary, size = 14.dp)
        Text(
            text = label,
            color = IslandReferenceTokens.ContentPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
