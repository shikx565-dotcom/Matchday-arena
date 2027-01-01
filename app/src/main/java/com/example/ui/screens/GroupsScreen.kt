package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.data.ArenaGroup
import com.example.data.ArenaMatch
import com.example.data.GroupMessage
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.OnNeonBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * فرقتي: list of the user's groups (create or join by code), and a private chat per group.
 * When [selectedGroup] is set, the chat for that group is shown.
 */
@Composable
fun GroupsScreen(
    groups: List<ArenaGroup>,
    selectedGroup: ArenaGroup?,
    groupMessages: List<GroupMessage>,
    currentUid: String,
    isBusy: Boolean,
    onCreateGroup: (String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSendGroupMessage: (String) -> Unit,
    matches: List<ArenaMatch> = emptyList(),
    onBookForGroup: (matchId: String, groupId: String, seats: Int, phone: String, visibility: String) -> Unit = { _, _, _, _, _ -> },
    onRemoveTicket: (matchId: String, ticketId: String) -> Unit = { _, _ -> }
) {
    if (selectedGroup != null) {
        GroupChat(
            group = selectedGroup,
            messages = groupMessages,
            currentUid = currentUid,
            isBusy = isBusy,
            onBack = { onSelectGroup(null) },
            onSend = onSendGroupMessage,
            matches = matches,
            onBookForGroup = onBookForGroup,
            onRemoveTicket = onRemoveTicket
        )
    } else {
        GroupList(
            groups = groups,
            isBusy = isBusy,
            onCreateGroup = onCreateGroup,
            onJoinGroup = onJoinGroup,
            onOpenGroup = { onSelectGroup(it) }
        )
    }
}

@Composable
private fun GroupList(
    groups: List<ArenaGroup>,
    isBusy: Boolean,
    onCreateGroup: (String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onOpenGroup: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "فرقتي 🤝",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "اعمل فرقة مع صحابك، واتفقوا على الماتشات في شات خاص",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Create a group
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ArenaSurface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("فرقة جديدة", fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("اسم الفرقة") }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onCreateGroup(newName)
                            newName = ""
                        },
                        enabled = !isBusy && newName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("اعمل الفرقة")
                    }
                }
            }
        }

        // Join by code
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ArenaSurface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("عندك كود؟ انضم لفرقة", fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(6) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("كود الفرقة (6 حروف)") }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            onJoinGroup(joinCode)
                            joinCode = ""
                        },
                        enabled = !isBusy && joinCode.length == 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("انضم")
                    }
                }
            }
        }

        // My groups
        item {
            Text("فرقك", fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        if (groups.isEmpty()) {
            item {
                Text("مفيش فرق لسه. اعمل واحدة أو اتضم بكود.", color = TextMuted)
            }
        }
        items(groups, key = { it.id }) { group ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                colors = CardDefaults.cardColors(containerColor = ArenaSurfaceVariant),
                shape = RoundedCornerShape(16.dp),
                onClick = { onOpenGroup(group.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.name, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "${group.memberUids.size} أعضاء • الكود: ${group.inviteCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupChat(
    group: ArenaGroup,
    messages: List<GroupMessage>,
    currentUid: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    matches: List<ArenaMatch>,
    onBookForGroup: (matchId: String, groupId: String, seats: Int, phone: String, visibility: String) -> Unit,
    onRemoveTicket: (matchId: String, ticketId: String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val isAdmin = group.adminUid == currentUid
    val groupTickets = matches.flatMap { m -> m.ticketList.filter { it.groupId == group.id }.map { m to it } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaBackground)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                Text("رجوع")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(group.name, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    "كود الانضمام: ${group.inviteCode} • ${group.memberUids.size} أعضاء",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (isAdmin) {
            TeamBookingPanel(
                group = group,
                matches = matches,
                isBusy = isBusy,
                onBookForGroup = onBookForGroup
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (groupTickets.isNotEmpty()) {
            Text("حجوزات الفرقة 🎟️", fontWeight = FontWeight.Bold, color = TextPrimary)
            groupTickets.forEach { (match, ticket) ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(match.title, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(
                                "${ticket.seats} مكان • ${if (ticket.visibility == "public") "عام" else "خاص"}" +
                                    if (isAdmin) " • ${ticket.contactPhone}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (isAdmin && ticket.ownerUid == currentUid) {
                            OutlinedButton(
                                onClick = { onRemoveTicket(match.id, ticket.id) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("إلغاء")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text("لسه مفيش رسايل. ابدأ الكلام مع الفرقة 👋", color = TextMuted)
                }
            }
            items(messages, key = { it.id }) { message ->
                val mine = message.senderUid == currentUid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (mine) Alignment.End else Alignment.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (mine) NeonBlue else ArenaSurface
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            if (!mine) {
                                Text(
                                    message.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                message.text,
                                color = if (mine) OnNeonBlue else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب رسالة للفرقة") },
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onSend(draft)
                    draft = ""
                },
                enabled = !isBusy && draft.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue)
            ) {
                Text("ابعت")
            }
        }
    }
}

@Composable
private fun TeamBookingPanel(
    group: ArenaGroup,
    matches: List<ArenaMatch>,
    isBusy: Boolean,
    onBookForGroup: (matchId: String, groupId: String, seats: Int, phone: String, visibility: String) -> Unit
) {
    val bookable = matches.filter { it.bookingOpen && it.seatsLeft > 0 }
    var selectedId by remember(bookable) { mutableStateOf(bookable.firstOrNull()?.id.orEmpty()) }
    var seatsText by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(false) }
    val selected = bookable.firstOrNull { it.id == selectedId }
    val seats = seatsText.toIntOrNull() ?: 0
    val canBook = !isBusy && selected != null && seats in 1..(selected?.seatsLeft ?: 0) && phone.trim().isNotEmpty()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("احجز ماتش للفرقة 🎟️", fontWeight = FontWeight.Bold, color = TextPrimary)
            if (bookable.isEmpty()) {
                Text("مفيش ماتشات مفتوحة للحجز دلوقتي", color = TextMuted)
                return@Column
            }
            Spacer(modifier = Modifier.height(8.dp))
            bookable.forEach { m ->
                val chosen = m.id == selectedId
                OutlinedButton(
                    onClick = { selectedId = m.id },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (chosen) NeonBlue else TextSecondary
                    )
                ) {
                    Text("${if (chosen) "✅ " else ""}${m.title} • فاضل ${m.seatsLeft} من ${m.capacity}")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = seatsText,
                onValueChange = { seatsText = it.filter { c -> c.isDigit() }.take(2) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("عدد الأماكن") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("رقم التليفون للتواصل") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { isPublic = false },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (!isPublic) NeonBlue else TextSecondary)
                ) { Text("خاص") }
                OutlinedButton(
                    onClick = { isPublic = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isPublic) NeonBlue else TextSecondary)
                ) { Text("عام") }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    selected?.let { onBookForGroup(it.id, group.id, seats, phone, if (isPublic) "public" else "private") }
                    seatsText = ""
                },
                enabled = canBook,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = OnNeonBlue),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("احجز للفرقة")
            }
        }
    }
}
