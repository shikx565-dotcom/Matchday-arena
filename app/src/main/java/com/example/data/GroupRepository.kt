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
}
