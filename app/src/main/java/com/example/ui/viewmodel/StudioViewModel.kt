package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.VideoStoryboard
import com.example.data.repository.AiRepository
import com.example.data.repository.ImageAspectOption
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

sealed interface ImageStudioUiState {
    data object Idle : ImageStudioUiState
    data object Loading : ImageStudioUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val wasEdited: Boolean
    ) : ImageStudioUiState
    data class Error(val message: String) : ImageStudioUiState
}

sealed interface VideoStudioUiState {
    data object Idle : VideoStudioUiState
    data object Loading : VideoStudioUiState
    data class Success(val storyboard: VideoStoryboard) : VideoStudioUiState
    data class Error(val message: String) : VideoStudioUiState
}

class StudioViewModel(
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _imageState = MutableStateFlow<ImageStudioUiState>(ImageStudioUiState.Idle)
    val imageState: StateFlow<ImageStudioUiState> = _imageState.asStateFlow()

    private val _sourceImage = MutableStateFlow<AttachedImage?>(null)
    val sourceImage: StateFlow<AttachedImage?> = _sourceImage.asStateFlow()

    private val _selectedAspect = MutableStateFlow(ImageAspectOption.SQUARE)
    val selectedAspect: StateFlow<ImageAspectOption> = _selectedAspect.asStateFlow()

    private val _videoState = MutableStateFlow<VideoStudioUiState>(VideoStudioUiState.Idle)
    val videoState: StateFlow<VideoStudioUiState> = _videoState.asStateFlow()

    fun setAspectRatio(option: ImageAspectOption) {
        _selectedAspect.value = option
    }

    fun setSourceImage(bitmap: Bitmap, label: String) {
        _sourceImage.value = AttachedImage(bitmap, label)
    }

    fun clearSourceImage() {
        _sourceImage.value = null
    }

    fun generateOrEditImage(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _imageState.value = ImageStudioUiState.Error("Please enter a prompt describing the image or edit.")
            return
        }
        val source = _sourceImage.value
        val aspect = _selectedAspect.value
        viewModelScope.launch {
            _imageState.value = ImageStudioUiState.Loading
            try {
                val bitmap = aiRepository.generateOrEditImage(
                    prompt = cleanPrompt,
                    aspectOption = aspect,
                    sourceImage = source?.bitmap
                )
                _imageState.value = ImageStudioUiState.Success(
                    bitmap = bitmap,
                    prompt = cleanPrompt,
                    wasEdited = source != null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageState.value = ImageStudioUiState.Error(
                    "Image synthesis timed out after 60 seconds. Please try a simpler prompt or retry."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image quota exceeded", e)
                _imageState.value = ImageStudioUiState.Error(
                    "Image generation quota exceeded. Note: Gemini Nano Banana image models require a Firebase Blaze billing plan."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.value = ImageStudioUiState.Error(
                    e.localizedMessage ?: "Image generation failed. Verify Firebase Blaze billing & App Check status."
                )
            }
        }
    }

    fun generateVideoStoryboard(
        concept: String,
        visualStyle: String,
        aspectRatio: String,
        durationLabel: String
    ) {
        val cleanConcept = concept.trim()
        if (cleanConcept.isEmpty()) {
            _videoState.value = VideoStudioUiState.Error("Please enter a video concept or scene description.")
            return
        }
        viewModelScope.launch {
            _videoState.value = VideoStudioUiState.Loading
            try {
                val storyboard = aiRepository.generateVideoStoryboard(
                    concept = cleanConcept,
                    visualStyle = visualStyle,
                    aspectRatio = aspectRatio,
                    durationLabel = durationLabel
                )
                _videoState.value = VideoStudioUiState.Success(storyboard)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Storyboard generation timed out", e)
                _videoState.value = VideoStudioUiState.Error("Storyboard generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard generation failed", e)
                _videoState.value = VideoStudioUiState.Error(
                    e.localizedMessage ?: "Failed to generate video storyboard."
                )
            }
        }
    }

    companion object {
        fun provideFactory(aiRepository: AiRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StudioViewModel(aiRepository) }
        }
    }
}
