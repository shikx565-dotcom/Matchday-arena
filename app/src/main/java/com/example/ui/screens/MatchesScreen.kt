package com.example.ui.screens

import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArenaMatch
import com.example.data.ArenaSeedData
import com.example.data.MatchPlayer
import com.example.data.MatchStatus
import com.example.data.UserProfile
import com.example.ui.components.ArenaStatusPill
import com.example.ui.components.BrandTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.JerseyBadge
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.components.positionColor
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.ChampGold
import com.example.ui.theme.ChampGoldContainer
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusConfirmedBg
import com.example.ui.theme.StatusFull
import com.example.ui.theme.StatusFullBg
import com.example.ui.theme.StatusWaitlist
import com.example.ui.theme.StatusWaitlistBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun MatchesScreen(
    matches: List<ArenaMatch>,
    selectedMatchId: String?,
    profile: UserProfile?,
    isBusy: Boolean,
    onSelectMatch: (String) -> Unit,
    onToggleBooking: (ArenaMatch) -> Unit,
    onRemoveAndPromote: (ArenaMatch, String) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onSetBookingOpen: (String, Boolean) -> Unit = { _, _ -> },
    onSaveMatch: (
        existingId: String?,
        title: String,
        pitchName: String,
        locationUrl: String,
        dayLabel: String,
        timeLabel: String,
        price: Long,
        capacity: Long,
        recurring: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val activeMatch = matches.firstOrNull { it.id == selectedMatchId } ?: matches.firstOrNull()
    var rosterTab by remember { mutableIntStateOf(0) } // 0 confirmed, 1 waitlist
    var editingMatch by remember { mutableStateOf<ArenaMatch?>(null) }
    var showMatchSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        BrandTopBar(
            screenTitleAr = stringResource(R.string.tab_matches),
            trailing = {
                IconButton(
                    onClick = {
                        editingMatch = null
                        showMatchSheet = true
                    },
                    modifier = Modifier.testTag("create_match_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonBlueContainer)
                            .border(1.dp, NeonBlue.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.create_match),
                            tint = NeonBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        if (activeMatch == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("جاري تحضير جدول الماتشات...", color = TextSecondary)
            }
        } else {
            val myName = profile?.nickname?.trim().orEmpty()
            val confirmed = activeMatch.confirmedList
            val waitlist = activeMatch.waitlistList
            val isInConfirmed = confirmed.any { it.name == myName || it.tag == "أنت" }
            val isInWaitlist = waitlist.any { it.name == myName || it.tag == "أنت" }
            val isFull = activeMatch.takenSeats.toLong() >= activeMatch.capacity || !activeMatch.bookingOpen

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Match selector strip when multiple matches exist
                if (matches.size > 1) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matches, key = { it.id }) { m ->
                                val selected = m.id == activeMatch.id
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSelectMatch(m.id) }
                                        .testTag("match_chip_${m.id}"),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) {
                                        if (m.recurring) ChampGoldContainer else NeonBlueContainer
                                    } else ArenaSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) (if (m.recurring) ChampGold else NeonBlue) else ArenaBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (m.recurring) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "ماتش ثابت",
                                                tint = ChampGold,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = m.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Featured Hero Match Card
                item {
                    HeroMatchCard(
                        match = activeMatch,
                        confirmedCount = activeMatch.takenSeats,
                        isInConfirmed = isInConfirmed,
                        isInWaitlist = isInWaitlist,
                        isFull = isFull,
                        isBusy = isBusy,
                        onBookClick = { onToggleBooking(activeMatch) },
                        onOpenMaps = {
                            val url = activeMatch.locationUrl.ifBlank { ArenaSeedData.PITCH_MAPS_URL }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                        onEditMatch = {
                            editingMatch = activeMatch
                            showMatchSheet = true
                        },
                        onSetBookingOpen = { open -> onSetBookingOpen(activeMatch.id, open) },
                        onDeleteMatch = { onDeleteMatch(activeMatch.id) }
                    )
                }

                // Split Toggle: Confirmed vs Waitlist
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ArenaSurface)
                            .border(1.dp, ArenaBorder, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RosterTabButton(
                            label = "${stringResource(R.string.confirmed_players)} (${confirmed.size})",
                            selected = rosterTab == 0,
                            activeColor = StatusConfirmed,
                            activeBg = StatusConfirmedBg,
                            onClick = { rosterTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("roster_tab_confirmed")
                        )
                        RosterTabButton(
                            label = "${stringResource(R.string.waitlist_players)} (${waitlist.size})",
                            selected = rosterTab == 1,
                            activeColor = StatusWaitlist,
                            activeBg = StatusWaitlistBg,
                            onClick = { rosterTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("roster_tab_waitlist")
                        )
                    }
                }

                if (rosterTab == 0) {
                    if (confirmed.isEmpty()) {
                        item {
                            GlassCard {
                                Text(
                                    text = "لسه مفيش لاعيبة حاجزين.. كن أول واحد يضغط احجز مكانك الآن!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        itemsIndexed(confirmed, key = { idx, p -> "c_${idx}_${p.name}" }) { idx, player ->
                            val isMe = player.name == myName || player.tag == "أنت"
                            PlayerRowCard(
                                rank = idx + 1,
                                player = player,
                                isMe = isMe,
                                isWaitlist = false,
                                onOrganizerRemove = if (!isMe && waitlist.isNotEmpty()) {
                                    { onRemoveAndPromote(activeMatch, player.name) }
                                } else null
                            )
                        }
                    }
                } else {
                    if (waitlist.isEmpty()) {
                        item {
                            GlassCard(borderColor = StatusWaitlist.copy(alpha = 0.25f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.HourglassTop,
                                        contentDescription = "الاحتياط فارغ",
                                        tint = StatusWaitlist,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "قائمة الاحتياط فاضية حالياً. لو حد من الأساسيين لغى، أول واحد هنا بيتصعد تلقائياً!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusWaitlistBg,
                                border = BorderStroke(1.dp, StatusWaitlist.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "الترقية التلقائية مفعّلة: بمجرد اعتذار أي لاعب أساسي بيتصعد أول اسم هنا فوراً ⚡",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusWaitlist,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        itemsIndexed(waitlist, key = { idx, p -> "w_${idx}_${p.name}" }) { idx, player ->
                            PlayerRowCard(
                                rank = idx + 1,
                                player = player,
                                isMe = player.name == myName || player.tag == "أنت",
                                isWaitlist = true,
                                onOrganizerRemove = null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMatchSheet) {
        MatchEditorBottomSheet(
            initial = editingMatch,
            isBusy = isBusy,
            onSave = { title, pitch, url, day, time, price, cap, recurring ->
                onSaveMatch(editingMatch?.id, title, pitch, url, day, time, price, cap, recurring) {
                    showMatchSheet = false
                }
            },
            onDismiss = { showMatchSheet = false }
        )
    }
}

@Composable
private fun HeroMatchCard(
    match: ArenaMatch,
    confirmedCount: Int,
    isInConfirmed: Boolean,
    isInWaitlist: Boolean,
    isFull: Boolean,
    isBusy: Boolean,
    onBookClick: () -> Unit,
    onOpenMaps: () -> Unit,
    onEditMatch: () -> Unit,
    onSetBookingOpen: (Boolean) -> Unit,
    onDeleteMatch: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = (confirmedCount.toFloat() / match.capacity.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f),
        label = "match_progress"
    )
    val accent = if (match.recurring) ChampGold else NeonBlue
    val isOwner = match.createdBy.isNotEmpty() &&
        match.createdBy == FirebaseAuth.getInstance().currentUser?.uid
    var showDeleteConfirm by remember { mutableStateOf(false) }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف الماتش؟") },
            text = { Text("هيتمسح الماتش وكل الحجوزات اللي فيه، ومش هينفع ترجعه.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteMatch()
                }) { Text("حذف", color = StatusFull) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = ArenaSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        tonalElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Stadium Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
            ) {
                val preview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_arena_hero_1798305818537)
                } else null
                AsyncImage(
                    model = R.drawable.img_arena_hero_1798305818537,
                    contentDescription = "صورة ملعب MatchDay Arena ليلاً",
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ArenaBackground.copy(alpha = 0.25f),
                                    ArenaSurface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArenaStatusPill(
                        label = if (match.recurring) "★ ماتش ثابت • ${match.dayLabel}" else match.dayLabel,
                        color = if (match.recurring) ChampGold else NeonBlue,
                        backgroundColor = if (match.recurring) ChampGoldContainer.copy(alpha = 0.9f) else NeonBlueContainer.copy(alpha = 0.9f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val (statusText, statusColor, statusBg) = when {
                            isFull -> Triple("مكتمل (احتياط)", StatusFull, StatusFullBg)
                            else -> Triple("متاح للحجز", StatusConfirmed, StatusConfirmedBg)
                        }
                        ArenaStatusPill(label = statusText, color = statusColor, backgroundColor = statusBg.copy(alpha = 0.92f))
                        if (isOwner) IconButton(
                            onClick = onEditMatch,
                            modifier = Modifier.testTag("edit_match_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(ArenaBackground.copy(alpha = 0.72f))
                                    .border(1.dp, ArenaBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit_match),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = match.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = match.pitchName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Countdown Timer
                LiveCountdownRow(targetEpochMs = match.kickoffEpochMs)

                // Time & Price Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoMiniChip(
                        icon = Icons.Rounded.Schedule,
                        label = match.timeLabel,
                        tint = NeonBlue,
                        modifier = Modifier.weight(1.3f)
                    )
                    InfoMiniChip(
                        icon = Icons.Rounded.Payments,
                        label = "${match.pricePerPlayer} ج.م / لاعب",
                        tint = ChampGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Capacity progress bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نسبة اكتمال الحجز",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = if (match.bookingOpen) "فاضل ${match.seatsLeft} من ${match.capacity}" else "الحجز مقفول",
                            fontFamily = BrandFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isFull) StatusWaitlist else NeonBlue
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ArenaSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isFull) listOf(StatusWaitlist, StatusFull)
                                        else listOf(NeonBlue, StatusConfirmed)
                                    )
                                )
                        )
                    }
                }

                if (isOwner) {
                    TextButton(
                        onClick = { onSetBookingOpen(!match.bookingOpen) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (match.bookingOpen) "قفل الحجز" else "فتح الحجز", color = NeonBlue)
                    }
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_match_button")
                    ) {
                        Text("حذف الماتش", color = StatusFull)
                    }
                }

                // Primary CTA & Maps location button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val (ctaText, ctaBg, ctaFg) = when {
                        isInConfirmed -> Triple(stringResource(R.string.cancel_booking), StatusFullBg, StatusFull)
                        isInWaitlist -> Triple(stringResource(R.string.leave_waitlist), StatusWaitlistBg, StatusWaitlist)
                        isFull -> Triple(stringResource(R.string.join_waitlist), StatusWaitlist, Color(0xFF1A1100))
                        else -> Triple(stringResource(R.string.book_now), NeonBlue, OnNeonBlue)
                    }
                    Button(
                        onClick = onBookClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.6f)
                            .height(52.dp)
                            .testTag("book_spot_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaBg,
                            contentColor = ctaFg
                        ),
                        border = if (isInConfirmed || isInWaitlist) BorderStroke(1.dp, ctaFg.copy(alpha = 0.6f)) else null
                    ) {
                        Icon(
                            imageVector = if (isInConfirmed) Icons.Rounded.Close else Icons.Rounded.CheckCircle,
                            contentDescription = ctaText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(ctaText, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onOpenMaps,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("open_maps_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ArenaBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = stringResource(R.string.pitch_location),
                            tint = ChampGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الموقع", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCountdownRow(targetEpochMs: Long) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(targetEpochMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remaining = (targetEpochMs - nowMs).coerceAtLeast(0L)
    val totalSec = remaining / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArenaBackground.copy(alpha = 0.72f))
            .border(1.dp, ArenaBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CountdownBox(value = "%02d".format(days), label = "يوم")
        CountdownSep()
        CountdownBox(value = "%02d".format(hours), label = "ساعة")
        CountdownSep()
        CountdownBox(value = "%02d".format(minutes), label = "دقيقة")
        CountdownSep()
        CountdownBox(value = "%02d".format(seconds), label = "ثانية", highlight = true)
    }
}

@Composable
private fun CountdownBox(value: String, label: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = if (highlight) NeonBlue else TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun CountdownSep() {
    Text(
        text = ":",
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = ChampGold
    )
}

@Composable
private fun InfoMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, ArenaBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun RosterTabButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) activeBg else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, activeColor.copy(alpha = 0.5f)) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) activeColor else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayerRowCard(
    rank: Int,
    player: MatchPlayer,
    isMe: Boolean,
    isWaitlist: Boolean,
    onOrganizerRemove: (() -> Unit)?
) {
    val posColor = positionColor(player.resolvedPosition)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isMe) NeonBlueContainer.copy(alpha = 0.55f) else ArenaSurface,
        border = BorderStroke(
            1.dp,
            when {
                isMe -> NeonBlue.copy(alpha = 0.6f)
                isWaitlist -> StatusWaitlist.copy(alpha = 0.3f)
                else -> ArenaBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$rank",
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TextMuted,
                modifier = Modifier.width(22.dp)
            )
            JerseyBadge(number = player.jerseyNumber, accent = posColor, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (player.tag.isNotBlank()) {
                        ArenaStatusPill(
                            label = player.tag,
                            color = if (player.tag == "المنظم" || player.tag == "هداف") ChampGold else NeonBlue,
                            backgroundColor = if (player.tag == "المنظم" || player.tag == "هداف") ChampGoldContainer else NeonBlueContainer
                        )
                    }
                }
                Text(
                    text = player.resolvedPosition.labelAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = posColor
                )
            }
            if (onOrganizerRemove != null) {
                IconButton(
                    onClick = onOrganizerRemove,
                    modifier = Modifier.testTag("promote_waitlist_trigger")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "اعتذار لاعب وترقية الاحتياط",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchEditorBottomSheet(
    initial: ArenaMatch?,
    isBusy: Boolean,
    onSave: (String, String, String, String, String, Long, Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title ?: "ماتش جديد") }
    var pitchName by remember { mutableStateOf(initial?.pitchName ?: "ملعب MatchDay Arena") }
    var locationUrl by remember { mutableStateOf(initial?.locationUrl ?: ArenaSeedData.PITCH_MAPS_URL) }
    var dayLabel by remember { mutableStateOf(initial?.dayLabel ?: "السبت القادم") }
    var timeLabel by remember { mutableStateOf(initial?.timeLabel ?: "2:00 ص – 4:00 ص") }
    var priceText by remember { mutableStateOf((initial?.pricePerPlayer ?: 120L).toString()) }
    var capacityText by remember { mutableStateOf((initial?.capacity ?: 14L).toString()) }
    var recurring by remember { mutableStateOf(initial?.recurring ?: false) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ChampGold)
                Text(
                    text = if (initial == null) stringResource(R.string.create_match) else stringResource(R.string.edit_match),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الماتش") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = arenaTextFieldColors())
            OutlinedTextField(value = pitchName, onValueChange = { pitchName = it }, label = { Text("اسم الملعب") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = arenaTextFieldColors())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dayLabel, onValueChange = { dayLabel = it }, label = { Text("اليوم") }, singleLine = true, modifier = Modifier.weight(1f), colors = arenaTextFieldColors())
                OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("الميعاد") }, singleLine = true, modifier = Modifier.weight(1.2f), colors = arenaTextFieldColors())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit) }, label = { Text("السعر (ج.م)") }, singleLine = true, modifier = Modifier.weight(1f), colors = arenaTextFieldColors())
                OutlinedTextField(value = capacityText, onValueChange = { capacityText = it.filter(Char::isDigit) }, label = { Text("العدد الأقصى") }, singleLine = true, modifier = Modifier.weight(1f), colors = arenaTextFieldColors())
            }
            OutlinedTextField(value = locationUrl, onValueChange = { locationUrl = it }, label = { Text("رابط الخريطة") }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = arenaTextFieldColors())

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ماتش ثابت أسبوعياً", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Switch(
                    checked = recurring,
                    onCheckedChange = { recurring = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = ChampGold, checkedTrackColor = ChampGoldContainer)
                )
            }

            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 120L
                    val cap = capacityText.toLongOrNull() ?: 14L
                    onSave(title, pitchName, locationUrl, dayLabel, timeLabel, price, cap, recurring)
                },
                enabled = !isBusy && title.isNotBlank() && pitchName.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_match_sheet_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue)
            ) {
                Text(stringResource(R.string.save_changes), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
