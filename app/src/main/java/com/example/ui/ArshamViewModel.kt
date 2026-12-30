package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ArshamAiRepository
import com.example.data.ChatMessage
import com.example.data.FirestoreRepository
import com.example.data.ImageAspectOption
import com.example.data.MessageModes
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ArshamVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface ProfileState {
    data object Loading : ProfileState
    data object Missing : ProfileState
    data class Ready(val profile: UserProfile) : ProfileState
    data class Error(val message: String) : ProfileState
}

sealed interface TextGenState {
    data object Idle : TextGenState
    data object Loading : TextGenState
    data class Streaming(val text: String) : TextGenState
    data class Success(val text: String) : TextGenState
    data class Error(val message: String) : TextGenState
}

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

sealed interface AdminUsersState {
    data object Loading : AdminUsersState
    data class Success(val users: List<UserProfile>) : AdminUsersState
    data class Error(val message: String) : AdminUsersState
}

class ArshamViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: ArshamAiRepository,
    private val currentUserId: String,
    val isAdmin: Boolean
) : ViewModel() {

    val profileState: StateFlow<ProfileState> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, ProfileState> { profile ->
            if (profile != null) ProfileState.Ready(profile) else ProfileState.Missing
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile stream error", fsError ?: error)
            emit(ProfileState.Error(fsError?.message ?: error.message ?: "خطا در دریافت پروفایل"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProfileState.Loading)

    val chatMessages: StateFlow<List<ChatMessage>> = firestoreRepo.observeMessages(currentUserId)
        .map { list -> list.filter { it.mode == MessageModes.CHAT } }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Messages stream error", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _chatGenState = MutableStateFlow<TextGenState>(TextGenState.Idle)
    val chatGenState: StateFlow<TextGenState> = _chatGenState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    private val _videoGenState = MutableStateFlow<TextGenState>(TextGenState.Idle)
    val videoGenState: StateFlow<TextGenState> = _videoGenState.asStateFlow()

    private val _musicGenState = MutableStateFlow<TextGenState>(TextGenState.Idle)
    val musicGenState: StateFlow<TextGenState> = _musicGenState.asStateFlow()

    private val _voiceGenState = MutableStateFlow<TextGenState>(TextGenState.Idle)
    val voiceGenState: StateFlow<TextGenState> = _voiceGenState.asStateFlow()

    private val _registrationBusy = MutableStateFlow(false)
    val registrationBusy: StateFlow<Boolean> = _registrationBusy.asStateFlow()

    private val _registrationError = MutableStateFlow<String?>(null)
    val registrationError: StateFlow<String?> = _registrationError.asStateFlow()

    val adminUsersState: StateFlow<AdminUsersState> = if (isAdmin) {
        firestoreRepo.observeAllUsers()
            .map<List<UserProfile>, AdminUsersState> { users ->
                AdminUsersState.Success(
                    users.sortedByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Admin users stream error", fsError ?: error)
                emit(AdminUsersState.Error(fsError?.message ?: error.message ?: "خطا در دریافت لیست کاربران"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminUsersState.Loading)
    } else {
        MutableStateFlow<AdminUsersState>(AdminUsersState.Error("دسترسی فقط برای مدیر مجاز است."))
            .asStateFlow()
    }

    private val _inspectedUserMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val inspectedUserMessages: StateFlow<List<ChatMessage>> = _inspectedUserMessages.asStateFlow()

    private val _inspectedLoading = MutableStateFlow(false)
    val inspectedLoading: StateFlow<Boolean> = _inspectedLoading.asStateFlow()

    private var inspectJob: kotlinx.coroutines.Job? = null

    fun submitRegistration(
        firstName: String,
        lastName: String,
        nationalId: String,
        phoneNumber: String,
        privacyAccepted: Boolean
    ) {
        if (_registrationBusy.value) return
        viewModelScope.launch {
            _registrationBusy.value = true
            _registrationError.value = null
            val result = firestoreRepo.createProfile(
                firstName = firstName,
                lastName = lastName,
                nationalId = nationalId,
                phoneNumber = phoneNumber,
                privacyAccepted = privacyAccepted
            )
            result.onFailure { err ->
                _registrationError.value = err.localizedMessage ?: "ذخیره اطلاعات ناموفق بود."
            }
            _registrationBusy.value = false
        }
    }

    fun clearRegistrationError() {
        _registrationError.value = null
    }

    fun sendChatMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _chatGenState.value is TextGenState.Loading || _chatGenState.value is TextGenState.Streaming) {
            return
        }
        viewModelScope.launch {
            _chatGenState.value = TextGenState.Loading
            val historySnapshot = chatMessages.value
            // Persist user message to audit log
            firestoreRepo.logMessage(
                role = "user",
                mode = MessageModes.CHAT,
                content = clean,
                incrementUserCounter = true
            )
            try {
                val reply = aiRepo.streamChatReply(
                    history = historySnapshot,
                    userMessage = clean
                ) { partial ->
                    _chatGenState.value = TextGenState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    firestoreRepo.logMessage(
                        role = "model",
                        mode = MessageModes.CHAT,
                        content = reply,
                        meta = "gemini-4-hydrogen"
                    )
                    _chatGenState.value = TextGenState.Idle
                } else {
                    _chatGenState.value = TextGenState.Error("پاسخ خالی از هوش مصنوعی دریافت شد.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatGenState.value = TextGenState.Error("زمان پاسخ‌گویی به پایان رسید. دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatGenState.value = TextGenState.Error(e.localizedMessage ?: "خطا در ارتباط با هوش مصنوعی.")
            }
        }
    }

    fun clearChatError() {
        if (_chatGenState.value is TextGenState.Error) _chatGenState.value = TextGenState.Idle
    }

    fun sendVoiceTurn(
        transcript: String,
        languageTag: String,
        onReplyReady: (String) -> Unit
    ) {
        val clean = transcript.trim()
        if (clean.isEmpty() || _voiceGenState.value is TextGenState.Loading || _voiceGenState.value is TextGenState.Streaming) {
            return
        }
        viewModelScope.launch {
            _voiceGenState.value = TextGenState.Loading
            val historySnapshot = chatMessages.value
            firestoreRepo.logMessage(
                role = "user",
                mode = MessageModes.CHAT,
                content = clean,
                meta = "voice_chat | $languageTag",
                incrementUserCounter = true
            )
            try {
                val reply = aiRepo.streamChatReply(
                    history = historySnapshot,
                    userMessage = clean
                ) { partial ->
                    _voiceGenState.value = TextGenState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    firestoreRepo.logMessage(
                        role = "model",
                        mode = MessageModes.CHAT,
                        content = reply,
                        meta = "voice_chat | gemini-4-hydrogen"
                    )
                    _voiceGenState.value = TextGenState.Success(reply)
                    onReplyReady(reply)
                } else {
                    _voiceGenState.value = TextGenState.Error("پاسخ صوتی خالی دریافت شد.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice chat timed out", e)
                _voiceGenState.value = TextGenState.Error("زمان پاسخ‌گویی به پایان رسید. دوباره صحبت کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice chat error", e)
                _voiceGenState.value = TextGenState.Error(e.localizedMessage ?: "خطا در گفتگو با آرشام AI.")
            }
        }
    }

    fun resetVoiceState() {
        _voiceGenState.value = TextGenState.Idle
    }

    fun generateImage(prompt: String, aspect: ImageAspectOption, styleHint: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _imageGenState.value is ImageGenState.Loading) return
        viewModelScope.launch {
            _imageGenState.value = ImageGenState.Loading
            firestoreRepo.logMessage(
                role = "user",
                mode = MessageModes.IMAGE,
                content = clean,
                meta = "${aspect.label} | ${styleHint.ifBlank { "پیش‌فرض" }}",
                incrementUserCounter = true
            )
            try {
                val bitmap = aiRepo.generateImage(clean, aspect, styleHint)
                if (bitmap != null) {
                    firestoreRepo.logMessage(
                        role = "model",
                        mode = MessageModes.IMAGE,
                        content = "تصویر با موفقیت ساخته شد.",
                        meta = "gemini-nano-banana-2.1 | ${aspect.label}"
                    )
                    _imageGenState.value = ImageGenState.Success(bitmap, clean)
                } else {
                    _imageGenState.value = ImageGenState.Error("تصویری توسط مدل بازگردانده نشد.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timeout", e)
                _imageGenState.value = ImageGenState.Error("ساخت تصویر بیش از ۶۰ ثانیه طول کشید. لطفاً دوباره امتحان کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation error", e)
                val friendly = e.localizedMessage ?: "خطا در ساخت تصویر."
                _imageGenState.value = ImageGenState.Error(
                    if (friendly.contains("billing", ignoreCase = true) ||
                        friendly.contains("blaze", ignoreCase = true) ||
                        friendly.contains("quota", ignoreCase = true)
                    ) {
                        "ساخت تصویر نیازمند فعال بودن پلن Blaze یا سهمیه فعال در Firebase است.\nجزئیات: $friendly"
                    } else {
                        friendly
                    }
                )
            }
        }
    }

    fun generateVideoScript(prompt: String, formatLabel: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _videoGenState.value is TextGenState.Loading || _videoGenState.value is TextGenState.Streaming) return
        viewModelScope.launch {
            _videoGenState.value = TextGenState.Loading
            firestoreRepo.logMessage(
                role = "user",
                mode = MessageModes.VIDEO_SCRIPT,
                content = clean,
                meta = formatLabel,
                incrementUserCounter = true
            )
            try {
                val result = aiRepo.streamVideoScript(clean, formatLabel) { partial ->
                    _videoGenState.value = TextGenState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    firestoreRepo.logMessage(
                        role = "model",
                        mode = MessageModes.VIDEO_SCRIPT,
                        content = result,
                        meta = formatLabel
                    )
                    _videoGenState.value = TextGenState.Success(result)
                } else {
                    _videoGenState.value = TextGenState.Error("پاسخی دریافت نشد.")
                }
            } catch (e: TimeoutCancellationException) {
                _videoGenState.value = TextGenState.Error("زمان تولید سناریو تمام شد. دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video script error", e)
                _videoGenState.value = TextGenState.Error(e.localizedMessage ?: "خطا در تولید سناریوی ویدیو.")
            }
        }
    }

    fun generateMusicLyrics(prompt: String, genreLabel: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _musicGenState.value is TextGenState.Loading || _musicGenState.value is TextGenState.Streaming) return
        viewModelScope.launch {
            _musicGenState.value = TextGenState.Loading
            firestoreRepo.logMessage(
                role = "user",
                mode = MessageModes.MUSIC_LYRICS,
                content = clean,
                meta = genreLabel,
                incrementUserCounter = true
            )
            try {
                val result = aiRepo.streamMusicLyrics(clean, genreLabel) { partial ->
                    _musicGenState.value = TextGenState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    firestoreRepo.logMessage(
                        role = "model",
                        mode = MessageModes.MUSIC_LYRICS,
                        content = result,
                        meta = genreLabel
                    )
                    _musicGenState.value = TextGenState.Success(result)
                } else {
                    _musicGenState.value = TextGenState.Error("پاسخی دریافت نشد.")
                }
            } catch (e: TimeoutCancellationException) {
                _musicGenState.value = TextGenState.Error("زمان تولید ترانه تمام شد. دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music lyrics error", e)
                _musicGenState.value = TextGenState.Error(e.localizedMessage ?: "خطا در ساخت ترانه و آکورد.")
            }
        }
    }

    // --- Admin Inspection ---
    fun inspectUserMessages(targetUserId: String) {
        if (!isAdmin) return
        inspectJob?.cancel()
        _inspectedLoading.value = true
        _inspectedUserMessages.value = emptyList()
        inspectJob = viewModelScope.launch {
            firestoreRepo.observeMessages(targetUserId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Inspect user messages error", fsError ?: error)
                    _inspectedLoading.value = false
                    emit(emptyList())
                }
                .collect { msgs ->
                    _inspectedUserMessages.value = msgs
                    _inspectedLoading.value = false
                }
        }
    }

    fun clearInspection() {
        inspectJob?.cancel()
        _inspectedUserMessages.value = emptyList()
        _inspectedLoading.value = false
    }

    fun deleteAdminMessage(targetUserId: String, messageId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            firestoreRepo.deleteMessage(targetUserId, messageId)
        }
    }

    fun deleteAdminUser(targetUserId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            firestoreRepo.deleteUserProfile(targetUserId)
        }
    }

    companion object {
        fun provideFactory(
            firestoreRepo: FirestoreRepository,
            currentUserId: String,
            isAdmin: Boolean
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ArshamViewModel(
                    firestoreRepo = firestoreRepo,
                    aiRepo = ArshamAiRepository(),
                    currentUserId = currentUserId,
                    isAdmin = isAdmin
                )
            }
        }
    }
}
