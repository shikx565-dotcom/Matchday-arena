package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PageBanner
import com.example.data.ArenaMatch
import com.example.data.MatchPlayer
import com.example.data.PastMatch
import com.example.ui.components.ArenaStatusPill
import com.example.ui.components.BrandTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.ChampGold
import com.example.ui.theme.ChampGoldContainer
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.PitchDark
import com.example.ui.theme.PitchLine
import com.example.ui.theme.PitchStripe
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LineupsScreen(
    activeMatch: ArenaMatch?,
    pastMatches: List<PastMatch>,
    isBusy: Boolean,
    onAutoBalance: (ArenaMatch) -> Unit,
    onVoteMvp: (PastMatch, String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BrandTopBar(
            screenTitleAr = stringResource(R.string.tab_lineups),
            subtitle = activeMatch?.title ?: "MatchDay Arena"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                PageBanner(imageRes = R.drawable.page_lineup, title = "التشكيلة ⚽", subtitle = "الفرق والاحتياط وسجل الماتشات")
            }
            if (activeMatch != null) {
                val playerByName = activeMatch.confirmedList.associateBy { it.name }
                val bluePlayers = activeMatch.blueTeamNames.mapNotNull { playerByName[it] }
                val goldPlayers = activeMatch.goldTeamNames.mapNotNull { playerByName[it] }

                // Header + Auto Balance button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArenaStatusPill(
                                label = "الأزرق (${bluePlayers.size})",
                                color = NeonBlue,
                                backgroundColor = NeonBlueContainer
                            )
                            ArenaStatusPill(
                                label = "الذهبي (${goldPlayers.size})",
                                color = ChampGold,
                                backgroundColor = ChampGoldContainer
                            )
                        }
                        Button(
                            onClick = { onAutoBalance(activeMatch) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auto_balance_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonBlue,
                                contentColor = OnNeonBlue
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.auto_balance),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.auto_balance),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Visual Mini Football Pitch
                item {
                    FootballPitchCard(
                        blueTeam = bluePlayers,
                        goldTeam = goldPlayers
                    )
                }

                // Side-by-side roster breakdown
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamRosterColumn(
                            title = stringResource(R.string.team_blue),
                            players = bluePlayers,
                            accent = NeonBlue,
                            container = NeonBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TeamRosterColumn(
                            title = stringResource(R.string.team_gold),
                            players = goldPlayers,
                            accent = ChampGold,
                            container = ChampGoldContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Match History & MVP Voting Section
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "سجل المباريات",
                        tint = ChampGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "سجل المباريات السابقة",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }
            }

            items(pastMatches, key = { it.id }) { past ->
                PastMatchHistoryCard(
                    pastMatch = past,
                    onVoteMvp = { candidate -> onVoteMvp(past, candidate) }
                )
            }
        }
    }
}

@Composable
private fun FootballPitchCard(
    blueTeam: List<MatchPlayer>,
    goldTeam: List<MatchPlayer>
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
        shape = RoundedCornerShape(24.dp),
        color = PitchDark,
        border = BorderStroke(1.5.dp, ArenaBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val stripeCount = 8
                val stripeH = h / stripeCount
                for (i in 0 until stripeCount) {
                    if (i % 2 == 0) {
                        drawRect(
                            color = PitchStripe,
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(w, stripeH)
                        )
                    }
                }

                // Subtle team zone glows
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(NeonBlue.copy(alpha = 0.14f), Color.Transparent)
                    ),
                    size = Size(w, h / 2f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ChampGold.copy(alpha = 0.14f)),
                        startY = h / 2f,
                        endY = h
                    ),
                    topLeft = Offset(0f, h / 2f),
                    size = Size(w, h / 2f)
                )

                val stroke = Stroke(width = 2.dp.toPx())
                val margin = 14.dp.toPx()
                // Outer pitch border
                drawRoundRect(
                    color = PitchLine,
                    topLeft = Offset(margin, margin),
                    size = Size(w - margin * 2, h - margin * 2),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = stroke
                )
                // Halfway line
                drawLine(
                    color = PitchLine,
                    start = Offset(margin, h / 2f),
                    end = Offset(w - margin, h / 2f),
                    strokeWidth = 2.dp.toPx()
                )
                // Center circle
                drawCircle(
                    color = PitchLine,
                    radius = 38.dp.toPx(),
                    center = Offset(w / 2f, h / 2f),
                    style = stroke
                )
                drawCircle(
                    color = PitchLine,
                    radius = 4.dp.toPx(),
                    center = Offset(w / 2f, h / 2f)
                )
                // Top & bottom penalty boxes
                val boxW = w * 0.44f
                val boxH = 52.dp.toPx()
                drawRect(
                    color = PitchLine,
                    topLeft = Offset((w - boxW) / 2f, margin),
                    size = Size(boxW, boxH),
                    style = stroke
                )
                drawRect(
                    color = PitchLine,
                    topLeft = Offset((w - boxW) / 2f, h - margin - boxH),
                    size = Size(boxW, boxH),
                    style = stroke
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Half: Blue Team
                PitchTeamHalf(
                    label = "الفريق الأزرق",
                    players = blueTeam,
                    accent = NeonBlue,
                    reversed = false
                )

                // Bottom Half: Gold Team
                PitchTeamHalf(
                    label = "الفريق الذهبي",
                    players = goldTeam,
                    accent = ChampGold,
                    reversed = true
                )
            }
        }
    }
}

