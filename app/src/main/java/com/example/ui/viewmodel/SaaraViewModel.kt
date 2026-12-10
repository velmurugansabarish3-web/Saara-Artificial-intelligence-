package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AssistantMode
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.PreferredWorkspaceMode
import com.example.data.model.StreamState
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.preferences.LocalAppSettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AiRepository
import com.example.data.repository.FirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SaaraViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

data class AttachedImage(
    val bitmap: Bitmap,
    val label: String
)

data class AttachedPdf(
    val fileName: String,
    val sizeBytes: Long,
    val bytes: ByteArray,
    val previewBitmap: Bitmap?
)

@OptIn(ExperimentalCoroutinesApi::class)
class SaaraViewModel(
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhotoUrl: String?,
    private val firestoreRepository: FirestoreRepository,
    private val aiRepository: AiRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _activeMode = MutableStateFlow(AssistantMode.CHAT)
    val activeMode: StateFlow<AssistantMode> = _activeMode.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _streamState = MutableStateFlow<StreamState>(StreamState.Idle)
    val streamState: StateFlow<StreamState> = _streamState.asStateFlow()

    private val _attachedImage = MutableStateFlow<AttachedImage?>(null)
    val attachedImage: StateFlow<AttachedImage?> = _attachedImage.asStateFlow()

    private val _attachedPdf = MutableStateFlow<AttachedPdf?>(null)
    val attachedPdf: StateFlow<AttachedPdf?> = _attachedPdf.asStateFlow()

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    private val _ttsSpeakRequest = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val ttsSpeakRequest: SharedFlow<String> = _ttsSpeakRequest.asSharedFlow()

    val localSettings: StateFlow<LocalAppSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LocalAppSettings()
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        firestoreRepository.observeConversations(currentUserId)
            .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing conversations", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load chat history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                firestoreRepository.observeMessages(currentUserId, convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load messages"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    private var appliedInitialMode = false

    init {
        viewModelScope.launch {
            val result = firestoreRepository.ensureUserProfile(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            )
            if (result.isFailure) {
                Log.w(TAG, "Failed to sync user profile on init", result.exceptionOrNull())
            }
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                if (!appliedInitialMode && state is UiState.Success) {
                    val pref = state.data?.preferredMode
                    if (pref != null && pref != PreferredWorkspaceMode.IMAGE.id) {
                        _activeMode.value = AssistantMode.fromRaw(pref)
                    }
                    appliedInitialMode = true
                }
            }
        }
    }

    fun selectMode(mode: AssistantMode) {
        _activeMode.value = mode
        if (_streamState.value is StreamState.Error) {
            _streamState.value = StreamState.Idle
        }
    }

    fun startNewConversation(mode: AssistantMode = _activeMode.value) {
        _activeConversationId.value = null
        _activeMode.value = mode
        _streamState.value = StreamState.Idle
        _attachedImage.value = null
        _attachedPdf.value = null
    }

    fun openConversation(conversation: Conversation) {
        _activeConversationId.value = conversation.id
        _activeMode.value = conversation.assistantMode
        _streamState.value = StreamState.Idle
    }

    fun attachImage(bitmap: Bitmap, label: String) {
        _attachedImage.value = AttachedImage(bitmap, label)
    }

    fun clearAttachedImage() {
        _attachedImage.value = null
    }

    fun attachPdf(pdf: AttachedPdf) {
        _attachedPdf.value = pdf
        _activeMode.value = AssistantMode.PDF
    }

    fun clearAttachedPdf() {
        _attachedPdf.value = null
    }

    fun clearStreamError() {
        if (_streamState.value is StreamState.Error) {
            _streamState.value = StreamState.Idle
        }
    }

    fun sendMessage(rawPrompt: String) {
        val trimmed = rawPrompt.trim()
        val image = _attachedImage.value
        val pdf = _attachedPdf.value
        if (trimmed.isEmpty() && image == null && pdf == null) return
        if (_streamState.value is StreamState.Thinking || _streamState.value is StreamState.Streaming) return

        val effectivePrompt = when {
            trimmed.isNotEmpty() -> trimmed
            pdf != null -> "Please provide a structured summary and key takeaways of this PDF document."
            else -> "Please analyze and describe this image in detail."
        }

        val mode = _activeMode.value
        val attachmentLabel = listOfNotNull(
            image?.let { "Image: ${it.label}" },
            pdf?.let { "PDF: ${it.fileName}" }
        ).joinToString(" • ").ifBlank { null }

        val priorMessages = (messagesState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _streamState.value = StreamState.Thinking
            try {
                val existingConvId = _activeConversationId.value
                val convId = if (existingConvId.isNullOrBlank()) {
                    val created = firestoreRepository.createConversation(
                        title = effectivePrompt.replace('\n', ' ').take(60),
                        mode = mode,
                        preview = effectivePrompt.take(120)
                    )
                    created.getOrElse { err ->
                        _streamState.value = StreamState.Error(
                            err.localizedMessage ?: "Could not save conversation to cloud."
                        )
                        return@launch
                    }
                } else {
                    existingConvId
                }

                _activeConversationId.value = convId

                val userSave = firestoreRepository.appendMessageAndUpdateConversation(
                    conversationId = convId,
                    role = "user",
                    content = effectivePrompt,
                    mode = mode,
                    attachmentLabel = attachmentLabel,
                    newTitleIfFirst = if (existingConvId.isNullOrBlank()) effectivePrompt.take(60) else null
                )
                if (userSave.isFailure) {
                    val err = userSave.exceptionOrNull()
                    _streamState.value = StreamState.Error(
                        err?.localizedMessage ?: "Failed to save message."
                    )
                    return@launch
                }

                // Clear attachments once dispatched
                _attachedImage.value = null
                _attachedPdf.value = null

                val reply = aiRepository.streamAssistantReply(
                    mode = mode,
                    historyMessages = priorMessages,
                    userPrompt = effectivePrompt,
                    attachedImage = image?.bitmap,
                    attachedPdfBytes = pdf?.bytes,
                    onPartialText = { partial ->
                        _streamState.value = StreamState.Streaming(partial)
                    }
                )

                if (reply.isBlank()) {
                    _streamState.value = StreamState.Error("Gemini returned an empty response.")
                    return@launch
                }

                val modelSave = firestoreRepository.appendMessageAndUpdateConversation(
                    conversationId = convId,
                    role = "model",
                    content = reply,
                    mode = mode,
                    attachmentLabel = null
                )
                if (modelSave.isFailure) {
                    _statusMessage.tryEmit("Reply received, but cloud sync failed.")
                }

                _streamState.value = StreamState.Idle

                val ttsEnabled = (userProfileState.value as? UiState.Success)?.data?.ttsEnabled ?: true
                if (mode == AssistantMode.VOICE && ttsEnabled) {
                    _ttsSpeakRequest.tryEmit(reply)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _streamState.value = StreamState.Error(
                    "Request timed out after trying primary and fallback models. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate assistant reply", e)
                _streamState.value = StreamState.Error(
                    e.localizedMessage ?: "Unable to get response from Gemini."
                )
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            val res = firestoreRepository.deleteConversation(conversationId)
            if (res.isSuccess) {
                if (_activeConversationId.value == conversationId) {
                    _activeConversationId.value = null
                }
                _statusMessage.tryEmit("Conversation deleted.")
            } else {
                _statusMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to delete conversation."
                )
            }
        }
    }

    fun saveProfilePreferences(
        displayName: String,
        preferredMode: PreferredWorkspaceMode,
        ttsEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = firestoreRepository.updateProfilePreferences(
                displayName = displayName,
                preferredMode = preferredMode,
                ttsEnabled = ttsEnabled
            )
            if (res.isSuccess) {
                _statusMessage.tryEmit("Profile & settings saved.")
            } else {
                _statusMessage.tryEmit(
                    res.exceptionOrNull()?.localizedMessage ?: "Failed to save settings."
                )
            }
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            preferencesRepository.setSpeechRate(rate)
        }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHapticFeedback(enabled)
        }
    }

    fun resetLocalPreferences() {
        viewModelScope.launch {
            preferencesRepository.resetDefaults()
            _statusMessage.tryEmit("Local device preferences reset.")
        }
    }

    companion object {
        fun provideFactory(
            currentUserId: String,
            displayName: String,
            email: String?,
            photoUrl: String?,
            firestoreRepository: FirestoreRepository,
            aiRepository: AiRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SaaraViewModel(
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialPhotoUrl = photoUrl,
                    firestoreRepository = firestoreRepository,
                    aiRepository = aiRepository,
                    preferencesRepository = preferencesRepository
                )
            }
        }
    }
}
