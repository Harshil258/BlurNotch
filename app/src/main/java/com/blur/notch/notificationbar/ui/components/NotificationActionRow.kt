package com.blur.notch.notificationbar.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationActionKind
import com.blur.notch.notificationbar.data.notification.NotificationLayoutPolicy
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.localization.appString
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import kotlinx.coroutines.delay

enum class NotificationActionOutcome { InlineReply, Launch, Background }

object NotificationActionRowPolicy {
    const val MaxActions = 3

    /** Source order when it fits; past three: Reply, then semantic actions, then the rest. */
    fun visible(actions: List<NotificationActionInfo>): List<NotificationActionInfo> {
        if (actions.size <= MaxActions) return actions
        val (reply, rest) = actions.partition { NotificationLayoutPolicy.effectiveKind(it) == NotificationActionKind.REPLY }
        val (semantic, generic) = rest.partition { NotificationLayoutPolicy.effectiveKind(it) != NotificationActionKind.GENERIC }
        return (reply + semantic + generic).take(MaxActions)
    }

    fun outcome(action: NotificationActionInfo): NotificationActionOutcome = when (NotificationLayoutPolicy.effectiveKind(action)) {
        NotificationActionKind.REPLY -> NotificationActionOutcome.InlineReply
        NotificationActionKind.OPEN, NotificationActionKind.CALL, NotificationActionKind.GENERIC -> NotificationActionOutcome.Launch
        NotificationActionKind.DELETE, NotificationActionKind.ARCHIVE, NotificationActionKind.MARK_READ,
        NotificationActionKind.MUTE, NotificationActionKind.THUMBS_UP, NotificationActionKind.THUMBS_DOWN,
        NotificationActionKind.SNOOZE -> NotificationActionOutcome.Background
    }
}

private const val DoneHoldMs = 650L

private fun NotificationActionKind.glyph(): PillGlyph? = when (this) {
    NotificationActionKind.REPLY -> PillGlyph.Chat
    NotificationActionKind.OPEN -> PillGlyph.Expand
    NotificationActionKind.CALL -> PillGlyph.Phone
    NotificationActionKind.DELETE -> PillGlyph.Close
    NotificationActionKind.MARK_READ -> PillGlyph.Check
    NotificationActionKind.MUTE -> PillGlyph.BellSlash
    NotificationActionKind.SNOOZE -> PillGlyph.Timer
    NotificationActionKind.ARCHIVE, NotificationActionKind.THUMBS_UP,
    NotificationActionKind.THUMBS_DOWN, NotificationActionKind.GENERIC -> null
}

/**
 * The one notification action row: ≤3 equal-width single-line buttons. A background action runs in
 * place, morphs to a checkmark, then [onBackgroundActionDone] lets the owner retract the card.
 */
@Composable
fun RowScope.NotificationActionRow(
    sourceId: String,
    actions: List<NotificationActionInfo>,
    enabled: Boolean,
    onActionSelected: (NotificationActionInfo) -> Unit,
    onBackgroundActionDone: () -> Unit = {},
) {
    val shown = remember(actions) { NotificationActionRowPolicy.visible(actions) }
    var doneId by remember(sourceId) { mutableStateOf<String?>(null) }
    val reducedMotion = LocalReducedMotion.current
    val doneLabel = appString("Done")
    val context = androidx.compose.ui.platform.LocalContext.current
    val latestDone by rememberUpdatedState(onBackgroundActionDone)
    LaunchedEffect(doneId) {
        if (doneId == null) return@LaunchedEffect
        delay(if (reducedMotion) DoneHoldMs else AppMotion.DurationMedium + DoneHoldMs)
        latestDone()
    }
    shown.forEach { action ->
        key(action.id) {
            val kind = NotificationLayoutPolicy.effectiveKind(action)
            AnimatedContent(
                targetState = doneId == action.id,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    if (reducedMotion) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(AppMotion.DurationFast)) + scaleIn(AppMotion.islandSpring(), initialScale = 0.6f))
                        .togetherWith(fadeOut(tween(AppMotion.DurationFast)))
                },
                label = "notification_action_done"
            ) { done ->
                if (done) {
                    IslandButton(
                        label = doneLabel,
                        onClick = {},
                        modifier = Modifier.semantics { contentDescription = "${action.label}, $doneLabel" },
                        style = IslandButtonStyle.Tinted,
                        glyph = PillGlyph.Check,
                        accent = IslandAccent.green
                    )
                } else {
                    IslandButton(
                        label = action.label,
                        onClick = {
                            if (!enabled || doneId != null) return@IslandButton
                            onActionSelected(action)
                            val refused = action.requiresUnlock && (context.getSystemService(android.content.Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager)?.isKeyguardLocked == true
                            if (!refused && NotificationActionRowPolicy.outcome(action) == NotificationActionOutcome.Background) doneId = action.id
                        },
                        style = when (kind) {
                            NotificationActionKind.REPLY -> IslandButtonStyle.Primary
                            NotificationActionKind.DELETE -> IslandButtonStyle.Destructive
                            else -> IslandButtonStyle.Neutral
                        },
                        glyph = kind.glyph()
                    )
                }
            }
        }
    }
}

/** Quick-reply choices from the source RemoteInput; tapping one sends it as the reply. */
@Composable
fun ReplyChoiceChips(choices: List<String>, onChoice: (String) -> Unit, modifier: Modifier = Modifier) {
    if (choices.isEmpty()) return
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(IslandLayout.actionGap)
    ) {
        choices.forEach { choice ->
            IslandButton(label = choice, onClick = { onChoice(choice) }, style = IslandButtonStyle.Tinted, fillWidth = false)
        }
    }
}
