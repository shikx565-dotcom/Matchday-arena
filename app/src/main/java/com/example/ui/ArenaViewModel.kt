package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArenaGroup
import com.example.data.ArenaMatch
import com.example.data.ArenaPoll
import com.example.data.ArenaRepository
import com.example.data.ArenaSeedData
import com.example.data.ChatMessage
import com.example.data.GroupMessage
import com.example.data.GroupRepository
import com.example.data.MatchPlayer
import com.example.data.MatchStatus
import com.example.data.PastMatch
import com.example.data.PlayerPosition
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ArenaViewModel(
    private val repository: ArenaRepository,
    private val groupRepository: GroupRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // --- فرقتي (groups) ---
    val groupsState: StateFlow<UiState<List<ArenaGroup>>> =
        groupRepository.observeMyGroups(currentUserId).toUiStateFlow("observeMyGroups")

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val groupMessagesState: StateFlow<UiState<List<GroupMessage>>> =
        _selectedGroupId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList<GroupMessage>()) else groupRepository.observeGroupMessages(id)
        }.toUiStateFlow("observeGroupMessages")

    private val _selectedMatchId = MutableStateFlow<String?>(null)
    val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("observeProfile")

    val matchesState: StateFlow<UiState<List<ArenaMatch>>> =
        repository.observeMatches(currentUserId).toUiStateFlow("observeMatches")

    val pastMatchesState: StateFlow<UiState<List<PastMatch>>> =
        repository.observePastMatches(currentUserId).toUiStateFlow("observePastMatches")

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(currentUserId).toUiStateFlow("observeMessages")

    val pollsState: StateFlow<UiState<List<ArenaPoll>>> =
        repository.observePolls(currentUserId).toUiStateFlow("observePolls")

    init {
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId, initialDisplayName, initialEmail)
                .onFailure {
                    Log.w(TAG, "Initial seed skipped or failed: ${it.message}")
                }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error in $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "حدث خطأ أثناء تحميل البيانات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun selectTab(index: Int) {
        _selectedTab.value = index.coerceIn(0, 4)
    }

    fun selectMatch(matchId: String) {
        _selectedMatchId.value = matchId
    }

    fun selectGroup(groupId: String?) {
        _selectedGroupId.value = groupId
    }

    fun createGroup(name: String) {
        launchBusy {
            groupRepository.createGroup(name)
                .onSuccess { _toastMessage.tryEmit("اتعملت الفرقة 🎉") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر إنشاء الفرقة") }
        }
    }

    fun joinGroup(code: String) {
        launchBusy {
            groupRepository.joinGroupByCode(code)
                .onSuccess { _toastMessage.tryEmit("اتضميت للفرقة 🎉") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر الانضمام للفرقة") }
        }
    }

    fun bookForGroup(matchId: String, groupId: String, seats: Int, contactPhone: String, visibility: String) {
        launchBusy {
            groupRepository.bookForGroup(matchId, groupId, seats, contactPhone, visibility)
                .onSuccess { _toastMessage.tryEmit("اتحجز للفرقة 🎉") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر الحجز للفرقة") }
        }
    }

    fun removeGroupTicket(matchId: String, ticketId: String) {
        launchBusy {
            groupRepository.removeTicket(matchId, ticketId)
                .onSuccess { _toastMessage.tryEmit("اتلغى حجز الفرقة") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر إلغاء الحجز") }
        }
    }

    fun setMatchBookingOpen(matchId: String, open: Boolean) {
        launchBusy {
            groupRepository.setBookingOpen(matchId, open)
                .onSuccess { _toastMessage.tryEmit(if (open) "الحجز اتفتح تاني" else "الحجز اتقفل") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر تغيير الحجز") }
        }
    }

    fun sendGroupMessage(text: String) {
        val groupId = _selectedGroupId.value ?: return
        launchBusy {
            groupRepository.sendGroupMessage(groupId, text)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر إرسال الرسالة") }
        }
    }

    private fun currentPlayer(profile: UserProfile?): MatchPlayer {
        val nick = profile?.nickname?.trim().orEmpty().ifEmpty { "كابتن جديد" }
        val pos = profile?.resolvedPosition?.code ?: PlayerPosition.MID.code
        val jersey = profile?.jerseyNumber ?: 10L
        return MatchPlayer(
            name = nick,
            position = pos,
            jerseyNumber = jersey,
            tag = "أنت"
        )
    }

    fun toggleBooking(match: ArenaMatch, profile: UserProfile?) {
        val me = currentPlayer(profile)
        val confirmed = match.confirmedList.toMutableList()
        val waitlist = match.waitlistList.toMutableList()
        val blue = match.blueTeamNames.toMutableList()
        val gold = match.goldTeamNames.toMutableList()

        val inConfirmedIdx = confirmed.indexOfFirst { it.name == me.name || it.tag == "أنت" }
        val inWaitlistIdx = waitlist.indexOfFirst { it.name == me.name || it.tag == "أنت" }

        val feedback: String
        when {
            inConfirmedIdx >= 0 -> {
                val removed = confirmed.removeAt(inConfirmedIdx)
                blue.remove(removed.name)
                gold.remove(removed.name)
                if (waitlist.isNotEmpty()) {
                    val promoted = waitlist.removeAt(0)
                    confirmed.add(promoted)
                    if (blue.size <= gold.size) blue.add(promoted.name) else gold.add(promoted.name)
                    feedback = "تم إلغاء حجزك وترقية ${promoted.name} تلقائياً من الاحتياط! ⚡"
                } else {
                    feedback = "تم إلغاء حجزك بنجاح"
                }
            }
            inWaitlistIdx >= 0 -> {
                waitlist.removeAt(inWaitlistIdx)
                feedback = "تمت إزالتك من قائمة الاحتياط"
            }
            confirmed.size.toLong() < match.capacity -> {
                confirmed.add(me)
                if (blue.size <= gold.size) blue.add(me.name) else gold.add(me.name)
                feedback = "مبروك! تم تأكيد حجزك في الأساسيين ⚽🔥"
            }
            else -> {
                waitlist.add(me)
                feedback = "الماتش مكتمل، تم تسجيلك في قائمة الاحتياط ⏳"
            }
        }

        launchBusy {
            repository.updateMatchRoster(
                matchId = match.id,
                confirmed = confirmed,
                waitlist = waitlist,
                blueNames = blue,
                goldNames = gold,
                capacity = match.capacity,
                status = match.resolvedStatus,
                autoBalanced = match.autoBalanced
            ).onSuccess {
                _toastMessage.tryEmit(feedback)
            }.onFailure {
                _toastMessage.tryEmit("تعذر تحديث الحجز، حاول مرة أخرى")
            }
        }
    }

    fun removeConfirmedAndPromote(match: ArenaMatch, playerName: String) {
        val confirmed = match.confirmedList.toMutableList()
        val waitlist = match.waitlistList.toMutableList()
        val blue = match.blueTeamNames.toMutableList()
        val gold = match.goldTeamNames.toMutableList()

        val idx = confirmed.indexOfFirst { it.name == playerName }
        if (idx < 0) return
        confirmed.removeAt(idx)
        blue.remove(playerName)
        gold.remove(playerName)

        val message = if (waitlist.isNotEmpty()) {
            val promoted = waitlist.removeAt(0)
            confirmed.add(promoted)
            if (blue.size <= gold.size) blue.add(promoted.name) else gold.add(promoted.name)
            "تم اعتذار $playerName وترقية ${promoted.name} تلقائياً من الاحتياط!"
        } else {
            "تمت إزالة $playerName من الأساسيين"
        }

        launchBusy {
            repository.updateMatchRoster(
                matchId = match.id,
                confirmed = confirmed,
                waitlist = waitlist,
                blueNames = blue,
                goldNames = gold,
                capacity = match.capacity,
                status = match.resolvedStatus,
                autoBalanced = match.autoBalanced
            ).onSuccess {
                _toastMessage.tryEmit(message)
            }
        }
    }

    fun autoBalanceMatchTeams(match: ArenaMatch) {
        val confirmed = match.confirmedList
        if (confirmed.size < 2) {
            _toastMessage.tryEmit("محتاج لاعبين على الأقل لتوزيع الفرق")
            return
        }
        val (blue, gold) = ArenaSeedData.balanceTeams(confirmed)
        launchBusy {
            repository.updateMatchRoster(
                matchId = match.id,
                confirmed = confirmed,
                waitlist = match.waitlistList,
                blueNames = blue,
                goldNames = gold,
                capacity = match.capacity,
                status = match.resolvedStatus,
                autoBalanced = true
            ).onSuccess {
                _toastMessage.tryEmit("تم توزيع الفرق عشوائياً بتوازن حسب المراكز! ⚖️")
            }
        }
    }

    fun deleteMatch(matchId: String) {
        launchBusy {
            repository.deleteMatch(matchId).onSuccess {
                _toastMessage.tryEmit("تم حذف الماتش")
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "تعذر حذف الماتش")
            }
        }
    }

    fun saveMatch(
        existingMatchId: String?,
        title: String,
        pitchName: String,
        locationUrl: String,
        dayLabel: String,
        timeLabel: String,
        pricePerPlayer: Long,
        capacity: Long,
        recurring: Boolean,
        onDone: () -> Unit
    ) {
        launchBusy {
            repository.saveMatchDetails(
                existingMatchId = existingMatchId,
                title = title,
                pitchName = pitchName,
                locationUrl = locationUrl,
                dayLabel = dayLabel,
                timeLabel = timeLabel,
                pricePerPlayer = pricePerPlayer,
                capacity = capacity,
                recurring = recurring
            ).onSuccess {
                _toastMessage.tryEmit(if (existingMatchId.isNullOrBlank()) "تم إنشاء الماتش بنجاح 🎉" else "تم تعديل بيانات الماتش")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: "تعذر حفظ بيانات الماتش")
            }
        }
    }

    fun voteMvp(pastMatch: PastMatch, candidate: String) {
        viewModelScope.launch {
            repository.voteMvp(pastMatch, candidate)
                .onSuccess {
                    _toastMessage.tryEmit("تم تسجيل صوتك لـ $candidate 👑")
                }
        }
    }

    fun sendChatMessage(text: String, profile: UserProfile?, existingMessages: List<ChatMessage>) {
        if (text.isBlank()) return
        val sender = profile?.nickname?.ifEmpty { "كابتن" } ?: "كابتن"
        val tag = profile?.resolvedPosition?.shortAr ?: ""
        val timeFmt = SimpleDateFormat("h:mm a", Locale("ar", "EG"))
        val nextOrder = (existingMessages.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
        viewModelScope.launch {
            repository.sendMessage(
                senderName = sender,
                senderTag = tag,
                text = text,
                timeLabel = timeFmt.format(Date()),
                nextSortOrder = nextOrder
            ).onFailure {
                _toastMessage.tryEmit("تعذر إرسال الرسالة")
            }
        }
    }

    fun reactToMessage(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.reactToMessage(message, emoji)
        }
    }

    fun togglePinMessage(message: ChatMessage) {
        viewModelScope.launch {
            repository.togglePinMessage(message).onSuccess {
                _toastMessage.tryEmit(if (!message.pinned) "تم تثبيت الرسالة 📌" else "تم إلغاء التثبيت")
            }
        }
    }

    fun votePoll(poll: ArenaPoll, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(poll, optionIndex)
        }
    }

    fun saveProfile(
        nickname: String,
        phone: String,
        position: PlayerPosition,
        jerseyNumber: Long,
        onDone: () -> Unit = {}
    ) {
        launchBusy {
            repository.updateProfile(nickname, phone, position, jerseyNumber, onboardingDone = true)
                .onSuccess {
                    _toastMessage.tryEmit("تم حفظ بياناتك بنجاح ✅")
                    onDone()
                }
                .onFailure {
                    _toastMessage.tryEmit(it.localizedMessage ?: "يرجى التأكد من البيانات")
                }
        }
    }

    fun updateNotificationPrefs(
        reminderTwoHours: Boolean,
        newMatchAlert: Boolean,
        waitlistPromoAlert: Boolean
    ) {
        viewModelScope.launch {
            repository.updateNotificationPrefs(reminderTwoHours, newMatchAlert, waitlistPromoAlert)
        }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            try {
                block()
            } finally {
                _isActionBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "ArenaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
