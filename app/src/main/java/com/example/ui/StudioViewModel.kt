package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.AiEnhancementSuggestion
import com.example.ai.GeminiPhotoService
import com.example.data.MediaRepository
import com.example.imaging.BitmapProcessor
import com.example.model.AppScreen
import com.example.model.CameraUiState
import com.example.model.EditorTab
import com.example.model.FlashOption
import com.example.model.PhotoAdjustments
import com.example.model.PhotoFilter
import com.example.model.SessionPhoto
import com.example.model.StudioEvent
import com.example.ui.components.AiSheetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Immutable
data class EditorUiState(
  val photoId: String? = null,
  val sourceUri: Uri? = null,
  val originalBitmap: Bitmap? = null,
  val displayBitmap: Bitmap? = null,
  val thumbnailBitmap: Bitmap? = null,
  val adjustments: PhotoAdjustments = PhotoAdjustments(),
  val activeTab: EditorTab = EditorTab.FILTERS,
  val isLoading: Boolean = false,
  val loadError: Boolean = false,
  val isSaving: Boolean = false,
  val isSharing: Boolean = false,
  val isSendingEmail: Boolean = false,
  val isSavedWithCurrentEdits: Boolean = false,
  val isComparingOriginal: Boolean = false,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

  private val mediaRepository = MediaRepository(application.applicationContext)
  private val geminiPhotoService by lazy { GeminiPhotoService() }

  private val _cameraState = MutableStateFlow(CameraUiState())
  val cameraState: StateFlow<CameraUiState> = _cameraState.asStateFlow()

  private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Camera)
  val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

  private val _sessionPhotos = MutableStateFlow<List<SessionPhoto>>(emptyList())
  val sessionPhotos: StateFlow<List<SessionPhoto>> = _sessionPhotos.asStateFlow()

  private val _editorState = MutableStateFlow(EditorUiState())
  val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

  private val _aiState = MutableStateFlow<AiSheetState>(AiSheetState.Idle)
  val aiState: StateFlow<AiSheetState> = _aiState.asStateFlow()

  private val _events = MutableSharedFlow<StudioEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<StudioEvent> = _events.asSharedFlow()

  private var loadJob: Job? = null
  private var transformJob: Job? = null
  private var aiJob: Job? = null

  fun createTempCaptureFile(): File = mediaRepository.createTempCaptureFile()

  fun contentUriForCaptureFile(file: File): Uri = mediaRepository.contentUriForCacheFile(file)

  fun toggleCameraLens() {
    _cameraState.update { state ->
      val nextBack = !state.isBackCamera
      state.copy(
        isBackCamera = nextBack,
        flashOption = if (nextBack) state.flashOption else FlashOption.OFF,
        zoomRatio = 1f,
      )
    }
  }

  fun cycleFlash() {
    _cameraState.update { state ->
      if (!state.isBackCamera) return@update state
      val next = when (state.flashOption) {
        FlashOption.OFF -> FlashOption.ON
        FlashOption.ON -> FlashOption.AUTO
        FlashOption.AUTO -> FlashOption.OFF
      }
      state.copy(flashOption = next)
    }
  }

  fun toggleGrid() {
    _cameraState.update { it.copy(showGrid = !it.showGrid) }
  }

  fun updateZoomBounds(minZoom: Float, maxZoom: Float) {
    _cameraState.update { state ->
      state.copy(
        minZoomRatio = minZoom.coerceAtLeast(0.5f),
        maxZoomRatio = maxZoom.coerceAtLeast(1f),
        zoomRatio = state.zoomRatio.coerceIn(minZoom.coerceAtLeast(0.5f), maxZoom.coerceAtLeast(1f)),
      )
    }
  }

  fun updateZoomRatio(ratio: Float) {
    _cameraState.update { state ->
      state.copy(zoomRatio = ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio))
    }
  }

  fun setCapturing(capturing: Boolean) {
    _cameraState.update { it.copy(isCapturing = capturing) }
  }

  fun setCameraError(messageRes: Int?) {
    _cameraState.update { it.copy(cameraErrorRes = messageRes) }
  }

  fun onCaptureError() {
    setCapturing(false)
    emitMessage(R.string.camera_error_capture)
  }

  fun onPhotoCaptured(uri: Uri) {
    setCapturing(false)
    addAndOpenPhoto(uri)
  }

  fun onPhotoPicked(uri: Uri) {
    addAndOpenPhoto(uri)
  }

  private fun addAndOpenPhoto(uri: Uri) {
    val photo = SessionPhoto(
      id = UUID.randomUUID().toString(),
      sourceUri = uri,
      capturedAtMillis = System.currentTimeMillis(),
    )
    _sessionPhotos.update { list -> listOf(photo) + list }
    openPhoto(photo)
  }

  fun openSessionPhoto(photoId: String) {
    val photo = _sessionPhotos.value.find { it.id == photoId } ?: return
    openPhoto(photo)
  }

  private fun openPhoto(photo: SessionPhoto) {
    loadJob?.cancel()
    transformJob?.cancel()
    _currentScreen.value = AppScreen.Editor
    _editorState.value = EditorUiState(
      photoId = photo.id,
      sourceUri = photo.sourceUri,
      adjustments = photo.adjustments,
      isSavedWithCurrentEdits = photo.isSavedWithCurrentEdits,
      isLoading = true,
      loadError = false,
      activeTab = EditorTab.FILTERS,
    )

    loadJob = viewModelScope.launch {
      val loaded = BitmapProcessor.loadOrientedBitmap(
        context = getApplication(),
        uri = photo.sourceUri,
      )
      if (loaded == null) {
        _editorState.update { it.copy(isLoading = false, loadError = true) }
        emitMessage(R.string.editor_load_failed)
        return@launch
      }
      val display = BitmapProcessor.applyTransform(
        source = loaded,
        rotationDegrees = photo.adjustments.rotationDegrees,
        flipHorizontal = photo.adjustments.flipHorizontal,
      )
      val thumb = BitmapProcessor.createThumbnail(display)
      _editorState.update {
        it.copy(
          originalBitmap = loaded,
          displayBitmap = display,
          thumbnailBitmap = thumb,
          isLoading = false,
          loadError = false,
        )
      }
    }
  }

  fun returnToCamera() {
    loadJob?.cancel()
    transformJob?.cancel()
    _currentScreen.value = AppScreen.Camera
    _editorState.update { EditorUiState() }
  }

  fun selectTab(tab: EditorTab) {
    _editorState.update { it.copy(activeTab = tab) }
  }

  fun selectFilter(filter: PhotoFilter) {
    updateAdjustments { it.copy(filter = filter) }
  }

  fun updateBrightness(value: Float) {
    updateAdjustments { it.copy(brightness = value.coerceIn(-100f, 100f)) }
  }

  fun updateContrast(value: Float) {
    updateAdjustments { it.copy(contrast = value.coerceIn(-100f, 100f)) }
  }

  fun updateSaturation(value: Float) {
    updateAdjustments { it.copy(saturation = value.coerceIn(-100f, 100f)) }
  }

  fun updateWarmth(value: Float) {
    updateAdjustments { it.copy(warmth = value.coerceIn(-100f, 100f)) }
  }

  fun rotateRight() {
    val updated = _editorState.value.adjustments.let {
      it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360)
    }
    applyAdjustmentsAndRefreshTransform(updated)
  }

  fun toggleFlipHorizontal() {
    val updated = _editorState.value.adjustments.let {
      it.copy(flipHorizontal = !it.flipHorizontal)
    }
    applyAdjustmentsAndRefreshTransform(updated)
  }

  fun resetAdjustments() {
    val hadTransform = _editorState.value.adjustments.let {
      it.rotationDegrees != 0 || it.flipHorizontal
    }
    val reset = PhotoAdjustments()
    if (hadTransform) {
      applyAdjustmentsAndRefreshTransform(reset)
    } else {
      updateAdjustments { reset }
    }
    emitMessage(R.string.editor_reset_done)
  }

  fun setComparingOriginal(comparing: Boolean) {
    _editorState.update { it.copy(isComparingOriginal = comparing) }
  }

  private fun updateAdjustments(transform: (PhotoAdjustments) -> PhotoAdjustments) {
    val current = _editorState.value
    val nextAdjustments = transform(current.adjustments)
    if (nextAdjustments == current.adjustments) return
    _editorState.update {
      it.copy(
        adjustments = nextAdjustments,
        isSavedWithCurrentEdits = false,
      )
    }
    syncPhotoEdits(current.photoId, nextAdjustments, savedUri = null, isSaved = false)
  }

  private fun applyAdjustmentsAndRefreshTransform(nextAdjustments: PhotoAdjustments) {
    val current = _editorState.value
    val original = current.originalBitmap
    _editorState.update {
      it.copy(
        adjustments = nextAdjustments,
        isSavedWithCurrentEdits = false,
      )
    }
    syncPhotoEdits(current.photoId, nextAdjustments, savedUri = null, isSaved = false)

    if (original != null) {
      transformJob?.cancel()
      transformJob = viewModelScope.launch {
        val transformed = BitmapProcessor.applyTransform(
          source = original,
          rotationDegrees = nextAdjustments.rotationDegrees,
          flipHorizontal = nextAdjustments.flipHorizontal,
        )
        val thumb = BitmapProcessor.createThumbnail(transformed)
        _editorState.update {
          it.copy(
            displayBitmap = transformed,
            thumbnailBitmap = thumb,
          )
        }
      }
    }
  }

  fun saveActivePhotoToGallery() {
    val state = _editorState.value
    val sourceUri = state.sourceUri ?: return
    val photoId = state.photoId
    if (state.isSaving) return

    _editorState.update { it.copy(isSaving = true) }
    viewModelScope.launch {
      val result = mediaRepository.saveEditedToGallery(sourceUri, state.adjustments)
      result.fold(
        onSuccess = { galleryUri ->
          _editorState.update {
            it.copy(isSaving = false, isSavedWithCurrentEdits = true)
          }
          syncPhotoEdits(photoId, state.adjustments, savedUri = galleryUri, isSaved = true)
          emitMessage(R.string.save_success_message)
        },
        onFailure = {
          _editorState.update { it.copy(isSaving = false) }
          emitMessage(R.string.save_error_message)
        },
      )
    }
  }

  fun shareActivePhoto() {
    val state = _editorState.value
    val sourceUri = state.sourceUri ?: return
    if (state.isSharing || state.isSendingEmail) return

    _editorState.update { it.copy(isSharing = true) }
    viewModelScope.launch {
      val result = mediaRepository.prepareShareUri(sourceUri, state.adjustments)
      result.fold(
        onSuccess = { shareUri ->
          _editorState.update { it.copy(isSharing = false) }
          _events.tryEmit(StudioEvent.LaunchShare(shareUri))
        },
        onFailure = {
          _editorState.update { it.copy(isSharing = false) }
          emitMessage(R.string.share_error_message)
        },
      )
    }
  }

  fun sendActivePhotoByEmail(customBody: String? = null) {
    val state = _editorState.value
    val sourceUri = state.sourceUri ?: return
    if (state.isSendingEmail || state.isSharing) return

    _editorState.update { it.copy(isSendingEmail = true) }
    viewModelScope.launch {
      val result = mediaRepository.prepareShareUri(sourceUri, state.adjustments)
      result.fold(
        onSuccess = { shareUri ->
          _editorState.update { it.copy(isSendingEmail = false) }
          _events.tryEmit(StudioEvent.LaunchEmailShare(shareUri, customBody))
        },
        onFailure = {
          _editorState.update { it.copy(isSendingEmail = false) }
          emitMessage(R.string.share_error_message)
        },
      )
    }
  }

  fun resetAiSheet() {
    aiJob?.cancel()
    _aiState.value = AiSheetState.Idle
  }

  fun requestAiEnhancement() {
    val bitmap = _editorState.value.displayBitmap ?: return
    aiJob?.cancel()
    _aiState.value = AiSheetState.Loading
    aiJob = viewModelScope.launch {
      try {
        val suggestion = geminiPhotoService.suggestPhotoEnhancement(bitmap)
        _aiState.value = AiSheetState.EnhancementReady(suggestion)
      } catch (e: TimeoutCancellationException) {
        Log.e("StudioViewModel", "AI enhancement timed out", e)
        _aiState.value = AiSheetState.Error(
          getApplication<Application>().getString(R.string.ai_error_timeout),
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("StudioViewModel", "AI enhancement failed", e)
        _aiState.value = AiSheetState.Error(
          e.localizedMessage ?: getApplication<Application>().getString(R.string.ai_error_empty),
        )
      }
    }
  }

  fun requestAiCaption() {
    val bitmap = _editorState.value.displayBitmap ?: return
    aiJob?.cancel()
    _aiState.value = AiSheetState.Loading
    aiJob = viewModelScope.launch {
      try {
        val caption = geminiPhotoService.streamPhotoCaption(bitmap) { partial ->
          _aiState.value = AiSheetState.StreamingCaption(partial)
        }
        if (caption.isNotBlank()) {
          _aiState.value = AiSheetState.CaptionReady(caption)
        } else {
          _aiState.value = AiSheetState.Error(
            getApplication<Application>().getString(R.string.ai_error_empty),
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("StudioViewModel", "AI caption timed out", e)
        _aiState.value = AiSheetState.Error(
          getApplication<Application>().getString(R.string.ai_error_timeout),
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("StudioViewModel", "AI caption failed", e)
        _aiState.value = AiSheetState.Error(
          e.localizedMessage ?: getApplication<Application>().getString(R.string.ai_error_empty),
        )
      }
    }
  }

  fun applyAiEnhancement(suggestion: AiEnhancementSuggestion) {
    updateAdjustments { base -> suggestion.toAdjustments(base) }
    emitMessage(R.string.ai_suggestion_applied)
  }

  fun emitMessage(messageRes: Int) {
    _events.tryEmit(StudioEvent.ShowMessage(messageRes))
  }

  private fun syncPhotoEdits(
    photoId: String?,
    adjustments: PhotoAdjustments,
    savedUri: Uri?,
    isSaved: Boolean,
  ) {
    if (photoId == null) return
    _sessionPhotos.update { list ->
      list.map { item ->
        if (item.id == photoId) {
          item.copy(
            adjustments = adjustments,
            savedGalleryUri = savedUri ?: item.savedGalleryUri,
            isSavedWithCurrentEdits = isSaved,
          )
        } else {
          item
        }
      }
    }
  }
}
