package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.VideoStoryboard
import com.example.data.repository.ImageAspectOption
import com.example.ui.components.ErrorBannerCard
import com.example.ui.theme.AmberWarning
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
import com.example.ui.utils.decodeBitmapFromUri
import com.example.ui.utils.saveBitmapToGallery
import com.example.ui.utils.shareImageUri
import com.example.ui.viewmodel.ImageStudioUiState
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.VideoStudioUiState
import kotlinx.coroutines.launch

@Composable
fun StudioScreen(
    studioViewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 840.dp)) {
            Text(
                text = "Creative AI Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Synthesize & edit visuals with Gemini Nano Banana, or architect multi-scene video storyboards.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_mode_tabs")
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = DeepVioletContainer,
                        activeContentColor = Color.White,
                        inactiveContainerColor = PurpleCard,
                        inactiveContentColor = TextSecondary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text("AI Image Studio")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = DeepVioletContainer,
                        activeContentColor = Color.White,
                        inactiveContainerColor = PurpleCard,
                        inactiveContentColor = TextSecondary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    Text("AI Video Studio")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                ImageStudioContent(studioViewModel)
            } else {
                VideoStudioContent(studioViewModel)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ImageStudioContent(studioViewModel: StudioViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageState by studioViewModel.imageState.collectAsStateWithLifecycle()
    val sourceImage by studioViewModel.sourceImage.collectAsStateWithLifecycle()
    val selectedAspect by studioViewModel.selectedAspect.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeBitmapFromUri(context, uri, maxDimension = 1024)
                if (bmp != null) {
                    studioViewModel.setSourceImage(bmp, "Reference Photo")
                } else {
                    Toast.makeText(context, "Could not load selected image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Honest billing / external API disclosure card
    Surface(
        color = PurpleCard.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Provider requirement",
                tint = AmberWarning,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Gemini Image Generation Billing Note",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberWarning
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Image synthesis & editing uses Firebase AI Logic (gemini-nano-banana-2.1). Generating images requires upgrading your Firebase project to the Blaze pay-as-you-go plan or connecting an external image provider API.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Surface(
        color = PurpleCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (sourceImage == null) "Text-to-Image Prompt" else "Image-to-Image Edit Prompt",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SoftAmethyst.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("image_studio_pick_photo")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Pick source photo to edit",
                        modifier = Modifier.size(16.dp),
                        tint = SoftAmethyst
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (sourceImage == null) "Edit Photo" else "Replace",
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftAmethyst
                    )
                }
            }

            if (sourceImage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack.copy(alpha = 0.6f))
                        .border(1.dp, ElectricViolet.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = sourceImage!!.bitmap.asImageBitmap(),
                        contentDescription = "Source image to edit",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Image Edit Mode Active",
                            style = MaterialTheme.typography.labelLarge,
                            color = SoftAmethyst
                        )
                        Text(
                            text = "Describe how Gemini should transform this image.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(onClick = { studioViewModel.clearSourceImage() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove source image",
                            tint = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = {
                    Text(
                        text = if (sourceImage == null) {
                            "e.g. A bioluminescent crystal observatory floating above violet clouds at twilight, ultra detailed digital art"
                        } else {
                            "e.g. Transform the lighting into neon violet cyberpunk dusk and add soft volumetric fog"
                        },
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = PurpleBorder,
                    focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                    unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("image_studio_prompt_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Aspect Ratio",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImageAspectOption.entries.forEach { option ->
                    FilterChip(
                        selected = selectedAspect == option,
                        onClick = { studioViewModel.setAspectRatio(option) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepVioletContainer,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianBlack.copy(alpha = 0.5f),
                            labelColor = TextMuted
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { studioViewModel.generateOrEditImage(prompt) },
                enabled = imageState !is ImageStudioUiState.Loading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(VioletGlowBrush, RoundedCornerShape(16.dp))
                    .testTag("image_studio_generate_button")
            ) {
                if (imageState is ImageStudioUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Synthesizing (30-60s)...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (sourceImage == null) "Generate Image" else "Apply AI Edit")
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    when (val state = imageState) {
        is ImageStudioUiState.Idle -> {
            Surface(
                color = PurpleCard.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = SoftAmethyst,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Ready to Create",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter a prompt above or upload a photo to edit with Gemini Nano Banana.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
        is ImageStudioUiState.Loading -> {
            ShimmerLoadingCanvas()
        }
        is ImageStudioUiState.Error -> {
            ErrorBannerCard(message = state.message)
        }
        is ImageStudioUiState.Success -> {
            GeneratedImageResultCard(
                bitmap = state.bitmap,
                prompt = state.prompt,
                wasEdited = state.wasEdited,
                isSaving = isSaving,
                onSave = {
                    scope.launch {
                        isSaving = true
                        val res = saveBitmapToGallery(context, state.bitmap)
                        isSaving = false
                        if (res.isSuccess) {
                            Toast.makeText(context, "Saved to Pictures/SAARA_AI", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                res.exceptionOrNull()?.localizedMessage ?: "Failed to save image.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onShare = {
                    scope.launch {
                        val res = saveBitmapToGallery(context, state.bitmap, "SAARA_SHARE")
                        val uri = res.getOrNull()
                        if (uri != null) {
                            shareImageUri(context, uri, state.prompt)
                        } else {
                            Toast.makeText(context, "Unable to export image for sharing.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun ShimmerLoadingCanvas() {
    val transition = rememberInfiniteTransition(label = "img_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            PurpleCard,
            DeepVioletContainer,
            ElectricViolet.copy(alpha = 0.4f),
            DeepVioletContainer,
            PurpleCard
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 380f, 380f)
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = SoftAmethyst)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Rendering with Gemini Nano Banana...",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "This typically takes 30–60 seconds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun GeneratedImageResultCard(
    bitmap: Bitmap,
    prompt: String,
    wasEdited: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        color = PurpleCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (wasEdited) "Edited Result" else "Generated Artwork",
                    style = MaterialTheme.typography.labelLarge,
                    color = SoftAmethyst
                )
                Text(
                    text = "${bitmap.width}×${bitmap.height}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = prompt,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianBlack)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SoftAmethyst.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSaving) "Saving..." else "Save")
                }
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun VideoStudioContent(studioViewModel: StudioViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val videoState by studioViewModel.videoState.collectAsStateWithLifecycle()

    var concept by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("Cinematic Sci-Fi") }
    var selectedRatio by remember { mutableStateOf("16:9") }
    var selectedDuration by remember { mutableStateOf("10s") }

    val styles = listOf("Cinematic Sci-Fi", "3D Animation", "Documentary", "Product Reveal", "Anime Motion")
    val ratios = listOf("16:9", "9:16", "1:1")
    val durations = listOf("5s", "10s", "15s")

    // Honest External Video API Notice
    Surface(
        color = PurpleCard.copy(alpha = 0.9f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyanSpark.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "External video provider info",
                tint = CyanSpark,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "External Video Provider Required for MP4 Synthesis",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanSpark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Direct video rendering is not built into the Firebase AI Logic Android client SDK. To render MP4 clips, connect a server-side endpoint backed by Google Veo (Vertex AI), Runway Gen-3, or Luma Dream Machine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Below, SAARA AI uses Gemini to architect a production-ready storyboard, camera plan, and master API prompt you can copy straight into your video provider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Surface(
        color = PurpleCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Video Storyboard & Prompt Architect",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = concept,
                onValueChange = { concept = it },
                placeholder = {
                    Text(
                        "e.g. A sleek electric spacecraft gliding past Saturn's rings as violet aurora light illuminates the hull",
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = PurpleBorder,
                    focusedContainerColor = ObsidianBlack.copy(alpha = 0.5f),
                    unfocusedContainerColor = ObsidianBlack.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_studio_concept_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text("Visual Style", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styles.forEach { style ->
                    FilterChip(
                        selected = selectedStyle == style,
                        onClick = { selectedStyle = style },
                        label = { Text(style) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepVioletContainer,
                            selectedLabelColor = Color.White,
                            containerColor = ObsidianBlack.copy(alpha = 0.5f),
                            labelColor = TextMuted
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Aspect", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ratios.forEach { ratio ->
                            FilterChip(
                                selected = selectedRatio == ratio,
                                onClick = { selectedRatio = ratio },
                                label = { Text(ratio) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepVioletContainer,
                                    selectedLabelColor = Color.White,
                                    containerColor = ObsidianBlack.copy(alpha = 0.5f),
                                    labelColor = TextMuted
                                )
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Duration", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        durations.forEach { dur ->
                            FilterChip(
                                selected = selectedDuration == dur,
                                onClick = { selectedDuration = dur },
                                label = { Text(dur) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepVioletContainer,
                                    selectedLabelColor = Color.White,
                                    containerColor = ObsidianBlack.copy(alpha = 0.5f),
                                    labelColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    studioViewModel.generateVideoStoryboard(
                        concept = concept,
                        visualStyle = selectedStyle,
                        aspectRatio = selectedRatio,
                        durationLabel = selectedDuration
                    )
                },
                enabled = videoState !is VideoStudioUiState.Loading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(VioletGlowBrush, RoundedCornerShape(16.dp))
                    .testTag("video_studio_generate_button")
            ) {
                if (videoState is VideoStudioUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Building Storyboard...")
                } else {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Video Storyboard")
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    when (val state = videoState) {
        is VideoStudioUiState.Idle -> Unit
        is VideoStudioUiState.Loading -> Unit
        is VideoStudioUiState.Error -> ErrorBannerCard(message = state.message)
        is VideoStudioUiState.Success -> {
            StoryboardResultCard(
                storyboard = state.storyboard,
                onCopyMasterPrompt = {
                    clipboard.setText(AnnotatedString(state.storyboard.providerIntegrationPrompt))
                    Toast.makeText(context, "Master video prompt copied", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun StoryboardResultCard(
    storyboard: VideoStoryboard,
    onCopyMasterPrompt: () -> Unit
) {
    Surface(
        color = PurpleCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storyboard.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${storyboard.aspectRatio} • ${storyboard.styleSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftAmethyst
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = ObsidianBlack.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Master Provider API Prompt",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanSpark
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCopyMasterPrompt() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy master prompt",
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
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = storyboard.providerIntegrationPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Scene-by-Scene Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            storyboard.scenes.forEach { scene ->
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Scene ${scene.sceneNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftAmethyst
                            )
                            Text(
                                text = "${scene.durationSeconds}s • ${scene.cameraMovement}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSpark
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = scene.visualPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (scene.narration.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Audio: ${scene.narration}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
