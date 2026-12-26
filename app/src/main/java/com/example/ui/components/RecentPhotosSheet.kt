package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.imaging.PhotoColorMatrix
import com.example.model.SessionPhoto
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentPhotosSheet(
  photos: List<SessionPhoto>,
  onDismiss: () -> Unit,
  onSelectPhoto: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        .padding(bottom = 28.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Text(
            text = stringResource(R.string.recent_title),
            style = MaterialTheme.typography.titleLarge,
          )
          if (photos.isNotEmpty()) {
            Text(
              text = stringResource(R.string.recent_count_format, photos.size),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("recent_sheet_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.recent_close),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      if (photos.isEmpty()) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 16.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = StudioAmber,
                modifier = Modifier.size(30.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.recent_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.recent_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        ) {
          items(photos, key = { it.id }) { photo ->
            RecentPhotoTile(
              photo = photo,
              onClick = { onSelectPhoto(photo.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RecentPhotoTile(
  photo: SessionPhoto,
  onClick: () -> Unit,
) {
  val colorFilter = remember(photo.adjustments) {
    if (photo.adjustments.hasColorEdits) {
      ColorFilter.colorMatrix(ColorMatrix(PhotoColorMatrix.buildCombinedValues(photo.adjustments)))
    } else {
      null
    }
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (photo.isSavedWithCurrentEdits) StudioEmerald.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f),
    ),
    modifier = Modifier
      .aspectRatio(0.85f)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("recent_photo_tile_${photo.id}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      AsyncImage(
        model = photo.sourceUri,
        contentDescription = stringResource(R.string.recent_open_edit),
        colorFilter = colorFilter,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(36.dp)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
            ),
          ),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(6.dp),
      ) {
        if (photo.isSavedWithCurrentEdits) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = stringResource(R.string.recent_saved_badge),
            tint = StudioEmerald,
            modifier = Modifier.size(14.dp),
          )
        }
        if (photo.adjustments.hasEdits) {
          Icon(
            imageVector = Icons.Rounded.AutoFixHigh,
            contentDescription = stringResource(R.string.recent_edited_badge),
            tint = StudioAmber,
            modifier = Modifier.size(14.dp),
          )
        }
        Spacer(modifier = Modifier.width(2.dp))
      }
    }
  }
}
