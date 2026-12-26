package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.MediaRepository
import com.example.model.AppScreen
import com.example.model.StudioEvent
import com.example.ui.StudioViewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.theme.AdasatiTheme
import com.example.ui.theme.StudioAmber

class MainActivity : ComponentActivity() {

  private val viewModel: StudioViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      AdasatiTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
          ) {
            AdasatiApp(viewModel = viewModel)
          }
        }
      }
    }
  }
}

@Composable
private fun AdasatiApp(viewModel: StudioViewModel) {
  val context = LocalContext.current
  val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
  val sessionPhotos by viewModel.sessionPhotos.collectAsStateWithLifecycle()
  val editorState by viewModel.editorState.collectAsStateWithLifecycle()
  val aiState by viewModel.aiState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      viewModel.saveActivePhotoToGallery()
    } else {
      viewModel.emitMessage(R.string.save_permission_required)
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is StudioEvent.ShowMessage -> {
          snackbarHostState.showSnackbar(
            message = context.getString(event.messageRes),
            duration = SnackbarDuration.Short,
          )
        }

        is StudioEvent.LaunchShare -> {
          val launched = MediaRepository.launchShareChooser(context, event.uri)
          if (!launched) {
            snackbarHostState.showSnackbar(
              message = context.getString(R.string.share_no_app),
              duration = SnackbarDuration.Short,
            )
          }
        }

        is StudioEvent.LaunchEmailShare -> {
          val launched = MediaRepository.launchEmailWithPhoto(
            context = context,
            imageUri = event.uri,
            customBody = event.customBody,
          )
          if (!launched) {
            snackbarHostState.showSnackbar(
              message = context.getString(R.string.share_no_app),
              duration = SnackbarDuration.Short,
            )
          }
        }
      }
    }
  }

  val handleSaveToGallery = {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
      ) == PackageManager.PERMISSION_GRANTED
      if (granted) {
        viewModel.saveActivePhotoToGallery()
      } else {
        legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
      }
    } else {
      viewModel.saveActivePhotoToGallery()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = currentScreen,
      transitionSpec = {
        if (targetState is AppScreen.Editor) {
          (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
            (fadeOut() + slideOutHorizontally { -it / 6 })
        } else {
          (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith
            (fadeOut() + slideOutHorizontally { it / 6 })
        }
      },
      label = "adasati_screen_transition",
      modifier = Modifier.fillMaxSize(),
    ) { screen ->
      when (screen) {
        AppScreen.Camera -> {
          CameraScreen(
            cameraState = cameraState,
            sessionPhotos = sessionPhotos,
            onToggleLens = viewModel::toggleCameraLens,
            onCycleFlash = viewModel::cycleFlash,
            onToggleGrid = viewModel::toggleGrid,
            onZoomBoundsChanged = viewModel::updateZoomBounds,
            onZoomRatioChanged = viewModel::updateZoomRatio,
            onCreateCaptureFile = viewModel::createTempCaptureFile,
            onCaptureUriReady = viewModel::contentUriForCaptureFile,
            onCapturingChanged = viewModel::setCapturing,
            onCameraError = viewModel::setCameraError,
            onCaptureError = viewModel::onCaptureError,
            onPhotoCaptured = viewModel::onPhotoCaptured,
            onPhotoPicked = viewModel::onPhotoPicked,
            onSelectSessionPhoto = viewModel::openSessionPhoto,
          )
        }

        AppScreen.Editor -> {
          EditorScreen(
            editorState = editorState,
            onBackToCamera = viewModel::returnToCamera,
            onSelectTab = viewModel::selectTab,
            onSelectFilter = viewModel::selectFilter,
            onBrightnessChange = viewModel::updateBrightness,
            onContrastChange = viewModel::updateContrast,
            onSaturationChange = viewModel::updateSaturation,
            onWarmthChange = viewModel::updateWarmth,
            onRotateRight = viewModel::rotateRight,
            onToggleFlip = viewModel::toggleFlipHorizontal,
            onReset = viewModel::resetAdjustments,
            onComparingChange = viewModel::setComparingOriginal,
            onSaveClick = handleSaveToGallery,
            onSendEmailClick = { viewModel.sendActivePhotoByEmail() },
            onShareClick = viewModel::shareActivePhoto,
            aiState = aiState,
            onAiRequestEnhance = viewModel::requestAiEnhancement,
            onAiRequestCaption = viewModel::requestAiCaption,
            onAiApplyEnhancement = viewModel::applyAiEnhancement,
            onAiSendEmailWithCaption = { caption -> viewModel.sendActivePhotoByEmail(caption) },
            onAiCaptionCopied = { viewModel.emitMessage(R.string.ai_caption_copied) },
            onAiResetState = viewModel::resetAiSheet,
          )
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 112.dp, start = 20.dp, end = 20.dp),
    ) { data ->
      Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        actionColor = StudioAmber,
      )
    }
  }
}
