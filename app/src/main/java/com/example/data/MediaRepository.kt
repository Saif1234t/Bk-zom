package com.example.data

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.imaging.BitmapProcessor
import com.example.model.PhotoAdjustments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaRepository(private val context: Context) {

  private val captureDir: File
    get() = File(context.cacheDir, "captured_photos").apply { mkdirs() }

  private val shareDir: File
    get() = File(context.cacheDir, "shared_photos").apply { mkdirs() }

  fun createTempCaptureFile(): File {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
    return File(captureDir, "ADASATI_$stamp.jpg")
  }

  fun contentUriForCacheFile(file: File): Uri {
    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
  }

  suspend fun saveEditedToGallery(
    sourceUri: Uri,
    adjustments: PhotoAdjustments,
  ): Result<Uri> = withContext(Dispatchers.IO) {
    val rendered = BitmapProcessor.renderEditedBitmap(context, sourceUri, adjustments)
      ?: return@withContext Result.failure(IllegalStateException("Failed to render bitmap"))

    try {
      val fileName = "Adasati_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
      val resolver = context.contentResolver

      val contentValues = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Adasati")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
      }

      val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        ?: return@withContext Result.failure(IllegalStateException("MediaStore insert returned null"))

      try {
        resolver.openOutputStream(itemUri)?.use { outputStream ->
          if (!rendered.compress(Bitmap.CompressFormat.JPEG, 94, outputStream)) {
            throw IllegalStateException("JPEG compression failed")
          }
        } ?: throw IllegalStateException("Could not open MediaStore output stream")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val publishValues = ContentValues().apply {
            put(MediaStore.Images.Media.IS_PENDING, 0)
          }
          resolver.update(itemUri, publishValues, null, null)
        }
        Result.success(itemUri)
      } catch (e: Exception) {
        resolver.delete(itemUri, null, null)
        Result.failure(e)
      }
    } finally {
      if (!rendered.isRecycled) {
        rendered.recycle()
      }
    }
  }

  suspend fun prepareShareUri(
    sourceUri: Uri,
    adjustments: PhotoAdjustments,
  ): Result<Uri> = withContext(Dispatchers.IO) {
    val rendered = BitmapProcessor.renderEditedBitmap(context, sourceUri, adjustments)
      ?: return@withContext Result.failure(IllegalStateException("Failed to render share bitmap"))

    try {
      // Keep cache tidy by removing old temporary share files
      shareDir.listFiles()?.forEach { old ->
        if (System.currentTimeMillis() - old.lastModified() > 15 * 60 * 1000L) {
          old.delete()
        }
      }

      val shareFile = File(
        shareDir,
        "Adasati_share_${System.currentTimeMillis()}.jpg",
      )
      FileOutputStream(shareFile).use { outputStream ->
        if (!rendered.compress(Bitmap.CompressFormat.JPEG, 92, outputStream)) {
          return@withContext Result.failure(IllegalStateException("JPEG compression failed"))
        }
      }
      Result.success(contentUriForCacheFile(shareFile))
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      if (!rendered.isRecycled) {
        rendered.recycle()
      }
    }
  }

  companion object {
    const val OFFICIAL_EMAIL = "se077949@gmail.com"
    private const val GMAIL_PACKAGE = "com.google.android.gm"

    fun launchShareChooser(context: Context, imageUri: Uri): Boolean {
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        clipData = android.content.ClipData.newRawUri("", imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(
        shareIntent,
        context.getString(R.string.editor_share_chooser),
      )
      return try {
        context.startActivity(chooser)
        true
      } catch (_: ActivityNotFoundException) {
        false
      }
    }

    fun launchEmailWithPhoto(
      context: Context,
      imageUri: Uri,
      customBody: String? = null,
    ): Boolean {
      val emailBody = customBody?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.editor_email_body)
      val baseEmailIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(OFFICIAL_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.editor_email_subject))
        putExtra(Intent.EXTRA_TEXT, emailBody)
        putExtra(Intent.EXTRA_STREAM, imageUri)
        clipData = android.content.ClipData.newRawUri("", imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }

      // Prefer opening Gmail directly when installed for a one-tap experience
      val gmailIntent = Intent(baseEmailIntent).apply {
        setPackage(GMAIL_PACKAGE)
      }
      if (gmailIntent.resolveActivity(context.packageManager) != null) {
        return try {
          context.startActivity(gmailIntent)
          true
        } catch (_: ActivityNotFoundException) {
          false
        }
      }

      val chooser = Intent.createChooser(
        baseEmailIntent,
        context.getString(R.string.editor_email_chooser),
      )
      return try {
        context.startActivity(chooser)
        true
      } catch (_: ActivityNotFoundException) {
        false
      }
    }
  }
}
