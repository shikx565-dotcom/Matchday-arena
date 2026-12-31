package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PageBanner
import com.example.data.ArenaPoll
import com.example.data.ChatMessage
import com.example.ui.components.ArenaStatusPill
import com.example.ui.components.BrandTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BrandFontFamily
import com.example.ui.theme.ChampGold
import com.example.ui.theme.ChampGoldContainer
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueContainer
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val QUICK_EMOJIS = listOf("🔥", "⚽", "😂", "👑")

@Composable
fun HangoutScreen(
    messages: List<ChatMessage>,
    polls: List<ArenaPoll>,
    onSendMessage: (String) -> Unit,
    onReact: (ChatMessage, String) -> Unit,
    onTogglePin: (ChatMessage) -> Unit,
    onVotePoll: (ArenaPoll, Int) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val pinnedMessage = remember(messages) { messages.firstOrNull { it.pinned } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        BrandTopBar(
            screenTitleAr = stringResource(R.string.tab_hangout),
            subtitle = "دردشة الشلة والتصويتات"
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                PageBanner(imageRes = R.drawable.page_chat, title = "اللمة 💬", subtitle = "شات الشلة والتصويتات")
            }
            // Pinned Organizer Announcement
            if (pinnedMessage != null) {
                item(key = "pinned_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ChampGoldContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ChampGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "رسالة مثبتة",
                                tint = ChampGold,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إعلان مثبت • ${pinnedMessage.senderName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampGold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pinnedMessage.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Quick Poll Widgets
            items(polls, key = { it.id }) { poll ->
                PollWidgetCard(
                    poll = poll,
                    onVote = { idx -> onVotePoll(poll, idx) }
                )
            }

            // Chat Feed Divider
            item {
                Text(
                    text = "ساحة الدردشة (${messages.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageCard(
                    message = msg,
                    onReact = { emoji -> onReact(msg, emoji) },
                    onTogglePin = { onTogglePin(msg) }
                )
            }
        }

        // Bottom Message Composer
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ArenaSurface,
            border = BorderStroke(1.dp, ArenaBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(500) },
                    placeholder = { Text("اكتب رسالة للشلة...", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    colors = arenaTextFieldColors()
                )
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable(enabled = draft.isNotBlank()) {
                            onSendMessage(draft)
                            draft = ""
                        }
                        .testTag("send_message_button"),
                    shape = CircleShape,
                    color = if (draft.isNotBlank()) NeonBlue else ArenaSurfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.send_message),
                            tint = if (draft.isNotBlank()) OnNeonBlue else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PollWidgetCard(
    poll: ArenaPoll,
    onVote: (Int) -> Unit
) {
    val total = poll.totalVotes.coerceAtLeast(1L)
    GlassCard(borderColor = NeonBlue.copy(alpha = 0.3f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.HowToVote, contentDescription = "تصويت سريع", tint = NeonBlue, modifier = Modifier.size(18.dp))
                Text(
                    text = "تصويت سريع",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonBlue
                )
            }
            Text(
                text = "${poll.totalVotes} صوت",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = poll.question,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        poll.options.forEachIndexed { idx, option ->
            val votes = poll.votes[idx.toString()] ?: 0L
            val fraction = (votes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val pct = (fraction * 100f).toInt()
            val animatedFrac by animateFloatAsState(
                targetValue = fraction,
                animationSpec = spring(dampingRatio = 0.85f),
                label = "poll_bar_$idx"
            )
            val isSelected = poll.selectedOptionIndex == idx.toLong()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceVariant)
                    .clickable { onVote(idx) }
                    .testTag("poll_${poll.id}_opt_$idx")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFrac)
                        .height(48.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isSelected) listOf(NeonBlue.copy(alpha = 0.45f), NeonBlue.copy(alpha = 0.18f))
                                else listOf(Color(0xFF283548), Color(0xFF1E293B))
                            )
                        )
                )
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isSelected) NeonBlue else ArenaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isSelected) "✓ $option" else option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) NeonBlue else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = "$pct%",
                            fontFamily = BrandFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSelected) NeonBlue else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    message: ChatMessage,
    onReact: (String) -> Unit,
    onTogglePin: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (message.fromMe) NeonBlueContainer.copy(alpha = 0.65f) else ArenaSurface,
        border = BorderStroke(
            1.dp,
            when {
                message.pinned -> ChampGold.copy(alpha = 0.5f)
                message.fromMe -> NeonBlue.copy(alpha = 0.45f)
                else -> ArenaBorder
            }
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (message.fromMe) NeonBlue else TextPrimary
                    )
                    if (message.senderTag.isNotBlank()) {
                        ArenaStatusPill(
                            label = message.senderTag,
                            color = if (message.senderTag == "المنظم") ChampGold else NeonBlue,
                            backgroundColor = if (message.senderTag == "المنظم") ChampGoldContainer else NeonBlueContainer
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("pin_msg_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "تثبيت الرسالة",
                            tint = if (message.pinned) ChampGold else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick emoji reactions
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_EMOJIS.forEach { emoji ->
                    val count = message.reactions[emoji] ?: 0L
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onReact(emoji) }
                            .testTag("react_${message.id}_$emoji"),
                        shape = RoundedCornerShape(50),
                        color = if (count > 0L) ArenaSurfaceVariant else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (count > 0L) NeonBlue.copy(alpha = 0.35f) else ArenaBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(emoji, fontSize = 14.sp)
                            if (count > 0L) {
                                Text(
                                    text = count.toString(),
                                    fontFamily = BrandFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
