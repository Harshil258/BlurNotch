package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.model.CompactWeatherModel
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExpandedWeatherCard(
    model: CompactWeatherModel = CompactWeatherModel(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = IslandReferenceTokens.ExpandedPaddingHorizontal,
                vertical = IslandReferenceTokens.ExpandedPaddingVertical
            )
    ) {
        // Top Row: City & Current Temp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = model.city,
                    style = IslandReferenceTokens.ExpandedTitle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${model.condition} · ${model.highLow}",
                    style = IslandReferenceTokens.ExpandedSubtitle
                )
            }

            Text(
                text = model.temp,
                style = IslandReferenceTokens.ExpandedTitle.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = IslandReferenceTokens.WeatherYellow
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Hourly Forecast Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            model.hourly.take(5).forEach { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = item.time,
                        style = IslandReferenceTokens.ExpandedCaption,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    PillIcon(
                        glyph = when {
                            item.condition.contains("Sunny", ignoreCase = true) -> PillGlyph.Sparkles
                            item.condition.contains("Rain", ignoreCase = true) -> PillGlyph.Waveform
                            else -> PillGlyph.Moon
                        },
                        tint = when {
                            item.condition.contains("Sunny", ignoreCase = true) -> Color(0xFFFFD60A)
                            item.condition.contains("Rain", ignoreCase = true) -> Color(0xFF007AFF)
                            else -> Color(0xFFE5E5EA)
                        },
                        size = 14.dp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.temp,
                        style = IslandReferenceTokens.ExpandedCaption.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        ),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ExpandedStandbyClockCard(
    timeText: String = "07:35",
    dateText: String = "Monday, Nov 14",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = IslandReferenceTokens.ExpandedPaddingHorizontal,
                vertical = IslandReferenceTokens.ExpandedPaddingVertical
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = timeText,
            style = IslandReferenceTokens.ExpandedTitle.copy(
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dateText,
            style = IslandReferenceTokens.ExpandedSubtitle.copy(
                color = IslandReferenceTokens.ContentSecondary,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

private val SportsLiveRed = Color(0xFFEF2424)

@Composable
fun ExpandedSportsCard(
    team1: String? = null,
    score1: Int? = null,
    team2: String? = null,
    score2: Int? = null,
    period: String? = null,
    homeGoals: String? = null,
    awayGoals: String? = null,
    summaryText: String? = null,
    team1CrestRes: Int? = null,
    team2CrestRes: Int? = null,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    onAllMatches: () -> Unit = {},
    onRefresh: () -> Unit = {},
    showAllMatches: Boolean = true,
    showRefresh: Boolean = true
) {
    val left = team1?.ifBlank { null }
    val right = team2?.ifBlank { null }
    val score = scoreLine(score1, score2)
    val clock = period?.ifBlank { null }
    val goals = listOf(homeGoals, awayGoals).map { it?.lines()?.filter(String::isNotBlank)?.joinToString(", ")?.ifBlank { null } }
    val hasBoard = left != null || right != null || score != null || clock != null
    IslandExpandedScaffold(
        modifier = modifier,
        title = summaryText?.ifBlank { null } ?: stringResource(R.string.w4i_i_match),
        onClose = onDismiss,
        trailing = if (showRefresh) {{ RefreshScoreControl(onRefresh) }} else null,
        body = if (!hasBoard && goals.all { it == null }) null else {{
            if (hasBoard) ScoreboardBody(score, clock, SportsLiveRed, leftName = left, rightName = right,
                leftCrestRes = team1CrestRes, rightCrestRes = team2CrestRes)
            if (goals.any { it != null }) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)) {
                IslandLine(goals[0].orEmpty(), IslandType.caption, Modifier.weight(1f))
                IslandLine(goals[1].orEmpty(), IslandType.caption.copy(textAlign = TextAlign.End), Modifier.weight(1f))
            }
        }},
        actions = if (showAllMatches) {{ AllMatchesAction(onAllMatches) }} else null
    )
}

@Composable
fun ExpandedExpiryAlertCard(
    hoursRemaining: Int = 12,
    modifier: Modifier = Modifier,
    onRenew: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onWatchAd: (() -> Unit)? = null
) {
    com.blur.notch.notificationbar.ui.island.kit.IslandPaywallCard(
        hoursRemaining = hoursRemaining,
        onUnlock = onRenew,
        onDismiss = onDismiss,
        onWatchAd = onWatchAd,
        modifier = modifier
    )
}
