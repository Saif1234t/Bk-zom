package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiEnhancementSuggestion
import com.example.imaging.PhotoColorMatrix
import com.example.model.EditorTab
import com.example.model.PhotoFilter
import com.example.ui.EditorUiState
import com.example.ui.components.AdjustmentSliderRow
import com.example.ui.components.AiPhotoSheet
import com.example.ui.components.AiSheetState
import com.example.ui.theme.StudioAlabaster
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGlassSurface
import com.example.ui.theme.StudioObsidian

@Composable
fun EditorScreen(
  editorState: EditorUiState,
  onBackToCamera: () -> Unit,
  onSelectTab: (EditorTab) -> Unit,
  onSelectFilter: (PhotoFilter) -> Unit,
  onBrightnessChange: (Float) -> Unit,
  onContrastChange: (Float) -> Unit,
  onSaturationChange: (Float) -> Unit,
  onWarmthChange: (Float) -> Unit,
  onRotateRight: () -> Unit,
  onToggleFlip: () -> Unit,
  onReset: () -> Unit,
  onComparingChange: (Boolean) -> Unit,
  onSaveClick: () -> Unit,
  onSendEmailClick: () -> Unit,
  onShareClick: () -> Unit,
  aiState: AiSheetState,
  onAiRequestEnhance: () -> Unit,
  onAiRequestCaption: () -> Unit,
  onAiApplyEnhancement: (AiEnhancementSuggestion) -> Unit,
  onAiSendEmailWithCaption: (String) -> Unit,
  onAiCaptionCopied: () -> Unit,
  onAiResetState: () -> Unit,
) {
  val view = LocalView.current
  var showDiscardDialog by remember { mutableStateOf(false) }
  var showAiSheet by remember { mutableStateOf(false) }

  val handleBack = {
    if (editorState.adjustments.hasEdits && !editorState.isSavedWithCurrentEdits) {
      showDiscardDialog = true
    } else {
      onBackToCamera()
    }
  }

  BackHandler(onBack = handleBack)

  val liveColorFilter = remember(editorState.adjustments, editorState.isComparingOriginal) {
    if (editorState.isComparingOriginal || !editorState.adjustments.hasColorEdits) {
      null
    } else {
      ColorFilter.colorMatrix(
        ColorMatrix(PhotoColorMatrix.buildCombinedValues(editorState.adjustments)),
      )
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(StudioObsidian)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars),
  ) {
    // Top Studio Toolbar
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      IconButton(
        onClick = handleBack,
        modifier = Modifier.testTag("editor_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.editor_back),
          tint = StudioAlabaster,
        )
      }

      Text(
        text = stringResource(R.string.editor_title),
        style = MaterialTheme.typography.titleLarge,
        color = StudioAlabaster,
      )

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            showAiSheet = true
          },
          enabled = !editorState.isLoading && !editorState.loadError && editorState.displayBitmap != null,
          modifier = Modifier.testTag("editor_ai_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = stringResource(R.string.ai_assistant_button),
            tint = if (!editorState.isLoading && !editorState.loadError && editorState.displayBitmap != null) {
              StudioAmber
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            },
          )
        }

        IconButton(
          onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onReset()
          },
          enabled = editorState.adjustments.hasEdits,
          modifier = Modifier.testTag("editor_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = stringResource(R.string.editor_reset),
            tint = if (editorState.adjustments.hasEdits) {
              StudioAmber
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            },
          )
        }
      }
    }

    // Live Photo Preview Canvas
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
      when {
        editorState.isLoading -> {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = StudioAmber, strokeWidth = 3.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = stringResource(R.string.editor_processing),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        editorState.loadError || editorState.displayBitmap == null -> {
          Text(
            text = stringResource(R.string.editor_load_failed),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
          )
        }

        else -> {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(22.dp))
              .background(MaterialTheme.colorScheme.surface)
              .pointerInput(editorState.adjustments.hasColorEdits) {
                detectTapGestures(
                  onPress = {
                    if (editorState.adjustments.hasColorEdits) {
                      onComparingChange(true)
                      tryAwaitRelease()
                      onComparingChange(false)
                    }
                  },
                )
              },
          ) {
            Image(
              bitmap = editorState.displayBitmap.asImageBitmap(),
              contentDescription = stringResource(R.string.editor_title),
              colorFilter = liveColorFilter,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxSize()
                .testTag("editor_preview_image"),
            )

            // "Original" badge while comparing
            androidx.compose.animation.AnimatedVisibility(
              visible = editorState.isComparingOriginal,
              enter = fadeIn(),
              exit = fadeOut(),
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioGlassSurface,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.6f)),
              ) {
                Text(
                  text = stringResource(R.string.editor_original_badge),
                  style = MaterialTheme.typography.labelMedium,
                  color = StudioAmber,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            // Hold/Tap Compare Pill
            if (editorState.adjustments.hasColorEdits) {
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (editorState.isComparingOriginal) StudioAmber else StudioGlassSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(12.dp)
                  .clip(RoundedCornerShape(20.dp))
                  .clickable { onComparingChange(!editorState.isComparingOriginal) }
                  .testTag("editor_compare_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Compare,
                    contentDescription = stringResource(R.string.editor_compare),
                    tint = if (editorState.isComparingOriginal) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      StudioAlabaster
                    },
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.editor_compare),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (editorState.isComparingOriginal) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      StudioAlabaster
                    },
                  )
                }
              }
            }
          }
        }
      }
    }

    // Bottom Editing Panel Surface
    Surface(
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 14.dp, bottom = 16.dp),
      ) {
        // Tab Selector Pills
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          EditorTabPill(
            tab = EditorTab.FILTERS,
            icon = Icons.Rounded.AutoFixHigh,
            isSelected = editorState.activeTab == EditorTab.FILTERS,
            onClick = { onSelectTab(EditorTab.FILTERS) },
            modifier = Modifier.weight(1f),
          )
          EditorTabPill(
            tab = EditorTab.ADJUST,
            icon = Icons.Rounded.Tune,
            isSelected = editorState.activeTab == EditorTab.ADJUST,
            onClick = { onSelectTab(EditorTab.ADJUST) },
            modifier = Modifier.weight(1f),
          )
          EditorTabPill(
            tab = EditorTab.TRANSFORM,
            icon = Icons.AutoMirrored.Rounded.RotateRight,
            isSelected = editorState.activeTab == EditorTab.TRANSFORM,
            onClick = { onSelectTab(EditorTab.TRANSFORM) },
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Tab Controls
        AnimatedContent(
          targetState = editorState.activeTab,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "editor_tab_content",
          modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        ) { tab ->
          when (tab) {
            EditorTab.FILTERS -> {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
              ) {
                items(PhotoFilter.entries) { filter ->
                  com.example.ui.components.FilterPreviewCard(
                    filter = filter,
                    thumbnailBitmap = editorState.thumbnailBitmap,
                    isSelected = editorState.adjustments.filter == filter,
                    onClick = {
                      view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                      onSelectFilter(filter)
                    },
                  )
                }
              }
            }

            EditorTab.ADJUST -> {
              Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(horizontal = 18.dp),
              ) {
                AdjustmentSliderRow(
                  label = stringResource(R.string.adjust_brightness),
                  value = editorState.adjustments.brightness,
                  icon = Icons.Rounded.Brightness6,
                  onValueChange = onBrightnessChange,
                  testTag = "slider_brightness",
                )
                AdjustmentSliderRow(
                  label = stringResource(R.string.adjust_contrast),
                  value = editorState.adjustments.contrast,
                  icon = Icons.Rounded.Contrast,
                  onValueChange = onContrastChange,
                  testTag = "slider_contrast",
                )
                AdjustmentSliderRow(
                  label = stringResource(R.string.adjust_saturation),
                  value = editorState.adjustments.saturation,
                  icon = Icons.Rounded.InvertColors,
                  onValueChange = onSaturationChange,
                  testTag = "slider_saturation",
                )
                AdjustmentSliderRow(
                  label = stringResource(R.string.adjust_warmth),
                  value = editorState.adjustments.warmth,
                  icon = Icons.Rounded.Thermostat,
                  onValueChange = onWarmthChange,
                  testTag = "slider_warmth",
                )
              }
            }

            EditorTab.TRANSFORM -> {
              Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 18.dp),
              ) {
                TransformActionTile(
                  icon = Icons.AutoMirrored.Rounded.RotateRight,
                  label = stringResource(R.string.editor_rotate_right),
                  onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onRotateRight()
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("editor_rotate_button"),
                )
                TransformActionTile(
                  icon = Icons.Rounded.Flip,
                  label = stringResource(R.string.editor_flip_horizontal),
                  isActive = editorState.adjustments.flipHorizontal,
                  onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleFlip()
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("editor_flip_button"),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Official recipient indicator
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Email,
            contentDescription = null,
            tint = StudioAmber.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = stringResource(R.string.editor_email_recipient),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Primary Actions: Send to Official Email, Save to Gallery & Share to Other Apps
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Button(
            onClick = onSendEmailClick,
            enabled = !editorState.isLoading && !editorState.loadError && !editorState.isSendingEmail && !editorState.isSharing,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = StudioAmber,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .weight(1.35f)
              .height(52.dp)
              .testTag("editor_send_email_button"),
          ) {
            if (editorState.isSendingEmail) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Email,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.editor_send_email),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }

          OutlinedButton(
            onClick = onSaveClick,
            enabled = !editorState.isLoading && !editorState.loadError && !editorState.isSaving && !editorState.isSavedWithCurrentEdits,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            border = BorderStroke(
              width = 1.5.dp,
              color = if (editorState.isSavedWithCurrentEdits) {
                StudioEmerald.copy(alpha = 0.65f)
              } else {
                MaterialTheme.colorScheme.outline
              },
            ),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = if (editorState.isSavedWithCurrentEdits) StudioEmerald else StudioAlabaster,
              disabledContentColor = if (editorState.isSavedWithCurrentEdits) {
                StudioEmerald
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
              },
            ),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("editor_save_button"),
          ) {
            when {
              editorState.isSaving -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = StudioAmber,
                )
              }
              editorState.isSavedWithCurrentEdits -> {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }
              else -> {
                Icon(
                  imageVector = Icons.Rounded.SaveAlt,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(
                if (editorState.isSavedWithCurrentEdits) R.string.editor_saved else R.string.editor_save,
              ),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable(
                enabled = !editorState.isLoading && !editorState.loadError && !editorState.isSharing && !editorState.isSendingEmail,
                onClick = onShareClick,
              )
              .testTag("editor_share_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (editorState.isSharing) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = StudioAmber,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = stringResource(R.string.editor_share),
                  tint = StudioAlabaster,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showDiscardDialog) {
    AlertDialog(
      onDismissRequest = { showDiscardDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = stringResource(R.string.dialog_discard_title),
          style = MaterialTheme.typography.titleLarge,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.dialog_discard_message),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showDiscardDialog = false
            onBackToCamera()
          },
          modifier = Modifier.testTag("discard_confirm_button"),
        ) {
          Text(
            text = stringResource(R.string.dialog_discard_confirm),
            color = MaterialTheme.colorScheme.error,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDiscardDialog = false },
          modifier = Modifier.testTag("discard_cancel_button"),
        ) {
          Text(
            text = stringResource(R.string.dialog_discard_cancel),
            color = StudioAmber,
          )
        }
      },
    )
  }

  if (showAiSheet) {
    AiPhotoSheet(
      aiState = aiState,
      onDismiss = {
        showAiSheet = false
        onAiResetState()
      },
      onRequestEnhance = onAiRequestEnhance,
      onRequestCaption = onAiRequestCaption,
      onApplyEnhancement = { suggestion ->
        onAiApplyEnhancement(suggestion)
        showAiSheet = false
        onAiResetState()
      },
      onSendEmailWithCaption = { caption ->
        showAiSheet = false
        onAiResetState()
        onAiSendEmailWithCaption(caption)
      },
      onCaptionCopied = onAiCaptionCopied,
    )
  }
}

@Composable
private fun EditorTabPill(
  tab: EditorTab,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      width = 1.dp,
      color = if (isSelected) StudioAmber.copy(alpha = 0.55f) else Color.Transparent,
    ),
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("editor_tab_${tab.name.lowercase()}"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isSelected) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(tab.labelRes),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = if (isSelected) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TransformActionTile(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isActive: Boolean = false,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(
      width = 1.dp,
      color = if (isActive) StudioAmber.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = modifier
      .height(84.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isActive) StudioAmber else StudioAlabaster,
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (isActive) StudioAmber else StudioAlabaster,
      )
    }
  }
}
