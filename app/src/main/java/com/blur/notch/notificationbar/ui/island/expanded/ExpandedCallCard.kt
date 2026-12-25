package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.canRenderIslandControl

import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PackageIcon
import com.blur.notch.notificationbar.ui.components.rememberCallDurationSeconds
import com.blur.notch.notificationbar.ui.components.ContactAvatar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp

@Composable
fun ExpandedIncomingCallCard(
    contact: ContactInfo?,
    modifier: Modifier = Modifier,
    sourcePackage: String? = null,
    canDecline: Boolean = true,
    onAccept: () -> Unit = {},
    onDecline: () -> Unit = {}
) {
    val appLabel = com.blur.notch.notificationbar.ui.island.kit.rememberAppLabel(sourcePackage)
    IslandExpandedScaffold(
        modifier = modifier,
        title = contact?.name?.takeIf { it.isNotBlank() } ?: contact?.phoneNumber?.takeIf { it.isNotBlank() } ?: stringResource(R.string.w4i_i_call),
        subtitle = appLabel ?: stringResource(R.string.w4i_i_mobile),
        leading = {
            if (sourcePackage == null) ContactAvatar(name = contact?.name ?: "", avatarUri = contact?.avatarUri,
                modifier = Modifier.size(IslandLayout.avatar).clip(CircleShape))
            else CallAvatarSlot(contact, sourcePackage, incoming = false)
        },
        trailing = { IncomingCallControls(onAccept, onDecline, canDecline) }
    )
}

/** Red Decline + green Accept (44 visual, 48 touch), each only when the source can perform it. */
@Composable
internal fun IncomingCallControls(onAccept: () -> Unit, onDecline: () -> Unit, canDecline: Boolean = true) {
    if (canDecline && canRenderIslandControl(IslandControlAction.CallDecline))
        IslandRoundControl(PillGlyph.EndCall, onDecline, stringResource(R.string.w4i_i_decline_call), fill = IslandAccent.red)
    if (canRenderIslandControl(IslandControlAction.CallAccept))
        IslandRoundControl(PillGlyph.Phone, onAccept, stringResource(R.string.w4i_i_accept_call), fill = IslandAccent.green)
}

@Composable
fun ExpandedOngoingCallCard(
    contact: ContactInfo?,
    durationSeconds: Long,
    modifier: Modifier = Modifier,
    sourcePackage: String? = null,
    isSpeakerOn: Boolean = false,
    isMuted: Boolean = false,
    isDialing: Boolean = false,
    showDuration: Boolean = true,
    onToggleSpeaker: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onEndCall: () -> Unit = {}
) {
    val seconds = maxOf(durationSeconds, rememberCallDurationSeconds())
    IslandExpandedScaffold(
        modifier = modifier,
        status = when {
            isDialing -> stringResource(R.string.w4i_i_calling)
            !showDuration -> null
            seconds >= 3600 -> "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
            else -> "%02d:%02d".format(seconds / 60, seconds % 60)
        },
        statusColor = IslandAccent.green,
        title = contact?.name?.takeIf { it.isNotBlank() } ?: contact?.phoneNumber?.takeIf { it.isNotBlank() } ?: stringResource(R.string.w4i_i_call),
        leading = {
            if (sourcePackage == null) ContactAvatar(name = contact?.name ?: "", avatarUri = contact?.avatarUri,
                modifier = Modifier.size(IslandLayout.avatar).clip(CircleShape))
            else CallAvatarSlot(contact, sourcePackage, incoming = false)
        },
        trailing = {
            if (canRenderIslandControl(IslandControlAction.CallToggleMute)) ToggleControl(PillGlyph.Microphone, isMuted, onToggleMute, if (isMuted) stringResource(R.string.w4i_i_unmute) else stringResource(R.string.w4i_i_mute))
            if (canRenderIslandControl(IslandControlAction.CallToggleSpeaker)) ToggleControl(PillGlyph.Speaker, isSpeakerOn, onToggleSpeaker, stringResource(R.string.w4i_i_speaker))
            if (canRenderIslandControl(IslandControlAction.CallEnd))
                IslandRoundControl(PillGlyph.EndCall, onEndCall, stringResource(R.string.w4i_i_end_call), fill = IslandAccent.red)
        }
    )
}

@Composable
private fun ToggleControl(glyph: PillGlyph, active: Boolean, onClick: () -> Unit, description: String) =
    IslandRoundControl(
        glyph = glyph, onClick = onClick, contentDescription = description,
        fill = if (active) Color.White else IslandLayout.controlFill,
        tint = if (active) Color.Black else Color.White
    )

// System calls: 52sdp circle with 5sdp padding, 7sdp start. Other-app calls: 40sdp avatar + 18sdp app badge
// (incoming: 10sdp start, 5sdp padding, badge outset 2sdp; ongoing: no padding, badge inset 2sdp).
@Composable
private fun CallAvatarSlot(contact: ContactInfo?, sourcePackage: String?, incoming: Boolean) {
    val name = contact?.name ?: ""
    if (sourcePackage == null) {
        ContactAvatar(name = name, avatarUri = contact?.avatarUri,
            modifier = Modifier.size(52.dp).padding(5.dp).clip(CircleShape))
        return
    }
    val badgeOffset = if (incoming) 2.dp else (-2).dp
    Box(
        modifier = Modifier
            .padding(start = if (incoming) 3.dp else 0.dp)
            .size(40.dp),
    ) {
        ContactAvatar(name = name, avatarUri = contact?.avatarUri,
            modifier = Modifier.fillMaxSize().padding(if (incoming) 5.dp else 0.dp).clip(CircleShape))
        PackageIcon(
            packageName = sourcePackage,
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = badgeOffset, y = badgeOffset)
                .size(18.dp)
                .clip(CircleShape),
        )
    }
}
