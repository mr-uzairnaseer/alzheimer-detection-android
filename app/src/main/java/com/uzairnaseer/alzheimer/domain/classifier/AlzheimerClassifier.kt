package com.uzairnaseer.alzheimer.domain.classifier

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import kotlin.math.exp
import javax.inject.Inject
import javax.inject.Singleton

data class ClassScore(
    val label: String,
    val probability: Float
)

data class Classification(
    val label: String,
    val score: Float,
    val allScores: List<ClassScore> = emptyList(),
    val isValidInput: Boolean = true,
    val rejectionReason: String? = null
)

fun List<ClassScore>.toStorageString(): String =
    joinToString("|") { "${it.label}=${it.probability}" }

fun String.toClassScores(): List<ClassScore> {
    if (isBlank()) return emptyList()
    return split("|").mapNotNull { part ->
        val separator = part.indexOf('=')
        if (separator <= 0) return@mapNotNull null
        val label = part.substring(0, separator)
        val probability = part.substring(separator + 1).toFloatOrNull() ?: return@mapNotNull null
        ClassScore(label, probability)
    }
}

@Singleton
class AlzheimerClassifier @Inject constructor(private val context: Context) {

    private var interpreter: Interpreter? = null
    private var outputSize: Int = 4
    private val labels = listOf("Mild Demented", "Moderate Demented", "Non Demented", "Very Mild Demented")
    // Model includes internal Rescaling(1/255); feed 0-255 float pixels after resize only.
    private val imageProcessor = ImageProcessor.Builder()
        .add(ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
        .build()

    init {
        try {
            val model = loadModelFile(context, "alzheimer_model.tflite")
            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            interpreter = Interpreter(model, options)

            val inputShape = interpreter?.getInputTensor(0)?.shape()
            val outputShape = interpreter?.getOutputTensor(0)?.shape()
            outputSize = outputShape?.lastOrNull() ?: labels.size
            android.util.Log.d(
                "AlzheimerClassifier",
                "Model loaded. Input shape: ${inputShape?.contentToString()}, Output shape: ${outputShape?.contentToString()}"
            )
        } catch (e: Exception) {
            android.util.Log.e("AlzheimerClassifier", "Error loading model: ${e.message}")
            e.printStackTrace()
        }
    }

    private fun loadModelFile(context: Context, modelPath: String): java.nio.ByteBuffer {
        val fileDescriptor = context.assets.openFd(modelPath)
        val inputStream = java.io.FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun classify(bitmap: Bitmap): Classification {
        if (interpreter == null) {
            return Classification("Model Not Loaded", 0f, emptyList(), isValidInput = false)
        }

        return try {
            val appearanceCheck = MriImageValidator.validateAppearance(bitmap)
            if (!appearanceCheck.isValid) {
                return Classification(
                    label = "Not an MRI Scan",
                    score = 0f,
                    allScores = emptyList(),
                    isValidInput = false,
                    rejectionReason = appearanceCheck.message
                )
            }

            val preparedBitmap = toGrayscaleRgb(bitmap)
            try {
                val grayscaleCheck = MriImageValidator.validateAppearance(preparedBitmap)
                if (!grayscaleCheck.isValid) {
                    return Classification(
                        label = "Not an MRI Scan",
                        score = 0f,
                        allScores = emptyList(),
                        isValidInput = false,
                        rejectionReason = grayscaleCheck.message
                    )
                }

                var tensorImage = TensorImage(DataType.FLOAT32)
                tensorImage.load(preparedBitmap)
                tensorImage = imageProcessor.process(tensorImage)

                val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, outputSize), DataType.FLOAT32)
                outputBuffer.buffer.rewind()
                tensorImage.buffer.rewind()
                interpreter?.run(tensorImage.buffer, outputBuffer.buffer)

                val rawScores = outputBuffer.floatArray.copyOf(outputSize)
                val probabilities = toProbabilities(rawScores)

                android.util.Log.d(
                    "AlzheimerClassifier",
                    "Raw scores: ${rawScores.joinToString(", ")}, probabilities: ${probabilities.joinToString(", ")}"
                )

                val allScores = probabilities.indices.map { index ->
                    ClassScore(
                        label = labels.getOrElse(index) { "Class $index" },
                        probability = probabilities[index]
                    )
                }

                val confidenceCheck = MriImageValidator.validateConfidence(probabilities)
                if (!confidenceCheck.isValid) {
                    return Classification(
                        label = "Not an MRI Scan",
                        score = 0f,
                        allScores = allScores,
                        isValidInput = false,
                        rejectionReason = confidenceCheck.message
                    )
                }

                val topResult = allScores.maxByOrNull { it.probability }
                    ?: ClassScore("Unknown Class", 0f)

                Classification(topResult.label, topResult.probability, allScores)
            } finally {
                if (!preparedBitmap.isRecycled) {
                    preparedBitmap.recycle()
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("AlzheimerClassifier", "Inference error: ${e.message}")
            Classification("Inference Error", 0f, emptyList(), isValidInput = false)
        }
    }

    private fun toGrayscaleRgb(bitmap: Bitmap): Bitmap {
        val grayscale = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(grayscale)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        }
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return grayscale
    }

    private fun toProbabilities(scores: FloatArray): FloatArray {
        if (scores.isEmpty()) return scores
        val sum = scores.sum()
        if (sum in 0.95f..1.05f) return scores
        return softmax(scores)
    }

    private fun softmax(scores: FloatArray): FloatArray {
        if (scores.isEmpty()) return scores

        val maxScore = scores.max()
        val exponentials = FloatArray(scores.size) { exp((scores[it] - maxScore).toDouble()).toFloat() }
        val sum = exponentials.sum()
        if (sum == 0f) return scores

        return FloatArray(scores.size) { exponentials[it] / sum }
    }

    companion object {
        private const val INPUT_SIZE = 224
    }
}
