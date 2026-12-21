package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.canRenderIslandControl
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign

/** One scoreboard for football, basketball and cricket; every value comes from [info], absent ones are omitted. */
@Composable
fun LiveScoreboardCard(
    info: LiveActivityInfo?,
    accent: Color,
    modifier: Modifier = Modifier,
    fallbackTitle: String = "",
    onControlAction: (IslandControlAction) -> Unit = {},
) {
    val line = parseScoreline(info, fallbackTitle)
    val clock = info?.statusBadgeText?.ifBlank { null } ?: line.overs?.let { stringResource(R.string.w4i_i_overs, it) }
    val title = info?.entityName?.ifBlank { null } ?: info?.title?.ifBlank { null } ?: fallbackTitle.ifBlank { stringResource(R.string.w4i_i_live_score) }
    val subtitle = info?.subtitle?.ifBlank { null }?.takeIf { it.alnum() != title.alnum() && it.alnum() != clock?.alnum() }
    val score = scoreLine(line.leftScore, line.rightScore) ?: line.leftScore ?: line.rightScore
    val hasBoard = score != null || line.leftName != null || line.rightName != null
    IslandExpandedScaffold(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        onClose = if (canRenderIslandControl(IslandControlAction.SportsDismiss)) {{ onControlAction(IslandControlAction.SportsDismiss) }} else null,
        trailing = if (canRenderIslandControl(IslandControlAction.SportsRefresh)) {{
            RefreshScoreControl { onControlAction(IslandControlAction.SportsRefresh) }
        }} else null,
        body = if (!hasBoard) null else {{
            ScoreboardBody(score, clock, accent, leftName = line.leftName, rightName = line.rightName)
        }},
        actions = if (canRenderIslandControl(IslandControlAction.SportsAllMatches)) {{
            AllMatchesAction { onControlAction(IslandControlAction.SportsAllMatches) }
        }} else null
    )
}

@Composable
internal fun ScoreboardBody(
    score: String?,
    clock: String?,
    accent: Color,
    modifier: Modifier = Modifier,
    leftName: String? = null,
    rightName: String? = null,
    leftCrestRes: Int? = null,
    rightCrestRes: Int? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ScoreboardTeam(leftName, leftCrestRes, Modifier.weight(1f))
        Column(
            Modifier.padding(horizontal = IslandLayout.rowGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(IslandLayout.textGap)
        ) {
            // Cricket totals ("182/4 – 301") are too wide for the hero size.
            if (score != null) IslandLine(score, if (score.length > 7) IslandType.value else IslandType.hero)
            if (clock != null) IslandLine(clock, IslandType.status.copy(color = accent))
        }
        ScoreboardTeam(rightName, rightCrestRes, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreboardTeam(name: String?, crestRes: Int?, modifier: Modifier) {
    if (name == null && crestRes == null) {
        Spacer(modifier)
        return
    }
    val abbreviation = teamAbbreviation(name.orEmpty())
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(IslandLayout.textGap)) {
        Box(
            Modifier.size(IslandLayout.avatar).clip(CircleShape).background(if (crestRes != null) Color.White else IslandLayout.controlFill),
            contentAlignment = Alignment.Center
        ) {
            if (crestRes != null) Image(painterResource(crestRes), name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else IslandLine(abbreviation, IslandType.status)
        }
        if (name != null && !name.equals(abbreviation, ignoreCase = true)) {
            IslandLine(name, IslandType.caption.copy(textAlign = TextAlign.Center), Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun RowScope.AllMatchesAction(onClick: () -> Unit) =
    IslandButton(stringResource(R.string.w4i_i_all_matches), onClick, Modifier.weight(1f), IslandButtonStyle.Neutral, PillGlyph.ChevronRight)

@Composable
internal fun RefreshScoreControl(onClick: () -> Unit) = IslandRoundControl(
    PillGlyph.Reset, onClick, stringResource(R.string.w4i_i_refresh_score), size = IslandLayout.closeVisual, glyphSize = IslandLayout.closeVisual * 0.45f
)

internal fun scoreLine(left: Any?, right: Any?): String? = if (left != null && right != null) "$left – $right" else null

internal fun teamAbbreviation(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter(String::isNotBlank)
    return when {
        parts.size >= 3 -> parts.take(3).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        parts.size == 2 -> parts.mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        else -> name.trim().take(3).uppercase()
    }
}

internal data class Scoreline(
    val leftName: String? = null,
    val leftScore: String? = null,
    val rightName: String? = null,
    val rightScore: String? = null,
    val overs: String? = null,
)

private val ScoreToken = Regex("""\d+(?:/\d+)?""")
private val JointScore = Regex("""(\d+)\s*[-–]\s*(\d+)""")
private val TeamsSplit = Regex("""\s+(?:vs\.?|v|@)\s+""", RegexOption.IGNORE_CASE)
private val Overs = Regex("""^\s*\d+\.\d+\s*$""")

// Sides come from primary/secondary metric ("RMA 2" / "1 MCI"), a joint "2-1", or an "A vs B" title; a bare "32.1" is cricket overs.
internal fun parseScoreline(info: LiveActivityInfo?, fallbackTitle: String = ""): Scoreline {
    val title = info?.title?.ifBlank { null } ?: fallbackTitle
    val titleTeams = title.split(TeamsSplit, limit = 2).takeIf { it.size == 2 }
        ?.map { it.replace(JointScore, "").trim().ifBlank { null } }
    val primary = info?.primaryMetric.orEmpty()
    val secondary = info?.secondaryMetric.orEmpty()
    JointScore.find(primary)?.let {
        return Scoreline(titleTeams?.get(0), it.groupValues[1], titleTeams?.get(1), it.groupValues[2])
    }
    val overs = secondary.takeIf { Overs.matches(it) }?.trim()
    val left = side(primary)
    val right = if (overs == null) side(secondary) else null
    return Scoreline(
        leftName = left?.first ?: titleTeams?.get(0),
        leftScore = left?.second,
        rightName = right?.first ?: titleTeams?.get(1),
        rightScore = right?.second,
        overs = overs,
    )
}

private fun side(text: String): Pair<String?, String?>? {
    if (text.isBlank()) return null
    val name = text.replace(ScoreToken, " ").replace(Regex("""[()·\-–]"""), " ").trim().replace(Regex("""\s+"""), " ").ifBlank { null }
    return name to ScoreToken.find(text)?.value
}

private fun String.alnum() = filter(Char::isLetterOrDigit).lowercase()
