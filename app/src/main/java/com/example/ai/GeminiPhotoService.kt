package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.PhotoAdjustments
import com.example.model.PhotoFilter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "GeminiPhotoService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val AI_IMAGE_MAX_DIM = 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class AiEnhancementSuggestion(
  val filter: PhotoFilter,
  val brightness: Float,
  val contrast: Float,
  val saturation: Float,
  val warmth: Float,
  val reasonArabic: String,
) {
  fun toAdjustments(base: PhotoAdjustments): PhotoAdjustments = base.copy(
    filter = filter,
    brightness = brightness.coerceIn(-100f, 100f),
    contrast = contrast.coerceIn(-100f, 100f),
    saturation = saturation.coerceIn(-100f, 100f),
    warmth = warmth.coerceIn(-100f, 100f),
  )
}

class GeminiPhotoService {

  private val enhancementSchema = Schema.obj(
    properties = mapOf(
      "filter" to Schema.enumeration(
        values = PhotoFilter.entries.map { it.name },
        description = "Best matching filter preset name for this photo",
      ),
      "brightness" to Schema.integer(description = "Brightness adjustment from -60 to 60"),
      "contrast" to Schema.integer(description = "Contrast adjustment from -40 to 60"),
      "saturation" to Schema.integer(description = "Saturation adjustment from -40 to 50"),
      "warmth" to Schema.integer(description = "Warmth adjustment from -40 to 50"),
      "reasonArabic" to Schema.string(description = "Short friendly explanation in Arabic (max 2 sentences)"),
    ),
  )

  private fun createCaptionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = content {
        text(
          "أنت مساعد تحرير صور ذكي داخل تطبيق Bk Zoom. " +
            "اكتب وصفاً عربياً واضحاً ومختصراً وصحفياً/مهنياً مناسباً للنشر أو الإرسال بالبريد الإلكتروني. " +
            "لا تخترع حقائق غير ظاهرة في الصورة، واكتفِ بوصف ما يظهر فعلياً بدقة ولغة عربية سليمة.",
        )
      },
      generationConfig = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createEnhanceModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = enhancementSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryCaptionModel by lazy {
    createCaptionModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackCaptionModel by lazy {
    createCaptionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val primaryEnhanceModel by lazy {
    createEnhanceModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackEnhanceModel by lazy {
    createEnhanceModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun streamPhotoCaption(
    bitmap: Bitmap,
    onPartialText: (String) -> Unit,
  ): String {
    val preparedBitmap = preparePayloadBitmap(bitmap)
    val prompt = content {
      image(preparedBitmap)
      text(
        "صف هذه الصورة بجملتين أو ثلاث جمل عربية واضحة وجاهزة للإرسال عبر البريد الإلكتروني أو النشر، " +
          "ثم اقترح عنواناً قصيراً في السطر الأول.",
      )
    }
    return try {
      runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
            onPartialText(buffer.toString())
          }
        }
        buffer.toString().trim()
      }
    } finally {
      if (preparedBitmap !== bitmap && !preparedBitmap.isRecycled) {
        preparedBitmap.recycle()
      }
    }
  }

  suspend fun suggestPhotoEnhancement(bitmap: Bitmap): AiEnhancementSuggestion {
    val preparedBitmap = preparePayloadBitmap(bitmap)
    val filterList = PhotoFilter.entries.joinToString(", ") { it.name }
    val prompt = content {
      image(preparedBitmap)
      text(
        "حلّل إضاءة وألوان هذه الصورة واقترح أفضل تحسين متوازن وطبيعي. " +
          "اختر أحد المرشحات المتاحة فقط: $filterList. " +
          "اجعل التعديلات معتدلة وواقعية (السطوع، التباين، التشبع، الدفء)، " +
          "وقدّم سبباً قصيراً باللغة العربية.",
      )
    }

    val rawJson = try {
      runWithFallback(primaryEnhanceModel, fallbackEnhanceModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }
    } finally {
      if (preparedBitmap !== bitmap && !preparedBitmap.isRecycled) {
        preparedBitmap.recycle()
      }
    }

    if (rawJson.isBlank()) {
      throw IllegalStateException("Empty enhancement suggestion from model.")
    }

    val json = JSONObject(rawJson)
    val filterName = json.optString("filter", PhotoFilter.ORIGINAL.name)
    val matchedFilter = PhotoFilter.entries.find {
      it.name.equals(filterName, ignoreCase = true)
    } ?: PhotoFilter.ORIGINAL

    return AiEnhancementSuggestion(
      filter = matchedFilter,
      brightness = json.optInt("brightness", 0).toFloat().coerceIn(-60f, 60f),
      contrast = json.optInt("contrast", 0).toFloat().coerceIn(-40f, 60f),
      saturation = json.optInt("saturation", 0).toFloat().coerceIn(-40f, 50f),
      warmth = json.optInt("warmth", 0).toFloat().coerceIn(-40f, 50f),
      reasonArabic = json.optString("reasonArabic", "").ifBlank {
        "تم اقتراح تحسين متوازن للإضاءة والألوان."
      },
    )
  }

  private suspend fun preparePayloadBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    val largest = max(source.width, source.height)
    if (largest <= AI_IMAGE_MAX_DIM) return@withContext source
    val scale = AI_IMAGE_MAX_DIM.toFloat() / largest.toFloat()
    val w = (source.width * scale).roundToInt().coerceAtLeast(1)
    val h = (source.height * scale).roundToInt().coerceAtLeast(1)
    Bitmap.createScaledBitmap(source, w, h, true)
  }
}
