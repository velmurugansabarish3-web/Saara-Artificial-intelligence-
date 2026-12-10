package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.SoftAmethyst
import com.example.ui.theme.VioletGlowBrush
import com.example.ui.theme.VividViolet

@Composable
fun SaaraAnimatedOrb(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    isActive: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "saara_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isActive) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = if (isActive) 0.72f else 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 850 else 2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_alpha"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = glowAlpha),
                        secondary.copy(alpha = glowAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * pulse
                ),
                radius = baseRadius * pulse,
                center = center
            )

            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(primary, secondary, tertiary, primary),
                    center = center
                ),
                radius = baseRadius * 0.68f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            drawCircle(
                color = DeepVioletContainer,
                radius = baseRadius * 0.56f,
                center = center
            )
        }

        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "SAARA AI emblem",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size * 0.34f)
        )
    }
}

sealed interface ContentSegment {
    data class Plain(val text: String) : ContentSegment
    data class Code(val language: String, val code: String) : ContentSegment
}

fun parseMessageSegments(raw: String): List<ContentSegment> {
    val segments = mutableListOf<ContentSegment>()
    val regex = Regex("```([a-zA-Z0-9_+\\-#.]*)\\n([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIndex) {
            val plain = raw.substring(lastIndex, match.range.first).trim()
            if (plain.isNotEmpty()) segments.add(ContentSegment.Plain(plain))
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        segments.add(ContentSegment.Code(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        val tail = raw.substring(lastIndex).trim()
        if (tail.isNotEmpty()) segments.add(ContentSegment.Plain(tail))
    }
    if (segments.isEmpty() && raw.isNotBlank()) {
        segments.add(ContentSegment.Plain(raw))
    }
    return segments
}

@Composable
fun MessageBubble(
    isUser: Boolean,
    content: String,
    attachmentLabel: String?,
    isStreaming: Boolean = false,
    isCurrentlySpeaking: Boolean = false,
    onSpeakClick: (() -> Unit)? = null,
    onCopied: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        val containerColor = if (isUser) {
            DeepVioletContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val borderColor = if (isUser) {
            ElectricViolet.copy(alpha = 0.5f)
        } else {
            PurpleBorder.copy(alpha = 0.8f)
        }

        Surface(
            color = containerColor,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = if (isUser) 4.dp else 2.dp,
            modifier = Modifier.widthIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(VioletGlowBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SAARA AI",
                            style = MaterialTheme.typography.labelLarge,
                            color = SoftAmethyst
                        )
                        if (isStreaming) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "generating...",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSpark
                            )
                        }
                    }
                }

                if (!attachmentLabel.isNullOrBlank()) {
                    Surface(
                        color = ObsidianBlack.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SoftAmethyst.copy(alpha = 0.35f)),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = attachmentLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftAmethyst,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                val segments = parseMessageSegments(content)
                segments.forEachIndexed { index, segment ->
                    when (segment) {
                        is ContentSegment.Plain -> {
                            Text(
                                text = segment.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is ContentSegment.Code -> {
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PurpleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(PurpleCard.copy(alpha = 0.7f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = segment.language.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanSpark
                                        )
                                        TextButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(segment.code))
                                                onCopied("Code copied to clipboard")
                                            },
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy code",
                                                tint = SoftAmethyst,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Copy",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SoftAmethyst
                                            )
                                        }
                                    }
                                    Text(
                                        text = segment.code,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE2E8F0),
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (index < segments.lastIndex) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                if (!isUser && !isStreaming && content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(content))
                                onCopied("Reply copied to clipboard")
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("copy_reply_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (onSpeakClick != null) {
                            IconButton(
                                onClick = onSpeakClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("speak_reply_button")
                            ) {
                                Icon(
                                    imageVector = if (isCurrentlySpeaking) {
                                        Icons.Rounded.StopCircle
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (isCurrentlySpeaking) "Stop speaking" else "Read reply aloud",
                                    tint = if (isCurrentlySpeaking) VividViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorBannerCard(
    message: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
