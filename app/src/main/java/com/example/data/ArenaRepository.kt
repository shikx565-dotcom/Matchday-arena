package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ArenaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً قبل الوصول للبيانات.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeMatches(userId: String): Flow<List<ArenaMatch>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArenaMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<ArenaMatch> { it.recurring }.thenBy { it.kickoffEpochMs })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePastMatches(userId: String): Flow<List<PastMatch>> = flow {
        val path = "users/$userId/pastMatches"
        emitAll(
            db.collection("pastMatches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PastMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.id }
                        .reversed()
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            db.collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePolls(userId: String): Flow<List<ArenaPoll>> = flow {
        val path = "users/$userId/polls"
        emitAll(
            db.collection("polls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ArenaPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureSeeded(userId: String, displayName: String, email: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val profileRef = userDoc(uid)
            val profileSnap = profileRef.get().await()
            val batch = db.batch()
            var hasWrites = false

            if (!profileSnap.exists()) {
                batch.set(profileRef, ArenaSeedData.defaultProfilePayload(uid, displayName, email))
                hasWrites = true
            }

            val matchesSnap = db.collection("matches").limit(1).get().await()
            if (SEED_SAMPLE_DATA && matchesSnap.isEmpty) {
                ArenaSeedData.initialMatches().forEach { (id, payload) ->
                    batch.set(db.collection("matches").document(id), payload)
                }
                hasWrites = true
            }

            val pastSnap = db.collection("pastMatches").limit(1).get().await()
            if (SEED_SAMPLE_DATA && pastSnap.isEmpty) {
                ArenaSeedData.initialPastMatches().forEach { (id, payload) ->
                    batch.set(db.collection("pastMatches").document(id), payload)
                }
                hasWrites = true
            }

            val msgSnap = db.collection("messages").limit(1).get().await()
            if (SEED_SAMPLE_DATA && msgSnap.isEmpty) {
                ArenaSeedData.initialMessages().forEach { (id, payload) ->
                    batch.set(db.collection("messages").document(id), payload)
                }
                hasWrites = true
            }

            val pollSnap = db.collection("polls").limit(1).get().await()
            if (SEED_SAMPLE_DATA && pollSnap.isEmpty) {
                ArenaSeedData.initialPolls().forEach { (id, payload) ->
                    batch.set(db.collection("polls").document(id), payload)
                }
                hasWrites = true
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        nickname: String,
        phone: String,
        position: PlayerPosition,
        jerseyNumber: Long,
        onboardingDone: Boolean = true
    ): Result<Unit> {
        val safeNick = nickname.trim().take(60)
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(safeNick.isNotEmpty()) { "يرجى إدخال الاسم" }
            val payload = mapOf(
                "nickname" to safeNick,
                "phone" to phone.trim().take(30),
                "position" to position.code,
                "jerseyNumber" to jerseyNumber.coerceIn(1L, 99L),
                "onboardingDone" to onboardingDone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefs(
        reminderTwoHours: Boolean,
        newMatchAlert: Boolean,
        waitlistPromoAlert: Boolean
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            userDoc(uid).update(
                mapOf(
                    "reminderTwoHours" to reminderTwoHours,
                    "newMatchAlert" to newMatchAlert,
                    "waitlistPromoAlert" to waitlistPromoAlert,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchRoster(
        matchId: String,
        confirmed: List<MatchPlayer>,
        waitlist: List<MatchPlayer>,
        blueNames: List<String>,
        goldNames: List<String>,
        capacity: Long,
        status: MatchStatus,
        autoBalanced: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/matches/$matchId"
        return try {
            val uid = requireUserId()
            require(matchId.isNotBlank())
            val docRef = db.collection("matches").document(matchId)
            path = docRef.path
            val finalStatus = when {
                status == MatchStatus.CANCELED || status == MatchStatus.COMPLETED -> status
                confirmed.size.toLong() >= capacity -> MatchStatus.FULL
                else -> MatchStatus.OPEN
            }
            docRef.update(
                mapOf(
                    "confirmedPlayers" to confirmed.take(40).map { it.toMap() },
                    "waitlistPlayers" to waitlist.take(40).map { it.toMap() },
                    "blueTeamNames" to blueNames.take(40),
                    "goldTeamNames" to goldNames.take(40),
                    "status" to finalStatus.code,
                    "autoBalanced" to autoBalanced,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        return try {
            requireUserId()
            require(matchId.isNotBlank())
            db.collection("matches").document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveMatchDetails(
        existingMatchId: String?,
        title: String,
        pitchName: String,
        locationUrl: String,
        dayLabel: String,
        timeLabel: String,
        pricePerPlayer: Long,
        capacity: Long,
        recurring: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/matches"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(120)
            val safePitch = pitchName.trim().take(120)
            val safeUrl = locationUrl.trim().ifEmpty { ArenaSeedData.PITCH_MAPS_URL }.take(500)
            val safeCap = capacity.coerceIn(2L, 40L)
            val safePrice = pricePerPlayer.coerceIn(0L, 10000L)
            require(safeTitle.isNotEmpty() && safePitch.isNotEmpty()) { "يرجى إدخال اسم الماتش والملعب" }

            if (existingMatchId.isNullOrBlank()) {
                val docRef = db.collection("matches").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "title" to safeTitle,
                        "pitchName" to safePitch,
                        "locationUrl" to safeUrl,
                        "dayLabel" to dayLabel.trim().ifEmpty { "قريباً" }.take(60),
                        "timeLabel" to timeLabel.trim().ifEmpty { "2:00 ص – 4:00 ص" }.take(60),
                        "kickoffEpochMs" to ArenaSeedData.nextSaturday2AmEpochMs(),
                        "pricePerPlayer" to safePrice,
                        "capacity" to safeCap,
                        "recurring" to recurring,
                        "status" to MatchStatus.OPEN.code,
                        "confirmedPlayers" to emptyList<Map<String, Any>>(),
                        "waitlistPlayers" to emptyList<Map<String, Any>>(),
                        "blueTeamNames" to emptyList<String>(),
                        "goldTeamNames" to emptyList<String>(),
                        "autoBalanced" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = db.collection("matches").document(existingMatchId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "pitchName" to safePitch,
                        "locationUrl" to safeUrl,
                        "dayLabel" to dayLabel.trim().ifEmpty { "كل سبت" }.take(60),
                        "timeLabel" to timeLabel.trim().ifEmpty { "2:00 ص – 4:00 ص" }.take(60),
                        "pricePerPlayer" to safePrice,
                        "capacity" to safeCap,
                        "recurring" to recurring,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun voteMvp(pastMatch: PastMatch, candidate: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/pastMatches/${pastMatch.id}"
        return try {
            val uid = requireUserId()
            require(pastMatch.id.isNotBlank())
            val mutableVotes = pastMatch.mvpVotes.toMutableMap()
            val prev = pastMatch.userVotedMvp
            if (prev.isNotEmpty() && prev != candidate) {
                val prevCount = mutableVotes[prev] ?: 0L
                if (prevCount > 0L) mutableVotes[prev] = prevCount - 1L
            }
            val newSelected = if (prev == candidate) {
                val cur = mutableVotes[candidate] ?: 0L
                if (cur > 0L) mutableVotes[candidate] = cur - 1L
                ""
            } else {
                mutableVotes[candidate] = (mutableVotes[candidate] ?: 0L) + 1L
                candidate
            }
            val topMvp = mutableVotes.maxByOrNull { it.value }?.key ?: pastMatch.mvpName
            db.collection("pastMatches").document(pastMatch.id).update(
                mapOf(
                    "mvpVotes" to mutableVotes,
                    "mvpName" to topMvp,
                    "userVotedMvp" to newSelected,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        senderName: String,
        senderTag: String,
        text: String,
        timeLabel: String,
        nextSortOrder: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty())
            val docRef = db.collection("messages").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "senderName" to senderName.trim().ifEmpty { "كابتن" }.take(80),
                    "senderTag" to senderTag.trim().take(40),
                    "text" to cleanText,
                    "timeLabel" to timeLabel.take(40),
                    "pinned" to false,
                    "fromMe" to true,
                    "reactions" to emptyMap<String, Long>(),
                    "sortOrder" to nextSortOrder.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(message: ChatMessage, emoji: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableMap()
            updated[emoji] = (updated[emoji] ?: 0L) + 1L
            db.collection("messages").document(message.id).update(
                mapOf(
                    "reactions" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinMessage(message: ChatMessage): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            db.collection("messages").document(message.id).update(
                mapOf(
                    "pinned" to !message.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun votePoll(poll: ArenaPoll, optionIndex: Int): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/polls/${poll.id}"
        return try {
            val uid = requireUserId()
            val idxLong = optionIndex.toLong()
            val updatedVotes = poll.votes.toMutableMap()
            val prevKey = poll.selectedOptionIndex.toString()
            if (poll.selectedOptionIndex >= 0L) {
                val prevCount = updatedVotes[prevKey] ?: 0L
                if (prevCount > 0L) updatedVotes[prevKey] = prevCount - 1L
            }
            val newKey = optionIndex.toString()
            val newSelected = if (poll.selectedOptionIndex == idxLong) {
                -1L
            } else {
                updatedVotes[newKey] = (updatedVotes[newKey] ?: 0L) + 1L
                idxLong
            }
            db.collection("polls").document(poll.id).update(
                mapOf(
                    "votes" to updatedVotes,
                    "selectedOptionIndex" to newSelected,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

// Set to true only if you want sample matches/messages/polls created automatically for an empty database.
private const val SEED_SAMPLE_DATA = false
