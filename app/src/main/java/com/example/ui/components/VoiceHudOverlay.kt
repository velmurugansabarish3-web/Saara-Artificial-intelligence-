package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.SoftAmethyst
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlowBrush
import com.example.ui.theme.VividViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class VoiceHudPhase(val label: String) {
    STANDBY("VOICE STANDBY"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING")
}

@Composable
fun VoiceHudOverlay(
    visible: Boolean,
    phase: VoiceHudPhase,
    rmsLevel: Float,
    transcript: String,
    assistantPreview: String,
    errorMessage: String?,
    speechAvailable: Boolean,
    onDismissError: () -> Unit,
    onPrimaryAction: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendTypedPrompt: (String) -> Unit,
    onMinimizeToChat: () -> Unit,
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260)),
        exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200))
    ) {
        BackHandler(enabled = visible) {
            onClose()
        }

        var fallbackInput by remember { mutableStateOf("") }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.97f),
                            Color(0xFF120826).copy(alpha = 0.97f),
                            ObsidianBlack.copy(alpha = 0.98f)
                        )
                    )
                )
                // Consume background clicks so HUD acts as a true modal overlay
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .testTag("voice_hud_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top HUD Telemetry Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PurpleCard.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            when (phase) {
                                VoiceHudPhase.LISTENING -> CyanSpark.copy(alpha = 0.7f)
                                VoiceHudPhase.SPEAKING -> VividViolet.copy(alpha = 0.8f)
                                VoiceHudPhase.THINKING -> SoftAmethyst.copy(alpha = 0.7f)
                                VoiceHudPhase.STANDBY -> PurpleBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (phase) {
                                            VoiceHudPhase.LISTENING -> CyanSpark
                                            VoiceHudPhase.SPEAKING -> EmeraldSuccess
                                            VoiceHudPhase.THINKING -> SoftAmethyst
                                            VoiceHudPhase.STANDBY -> TextMuted
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SAARA HUD • ${phase.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PurpleCard.copy(alpha = 0.85f))
                            .testTag("voice_hud_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Voice HUD",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Center Orbital HUD + Animated Wave Visualizer
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    VoiceOrbAndWaveVisualizer(
                        phase = phase,
                        rmsLevel = rmsLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = when (phase) {
                            VoiceHudPhase.LISTENING -> "Listening to you..."
                            VoiceHudPhase.THINKING -> "SAARA AI is thinking..."
                            VoiceHudPhase.SPEAKING -> "SAARA AI is speaking"
                            VoiceHudPhase.STANDBY -> if (speechAvailable) "Tap the mic orb to speak" else "Voice recognition unavailable on device"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live Transcript & Reply Card
                    if (transcript.isNotBlank() || assistantPreview.isNotBlank()) {
                        Surface(
                            color = PurpleCard.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (transcript.isNotBlank()) {
                                    Text(
                                        text = "YOU",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanSpark
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = transcript,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (transcript.isNotBlank() && assistantPreview.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                if (assistantPreview.isNotBlank()) {
                                    Text(
                                        text = "SAARA AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftAmethyst
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = assistantPreview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 8,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ErrorBannerCard(
                            message = errorMessage,
                            onDismiss = onDismissError
                        )
                    }

                    // Fallback quick voice-prompt input if device lacks SpeechRecognizer
                    if (!speechAvailable) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = fallbackInput,
                                onValueChange = { fallbackInput = it },
                                placeholder = {
                                    Text("Type a prompt for spoken reply...", color = TextMuted)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricViolet,
                                    unfocusedBorderColor = PurpleBorder,
                                    focusedContainerColor = PurpleCard,
                                    unfocusedContainerColor = PurpleCard.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val clean = fallbackInput.trim()
                                    if (clean.isNotEmpty()) {
                                        fallbackInput = ""
                                        onSendTypedPrompt(clean)
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VioletGlowBrush)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send voice prompt",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Bottom Interactive Control Dock
                Surface(
                    color = PurpleCard.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Minimize to text conversation
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = onMinimizeToChat,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.6f))
                                    .testTag("voice_hud_view_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = "View chat transcript",
                                    tint = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Transcript",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        // Primary Orbital Action Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(
                                    if (phase == VoiceHudPhase.LISTENING) {
                                        Brush.linearGradient(listOf(CyanSpark, ElectricViolet))
                                    } else {
                                        VioletGlowBrush
                                    }
                                )
                                .clickable { onPrimaryAction() }
                                .testTag("voice_hud_primary_button")
                        ) {
                            when (phase) {
                                VoiceHudPhase.THINKING -> {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                VoiceHudPhase.LISTENING -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Stop listening",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                VoiceHudPhase.SPEAKING -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Interrupt and speak",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                VoiceHudPhase.STANDBY -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Start listening",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        // Stop Speaking / Audio Output Control
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = onStopSpeaking,
                                enabled = phase == VoiceHudPhase.SPEAKING,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (phase == VoiceHudPhase.SPEAKING) {
                                            DeepVioletContainer
                                        } else {
                                            ObsidianBlack.copy(alpha = 0.6f)
                                        }
                                    )
                                    .testTag("voice_hud_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (phase == VoiceHudPhase.SPEAKING) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (phase == VoiceHudPhase.SPEAKING) {
                                        "Mute audio response"
                                    } else {
                                        "Voice output ready"
                                    },
                                    tint = if (phase == VoiceHudPhase.SPEAKING) {
                                        CyanSpark
                                    } else {
                                        TextMuted
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (phase == VoiceHudPhase.SPEAKING) "Stop Voice" else "Audio On",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceOrbAndWaveVisualizer(
    phase: VoiceHudPhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hud_wave")

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val speakingPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speaking_pulse"
    )

    val targetEnergy = when (phase) {
        VoiceHudPhase.LISTENING -> (0.28f + rmsLevel * 0.72f).coerceIn(0.25f, 1.0f)
        VoiceHudPhase.SPEAKING -> speakingPulse
        VoiceHudPhase.THINKING -> 0.42f
        VoiceHudPhase.STANDBY -> 0.14f
    }

    val smoothEnergy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "smooth_energy"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val orbRadius = (minOf(w, h) * 0.25f) * (1f + smoothEnergy * 0.14f)

            // Ambient radial aura behind HUD orb & waves
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricViolet.copy(alpha = 0.26f + smoothEnergy * 0.24f),
                        VividViolet.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.56f
                ),
                radius = minOf(w, h) * 0.56f,
                center = Offset(cx, cy)
            )

            // Dual-layer animated horizontal audio sine waves
            val waveAmplitude = (h * 0.18f) * smoothEnergy
            val layers = listOf(
                Triple(ElectricViolet.copy(alpha = 0.85f), 2.1f, 3.2.dp.toPx()),
                Triple(CyanSpark.copy(alpha = 0.72f), 3.1f, 2.2.dp.toPx()),
                Triple(SoftAmethyst.copy(alpha = 0.55f), 1.4f, 1.8.dp.toPx())
            )

            layers.forEachIndexed { idx, (color, freqMultiplier, strokePx) ->
                val path = Path()
                val steps = 72
                val phaseOffset = wavePhase * (if (idx % 2 == 0) 1f else -1.35f) + idx * 1.1f
                for (i in 0..steps) {
                    val progress = i / steps.toFloat()
                    val x = progress * w
                    // Smooth taper envelope near edges
                    val envelope = sin(progress * PI).toFloat()
                    val yOffset = sin(progress * 2f * PI * freqMultiplier + phaseOffset).toFloat() *
                        waveAmplitude * envelope * (1f - idx * 0.18f)
                    val y = cy + yOffset
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Symmetric spectrum equalizer bars flanking the central orb
            val barCount = 24
            val barSpacing = w / (barCount + 4)
            val barWidth = 3.5.dp.toPx()
            for (i in 0 until barCount) {
                val nx = (i - barCount / 2f) / (barCount / 2f)
                val x = cx + nx * (w * 0.44f)
                if (abs(x - cx) > orbRadius * 1.12f) {
                    val waveSample = abs(sin(wavePhase * 1.6f + i * 0.55f))
                    val barHeight = (10.dp.toPx() + (h * 0.32f) * smoothEnergy * waveSample)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(CyanSpark, ElectricViolet, SoftAmethyst)
                        ),
                        topLeft = Offset(x - barWidth / 2f, cy - barHeight / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth, barWidth),
                        alpha = 0.65f
                    )
                }
            }

            // Rotating outer HUD radar ring
            val outerRingRadius = orbRadius * 1.32f
            val tickCount = 36
            for (i in 0 until tickCount) {
                val angleRad = ((i * (360f / tickCount) + ringRotation) * PI / 180.0).toFloat()
                val isMajor = i % 3 == 0
                val r1 = outerRingRadius
                val r2 = outerRingRadius + if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                drawLine(
                    color = if (isMajor) CyanSpark.copy(alpha = 0.65f) else SoftAmethyst.copy(alpha = 0.32f),
                    start = Offset(cx + cos(angleRad) * r1, cy + sin(angleRad) * r1),
                    end = Offset(cx + cos(angleRad) * r2, cy + sin(angleRad) * r2),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Glowing sweep ring around core orb
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(ElectricViolet, CyanSpark, VividViolet, ElectricViolet),
                    center = Offset(cx, cy)
                ),
                radius = orbRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 3.5.dp.toPx())
            )

            // Inner obsidian-violet core
            drawCircle(
                color = DeepVioletContainer,
                radius = orbRadius * 0.86f,
                center = Offset(cx, cy)
            )
        }

        Icon(
            imageVector = when (phase) {
                VoiceHudPhase.LISTENING -> Icons.Rounded.Mic
                VoiceHudPhase.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
                else -> Icons.Rounded.AutoAwesome
            },
            contentDescription = "SAARA Voice Orb",
            tint = Color.White,
            modifier = Modifier.size(34.dp)
        )
    }
}
