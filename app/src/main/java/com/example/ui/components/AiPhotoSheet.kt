package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiEnhancementSuggestion
import com.example.ui.theme.StudioAlabaster
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioOnAmber
import kotlin.math.roundToInt

sealed interface AiSheetState {
  data object Idle : AiSheetState
  data object Loading : AiSheetState
  data class StreamingCaption(val text: String) : AiSheetState
  data class CaptionReady(val text: String) : AiSheetState
  data class EnhancementReady(val suggestion: AiEnhancementSuggestion) : AiSheetState
  data class Error(val message: String) : AiSheetState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPhotoSheet(
  aiState: AiSheetState,
  onDismiss: () -> Unit,
  onRequestEnhance: () -> Unit,
  onRequestCaption: () -> Unit,
  onApplyEnhancement: (AiEnhancementSuggestion) -> Unit,
  onSendEmailWithCaption: (String) -> Unit,
  onCaptionCopied: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val clipboardManager = LocalClipboardManager.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp)
        .verticalScroll(rememberScrollState()),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = StudioAmber,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = stringResource(R.string.ai_assistant_title),
            style = MaterialTheme.typography.titleLarge,
          )
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("ai_sheet_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.recent_close),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Two one-tap Gemini actions
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        AiActionCard(
          icon = Icons.Rounded.Tune,
          title = stringResource(R.string.ai_action_enhance_title),
          subtitle = stringResource(R.string.ai_action_enhance_subtitle),
          enabled = aiState !is AiSheetState.Loading && aiState !is AiSheetState.StreamingCaption,
          onClick = onRequestEnhance,
          modifier = Modifier
            .weight(1f)
            .testTag("ai_enhance_action_button"),
        )
        AiActionCard(
          icon = Icons.Rounded.Description,
          title = stringResource(R.string.ai_action_caption_title),
          subtitle = stringResource(R.string.ai_action_caption_subtitle),
          enabled = aiState !is AiSheetState.Loading && aiState !is AiSheetState.StreamingCaption,
          onClick = onRequestCaption,
          modifier = Modifier
            .weight(1f)
            .testTag("ai_caption_action_button"),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      AnimatedContent(
        targetState = aiState,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "ai_sheet_content",
        modifier = Modifier.fillMaxWidth(),
      ) { state ->
        when (state) {
          AiSheetState.Idle -> {
            Spacer(modifier = Modifier.height(4.dp))
          }

          AiSheetState.Loading -> {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp),
              ) {
                CircularProgressIndicator(
                  color = StudioAmber,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = stringResource(R.string.ai_loading),
                  style = MaterialTheme.typography.bodyLarge,
                  color = StudioAlabaster,
                )
              }
            }
          }

          is AiSheetState.StreamingCaption -> {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = state.text,
                  style = MaterialTheme.typography.bodyLarge,
                  color = StudioAlabaster,
                )
                Spacer(modifier = Modifier.height(8.dp))
                CircularProgressIndicator(
                  color = StudioAmber,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }

          is AiSheetState.CaptionReady -> {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = state.text,
                  style = MaterialTheme.typography.bodyLarge,
                  color = StudioAlabaster,
                  modifier = Modifier.testTag("ai_caption_result_text"),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Button(
                    onClick = { onSendEmailWithCaption(state.text) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = StudioAmber,
                      contentColor = StudioOnAmber,
                    ),
                    modifier = Modifier
                      .weight(1.3f)
                      .height(48.dp)
                      .testTag("ai_send_caption_email_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Email,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = stringResource(R.string.ai_send_with_caption),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                  }

                  OutlinedButton(
                    onClick = {
                      clipboardManager.setText(AnnotatedString(state.text))
                      onCaptionCopied()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioAlabaster),
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("ai_copy_caption_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentCopy,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = stringResource(R.string.ai_copy_caption),
                      style = MaterialTheme.typography.labelLarge,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }

          is AiSheetState.EnhancementReady -> {
            val s = state.suggestion
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = s.reasonArabic,
                  style = MaterialTheme.typography.bodyLarge,
                  color = StudioAlabaster,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  SuggestionChipBadge(
                    label = stringResource(
                      R.string.ai_suggested_filter_label,
                      stringResource(s.filter.labelRes),
                    ),
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  SuggestionChipBadge("${stringResource(R.string.adjust_brightness)} ${formatSigned(s.brightness)}")
                  SuggestionChipBadge("${stringResource(R.string.adjust_contrast)} ${formatSigned(s.contrast)}")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  SuggestionChipBadge("${stringResource(R.string.adjust_saturation)} ${formatSigned(s.saturation)}")
                  SuggestionChipBadge("${stringResource(R.string.adjust_warmth)} ${formatSigned(s.warmth)}")
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                  onClick = { onApplyEnhancement(s) },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = StudioAmber,
                    contentColor = StudioOnAmber,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_apply_enhancement_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.ai_apply_suggestion),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }

          is AiSheetState.Error -> {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = onRequestCaption,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.4f)),
                  colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                  ),
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = stringResource(R.string.ai_retry))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AiActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(enabled = enabled, onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.size(24.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (enabled) StudioAlabaster else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SuggestionChipBadge(label: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = StudioAmber,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

private fun formatSigned(value: Float): String {
  val rounded = value.roundToInt()
  return if (rounded > 0) "+$rounded" else "$rounded"
}
