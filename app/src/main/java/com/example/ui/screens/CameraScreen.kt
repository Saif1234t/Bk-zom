package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.Surface as AndroidSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CameraUiState
import com.example.model.FlashOption
import com.example.model.SessionPhoto
import com.example.ui.components.RecentPhotosSheet
import com.example.ui.components.RuleOfThirdsGrid
import com.example.ui.components.ShutterButton
import com.example.ui.components.StudioGlassIconButton
import com.example.ui.theme.StudioAlabaster
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioGlassSurface
import com.example.ui.theme.StudioObsidian
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
  cameraState: CameraUiState,
  sessionPhotos: List<SessionPhoto>,
  onToggleLens: () -> Unit,
  onCycleFlash: () -> Unit,
  onToggleGrid: () -> Unit,
  onZoomBoundsChanged: (Float, Float) -> Unit,
  onZoomRatioChanged: (Float) -> Unit,
  onCreateCaptureFile: () -> File,
  onCaptureUriReady: (File) -> Uri,
  onCapturingChanged: (Boolean) -> Unit,
  onCameraError: (Int?) -> Unit,
  onCaptureError: () -> Unit,
  onPhotoCaptured: (Uri) -> Unit,
  onPhotoPicked: (Uri) -> Unit,
  onSelectSessionPhoto: (String) -> Unit,
) {
  val context = LocalContext.current
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var requestedOnce by remember { mutableStateOf(false) }
  var showRecentSheet by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
    requestedOnce = true
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPhotoPicked(uri)
    }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission && !requestedOnce) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val openPhotoPicker = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
  }

  if (!hasCameraPermission) {
    CameraPermissionScreen(
      showSettingsButton = requestedOnce,
      onGrantClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
      onOpenSettingsClick = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
      },
      onPickPhotoClick = openPhotoPicker,
    )
  } else {
    LiveCameraContent(
      cameraState = cameraState,
      sessionPhotos = sessionPhotos,
      onToggleLens = onToggleLens,
      onCycleFlash = onCycleFlash,
      onToggleGrid = onToggleGrid,
      onZoomBoundsChanged = onZoomBoundsChanged,
      onZoomRatioChanged = onZoomRatioChanged,
      onCreateCaptureFile = onCreateCaptureFile,
      onCaptureUriReady = onCaptureUriReady,
      onCapturingChanged = onCapturingChanged,
      onCameraError = onCameraError,
      onCaptureError = onCaptureError,
      onPhotoCaptured = onPhotoCaptured,
      onPickPhotoClick = openPhotoPicker,
      onOpenRecentSheet = { showRecentSheet = true },
    )
  }

  if (showRecentSheet) {
    RecentPhotosSheet(
      photos = sessionPhotos,
      onDismiss = { showRecentSheet = false },
      onSelectPhoto = { id ->
        showRecentSheet = false
        onSelectSessionPhoto(id)
      },
    )
  }
}

