package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PageBanner
import com.example.data.PlayerPosition
import com.example.data.UserProfile
import com.example.ui.components.ArenaStatusPill
import com.example.ui.components.BrandTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.JerseyBadge
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.components.positionColor
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.ChampGold
import com.example.ui.theme.ChampGoldContainer
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusFull
import com.example.ui.theme.StatusFullBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isBusy: Boolean,
    onSaveProfile: (String, String, PlayerPosition, Long) -> Unit,
    onUpdatePrefs: (Boolean, Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var nickname by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var position by remember { mutableStateOf(PlayerPosition.MID) }
    var jerseyNumber by remember { mutableLongStateOf(10L) }

    LaunchedEffect(profile?.userId, profile?.updatedAt) {
        if (profile != null) {
            nickname = profile.nickname
            phone = profile.phone
            position = profile.resolvedPosition
            jerseyNumber = profile.jerseyNumber
        }
    }

    val reminder2h = profile?.reminderTwoHours ?: true
    val newMatchAlert = profile?.newMatchAlert ?: true
    val waitlistPromo = profile?.waitlistPromoAlert ?: true

    Column(modifier = Modifier.fillMaxSize()) {
        BrandTopBar(
            screenTitleAr = stringResource(R.string.tab_profile),
            subtitle = profile?.email?.ifEmpty { "MatchDay Arena" } ?: "MatchDay Arena"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {
                PageBanner(imageRes = R.drawable.page_profile, title = "حسابي 👤", subtitle = "بياناتك وإحصائياتك وإعداداتك")
            }
            // Hero Player Card
            item {
                val posAccent = positionColor(position)
                GlassCard(borderColor = posAccent.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        JerseyBadge(number = jerseyNumber, accent = posAccent, size = 64.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = nickname.ifBlank { "كابتن جديد" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArenaStatusPill(
                                    label = position.labelAr,
                                    color = posAccent,
                                    backgroundColor = ArenaSurfaceVariant
                                )
                                if (phone.isNotBlank()) {
                                    ArenaStatusPill(
                                        label = phone,
                                        color = TextSecondary,
                                        backgroundColor = ArenaSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Personal Stats 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            icon = Icons.Rounded.SportsSoccer,
                            value = (profile?.matchesPlayed ?: 0L).toString(),
                            label = "مباراة ملعوبة",
                            accent = NeonBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            icon = Icons.Rounded.SportsScore,
                            value = (profile?.goals ?: 0L).toString(),
                            label = "أهداف مسجلة",
                            accent = StatusConfirmed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(
                            icon = Icons.Rounded.EmojiEvents,
                            value = (profile?.mvpAwards ?: 0L).toString(),
                            label = "رجل المباراة MVP",
                            accent = ChampGold,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            icon = Icons.Rounded.CheckCircle,
                            value = "${profile?.attendanceRate ?: 0L}%",
                            label = "نسبة الحضور",
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Editable Player Profile Form
            item {
                GlassCard {
                    Text(
                        text = "بيانات اللاعب",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it.take(40) },
                        label = { Text("الاسم أو اللقب") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_nickname_input"),
                        colors = arenaTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(20) },
                        label = { Text("رقم الموبايل") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input"),
                        colors = arenaTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("المركز المفضل", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerPosition.entries.forEach { pos ->
                            val selected = position == pos
                            val pColor = positionColor(pos)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { position = pos },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ArenaSurfaceVariant else Color.Transparent,
                                border = BorderStroke(1.dp, if (selected) pColor else ArenaBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = pos.shortAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) pColor else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("رقم التيشيرت", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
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
                            Text(
                                text = "#$jerseyNumber",
                                fontFamily = BrandFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = ChampGold
                            )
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

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveProfile(nickname, phone, position, jerseyNumber) },
                        enabled = !isBusy && nickname.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue)
                    ) {
                        Text(stringResource(R.string.save_changes), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Notification Preferences
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ChampGold, modifier = Modifier.size(20.dp))
                        Text(
                            text = "إعدادات التنبيهات",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    NotifToggleRow(
                        title = "تذكير قبل الماتش بساعتين",
                        subtitle = "رسالة تنبيه يوم السبت الساعة 12:00 ص",
                        checked = reminder2h,
                        onCheckedChange = { onUpdatePrefs(it, newMatchAlert, waitlistPromo) }
                    )
                    NotifToggleRow(
                        title = "تنبيه عند فتح ماتش جديد",
                        subtitle = "عشان تلحق تحجز مكانك قبل ما يكتمل",
                        checked = newMatchAlert,
                        onCheckedChange = { onUpdatePrefs(reminder2h, it, waitlistPromo) }
                    )
                    NotifToggleRow(
                        title = "إشعار الترقية من الاحتياط",
                        subtitle = "فوراً لو لاعب اعتذر وبقيت أساسي",
                        checked = waitlistPromo,
                        onCheckedChange = { onUpdatePrefs(reminder2h, newMatchAlert, it) }
                    )
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusFull.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StatusFullBg.copy(alpha = 0.4f),
                        contentColor = StatusFull
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.sign_out),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.labelLarge)
                }
            }

            // Creator & Copyright Footer
            item {
                GlassCard(
                    modifier = Modifier.testTag("creator_footer_card"),
                    borderColor = ChampGold.copy(alpha = 0.22f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.creator_credit_ar),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampGold.copy(alpha = 0.9f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.copyright_notice),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, borderColor = accent.copy(alpha = 0.3f)) {
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun NotifToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeonBlue,
                checkedTrackColor = NeonBlueContainer,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = ArenaSurfaceVariant
            )
        )
    }
}
