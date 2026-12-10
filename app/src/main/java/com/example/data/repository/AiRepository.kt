package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AssistantMode
import com.example.data.model.ChatMessage
import com.example.data.model.VideoScene
import com.example.data.model.VideoStoryboard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ImageAspectOption(val label: String, val ratio: AspectRatio) {
    SQUARE("1:1 Square", AspectRatio.SQUARE_1x1),
    LANDSCAPE("16:9 Wide", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("9:16 Story", AspectRatio.PORTRAIT_9x16),
    CLASSIC("4:3 Frame", AspectRatio.LANDSCAPE_4x3),
    POSTER("3:4 Poster", AspectRatio.PORTRAIT_3x4)
}

class AiRepository {

    private fun systemPromptFor(mode: AssistantMode): Content = content("system") {
        val instruction = when (mode) {
            AssistantMode.CHAT ->
                "You are SAARA AI, an intelligent, refined, and helpful personal AI assistant. Provide clear, accurate, well-structured answers."
            AssistantMode.STUDY ->
                "You are SAARA AI in Study Assistant mode. Act as a patient, expert tutor: break complex concepts down step-by-step, verify reasoning, show formulas or worked examples clearly, and end with a quick check-for-understanding question or key takeaway."
            AssistantMode.CODING ->
                "You are SAARA AI in Coding Assistant mode. Act as a senior software engineer. Write clean, production-grade code in fenced markdown code blocks (e.g. ```kotlin), explain architecture and edge cases concisely, and highlight time/space trade-offs when relevant."
            AssistantMode.PDF ->
                "You are SAARA AI in PDF Document Assistant mode. Carefully read the attached PDF document, ground every answer strictly in the document content, organize summaries with clear headings and bullet points, and explicitly state if a requested detail does not appear in the PDF."
            AssistantMode.VOICE ->
                "You are SAARA AI in Voice Assistant mode. Keep responses conversational, concise, and natural to listen to aloud—avoid dense markdown tables or ASCII art."
        }
        text(instruction)
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        mode: AssistantMode
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPromptFor(mode)
    )

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short production title for the video concept"),
            "styleSummary" to Schema.string(description = "Visual tone, lighting, palette, and pacing notes"),
            "aspectRatio" to Schema.string(description = "Aspect ratio string like 16:9 or 9:16"),
            "providerIntegrationPrompt" to Schema.string(description = "Single master prompt ready to send to an external video generation API"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "Sequential scene index starting at 1"),
                        "durationSeconds" to Schema.integer(description = "Duration of this shot in seconds"),
                        "visualPrompt" to Schema.string(description = "Detailed visual generation prompt for this scene"),
                        "cameraMovement" to Schema.string(description = "Camera framing and motion direction"),
                        "narration" to Schema.string(description = "Voiceover or audio cue for this scene")
                    )
                ),
                description = "3 to 5 sequential storyboard scenes"
            )
        )
    )

    private fun storyboardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = storyboardConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = storyboardConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAssistantReply(
        mode: AssistantMode,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap? = null,
        attachedPdfBytes: ByteArray? = null,
        onPartialText: (String) -> Unit
    ): String {
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, mode)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, mode)

        val sdkHistory = historyMessages.takeLast(20).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.content)
            }
        }

        val currentUserContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            if (attachedPdfBytes != null) {
                inlineData(attachedPdfBytes, "application/pdf")
            }
            text(userPrompt)
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(currentUserContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        sourceImage: Bitmap? = null
    ): Bitmap {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectOption.ratio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (sourceImage != null) {
                imageModel.generateContent(
                    content {
                        image(sourceImage)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }

            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            imagePart?.image
                ?: throw IllegalStateException("The image model did not return an image. Please refine your prompt.")
        }
    }

    suspend fun generateVideoStoryboard(
        concept: String,
        visualStyle: String,
        aspectRatio: String,
        durationLabel: String
    ): VideoStoryboard {
        val prompt = """
            Create a structured AI video storyboard and master generation prompt.
            Concept: $concept
            Visual style: $visualStyle
            Target aspect ratio: $aspectRatio
            Target total duration: $durationLabel
            Break into 3 to 5 cohesive scenes whose durations sum approximately to $durationLabel.
        """.trimIndent()

        val jsonString = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Model returned an empty storyboard.")
        }

        val json = JSONObject(jsonString)
        val scenesArray = json.getJSONArray("scenes")
        val scenes = (0 until scenesArray.length()).map { idx ->
            val s = scenesArray.getJSONObject(idx)
            VideoScene(
                sceneNumber = s.optInt("sceneNumber", idx + 1),
                durationSeconds = s.optInt("durationSeconds", 3),
                visualPrompt = s.optString("visualPrompt", ""),
                cameraMovement = s.optString("cameraMovement", ""),
                narration = s.optString("narration", "")
            )
        }

        return VideoStoryboard(
            title = json.optString("title", "Untitled Storyboard"),
            styleSummary = json.optString("styleSummary", visualStyle),
            aspectRatio = json.optString("aspectRatio", aspectRatio),
            scenes = scenes,
            providerIntegrationPrompt = json.optString("providerIntegrationPrompt", concept)
        )
    }
}