@Composable
private fun PitchTeamHalf(
    label: String,
    players: List<MatchPlayer>,
    accent: Color,
    reversed: Boolean
) {
    val rows = remember(players, reversed) {
        val chunked = players.chunked(3)
        if (reversed) chunked.reversed() else chunked
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        if (!reversed) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            )
        }
        rows.forEach { rowPlayers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowPlayers.forEach { p ->
                    PitchPlayerToken(player = p, accent = accent)
                }
            }
        }
        if (reversed) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun PitchPlayerToken(player: MatchPlayer, accent: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(84.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(ArenaSurface.copy(alpha = 0.92f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.jerseyNumber.toString(),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = player.name.substringBefore(" "),
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.52f))
                .padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun TeamRosterColumn(
    title: String,
    players: List<MatchPlayer>,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.35f),
        containerColor = container.copy(alpha = 0.4f)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accent
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (players.isEmpty()) {
            Text("لا يوجد لاعبين", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        } else {
            players.forEach { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "#${p.jerseyNumber}",
                        fontFamily = BrandFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = accent,
                        modifier = Modifier.width(24.dp)
                    )
                    Text(
                        text = p.name.substringBefore(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = p.resolvedPosition.shortAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PastMatchHistoryCard(
    pastMatch: PastMatch,
    onVoteMvp: (String) -> Unit
) {
    GlassCard(borderColor = ArenaBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = pastMatch.dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            ArenaStatusPill(
                label = "نهائية",
                color = StatusConfirmed,
                backgroundColor = ArenaSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scoreboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ArenaSurfaceVariant.copy(alpha = 0.65f))
                .padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.team_blue), style = MaterialTheme.typography.labelMedium, color = NeonBlue)
                Text(
                    text = pastMatch.blueScore.toString(),
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = TextPrimary
                )
            }
            Text("—", style = MaterialTheme.typography.titleLarge, color = TextMuted)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.team_gold), style = MaterialTheme.typography.labelMedium, color = ChampGold)
                Text(
                    text = pastMatch.goldScore.toString(),
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Top Scorer & MVP highlight row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = NeonBlueContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.SportsSoccer, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                    Column {
                        Text(stringResource(R.string.top_scorer), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${pastMatch.topScorer} (${pastMatch.topScorerGoals})", style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = ChampGoldContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ChampGold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ChampGold, modifier = Modifier.size(18.dp))
                    Column {
                        Text(stringResource(R.string.mvp_title), style = MaterialTheme.typography.labelSmall, color = ChampGold)
                        Text(pastMatch.mvpName, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "صوّت لرجل المباراة:",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pastMatch.mvpCandidates.forEach { candidate ->
                val votes = pastMatch.mvpVotes[candidate] ?: 0L
                val isSelected = pastMatch.userVotedMvp == candidate
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onVoteMvp(candidate) }
                        .testTag("mvp_vote_${pastMatch.id}_$candidate"),
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) ChampGoldContainer else ArenaSurfaceVariant,
                    border = BorderStroke(1.dp, if (isSelected) ChampGold else ArenaBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isSelected) "👑 $candidate" else candidate.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) ChampGold else TextPrimary
                        )
                        Text(
                            text = votes.toString(),
                            fontFamily = BrandFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) ChampGold else TextSecondary
                        )
                    }
                }
            }
        }
    }
}
