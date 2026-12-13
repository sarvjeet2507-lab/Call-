package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CallerIdEngine
import com.example.data.model.BlockedNumberEntity
import com.example.data.model.CallLogEntity
import com.example.data.model.CallType
import com.example.data.model.CallWallpaper
import com.example.data.model.ContactEntity
import com.example.data.model.DarkModeOption
import com.example.data.model.LiquidThemePalette
import com.example.data.model.MessageEntity
import com.example.data.model.UserThemeSettings
import com.example.data.repository.LiquidCallRepository
import com.example.ui.components.DockTab
import com.example.ui.screens.ActiveCallSession
import com.example.ui.screens.IncomingCallSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorSheetState(
    val editingContact: ContactEntity? = null,
    val prefillPhone: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class LiquidCallViewModel(
    private val repository: LiquidCallRepository
) : ViewModel() {

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val favorites: StateFlow<List<ContactEntity>> = repository.favoriteContacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val callLogs: StateFlow<List<CallLogEntity>> = repository.callLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val blockedNumbers: StateFlow<List<BlockedNumberEntity>> = repository.blockedNumbers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val unreadMissedCount: StateFlow<Int> = repository.unreadMissedCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val themeSettings: StateFlow<UserThemeSettings> = repository.themeSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserThemeSettings()
    )

    private val _selectedTab = MutableStateFlow(DockTab.RECENTS)
    val selectedTab: StateFlow<DockTab> = _selectedTab.asStateFlow()

    private val _dialedNumber = MutableStateFlow("")
    val dialedNumber: StateFlow<String> = _dialedNumber.asStateFlow()

    private val _activeThreadPhone = MutableStateFlow<String?>(null)
    val activeThreadPhone: StateFlow<String?> = _activeThreadPhone.asStateFlow()

    val activeThreadMessages: StateFlow<List<MessageEntity>> = _activeThreadPhone
        .flatMapLatest { phone ->
            if (phone.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessagesForThread(phone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedContactDetail = MutableStateFlow<ContactEntity?>(null)
    val selectedContactDetail: StateFlow<ContactEntity?> = _selectedContactDetail.asStateFlow()

    private val _editorSheet = MutableStateFlow<EditorSheetState?>(null)
    val editorSheet: StateFlow<EditorSheetState?> = _editorSheet.asStateFlow()

    private val _showThemeStudio = MutableStateFlow(false)
    val showThemeStudio: StateFlow<Boolean> = _showThemeStudio.asStateFlow()

    private val _showSpamShield = MutableStateFlow(false)
    val showSpamShield: StateFlow<Boolean> = _showSpamShield.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private val _incomingCall = MutableStateFlow<IncomingCallSession?>(null)
    val incomingCall: StateFlow<IncomingCallSession?> = _incomingCall.asStateFlow()

    private val _bannerNotice = MutableStateFlow<String?>(null)
    val bannerNotice: StateFlow<String?> = _bannerNotice.asStateFlow()

    private var callTimerJob: Job? = null
    private var noticeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedIfFirstRun()
        }
    }

    fun selectTab(tab: DockTab) {
        _selectedTab.value = tab
        _activeThreadPhone.value = null
    }

    private fun showBanner(message: String) {
        noticeJob?.cancel()
        _bannerNotice.value = message
        noticeJob = viewModelScope.launch {
            delay(3200L)
            _bannerNotice.value = null
        }
    }

    // Keypad Actions
    fun appendDigit(digit: String) {
        if (_dialedNumber.value.length < 20) {
            _dialedNumber.update { it + digit }
        }
    }

    fun backspaceDigit() {
        _dialedNumber.update { if (it.isNotEmpty()) it.dropLast(1) else it }
    }

    fun clearDialedNumber() {
        _dialedNumber.value = ""
    }

    // Active Call Lifecycle (with Hold, FaceTime & Call Recording)
    fun startCall(
        phoneNumber: String,
        contact: ContactEntity?,
        isVideo: Boolean = false,
        initialType: CallType? = null
    ) {
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.isEmpty()) return
        val resolvedContact = contact ?: findContactByPhone(cleanPhone)
        viewModelScope.launch {
            val callType = initialType ?: if (isVideo) CallType.VIDEO else CallType.OUTGOING
            val logId = repository.logCall(
                phoneNumber = cleanPhone,
                contact = resolvedContact,
                callType = callType,
                durationSeconds = 0
            )
            _activeCall.value = ActiveCallSession(
                callLogId = logId,
                phoneNumber = LiquidCallRepository.formatPhoneNumber(cleanPhone),
                contact = resolvedContact,
                isVideo = isVideo,
                elapsedSeconds = if (initialType == CallType.INCOMING) 4 else 0
            )
            startCallTimer()
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_activeCall.value != null) {
                delay(1000L)
                _activeCall.update { current ->
                    current?.copy(
                        elapsedSeconds = if (current.isOnHold) current.elapsedSeconds else current.elapsedSeconds + 1,
                        recordingSeconds = if (current.isRecording) current.recordingSeconds + 1 else current.recordingSeconds
                    )
                }
            }
        }
    }

    fun toggleCallMute() {
        _activeCall.update { it?.copy(isMuted = !it.isMuted) }
    }

    fun toggleCallSpeaker() {
        _activeCall.update { it?.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun toggleCallHold() {
        _activeCall.update { it?.copy(isOnHold = !it.isOnHold) }
    }

    fun toggleCallFaceTime() {
        val current = _activeCall.value ?: return
        val nextVideo = !current.isVideo
        _activeCall.update { it?.copy(isVideo = nextVideo) }
        if (nextVideo) {
            viewModelScope.launch {
                repository.updateCallType(current.callLogId, CallType.VIDEO)
            }
        }
    }

    fun setCallRecordingState(recording: Boolean) {
        _activeCall.update { current ->
            current?.copy(
                isRecording = recording,
                recordingSeconds = if (recording) 0 else current.recordingSeconds,
                savedRecordingNotice = if (recording) "Recording call audio…" else current.savedRecordingNotice
            )
        }
    }

    fun saveCallRecording(path: String, durationSeconds: Int) {
        val callId = _activeCall.value?.callLogId ?: return
        _activeCall.update {
            it?.copy(
                isRecording = false,
                savedRecordingNotice = "Recording saved (${durationSeconds}s) — play in Recents"
            )
        }
        viewModelScope.launch {
            repository.updateCallRecording(callId, path, durationSeconds)
        }
    }

    fun endActiveCall() {
        callTimerJob?.cancel()
        val finished = _activeCall.value
        _activeCall.value = null
        if (finished != null) {
            val talkSeconds = (finished.elapsedSeconds - 3).coerceAtLeast(1)
            viewModelScope.launch {
                repository.updateCallDuration(finished.callLogId, talkSeconds)
            }
        }
    }

    // iPhone 18 Pro Max Incoming Call + Live Caller ID Identification + Spam Interception
    fun simulateIncomingCall() {
        val fav = favorites.value.randomOrNull() ?: contacts.value.firstOrNull()
        val phone = fav?.phoneNumber ?: "(415) 555-0194"
        val identity = CallerIdEngine.identify(phone, contacts.value, blockedNumbers.value)
        _incomingCall.value = IncomingCallSession(
            phoneNumber = phone,
            contact = fav,
            subtitle = fav?.phoneLabel ?: identity.category,
            isSuspectedSpam = identity.isHighRisk,
            isFaceTime = false,
            identity = identity
        )
    }

    fun previewIncomingCallerId(phoneNumber: String) {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) return
        _showSpamShield.value = false
        val matchedContact = findContactByPhone(clean)
        val identity = CallerIdEngine.identify(clean, contacts.value, blockedNumbers.value)
        _incomingCall.value = IncomingCallSession(
            phoneNumber = LiquidCallRepository.formatPhoneNumber(clean),
            contact = matchedContact,
            subtitle = matchedContact?.phoneLabel ?: identity.category,
            isSuspectedSpam = identity.isHighRisk,
            isFaceTime = false,
            identity = identity
        )
    }

    fun saveIncomingAsContact(phoneNumber: String) {
        _incomingCall.value = null
        openAddContact(prefillPhone = phoneNumber)
    }

    fun triggerSpamTestIncoming() {
        _showSpamShield.value = false
        val spamNumber = blockedNumbers.value.firstOrNull()?.phoneNumber ?: "(800) 555-0192"
        val identity = CallerIdEngine.identify(spamNumber, contacts.value, blockedNumbers.value)
        viewModelScope.launch {
            val isBlocked = repository.isNumberBlocked(spamNumber)
            if (isBlocked && themeSettings.value.autoBlockSpam) {
                repository.blockNumber(spamNumber, identity.displayName, identity.category)
                repository.logCall(
                    phoneNumber = spamNumber,
                    contact = null,
                    callType = CallType.MISSED,
                    durationSeconds = 0,
                    isSpamBlocked = true
                )
                showBanner("Spam Shield blocked ${identity.displayName} ($spamNumber)")
            } else {
                _incomingCall.value = IncomingCallSession(
                    phoneNumber = spamNumber,
                    contact = null,
                    subtitle = identity.category,
                    isSuspectedSpam = true,
                    isFaceTime = false,
                    identity = identity
                )
            }
        }
    }

    fun acceptIncomingCall(asFaceTime: Boolean = false) {
        val incoming = _incomingCall.value ?: return
        _incomingCall.value = null
        startCall(
            phoneNumber = incoming.phoneNumber,
            contact = incoming.contact,
            isVideo = asFaceTime || incoming.isFaceTime,
            initialType = if (asFaceTime) CallType.VIDEO else CallType.INCOMING
        )
    }

    fun declineIncomingCall() {
        val incoming = _incomingCall.value ?: return
        _incomingCall.value = null
        viewModelScope.launch {
            repository.logCall(
                phoneNumber = incoming.phoneNumber,
                contact = incoming.contact,
                callType = CallType.MISSED,
                durationSeconds = 0
            )
        }
    }

    fun quickReplyDeclineIncoming(replyText: String) {
        val incoming = _incomingCall.value ?: return
        _incomingCall.value = null
        viewModelScope.launch {
            repository.sendMessage(incoming.phoneNumber, incoming.contact, replyText)
            repository.logCall(
                phoneNumber = incoming.phoneNumber,
                contact = incoming.contact,
                callType = CallType.MISSED,
                durationSeconds = 0
            )
            showBanner("Quick reply sent to ${incoming.contact?.displayName ?: incoming.phoneNumber}")
        }
    }

    fun blockIncomingSpam() {
        val incoming = _incomingCall.value ?: return
        _incomingCall.value = null
        viewModelScope.launch {
            repository.blockNumber(
                phoneNumber = incoming.phoneNumber,
                label = incoming.contact?.displayName ?: "Suspected Spam",
                reason = "Blocked Incoming"
            )
            repository.logCall(
                phoneNumber = incoming.phoneNumber,
                contact = incoming.contact,
                callType = CallType.MISSED,
                durationSeconds = 0,
                isSpamBlocked = true
            )
            showBanner("Blocked ${incoming.phoneNumber} as spam")
        }
    }

    // Spam Shield Manager
    fun openSpamShield() {
        _showSpamShield.value = true
    }

    fun dismissSpamShield() {
        _showSpamShield.value = false
    }

    fun blockNumber(phoneNumber: String, label: String = "Spam Caller", reason: String = "Spam Risk") {
        viewModelScope.launch {
            repository.blockNumber(phoneNumber, label, reason)
            showBanner("Blocked $phoneNumber")
        }
    }

    fun unblockNumber(id: Long) {
        viewModelScope.launch {
            repository.unblockNumber(id)
        }
    }

    fun toggleBlockContact(contact: ContactEntity) {
        viewModelScope.launch {
            if (repository.isNumberBlocked(contact.phoneNumber)) {
                repository.unblockByPhone(contact.phoneNumber)
                showBanner("Unblocked ${contact.displayName}")
            } else {
                repository.blockNumber(contact.phoneNumber, contact.displayName, "Blocked Contact")
                showBanner("Blocked ${contact.displayName}")
            }
        }
    }

    fun setAutoBlockSpam(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoBlockSpam(enabled) }
    }

    // Contact Management
    fun openContactDetail(contact: ContactEntity) {
        _selectedContactDetail.value = contact
    }

    fun inspectRecentCall(call: CallLogEntity, matchedContact: ContactEntity?) {
        if (matchedContact != null) {
            _selectedContactDetail.value = matchedContact
        } else {
            _editorSheet.value = EditorSheetState(
                editingContact = null,
                prefillPhone = call.phoneNumber
            )
        }
    }

    fun dismissContactDetail() {
        _selectedContactDetail.value = null
    }

    fun openAddContact(prefillPhone: String = "") {
        _selectedContactDetail.value = null
        _editorSheet.value = EditorSheetState(editingContact = null, prefillPhone = prefillPhone)
    }

    fun openEditContact(contact: ContactEntity) {
        _selectedContactDetail.value = null
        _editorSheet.value = EditorSheetState(editingContact = contact)
    }

    fun dismissEditor() {
        _editorSheet.value = null
    }

    fun saveContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.saveContact(contact)
            _editorSheet.value = null
            if (_selectedContactDetail.value?.id == contact.id && contact.id != 0L) {
                _selectedContactDetail.value = contact
            }
        }
    }

    fun toggleFavorite(contact: ContactEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(contact)
            if (_selectedContactDetail.value?.id == contact.id) {
                _selectedContactDetail.value = contact.copy(isFavorite = !contact.isFavorite)
            }
        }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            _selectedContactDetail.value = null
        }
    }

    // Call Log Actions
    fun deleteCallLog(id: Long) {
        viewModelScope.launch { repository.deleteCallLog(id) }
    }

    fun clearAllCalls() {
        viewModelScope.launch { repository.clearAllCallLogs() }
    }

    fun markMissedCallsRead() {
        viewModelScope.launch { repository.markAllMissedCallsRead() }
    }

    // Quick Chat Thread (accessible from Contact Detail without cluttering dock)
    fun openMessageThread(phoneNumber: String, contact: ContactEntity? = null) {
        val formatted = contact?.phoneNumber ?: LiquidCallRepository.formatPhoneNumber(phoneNumber)
        _selectedContactDetail.value = null
        _activeThreadPhone.value = formatted
        viewModelScope.launch {
            repository.markThreadRead(formatted)
        }
    }

    fun closeMessageThread() {
        _activeThreadPhone.value = null
    }

    fun sendMessage(body: String, imageUri: String?) {
        val phone = _activeThreadPhone.value ?: return
        val contact = findContactByPhone(phone)
        viewModelScope.launch {
            repository.sendMessage(phoneNumber = phone, contact = contact, body = body, imageUri = imageUri)
        }
    }

    fun markActiveThreadRead() {
        val phone = _activeThreadPhone.value ?: return
        viewModelScope.launch { repository.markThreadRead(phone) }
    }

    fun toggleMessageReaction(messageId: Long, currentReaction: String?, newReaction: String) {
        viewModelScope.launch {
            repository.toggleMessageReaction(messageId, currentReaction, newReaction)
        }
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch { repository.deleteMessage(messageId) }
    }

    // Theme Studio
    fun openThemeStudio() {
        _showThemeStudio.value = true
    }

    fun dismissThemeStudio() {
        _showThemeStudio.value = false
    }

    fun selectPalette(palette: LiquidThemePalette) {
        viewModelScope.launch { repository.setPalette(palette) }
    }

    fun selectDarkMode(option: DarkModeOption) {
        viewModelScope.launch { repository.setDarkMode(option) }
    }

    fun setFrostDepth(depth: Float) {
        viewModelScope.launch { repository.setFrostDepth(depth) }
    }

    fun setKeypadTones(enabled: Boolean) {
        viewModelScope.launch { repository.setKeypadTones(enabled) }
    }

    fun selectCallWallpaper(wallpaper: CallWallpaper) {
        viewModelScope.launch { repository.setCallWallpaper(wallpaper) }
    }

    fun findContactByPhone(phoneNumber: String): ContactEntity? {
        val norm = LiquidCallRepository.normalizePhone(phoneNumber)
        if (norm.isEmpty()) return null
        return contacts.value.firstOrNull {
            LiquidCallRepository.normalizePhone(it.phoneNumber) == norm
        }
    }

    class Factory(private val repository: LiquidCallRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LiquidCallViewModel(repository) as T
        }
    }
}
