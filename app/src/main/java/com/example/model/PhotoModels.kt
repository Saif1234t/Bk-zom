package com.example.model

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

enum class PhotoFilter(@StringRes val labelRes: Int) {
  ORIGINAL(R.string.filter_original),
  WARM(R.string.filter_warm),
  COOL(R.string.filter_cool),
  CINEMATIC(R.string.filter_cinematic),
  VINTAGE(R.string.filter_vintage),
  BW(R.string.filter_bw),
  NOIR(R.string.filter_noir),
  VIVID(R.string.filter_vivid),
  SUNSET(R.string.filter_sunset),
}

enum class EditorTab(@StringRes val labelRes: Int) {
  FILTERS(R.string.editor_tab_filters),
  ADJUST(R.string.editor_tab_adjust),
  TRANSFORM(R.string.editor_tab_transform),
}

enum class FlashOption(@StringRes val descriptionRes: Int) {
  OFF(R.string.camera_flash_off),
  ON(R.string.camera_flash_on),
  AUTO(R.string.camera_flash_auto),
}

@Immutable
data class PhotoAdjustments(
  val filter: PhotoFilter = PhotoFilter.ORIGINAL,
  val brightness: Float = 0f,     // -100f .. +100f
  val contrast: Float = 0f,       // -100f .. +100f
  val saturation: Float = 0f,     // -100f .. +100f
  val warmth: Float = 0f,         // -100f .. +100f
  val rotationDegrees: Int = 0,   // 0, 90, 180, 270
  val flipHorizontal: Boolean = false,
) {
  val hasEdits: Boolean
    get() = filter != PhotoFilter.ORIGINAL ||
      brightness != 0f ||
      contrast != 0f ||
      saturation != 0f ||
      warmth != 0f ||
      rotationDegrees != 0 ||
      flipHorizontal

  val hasColorEdits: Boolean
    get() = filter != PhotoFilter.ORIGINAL ||
      brightness != 0f ||
      contrast != 0f ||
      saturation != 0f ||
      warmth != 0f
}

@Immutable
data class SessionPhoto(
  val id: String,
  val sourceUri: Uri,
  val capturedAtMillis: Long,
  val adjustments: PhotoAdjustments = PhotoAdjustments(),
  val savedGalleryUri: Uri? = null,
  val isSavedWithCurrentEdits: Boolean = false,
)

@Immutable
data class CameraUiState(
  val isBackCamera: Boolean = true,
  val flashOption: FlashOption = FlashOption.OFF,
  val showGrid: Boolean = true,
  val zoomRatio: Float = 1f,
  val minZoomRatio: Float = 1f,
  val maxZoomRatio: Float = 4f,
  val isCapturing: Boolean = false,
  val cameraErrorRes: Int? = null,
)

sealed interface AppScreen {
  data object Camera : AppScreen
  data object Editor : AppScreen
}

sealed interface StudioEvent {
  data class ShowMessage(val messageRes: Int) : StudioEvent
  data class LaunchShare(val uri: Uri) : StudioEvent
  data class LaunchEmailShare(val uri: Uri, val customBody: String? = null) : StudioEvent
}
