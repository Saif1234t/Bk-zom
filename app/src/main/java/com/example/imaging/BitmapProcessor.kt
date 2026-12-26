package com.example.imaging

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import com.example.model.PhotoAdjustments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

object BitmapProcessor {

  private const val PREVIEW_MAX_DIMENSION = 1600
  private const val THUMBNAIL_MAX_DIMENSION = 200
  private const val EXPORT_MAX_DIMENSION = 2560

  suspend fun loadOrientedBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int = PREVIEW_MAX_DIMENSION,
  ): Bitmap? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver

    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, boundsOptions)
    } ?: return@withContext null

    if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
      return@withContext null
    }

    val sampleSize = calculateInSampleSize(
      width = boundsOptions.outWidth,
      height = boundsOptions.outHeight,
      maxDimension = maxDimension,
    )

    val decodeOptions = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    val decoded = resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return@withContext null

    val exifOrientation = try {
      resolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: Exception) {
      ExifInterface.ORIENTATION_NORMAL
    }

    val oriented = applyExifOrientation(decoded, exifOrientation)
    scaleDownIfNeeded(oriented, maxDimension)
  }

  suspend fun createThumbnail(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    scaleDownIfNeeded(source, THUMBNAIL_MAX_DIMENSION, recycleOriginal = false)
  }

  suspend fun applyTransform(
    source: Bitmap,
    rotationDegrees: Int,
    flipHorizontal: Boolean,
  ): Bitmap = withContext(Dispatchers.Default) {
    if (rotationDegrees % 360 == 0 && !flipHorizontal) return@withContext source
    val matrix = Matrix().apply {
      if (rotationDegrees % 360 != 0) {
        postRotate(rotationDegrees.toFloat())
      }
      if (flipHorizontal) {
        postScale(-1f, 1f)
      }
    }
    Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
  }

  suspend fun renderEditedBitmap(
    context: Context,
    sourceUri: Uri,
    adjustments: PhotoAdjustments,
  ): Bitmap? = withContext(Dispatchers.Default) {
    val base = loadOrientedBitmap(context, sourceUri, EXPORT_MAX_DIMENSION) ?: return@withContext null
    val transformed = applyTransform(
      source = base,
      rotationDegrees = adjustments.rotationDegrees,
      flipHorizontal = adjustments.flipHorizontal,
    )
    if (transformed !== base) {
      base.recycle()
    }

    if (!adjustments.hasColorEdits) {
      return@withContext transformed
    }

    val output = Bitmap.createBitmap(
      transformed.width,
      transformed.height,
      Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
      colorFilter = ColorMatrixColorFilter(
        ColorMatrix(PhotoColorMatrix.buildCombinedValues(adjustments)),
      )
    }
    canvas.drawBitmap(transformed, 0f, 0f, paint)
    transformed.recycle()
    output
  }

  private fun calculateInSampleSize(
    width: Int,
    height: Int,
    maxDimension: Int,
  ): Int {
    var sampleSize = 1
    val largest = max(width, height)
    while (largest / (sampleSize * 2) >= maxDimension) {
      sampleSize *= 2
    }
    return sampleSize
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) {
      bitmap.recycle()
    }
    return rotated
  }

  private fun scaleDownIfNeeded(
    bitmap: Bitmap,
    maxDimension: Int,
    recycleOriginal: Boolean = true,
  ): Bitmap {
    val largest = max(bitmap.width, bitmap.height)
    if (largest <= maxDimension) return bitmap
    val ratio = maxDimension.toFloat() / largest.toFloat()
    val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
    val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    if (recycleOriginal && scaled !== bitmap) {
      bitmap.recycle()
    }
    return scaled
  }
}
