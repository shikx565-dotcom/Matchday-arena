package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerPosition
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.ChampGold
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ArenaBorder,
    containerColor: Color = ArenaSurface,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun BrandTopBar(
    screenTitleAr: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.ic_matchday_logo_1798305817643)
            } else null

            AsyncImage(
                model = R.drawable.ic_matchday_logo_1798305817643,
                contentDescription = "شعار MatchDay Arena",
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, NeonBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = screenTitleAr,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(StatusConfirmed)
                    )
                }
                Text(
                    text = subtitle ?: "MatchDay Arena",
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = NeonBlue,
                    letterSpacing = 0.4.sp
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun JerseyBadge(
    number: Long,
    accent: Color,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.32f), ArenaSurfaceVariant)
                )
            )
            .border(1.5.dp, accent, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (size >= 48.dp) 18.sp else 14.sp,
            color = TextPrimary
        )
    }
}

@Composable
fun ArenaStatusPill(
    label: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

private data class ArenaNavItem(
    val index: Int,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun ArenaBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = remember {
        listOf(
            ArenaNavItem(0, R.string.tab_matches, Icons.Rounded.SportsSoccer, Icons.Outlined.SportsSoccer, "nav_matches"),
            ArenaNavItem(1, R.string.tab_lineups, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_lineups"),
            ArenaNavItem(2, R.string.tab_hangout, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_hangout"),
            ArenaNavItem(3, R.string.tab_groups, Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_groups"),
            ArenaNavItem(4, R.string.tab_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ArenaSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, ArenaBorder),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = selectedTab == item.index
                val tint = if (isSelected) NeonBlue else TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) NeonBlueContainer else Color.Transparent)
                        .clickable { onSelectTab(item.index) }
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = stringResource(item.labelRes),
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(item.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickOnboardingSheet(
    initialNickname: String,
    initialPhone: String,
    isBusy: Boolean,
    onSubmit: (nickname: String, phone: String, position: PlayerPosition, jerseyNumber: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nickname by remember { mutableStateOf(initialNickname) }
    var phone by remember { mutableStateOf(initialPhone) }
    var position by remember { mutableStateOf(PlayerPosition.MID) }
    var jerseyNumber by remember { mutableLongStateOf(10L) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArenaSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "كمل بياناتك في الملعب ⚽",
                style = MaterialTheme.typography.headlineSmall,
                color = ChampGold
            )
            Text(
                text = "اختر لقبك، مركزك، ورقم تيشيرتك عشان تظهر بيهم في تشكيلة الماتش.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(40) },
                label = { Text("الاسم أو اللقب") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_nickname_input"),
                colors = arenaTextFieldColors()
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(20) },
                label = { Text("رقم الموبايل (اختياري للتواصل)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_phone_input"),
                colors = arenaTextFieldColors()
            )

            Text(
                text = "المركز المفضل",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerPosition.entries.forEach { pos ->
                    val selected = position == pos
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { position = pos },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) NeonBlueContainer else ArenaSurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) NeonBlue else ArenaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = pos.shortAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) NeonBlue else TextSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("رقم القميص", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { if (jerseyNumber > 1) jerseyNumber-- },
                        color = ArenaSurfaceVariant,
                        border = BorderStroke(1.dp, ArenaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("−", fontSize = 20.sp, color = TextPrimary)
                        }
                    }
                    JerseyBadge(number = jerseyNumber, accent = ChampGold, size = 46.dp)
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { if (jerseyNumber < 99) jerseyNumber++ },
                        color = ArenaSurfaceVariant,
                        border = BorderStroke(1.dp, ArenaBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("+", fontSize = 20.sp, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (nickname.isNotBlank()) {
                        onSubmit(nickname, phone, position, jerseyNumber)
                    }
                },
                enabled = !isBusy && nickname.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue)
            ) {
                Text("يلا نبدأ اللعب!", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun arenaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonBlue,
    unfocusedBorderColor = ArenaBorder,
    focusedLabelColor = NeonBlue,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = NeonBlue,
    focusedContainerColor = ArenaSurfaceVariant.copy(alpha = 0.55f),
    unfocusedContainerColor = ArenaSurfaceVariant.copy(alpha = 0.4f)
)

@Composable
fun positionColor(pos: PlayerPosition): Color = when (pos) {
    PlayerPosition.GK -> ChampGold
    PlayerPosition.DEF -> StatusConfirmed
    PlayerPosition.MID -> NeonBlue
    PlayerPosition.FWD -> Color(0xFFFF6B6B)
}

@Composable
fun PageBanner(
    imageRes: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Black
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE8DDBF)
            )
        }
    }
}
