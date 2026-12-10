package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AssistantMode(
    val id: String,
    val label: String,
    val shortDescription: String
) {
    CHAT(
        id = "CHAT",
        label = "AI Chat",
        shortDescription = "Conversational intelligence & multimodal vision"
    ),
    STUDY(
        id = "STUDY",
        label = "Study",
        shortDescription = "Step-by-step tutoring, quizzes & exam prep"
    ),
    CODING(
        id = "CODING",
        label = "Coding",
        shortDescription = "Architecture, debugging & clean code generation"
    ),
    PDF(
        id = "PDF",
        label = "PDF",
        shortDescription = "Upload & summarize PDFs with Q&A"
    ),
    VOICE(
        id = "VOICE",
        label = "Voice",
        shortDescription = "Hands-free speech input & spoken replies"
    );

    companion object {
        fun fromRaw(raw: String?): AssistantMode =
            entries.firstOrNull { it.id == raw } ?: CHAT
    }
}

enum class PreferredWorkspaceMode(val id: String, val label: String) {
    CHAT("CHAT", "AI Chat"),
    STUDY("STUDY", "Study Assistant"),
    CODING("CODING", "Coding Assistant"),
    PDF("PDF", "PDF Assistant"),
    VOICE("VOICE", "Voice Assistant"),
    IMAGE("IMAGE", "Image Studio");

    companion object {
        fun fromRaw(raw: String?): PreferredWorkspaceMode =
            entries.firstOrNull { it.id == raw } ?: CHAT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredMode: String = PreferredWorkspaceMode.CHAT.id,
    val ttsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = AssistantMode.CHAT.id,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val assistantMode: AssistantMode
        get() = AssistantMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val mode: String = AssistantMode.CHAT.id,
    val attachmentLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isUser: Boolean
        get() = role == "user"
}

data class VideoScene(
    val sceneNumber: Int,
    val durationSeconds: Int,
    val visualPrompt: String,
    val cameraMovement: String,
    val narration: String
)

data class VideoStoryboard(
    val title: String,
    val styleSummary: String,
    val aspectRatio: String,
    val scenes: List<VideoScene>,
    val providerIntegrationPrompt: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface StreamState {
    data object Idle : StreamState
    data object Thinking : StreamState
    data class Streaming(val partialText: String) : StreamState
    data class Error(val message: String) : StreamState
}
