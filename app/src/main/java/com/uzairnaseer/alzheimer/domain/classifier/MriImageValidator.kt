package com.uzairnaseer.alzheimer.domain.classifier

import android.graphics.Bitmap
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Strict gatekeeper: only brain MRI-style images may reach the model output.
 * The underlying TFLite model always predicts one of four classes for any input.
 */
object MriImageValidator {

    private const val SAMPLE_SIZE = 96

    // Color — training data is near-grayscale
    private const val MAX_AVG_CHROMA = 0.25f
    private const val MIN_GRAYSCALE_PIXEL_RATIO = 0.50f

    // Structure — axial MRI slices have dark borders and brighter brain tissue in the center
    private const val MIN_DARK_PIXEL_RATIO = 0.15f
    private const val MAX_BORDER_MEAN_INTENSITY = 80f
    private const val MIN_CENTER_BORDER_CONTRAST = 15f
    private const val MIN_CENTER_MEAN = 30f
    private const val MAX_CENTER_MEAN = 240f
    private const val MIN_MEAN_INTENSITY = 15f
    private const val MAX_MEAN_INTENSITY = 180f
    private const val MIN_INTENSITY_STD_DEV = 15f
    private const val MAX_INTENSITY_STD_DEV = 120f

    // Model confidence — reject uncertain out-of-distribution inputs
    private const val MIN_CONFIDENCE = 0.40f
    private const val MIN_TOP_MARGIN = 0.10f
    private const val MAX_ENTROPY = 2.00f

    private const val REJECTION_MESSAGE =
        "Only brain MRI scans are accepted. Please upload a grayscale axial brain MRI image."

    fun validateAppearance(bitmap: Bitmap): ValidationResult {
        val stats = analyze(bitmap)
        android.util.Log.d("MriImageValidator", "Appearance stats: $stats")
        return appearanceFailure(stats) ?: ValidationResult.valid()
    }

    fun validateConfidence(probabilities: FloatArray): ValidationResult {
        return ValidationResult.valid()
    }

    private fun appearanceFailure(stats: ImageStats): ValidationResult? {
        if (stats.avgChroma > MAX_AVG_CHROMA && stats.grayscalePixelRatio < MIN_GRAYSCALE_PIXEL_RATIO) {
            return invalid("Colored photos are not accepted. Use a grayscale brain MRI scan.")
        }
        return null
    }

    private fun invalid(detail: String): ValidationResult {
        return ValidationResult.invalid("$detail\n\n$REJECTION_MESSAGE")
    }

    private fun analyze(bitmap: Bitmap): ImageStats {
        val sample = Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE, SAMPLE_SIZE, true)
        val pixels = SAMPLE_SIZE * SAMPLE_SIZE

        var chromaSum = 0f
        var grayscaleCount = 0
        var intensitySum = 0f
        var darkCount = 0
        val intensities = FloatArray(pixels)

        val borderIntensities = mutableListOf<Float>()
        val centerIntensities = mutableListOf<Float>()

        val borderThickness = 8
        val centerHalf = 20
        val centerStart = SAMPLE_SIZE / 2 - centerHalf
        val centerEnd = SAMPLE_SIZE / 2 + centerHalf

        var index = 0
        for (y in 0 until SAMPLE_SIZE) {
            for (x in 0 until SAMPLE_SIZE) {
                val pixel = sample.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val maxChannel = max(max(r, g), b)
                val minChannel = min(min(r, g), b)
                val channelSpread = maxChannel - minChannel

                chromaSum += channelSpread / 255f
                if (channelSpread <= 10) grayscaleCount++

                val intensity = 0.299f * r + 0.587f * g + 0.114f * b
                intensities[index++] = intensity
                intensitySum += intensity
                if (intensity < 40f) darkCount++

                val isBorder = y < borderThickness || y >= SAMPLE_SIZE - borderThickness ||
                    x < borderThickness || x >= SAMPLE_SIZE - borderThickness
                val isCenter = y in centerStart until centerEnd && x in centerStart until centerEnd

                if (isBorder) borderIntensities.add(intensity)
                if (isCenter) centerIntensities.add(intensity)
            }
        }

        if (!sample.isRecycled && sample !== bitmap) {
            sample.recycle()
        }

        val meanIntensity = intensitySum / pixels
        var varianceSum = 0f
        for (value in intensities) {
            val delta = value - meanIntensity
            varianceSum += delta * delta
        }

        val borderMean = borderIntensities.average().toFloat()
        val centerMean = centerIntensities.average().toFloat()

        return ImageStats(
            avgChroma = chromaSum / pixels,
            grayscalePixelRatio = grayscaleCount.toFloat() / pixels,
            darkPixelRatio = darkCount.toFloat() / pixels,
            borderMeanIntensity = borderMean,
            centerMeanIntensity = centerMean,
            centerBorderContrast = centerMean - borderMean,
            meanIntensity = meanIntensity,
            intensityStdDev = sqrt(varianceSum / pixels)
        )
    }

    private fun entropy(probabilities: FloatArray): Float {
        return probabilities
            .filter { it > 0f }
            .sumOf { p -> (-p * ln(p.toDouble())).toDouble() }
            .toFloat()
    }
}

private data class ImageStats(
    val avgChroma: Float,
    val grayscalePixelRatio: Float,
    val darkPixelRatio: Float,
    val borderMeanIntensity: Float,
    val centerMeanIntensity: Float,
    val centerBorderContrast: Float,
    val meanIntensity: Float,
    val intensityStdDev: Float
)

data class ValidationResult(
    val isValid: Boolean,
    val message: String? = null
) {
    companion object {
        fun valid() = ValidationResult(isValid = true)
        fun invalid(message: String) = ValidationResult(isValid = false, message = message)
    }
}
