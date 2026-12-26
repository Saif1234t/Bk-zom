package com.example.imaging

import com.example.model.PhotoAdjustments
import com.example.model.PhotoFilter

/**
 * Pure 4x5 row-major ColorMatrix utilities shared identically by Jetpack Compose live preview
 * ([androidx.compose.ui.graphics.ColorMatrix]) and final Bitmap export
 * ([android.graphics.ColorMatrix]), ensuring WYSIWYG parity.
 */
object PhotoColorMatrix {

  fun buildCombinedValues(adjustments: PhotoAdjustments): FloatArray {
    var result = identity()
    result = multiply(filterValues(adjustments.filter), result)
    if (adjustments.warmth != 0f) {
      result = multiply(warmthValues(adjustments.warmth), result)
    }
    if (adjustments.saturation != 0f) {
      val satScale = 1f + (adjustments.saturation / 100f)
      result = multiply(saturationValues(satScale.coerceIn(0f, 2f)), result)
    }
    if (adjustments.contrast != 0f) {
      val contrastScale = if (adjustments.contrast >= 0f) {
        1f + (adjustments.contrast / 100f) * 0.85f
      } else {
        1f + (adjustments.contrast / 100f) * 0.6f
      }
      result = multiply(contrastValues(contrastScale.coerceIn(0.4f, 1.85f)), result)
    }
    if (adjustments.brightness != 0f) {
      val offset = (adjustments.brightness / 100f) * 75f
      result = multiply(brightnessValues(offset), result)
    }
    return result
  }

  fun filterValues(filter: PhotoFilter): FloatArray {
    return when (filter) {
      PhotoFilter.ORIGINAL -> identity()

      PhotoFilter.WARM -> {
        var m = warmthValues(58f)
        m = multiply(saturationValues(1.12f), m)
        m = multiply(contrastValues(1.06f), m)
        multiply(brightnessValues(5f), m)
      }

      PhotoFilter.COOL -> {
        var m = warmthValues(-56f)
        m = multiply(saturationValues(0.95f), m)
        m = multiply(contrastValues(1.08f), m)
        multiply(
          floatArrayOf(
            0.96f, 0f, 0f, 0f, -4f,
            0f, 1.01f, 0f, 0f, 2f,
            0f, 0f, 1.08f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
          ),
          m,
        )
      }

      PhotoFilter.CINEMATIC -> {
        var m = saturationValues(0.84f)
        m = multiply(contrastValues(1.18f), m)
        multiply(
          floatArrayOf(
            1.06f, 0f, 0f, 0f, 2f,
            0f, 1.01f, 0.02f, 0f, 4f,
            0f, 0.06f, 1.08f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
          ),
          m,
        )
      }

      PhotoFilter.VINTAGE -> {
        var m = saturationValues(0.68f)
        m = multiply(
          floatArrayOf(
            1.06f, 0.09f, 0.04f, 0f, 16f,
            0.03f, 0.99f, 0.03f, 0f, 12f,
            0.02f, 0.02f, 0.84f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
          ),
          m,
        )
        multiply(contrastValues(0.92f), m)
      }

      PhotoFilter.BW -> {
        val m = saturationValues(0f)
        multiply(contrastValues(1.14f), m)
      }

      PhotoFilter.NOIR -> {
        var m = saturationValues(0f)
        m = multiply(contrastValues(1.48f), m)
        multiply(brightnessValues(-14f), m)
      }

      PhotoFilter.VIVID -> {
        var m = saturationValues(1.45f)
        m = multiply(contrastValues(1.12f), m)
        multiply(brightnessValues(4f), m)
      }

      PhotoFilter.SUNSET -> {
        var m = saturationValues(1.20f)
        m = multiply(
          floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 14f,
            0.02f, 0.97f, 0f, 0f, 2f,
            0.04f, 0f, 0.88f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f,
          ),
          m,
        )
        multiply(contrastValues(1.08f), m)
      }
    }
  }

  private fun identity(): FloatArray = floatArrayOf(
    1f, 0f, 0f, 0f, 0f,
    0f, 1f, 0f, 0f, 0f,
    0f, 0f, 1f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
  )

  private fun brightnessValues(offset: Float): FloatArray = floatArrayOf(
    1f, 0f, 0f, 0f, offset,
    0f, 1f, 0f, 0f, offset,
    0f, 0f, 1f, 0f, offset,
    0f, 0f, 0f, 1f, 0f,
  )

  private fun contrastValues(scale: Float): FloatArray {
    val translate = 128f * (1f - scale)
    return floatArrayOf(
      scale, 0f, 0f, 0f, translate,
      0f, scale, 0f, 0f, translate,
      0f, 0f, scale, 0f, translate,
      0f, 0f, 0f, 1f, 0f,
    )
  }

  private fun saturationValues(sat: Float): FloatArray {
    val inv = 1f - sat
    val r = 0.213f * inv
    val g = 0.715f * inv
    val b = 0.072f * inv
    return floatArrayOf(
      r + sat, g, b, 0f, 0f,
      r, g + sat, b, 0f, 0f,
      r, g, b + sat, 0f, 0f,
      0f, 0f, 0f, 1f, 0f,
    )
  }

  private fun warmthValues(warmth: Float): FloatArray {
    val delta = (warmth / 100f) * 28f
    return floatArrayOf(
      1f, 0f, 0f, 0f, delta,
      0f, 1f, 0f, 0f, delta * 0.16f,
      0f, 0f, 1f, 0f, -delta,
      0f, 0f, 0f, 1f, 0f,
    )
  }

  /**
   * Standard 4x5 affine color matrix multiplication: applies [b] after [a] (`b * a`).
   */
  private fun multiply(b: FloatArray, a: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0 until 4) {
      val rowOffset = row * 5
      for (col in 0 until 4) {
        out[rowOffset + col] =
          b[rowOffset + 0] * a[0 + col] +
            b[rowOffset + 1] * a[5 + col] +
            b[rowOffset + 2] * a[10 + col] +
            b[rowOffset + 3] * a[15 + col]
      }
      out[rowOffset + 4] =
        b[rowOffset + 0] * a[4] +
          b[rowOffset + 1] * a[9] +
          b[rowOffset + 2] * a[14] +
          b[rowOffset + 3] * a[19] +
          b[rowOffset + 4]
    }
    return out
  }
}
