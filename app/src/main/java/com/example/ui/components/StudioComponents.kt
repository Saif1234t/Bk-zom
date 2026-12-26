package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.imaging.PhotoColorMatrix
import com.example.model.PhotoFilter
import com.example.ui.theme.StudioAlabaster
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioGlassSurface
import kotlin.math.roundToInt

@Composable
fun StudioGlassIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isActive: Boolean = false,
  enabled: Boolean = true,
  tint: Color = if (isActive) StudioAmber else StudioAlabaster,
) {
  IconButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .clip(CircleShape)
      .background(
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f) else StudioGlassSurface,
      )
      .border(
        width = 1.dp,
        color = if (isActive) StudioAmber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
        shape = CircleShape,
      ),
    colors = IconButtonDefaults.iconButtonColors(
      contentColor = tint,
      disabledContentColor = tint.copy(alpha = 0.4f),
    ),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
fun ShutterButton(
  isCapturing: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.88f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "shutter_scale",
  )

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(82.dp)
      .scale(scale)
      .clip(CircleShape)
      .border(width = 3.dp, color = StudioAlabaster.copy(alpha = 0.92f), shape = CircleShape)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled && !isCapturing,
        onClick = onClick,
      )
      .testTag("camera_shutter_button"),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(66.dp)
        .clip(CircleShape)
        .background(if (isCapturing) StudioAmber else StudioAlabaster),
    ) {
      if (isCapturing) {
        CircularProgressIndicator(
          modifier = Modifier.size(26.dp),
          strokeWidth = 2.5.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      }
    }
  }
}

@Composable
fun RuleOfThirdsGrid(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val lineColor = Color.White.copy(alpha = 0.24f)
    val strokeWidth = 1.dp.toPx()

    // Vertical lines
    drawLine(
      color = lineColor,
      start = Offset(size.width / 3f, 0f),
      end = Offset(size.width / 3f, size.height),
      strokeWidth = strokeWidth,
    )
    drawLine(
      color = lineColor,
      start = Offset(size.width * 2f / 3f, 0f),
      end = Offset(size.width * 2f / 3f, size.height),
      strokeWidth = strokeWidth,
    )

    // Horizontal lines
    drawLine(
      color = lineColor,
      start = Offset(0f, size.height / 3f),
      end = Offset(size.width, size.height / 3f),
      strokeWidth = strokeWidth,
    )
    drawLine(
      color = lineColor,
      start = Offset(0f, size.height * 2f / 3f),
      end = Offset(size.width, size.height * 2f / 3f),
      strokeWidth = strokeWidth,
    )
  }
}

@Composable
fun FilterPreviewCard(
  filter: PhotoFilter,
  thumbnailBitmap: Bitmap?,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorFilter = remember(filter) {
    ColorFilter.colorMatrix(ColorMatrix(PhotoColorMatrix.filterValues(filter)))
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .width(74.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag("filter_item_${filter.name.lowercase()}"),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(
        width = if (isSelected) 2.dp else 1.dp,
        color = if (isSelected) StudioAmber else Color.White.copy(alpha = 0.14f),
      ),
      color = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.size(64.dp),
    ) {
      if (thumbnailBitmap != null) {
        Image(
          bitmap = thumbnailBitmap.asImageBitmap(),
          contentDescription = stringResource(filter.labelRes),
          colorFilter = colorFilter,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(filter.labelRes),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
      color = if (isSelected) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun AdjustmentSliderRow(
  label: String,
  value: Float,
  icon: ImageVector,
  onValueChange: (Float) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val rounded = value.roundToInt()
  val formattedValue = when {
    rounded > 0 -> "+$rounded"
    else -> "$rounded"
  }
  val isModified = rounded != 0

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isModified) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = if (isModified) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(8.dp))
          .background(
            if (isModified) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
          )
          .clickable(enabled = isModified) { onValueChange(0f) }
          .padding(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text(
          text = formattedValue,
          style = MaterialTheme.typography.labelMedium,
          color = if (isModified) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = -100f..100f,
      colors = SliderDefaults.colors(
        thumbColor = StudioAmber,
        activeTrackColor = StudioAmber,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(34.dp)
        .testTag(testTag),
    )
  }
}
