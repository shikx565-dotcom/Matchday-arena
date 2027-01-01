package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/** A group of friends. Members share a private chat and can book matches as a team. */
data class ArenaGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val adminUid: String = "",
    val adminName: String = "",
    val memberUids: List<String> = emptyList(),
    val members: List<GroupMember> = emptyList(),
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class GroupMember(
    val uid: String = "",
    val name: String = ""
)

data class GroupMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

private fun newInviteCode(): String =
    (1..6).map { CODE_CHARS.random() }.joinToString("")

class GroupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUser(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("يجب تسجيل الدخول أولاً.")
        return user.uid to (user.displayName ?: "كابتن")
    }

    /** Groups where the current user is a member, newest first. */
    fun observeMyGroups(userId: String): Flow<List<ArenaGroup>> =
        db.collection("groups")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ArenaGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> =
        db.collection("groups").document(groupId).collection("messages")
            .snapshots()
            .map { snap ->
                // Same ordering as the web app: sortOrder (ms timestamp), so both platforms match.
                snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }

    suspend fun createGroup(name: String): Result<String> {
        return try {
            val (uid, displayName) = requireUser()
            val cleanName = name.trim().take(40)
            require(cleanName.isNotEmpty()) { "اكتب اسم للفرقة" }
            val docRef = db.collection("groups").document()
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "adminUid" to uid,
                    "adminName" to displayName.take(80),
                    "memberUids" to listOf(uid),
                    "members" to listOf(mapOf("uid" to uid, "name" to displayName.take(80))),
                    "inviteCode" to newInviteCode(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Joins a group by its 6-character invite code. */
    suspend fun joinGroupByCode(code: String): Result<Unit> {
        return try {
            val (uid, displayName) = requireUser()
            val cleanCode = code.trim().uppercase()
            require(cleanCode.length == 6) { "كود الفرقة لازم يكون 6 حروف" }
            val snap = db.collection("groups")
                .whereEqualTo("inviteCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull() ?: throw IllegalArgumentException("الكود ده مش موجود")
            val group = doc.toObject(ArenaGroup::class.java)
            if (group != null && group.memberUids.contains(uid)) {
                return Result.success(Unit)
            }
            doc.reference.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "members" to FieldValue.arrayUnion(
                        mapOf("uid" to uid, "name" to displayName.take(80))
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(groupId: String, text: String): Result<Unit> {
        return try {
            val (uid, displayName) = requireUser()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "الرسالة فاضية" }
            db.collection("groups").document(groupId).collection("messages").document().set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to displayName.take(80),
                    "text" to cleanText,
                    "sortOrder" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Group admin books seats for their group on a match. */
    suspend fun bookForGroup(
        matchId: String,
        groupId: String,
        seats: Int,
        contactPhone: String,
        visibility: String
    ): Result<Unit> {
        return try {
            val (uid, _) = requireUser()
            require(seats >= 1) { "اختار عدد أماكن صحيح" }
            val phone = contactPhone.trim().take(30)
            require(phone.isNotEmpty()) { "اكتب رقم التليفون" }
            val vis = if (visibility == "public") "public" else "private"

            val groupRef = db.collection("groups").document(groupId)
            val matchRef = db.collection("matches").document(matchId)
            db.runTransaction<Unit> { tx ->
                val group = tx.get(groupRef).toObject(ArenaGroup::class.java)
                    ?: throw IllegalArgumentException("الفرقة مش موجودة")
                if (group.adminUid != uid) throw IllegalStateException("الحجز للفرقة للأدمن بس")
                val match = tx.get(matchRef).toObject(ArenaMatch::class.java)
                    ?: throw IllegalArgumentException("الماتش مش موجود")
                if (!match.bookingOpen) throw IllegalStateException("الحجز مقفول للماتش ده")
                if (seats > match.seatsLeft) {
                    throw IllegalStateException("المتاح ${match.seatsLeft} مكان بس")
                }
                val ticket = mapOf(
                    "id" to UUID.randomUUID().toString(),
                    "groupId" to groupId,
                    "groupName" to group.name,
                    "seats" to seats,
                    "contactPhone" to phone,
                    "visibility" to vis,
                    "ownerUid" to uid,
                    "createdAt" to System.currentTimeMillis()
                )
                tx.update(
                    matchRef,
                    mapOf(
                        "tickets" to match.tickets + ticket,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Group admin removes their team's booking from a match. */
    suspend fun removeTicket(matchId: String, ticketId: String): Result<Unit> {
        return try {
            val (uid, _) = requireUser()
            val matchRef = db.collection("matches").document(matchId)
            db.runTransaction<Unit> { tx ->
                val match = tx.get(matchRef).toObject(ArenaMatch::class.java)
                    ?: throw IllegalArgumentException("الماتش مش موجود")
                val target = match.ticketList.firstOrNull { it.id == ticketId } ?: return@runTransaction null
                if (target.ownerUid != uid) throw IllegalStateException("ده حجز فرقة تانية")
                val remaining = match.tickets.filter { (it["id"] as? String) != ticketId }
                tx.update(
                    matchRef,
                    mapOf(
                        "tickets" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Match creator closes or reopens the whole match booking. */
    suspend fun setBookingOpen(matchId: String, open: Boolean): Result<Unit> {
        return try {
            val (uid, _) = requireUser()
            val matchRef = db.collection("matches").document(matchId)
            val match = matchRef.get().await().toObject(ArenaMatch::class.java)
                ?: throw IllegalArgumentException("الماتش مش موجود")
            if (match.createdBy != uid) throw IllegalStateException("صاحب الماتش بس يقدر يقفل أو يفتح الحجز")
            matchRef.update(
                mapOf(
                    "bookingOpen" to open,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
