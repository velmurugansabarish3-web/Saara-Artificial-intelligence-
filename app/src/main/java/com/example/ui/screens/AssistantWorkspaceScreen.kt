package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AssistantMode
import com.example.data.model.ChatMessage
import com.example.data.model.StreamState
import com.example.data.model.UiState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MessageBubble
import com.example.ui.components.SaaraAnimatedOrb
import com.example.ui.components.VoiceHudOverlay
import com.example.ui.components.VoiceHudPhase
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.SoftAmethyst
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlowBrush
import com.example.ui.theme.VividViolet
import com.example.ui.utils.decodeBitmapFromUri
import com.example.ui.utils.formatByteSize
import com.example.ui.utils.readPdfFromUri
import com.example.ui.viewmodel.AttachedImage
import com.example.ui.viewmodel.AttachedPdf
import com.example.ui.viewmodel.SaaraViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@Composable
fun AssistantWorkspaceScreen(
    viewModel: SaaraViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val attachedPdf by viewModel.attachedPdf.collectAsStateWithLifecycle()
    val localSettings by viewModel.localSettings.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var showVoiceHud by remember { mutableStateOf(false) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var hudTranscript by remember { mutableStateOf("") }
    var hudReplyPreview by remember { mutableStateOf("") }
    var voiceStatusError by remember { mutableStateOf<String?>(null) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }
    var isLoadingAttachment by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Text-to-Speech setup
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                isTtsReady = true
            }
        }
        engine
    }

    LaunchedEffect(localSettings.speechRate, isTtsReady) {
        if (isTtsReady) {
            tts.setSpeechRate(localSettings.speechRate)
        }
    }

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                speakingMessageId = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                speakingMessageId = null
            }
        })
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun speakText(text: String, tagId: String) {
        if (!isTtsReady) {
            Toast.makeText(context, "Text-to-Speech engine is initializing.", Toast.LENGTH_SHORT).show()
            return
        }
        if (speakingMessageId == tagId) {
            tts.stop()
            speakingMessageId = null
        } else {
            speakingMessageId = tagId
            val cleanForSpeech = text.replace("```", " ").take(3500)
            tts.speak(cleanForSpeech, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.ttsSpeakRequest.collect { reply ->
            hudReplyPreview = reply
            speakText(reply, "auto_voice_reply")
        }
    }

    LaunchedEffect(streamState) {
        if (streamState is StreamState.Streaming) {
            hudReplyPreview = (streamState as StreamState.Streaming).partialText
        }
    }

    // SpeechRecognizer setup
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceStatusError = null
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                rmsLevel = 0f
            }
            override fun onError(error: Int) {
                isListening = false
                rmsLevel = 0f
                voiceStatusError = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Please speak clearly and try again."
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_NETWORK -> "Network error during speech recognition."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    else -> "Voice capture stopped (code $error)."
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                rmsLevel = 0f
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    hudTranscript = spoken
                    if (showVoiceHud || activeMode == AssistantMode.VOICE) {
                        if (activeMode != AssistantMode.VOICE) {
                            viewModel.selectMode(AssistantMode.VOICE)
                        }
                        hudReplyPreview = ""
                        viewModel.sendMessage(spoken)
                        inputText = ""
                    } else {
                        inputText = spoken
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    hudTranscript = partial
                    if (!showVoiceHud) {
                        inputText = partial
                    }
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startVoiceCapture() {
        showVoiceHud = true
        if (speechRecognizer == null) {
            voiceStatusError = "Speech recognition service is not available on this device. Type below in the Voice HUD for spoken replies."
            return
        }
        if (speakingMessageId != null) {
            tts.stop()
            speakingMessageId = null
        }
        voiceStatusError = null
        hudTranscript = ""
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        isListening = true
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            showVoiceHud = true
            voiceStatusError = "Microphone permission denied. Grant microphone access in Android Settings or type a prompt below."
        }
    }

    fun onMicButtonClick() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            rmsLevel = 0f
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            startVoiceCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoadingAttachment = true
                val bmp = decodeBitmapFromUri(context, uri)
                isLoadingAttachment = false
                if (bmp != null) {
                    viewModel.attachImage(bmp, "Attached Photo")
                } else {
                    Toast.makeText(context, "Unable to decode selected image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoadingAttachment = true
                val result = readPdfFromUri(context, uri)
                isLoadingAttachment = false
                result.onSuccess { pdf ->
                    viewModel.attachPdf(pdf)
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.localizedMessage ?: "Unable to open PDF.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size, streamState) {
        val total = messages.size + if (streamState is StreamState.Streaming || streamState is StreamState.Thinking) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val hudPhase = when {
        isListening -> VoiceHudPhase.LISTENING
        streamState is StreamState.Thinking || streamState is StreamState.Streaming -> VoiceHudPhase.THINKING
        speakingMessageId != null -> VoiceHudPhase.SPEAKING
        else -> VoiceHudPhase.STANDBY
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            // Top Mode Switcher Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistantMode.entries.forEach { mode ->
                        FilterChip(
                            selected = activeMode == mode,
                            onClick = { viewModel.selectMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = modeIconFor(mode),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepVioletContainer,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = SoftAmethyst,
                                containerColor = PurpleCard,
                                labelColor = TextMuted,
                                iconColor = TextMuted
                            ),
                            modifier = Modifier.testTag("mode_chip_${mode.id.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { viewModel.startNewConversation(activeMode) },
                    modifier = Modifier.testTag("new_conversation_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddComment,
                        contentDescription = "New conversation",
                        tint = SoftAmethyst
                    )
                }
            }

            // Contextual PDF / Voice header bar
            if (activeMode == AssistantMode.PDF && attachedPdf == null) {
                PdfUploadPromptCard(
                    isLoading = isLoadingAttachment,
                    onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) }
                )
            }
            if (activeMode == AssistantMode.VOICE) {
                VoiceControlBanner(
                    isListening = isListening,
                    isSpeaking = speakingMessageId != null,
                    onToggleListen = { onMicButtonClick() },
                    onStopSpeech = {
                        tts.stop()
                        speakingMessageId = null
                    }
                )
            }
            if (voiceStatusError != null) {
                ErrorBannerCard(
                    message = voiceStatusError!!,
                    onDismiss = { voiceStatusError = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Message Feed or Mode Empty State
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val mState = messagesState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SoftAmethyst)
                        }
                    }
                    is UiState.Error -> {
                        ErrorBannerCard(
                            message = mState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    is UiState.Success -> {
                        if (messages.isEmpty() && streamState is StreamState.Idle) {
                            ModeEmptyState(
                                mode = activeMode,
                                onStarterClick = { starter ->
                                    viewModel.sendMessage(starter)
                                },
                                onUploadPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                                onStartVoice = { onMicButtonClick() }
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(messages, key = { it.id }) { msg ->
                                    MessageBubble(
                                        isUser = msg.isUser,
                                        content = msg.content,
                                        attachmentLabel = msg.attachmentLabel,
                                        isCurrentlySpeaking = speakingMessageId == msg.id,
                                        onSpeakClick = if (!msg.isUser) {
                                            { speakText(msg.content, msg.id) }
                                        } else null,
                                        onCopied = { note ->
                                            Toast.makeText(context, note, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }

                                when (val s = streamState) {
                                    is StreamState.Thinking -> {
                                        item(key = "streaming_thinking") {
                                            ThinkingIndicatorRow()
                                        }
                                    }
                                    is StreamState.Streaming -> {
                                        item(key = "streaming_live") {
                                            MessageBubble(
                                                isUser = false,
                                                content = s.partialText,
                                                attachmentLabel = null,
                                                isStreaming = true
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }

            // Stream error banner
            if (streamState is StreamState.Error) {
                ErrorBannerCard(
                    message = (streamState as StreamState.Error).message,
                    onDismiss = { viewModel.clearStreamError() },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Attachment preview chips
            if (attachedImage != null || attachedPdf != null) {
                AttachmentPreviewStrip(
                    attachedImage = attachedImage,
                    attachedPdf = attachedPdf,
                    onRemoveImage = { viewModel.clearAttachedImage() },
                    onRemovePdf = { viewModel.clearAttachedPdf() }
                )
            }

            // Suggested Quick Prompt Chips
            QuickPromptChipsRow(
                activeMode = activeMode,
                hasMessages = messages.isNotEmpty(),
                isBusy = streamState is StreamState.Thinking || streamState is StreamState.Streaming,
                onPromptSelected = { promptText ->
                    viewModel.sendMessage(promptText)
                }
            )

            // Composer Bar
            ComposerBar(
                inputText = inputText,
                onInputChange = { inputText = it },
                activeMode = activeMode,
                isBusy = streamState is StreamState.Thinking || streamState is StreamState.Streaming,
                isListening = isListening,
                onPickImage = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                onMicClick = { onMicButtonClick() },
                onSendClick = {
                    viewModel.sendMessage(inputText)
                    inputText = ""
                }
            )
        }
    }

        VoiceHudOverlay(
            visible = showVoiceHud,
            phase = hudPhase,
            rmsLevel = rmsLevel,
            transcript = hudTranscript,
            assistantPreview = hudReplyPreview,
            errorMessage = voiceStatusError ?: (streamState as? StreamState.Error)?.message,
            speechAvailable = speechRecognizer != null,
            onDismissError = {
                voiceStatusError = null
                viewModel.clearStreamError()
            },
            onPrimaryAction = {
                when (hudPhase) {
                    VoiceHudPhase.LISTENING -> {
                        speechRecognizer?.stopListening()
                        isListening = false
                        rmsLevel = 0f
                    }
                    VoiceHudPhase.THINKING -> Unit
                    VoiceHudPhase.SPEAKING, VoiceHudPhase.STANDBY -> {
                        onMicButtonClick()
                    }
                }
            },
            onStopSpeaking = {
                tts.stop()
                speakingMessageId = null
            },
            onSendTypedPrompt = { typed ->
                hudTranscript = typed
                hudReplyPreview = ""
                if (activeMode != AssistantMode.VOICE) {
                    viewModel.selectMode(AssistantMode.VOICE)
                }
                viewModel.sendMessage(typed)
            },
            onMinimizeToChat = {
                speechRecognizer?.stopListening()
                isListening = false
                rmsLevel = 0f
                showVoiceHud = false
            },
            onClose = {
                speechRecognizer?.stopListening()
                isListening = false
                rmsLevel = 0f
                tts.stop()
                speakingMessageId = null
                showVoiceHud = false
            }
        )
    }
}

@Composable
private fun ModeEmptyState(
    mode: AssistantMode,
    onStarterClick: (String) -> Unit,
    onUploadPdf: () -> Unit,
    onStartVoice: () -> Unit
) {
    val starters = remember(mode) {
        when (mode) {
            AssistantMode.CHAT -> listOf(
                "Plan a focused 7-day routine for learning mobile app design",
                "Compare solid-state batteries with lithium-ion cells concisely",
                "Draft a thoughtful project kickoff email for a product launch"
            )
            AssistantMode.STUDY -> listOf(
                "Explain Bayes' theorem step-by-step with a medical test example",
                "Quiz me with 4 practice questions on cellular respiration",
                "Break down Big-O time complexity for sorting algorithms"
            )
            AssistantMode.CODING -> listOf(
                "Write a Kotlin coroutine retry helper with exponential backoff",
                "Explain clean MVVM state management patterns in Jetpack Compose",
                "Write a Python script that parses CSV rows and summarizes totals"
            )
            AssistantMode.PDF -> listOf(
                "Summarize this PDF into 5 executive bullet points",
                "Extract key dates, action items, and conclusions from the PDF",
                "Explain the technical sections of this document in plain language"
            )
            AssistantMode.VOICE -> listOf(
                "Give me a quick 30-second morning briefing on productive habits",
                "Help me practice answering a software engineering interview prompt"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SaaraAnimatedOrb(size = 76.dp, isActive = false)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "SAARA ${mode.label}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mode.shortDescription,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (mode == AssistantMode.PDF) {
            Button(
                onClick = onUploadPdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select PDF Document")
            }
        } else if (mode == AssistantMode.VOICE) {
            Button(
                onClick = onStartVoice,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("launch_voice_hud_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Voice HUD")
            }
        }

        starters.forEach { prompt ->
            Surface(
                color = PurpleCard.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { onStarterClick(prompt) }
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
private fun PdfUploadPromptCard(
    isLoading: Boolean,
    onPickPdf: () -> Unit
) {
    Surface(
        color = PurpleCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyanSpark.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                tint = CyanSpark,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PDF Document Analysis",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Attach a PDF (up to 19 MB) to summarize or ask questions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            OutlinedButton(
                onClick = onPickPdf,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("pdf_upload_button")
            ) {
                Text(if (isLoading) "Loading..." else "Upload")
            }
        }
    }
}

@Composable
private fun VoiceControlBanner(
    isListening: Boolean,
    isSpeaking: Boolean,
    onToggleListen: () -> Unit,
    onStopSpeech: () -> Unit
) {
    Surface(
        color = if (isListening) DeepVioletContainer else PurpleCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isListening) VividViolet else PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (isListening) CyanSpark else SoftAmethyst,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isListening) "Listening..." else "Voice Assistant Ready",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isListening) "Speak your question now" else "Replies speak aloud automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            if (isSpeaking) {
                IconButton(onClick = onStopSpeech) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop speaking",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            OutlinedButton(
                onClick = onToggleListen,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("voice_listen_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isListening) "Stop" else "Voice HUD")
            }
        }
    }
}

@Composable
private fun ThinkingIndicatorRow() {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = SoftAmethyst,
            strokeWidth = 2.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "SAARA AI is thinking...",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = SoftAmethyst
        )
    }
}

@Composable
private fun AttachmentPreviewStrip(
    attachedImage: AttachedImage?,
    attachedPdf: AttachedPdf?,
    onRemoveImage: () -> Unit,
    onRemovePdf: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (attachedImage != null) {
            Surface(
                color = PurpleCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = attachedImage.bitmap.asImageBitmap(),
                        contentDescription = "Attached image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = attachedImage.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onRemoveImage, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove image",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (attachedPdf != null) {
            Surface(
                color = PurpleCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyanSpark.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (attachedPdf.previewBitmap != null) {
                        Image(
                            bitmap = attachedPdf.previewBitmap.asImageBitmap(),
                            contentDescription = "PDF page 1 preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp, 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = CyanSpark,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = attachedPdf.fileName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 160.dp)
                        )
                        Text(
                            text = formatByteSize(attachedPdf.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanSpark
                        )
                    }
                    IconButton(onClick = onRemovePdf, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove PDF",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class QuickPromptItem(
    val label: String,
    val prompt: String,
    val icon: ImageVector
)

@Composable
private fun QuickPromptChipsRow(
    activeMode: AssistantMode,
    hasMessages: Boolean,
    isBusy: Boolean,
    onPromptSelected: (String) -> Unit
) {
    val chips = remember(activeMode, hasMessages) {
        val followUps = if (hasMessages) {
            listOf(
                QuickPromptItem("Summarize", "Summarize our conversation so far in 5 crisp bullet points.", Icons.Rounded.Summarize),
                QuickPromptItem("Explain simpler", "Explain your last answer in simpler terms with a concrete example.", Icons.Rounded.Lightbulb),
                QuickPromptItem("Next steps", "What are the best next steps or action items based on this?", Icons.Rounded.Checklist)
            )
        } else {
            emptyList()
        }

        val modePrompts = when (activeMode) {
            AssistantMode.CHAT -> listOf(
                QuickPromptItem("Daily plan", "Create a focused daily schedule to boost my productivity.", Icons.Rounded.Bolt),
                QuickPromptItem("Write email", "Draft a polite, concise professional follow-up email.", Icons.Rounded.EditNote),
                QuickPromptItem("Brainstorm", "Brainstorm 5 creative weekend project ideas I can start today.", Icons.Rounded.AutoAwesome),
                QuickPromptItem("Pros & cons", "Help me compare the pros and cons of remote vs hybrid work.", Icons.Rounded.Lightbulb),
                QuickPromptItem("Key summary", "Summarize 5 essential habits for learning any new skill faster.", Icons.Rounded.Summarize)
            )
            AssistantMode.STUDY -> listOf(
                QuickPromptItem("Quiz me", "Give me a 5-question multiple-choice quiz on general science.", Icons.Rounded.Quiz),
                QuickPromptItem("Step-by-step", "Explain how to solve quadratic equations step by step.", Icons.Rounded.School),
                QuickPromptItem("Concept map", "Break down the core concepts of photosynthesis simply.", Icons.Rounded.Lightbulb),
                QuickPromptItem("Study tips", "Share 4 evidence-based study techniques for retaining complex material.", Icons.Rounded.Checklist)
            )
            AssistantMode.CODING -> listOf(
                QuickPromptItem("Debug tip", "Explain common causes and fixes for NullPointerException in Kotlin.", Icons.Rounded.BugReport),
                QuickPromptItem("Write helper", "Write a clean Kotlin coroutine retry helper with exponential backoff.", Icons.Rounded.Code),
                QuickPromptItem("Optimize UI", "List top best practices to prevent unnecessary Jetpack Compose recompositions.", Icons.Rounded.Bolt),
                QuickPromptItem("Code review", "Give me a practical checklist for reviewing pull requests.", Icons.Rounded.Checklist)
            )
            AssistantMode.PDF -> listOf(
                QuickPromptItem("Summarize PDF", "Summarize the uploaded PDF into 5 executive bullet points.", Icons.Rounded.Summarize),
                QuickPromptItem("Action items", "Extract all key dates, deadlines, and action items from this PDF.", Icons.Rounded.Checklist),
                QuickPromptItem("Key takeaways", "What are the main conclusions and insights from this PDF?", Icons.Rounded.Lightbulb),
                QuickPromptItem("Plain English", "Explain the technical sections of this PDF in simple language.", Icons.Rounded.AutoAwesome)
            )
            AssistantMode.VOICE -> listOf(
                QuickPromptItem("Morning brief", "Give me a crisp 30-second briefing on staying focused today.", Icons.Rounded.GraphicEq),
                QuickPromptItem("Quick fact", "Tell me one fascinating science fact in under 3 sentences.", Icons.Rounded.AutoAwesome),
                QuickPromptItem("Interview prep", "Ask me a common software engineering interview question to practice.", Icons.Rounded.Mic),
                QuickPromptItem("Speaking tips", "Share 3 practical tips for confident public speaking.", Icons.Rounded.RecordVoiceOver)
            )
        }

        followUps + modePrompts
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_prompt_chips_row")
    ) {
        itemsIndexed(chips, key = { index, item -> "${activeMode.id}_${index}_${item.label}" }) { index, item ->
            Surface(
                onClick = { onPromptSelected(item.prompt) },
                enabled = !isBusy,
                color = PurpleCard.copy(alpha = 0.9f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isBusy) PurpleBorder.copy(alpha = 0.4f) else PurpleBorder
                ),
                modifier = Modifier.testTag("quick_prompt_chip_$index")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (index % 2 == 0) SoftAmethyst else CyanSpark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isBusy) TextMuted else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    activeMode: AssistantMode,
    isBusy: Boolean,
    isListening: Boolean,
    onPickImage: () -> Unit,
    onPickPdf: () -> Unit,
    onMicClick: () -> Unit,
    onSendClick: () -> Unit
) {
    Surface(
        color = PurpleCard.copy(alpha = 0.94f),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPickImage,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Attach photo",
                        tint = SoftAmethyst
                    )
                }

                IconButton(
                    onClick = onPickPdf,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("attach_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = "Attach PDF",
                        tint = CyanSpark
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = when (activeMode) {
                                AssistantMode.CHAT -> "Ask SAARA AI anything..."
                                AssistantMode.STUDY -> "Enter a topic, formula, or question..."
                                AssistantMode.CODING -> "Describe code to write or debug..."
                                AssistantMode.PDF -> "Ask about your uploaded PDF..."
                                AssistantMode.VOICE -> "Speak or type your request..."
                            },
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = PurpleBorder,
                        focusedContainerColor = ObsidianBlack.copy(alpha = 0.65f),
                        unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_prompt_input")
                )

                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isListening) VividViolet else Color.Transparent)
                        .testTag("mic_input_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Voice input",
                        tint = if (isListening) Color.White else SoftAmethyst
                    )
                }

                IconButton(
                    onClick = onSendClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(VioletGlowBrush)
                        .testTag("send_prompt_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send prompt",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
