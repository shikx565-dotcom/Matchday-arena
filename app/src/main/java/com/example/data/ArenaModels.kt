package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlayerPosition(val code: String, val labelAr: String, val shortAr: String) {
    GK("GK", "حارس مرمى", "حارس"),
    DEF("DEF", "مدافع", "دفاع"),
    MID("MID", "خط وسط", "وسط"),
    FWD("FWD", "مهاجم", "هجوم");

    companion object {
        fun fromCode(raw: String?): PlayerPosition =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: MID
    }
}

enum class MatchStatus(val code: String, val labelAr: String) {
    OPEN("OPEN", "مفتوح للحجز"),
    FULL("FULL", "مكتمل"),
    CANCELED("CANCELED", "ملغي"),
    COMPLETED("COMPLETED", "منتهي");

    companion object {
        fun fromCode(raw: String?): MatchStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val phone: String = "",
    val email: String = "",
    val position: String = PlayerPosition.MID.code,
    val jerseyNumber: Long = 10L,
    val matchesPlayed: Long = 0L,
    val goals: Long = 0L,
    val mvpAwards: Long = 0L,
    val attendanceRate: Long = 0L,
    val reminderTwoHours: Boolean = true,
    val newMatchAlert: Boolean = true,
    val waitlistPromoAlert: Boolean = true,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedPosition: PlayerPosition
        get() = PlayerPosition.fromCode(position)
}

@Keep
@IgnoreExtraProperties
data class MatchPlayer(
    val name: String = "",
    val position: String = PlayerPosition.MID.code,
    val jerseyNumber: Long = 10L,
    val tag: String = ""
) {
    val resolvedPosition: PlayerPosition
        get() = PlayerPosition.fromCode(position)

    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "position" to position,
        "jerseyNumber" to jerseyNumber,
        "tag" to tag
    )
}

@Keep
@IgnoreExtraProperties
data class ArenaMatch(
    @DocumentId val id: String = "",
    val title: String = "",
    val pitchName: String = "",
    val locationUrl: String = "",
    val dayLabel: String = "",
    val timeLabel: String = "",
    val kickoffEpochMs: Long = 0L,
    val pricePerPlayer: Long = 120L,
    val capacity: Long = 14L,
    val recurring: Boolean = false,
    val status: String = MatchStatus.OPEN.code,
    val confirmedPlayers: List<Map<String, Any>> = emptyList(),
    val waitlistPlayers: List<Map<String, Any>> = emptyList(),
    val blueTeamNames: List<String> = emptyList(),
    val goldTeamNames: List<String> = emptyList(),
    val autoBalanced: Boolean = true,
    val createdBy: String = "",
    val bookingOpen: Boolean = true,
    val tickets: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: MatchStatus
        get() = MatchStatus.fromCode(status)

    val confirmedList: List<MatchPlayer>
        get() = confirmedPlayers.mapNotNull { it.toMatchPlayerOrNull() }

    val waitlistList: List<MatchPlayer>
        get() = waitlistPlayers.mapNotNull { it.toMatchPlayerOrNull() }

    /** Team bookings made by groups. */
    val ticketList: List<MatchTicket>
        get() = tickets.mapNotNull { it.toMatchTicketOrNull() }

    val ticketSeats: Int
        get() = ticketList.sumOf { it.seats }

    /** Spots taken by individual players plus team bookings. */
    val takenSeats: Int
        get() = confirmedPlayers.size + ticketSeats

    val seatsLeft: Int
        get() = (capacity.toInt() - takenSeats).coerceAtLeast(0)
}

/** A team booking a group admin made for a match. */
data class MatchTicket(
    val id: String,
    val groupId: String,
    val groupName: String,
    val seats: Int,
    val contactPhone: String,
    val visibility: String,
    val ownerUid: String
)

private fun Map<String, Any>.toMatchTicketOrNull(): MatchTicket? {
    val id = this["id"] as? String ?: return null
    return MatchTicket(
        id = id,
        groupId = (this["groupId"] as? String).orEmpty(),
        groupName = (this["groupName"] as? String).orEmpty(),
        seats = ((this["seats"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
        contactPhone = (this["contactPhone"] as? String).orEmpty(),
        visibility = (this["visibility"] as? String) ?: "private",
        ownerUid = (this["ownerUid"] as? String).orEmpty()
    )
}

private fun Map<String, Any>.toMatchPlayerOrNull(): MatchPlayer? {
    val name = (this["name"] as? String)?.trim().orEmpty()
    if (name.isEmpty()) return null
    val position = (this["position"] as? String) ?: PlayerPosition.MID.code
    val jersey = (this["jerseyNumber"] as? Number)?.toLong() ?: 10L
    val tag = (this["tag"] as? String).orEmpty()
    return MatchPlayer(
        name = name,
        position = position,
        jerseyNumber = jersey.coerceIn(1L, 99L),
        tag = tag
    )
}

@Keep
@IgnoreExtraProperties
data class PastMatch(
    @DocumentId val id: String = "",
    val dateLabel: String = "",
    val blueScore: Long = 0L,
    val goldScore: Long = 0L,
    val topScorer: String = "",
    val topScorerGoals: Long = 0L,
    val mvpName: String = "",
    val mvpCandidates: List<String> = emptyList(),
    val mvpVotes: Map<String, Long> = emptyMap(),
    val userVotedMvp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderName: String = "",
    val senderTag: String = "",
    val text: String = "",
    val timeLabel: String = "",
    val pinned: Boolean = false,
    val fromMe: Boolean = false,
    val reactions: Map<String, Long> = emptyMap(),
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArenaPoll(
    @DocumentId val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val votes: Map<String, Long> = emptyMap(),
    val selectedOptionIndex: Long = -1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalVotes: Long
        get() = votes.values.sum()
}