@Composable
private fun CameraPermissionScreen(
  showSettingsButton: Boolean,
  onGrantClick: () -> Unit,
  onOpenSettingsClick: () -> Unit,
  onPickPhotoClick: () -> Unit,
) {
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_camera_permission_1798317884766)
  } else {
    null
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioObsidian),
  ) {
    AsyncImage(
      model = R.drawable.img_camera_permission_1798317884766,
      contentDescription = null,
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .alpha(0.55f),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              StudioObsidian.copy(alpha = 0.55f),
              StudioObsidian.copy(alpha = 0.35f),
              StudioObsidian.copy(alpha = 0.94f),
              StudioObsidian,
            ),
          ),
        ),
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Bottom,
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 28.dp, vertical = 32.dp)
        .widthIn(max = 520.dp)
        .align(Alignment.BottomCenter),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = StudioAmber,
            modifier = Modifier.size(30.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = stringResource(R.string.permission_camera_title),
        style = MaterialTheme.typography.headlineSmall,
        color = StudioAlabaster,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = stringResource(
          if (showSettingsButton) {
            R.string.permission_camera_denied_settings
          } else {
            R.string.permission_camera_subtitle
          },
        ),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(28.dp))

      Button(
        onClick = if (showSettingsButton) onOpenSettingsClick else onGrantClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = StudioAmber,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("grant_camera_permission_button"),
      ) {
        Icon(
          imageVector = if (showSettingsButton) Icons.Rounded.Settings else Icons.Rounded.CameraAlt,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stringResource(
            if (showSettingsButton) R.string.open_settings else R.string.permission_camera_grant,
          ),
          style = MaterialTheme.typography.titleMedium,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = onPickPhotoClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioAlabaster),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("permission_pick_photo_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PhotoLibrary,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.permission_camera_pick_instead),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun LiveCameraContent(
  cameraState: CameraUiState,
  sessionPhotos: List<SessionPhoto>,
  onToggleLens: () -> Unit,
  onCycleFlash: () -> Unit,
  onToggleGrid: () -> Unit,
  onZoomBoundsChanged: (Float, Float) -> Unit,
  onZoomRatioChanged: (Float) -> Unit,
  onCreateCaptureFile: () -> File,
  onCaptureUriReady: (File) -> Uri,
  onCapturingChanged: (Boolean) -> Unit,
  onCameraError: (Int?) -> Unit,
  onCaptureError: () -> Unit,
  onPhotoCaptured: (Uri) -> Unit,
  onPickPhotoClick: () -> Unit,
  onOpenRecentSheet: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val view = LocalView.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()

  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
  var focusPoint by remember { mutableStateOf<Offset?>(null) }
  val shutterFlashAlpha = remember { Animatable(0f) }

  val lensFacing = if (cameraState.isBackCamera) {
    CameraSelector.LENS_FACING_BACK
  } else {
    CameraSelector.LENS_FACING_FRONT
  }

  LaunchedEffect(lensFacing, lifecycleOwner) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener(
      {
        try {
          val cameraProvider = cameraProviderFuture.get()
          val rotation = view.display?.rotation ?: AndroidSurface.ROTATION_0

          val preview = Preview.Builder()
            .setTargetRotation(rotation)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

          val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetRotation(rotation)
            .setFlashMode(flashModeFor(cameraState.flashOption))
            .build()

          val selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

          cameraProvider.unbindAll()
          val camera = cameraProvider.bindToLifecycle(
            lifecycleOwner,
            selector,
            preview,
            capture,
          )
          boundCamera = camera
          imageCapture = capture
          onCameraError(null)

          val zoomState = camera.cameraInfo.zoomState.value
          if (zoomState != null) {
            onZoomBoundsChanged(zoomState.minZoomRatio, zoomState.maxZoomRatio)
          }
        } catch (_: Exception) {
          onCameraError(R.string.camera_error_init)
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  LaunchedEffect(cameraState.flashOption, imageCapture) {
    imageCapture?.flashMode = flashModeFor(cameraState.flashOption)
  }

  LaunchedEffect(cameraState.zoomRatio, boundCamera) {
    boundCamera?.cameraControl?.setZoomRatio(cameraState.zoomRatio)
  }

  DisposableEffect(Unit) {
    val scaleDetector = ScaleGestureDetector(
      context,
      object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
          val current = boundCamera?.cameraInfo?.zoomState?.value?.zoomRatio ?: return false
          val target = current * detector.scaleFactor
          onZoomRatioChanged(target)
          return true
        }
      },
    )

    previewView.setOnTouchListener { _, event ->
      scaleDetector.onTouchEvent(event)
      if (event.action == MotionEvent.ACTION_UP && !scaleDetector.isInProgress) {
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(event.x, event.y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
          .setAutoCancelDuration(3, TimeUnit.SECONDS)
          .build()
        boundCamera?.cameraControl?.startFocusAndMetering(action)
        focusPoint = Offset(event.x, event.y)
      }
      true
    }

    onDispose {
      previewView.setOnTouchListener(null)
    }
  }

  LaunchedEffect(focusPoint) {
    if (focusPoint != null) {
      delay(1200)
      focusPoint = null
    }
  }

  fun takePhoto() {
    val capture = imageCapture ?: return
    if (cameraState.isCapturing) return

    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    onCapturingChanged(true)
    capture.targetRotation = view.display?.rotation ?: AndroidSurface.ROTATION_0
    capture.flashMode = flashModeFor(cameraState.flashOption)

    scope.launch {
      shutterFlashAlpha.snapTo(0.8f)
      shutterFlashAlpha.animateTo(0f, animationSpec = tween(220))
    }

    val outputFile = onCreateCaptureFile()
    val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
    capture.takePicture(
      outputOptions,
      ContextCompat.getMainExecutor(context),
      object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
          val uri = onCaptureUriReady(outputFile)
          onPhotoCaptured(uri)
        }

        override fun onError(exception: ImageCaptureException) {
          outputFile.delete()
          onCaptureError()
        }
      },
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioObsidian),
  ) {
    // Full-bleed live CameraX preview
    AndroidView(
      factory = { previewView },
      modifier = Modifier.fillMaxSize(),
    )

    // Rule of thirds composition grid
    AnimatedVisibility(
      visible = cameraState.showGrid,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      RuleOfThirdsGrid()
    }

    // Tap-to-focus amber reticle
    focusPoint?.let { offset ->
      val ringPx = with(density) { 64.dp.toPx() }
      Box(
        modifier = Modifier
          .offset {
            IntOffset(
              x = (offset.x - ringPx / 2f).roundToInt(),
              y = (offset.y - ringPx / 2f).roundToInt(),
            )
          }
          .size(64.dp)
          .border(width = 2.dp, color = StudioAmber, shape = RoundedCornerShape(10.dp)),
      )
    }

    // Shutter flash feedback layer
    if (shutterFlashAlpha.value > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.White.copy(alpha = shutterFlashAlpha.value)),
      )
    }

    // Top scrim for legibility
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
          ),
        ),
    )

    // Bottom scrim for shutter ergonomics
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(230.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
          ),
        ),
    )

    // Top Camera Controls Bar
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .align(Alignment.TopCenter),
    ) {
      StudioGlassIconButton(
        icon = when (cameraState.flashOption) {
          FlashOption.OFF -> Icons.Rounded.FlashOff
          FlashOption.ON -> Icons.Rounded.FlashOn
          FlashOption.AUTO -> Icons.Rounded.FlashAuto
        },
        contentDescription = stringResource(cameraState.flashOption.descriptionRes),
        isActive = cameraState.flashOption != FlashOption.OFF,
        enabled = cameraState.isBackCamera,
        onClick = onCycleFlash,
        modifier = Modifier.testTag("camera_flash_button"),
      )

      // Brand badge
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = StudioGlassSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(StudioAmber),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = StudioAlabaster,
          )
        }
      }

      StudioGlassIconButton(
        icon = if (cameraState.showGrid) Icons.Outlined.GridOn else Icons.Outlined.GridOff,
        contentDescription = stringResource(R.string.camera_grid_toggle),
        isActive = cameraState.showGrid,
        onClick = onToggleGrid,
        modifier = Modifier.testTag("camera_grid_button"),
      )
    }

    // Error banner if camera binding failed
    cameraState.cameraErrorRes?.let { errorRes ->
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
          .align(Alignment.Center)
          .padding(horizontal = 24.dp),
      ) {
        Text(
          text = stringResource(errorRes),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onErrorContainer,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
      }
    }

    // Bottom Camera Controls Dock
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
      // Quick zoom selector pill (1x / 2x)
      if (cameraState.maxZoomRatio >= 1.8f) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(StudioGlassSurface)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
          val presets = listOf(1f, 2f)
          presets.forEach { preset ->
            val isSelected = kotlin.math.abs(cameraState.zoomRatio - preset) < 0.25f
            val label = stringResource(
              R.string.camera_zoom_label,
              String.format(Locale.US, "%.0f", preset),
            )
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isSelected) StudioAmber else Color.Transparent)
                .clickable { onZoomRatioChanged(preset) }
                .testTag("camera_zoom_${preset.toInt()}x"),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else StudioAlabaster,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }

      // Main Shutter Action Row
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp),
      ) {
        // Left slot: Recent session thumbnail or Photo Picker
        val latestPhoto = sessionPhotos.firstOrNull()
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (latestPhoto != null) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.5.dp, StudioAlabaster.copy(alpha = 0.75f)),
              color = StudioGlassSurface,
              modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenRecentSheet)
                .testTag("camera_recent_thumbnail"),
            ) {
              AsyncImage(
                model = latestPhoto.sourceUri,
                contentDescription = stringResource(R.string.camera_recent_photos),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
          } else {
            StudioGlassIconButton(
              icon = Icons.Outlined.PhotoLibrary,
              contentDescription = stringResource(R.string.camera_pick_photo),
              onClick = onPickPhotoClick,
              modifier = Modifier.testTag("camera_pick_photo_button"),
            )
          }
        }

        // Center: Iconic Shutter Trigger
        ShutterButton(
          isCapturing = cameraState.isCapturing,
          enabled = boundCamera != null,
          onClick = { takePhoto() },
        )

        // Right slot: Switch Camera + Import Photo shortcut when recent exists
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StudioGlassIconButton(
            icon = Icons.Rounded.Cameraswitch,
            contentDescription = stringResource(R.string.camera_switch),
            onClick = onToggleLens,
            modifier = Modifier.testTag("camera_switch_button"),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Quick helper action row: Import from gallery
      if (sessionPhotos.isNotEmpty()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPickPhotoClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("camera_import_secondary_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = StudioAlabaster.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.camera_pick_photo),
            style = MaterialTheme.typography.labelMedium,
            color = StudioAlabaster.copy(alpha = 0.82f),
          )
        }
      } else {
        Text(
          text = stringResource(R.string.camera_hint_tap_focus),
          style = MaterialTheme.typography.labelMedium,
          color = StudioAlabaster.copy(alpha = 0.65f),
        )
      }
    }
  }
}

private fun flashModeFor(option: FlashOption): Int {
  return when (option) {
    FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
    FlashOption.ON -> ImageCapture.FLASH_MODE_ON
    FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
  }
}
