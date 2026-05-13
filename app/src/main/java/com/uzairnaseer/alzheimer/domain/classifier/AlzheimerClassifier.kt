package com.uzairnaseer.alzheimer.domain.classifier

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

data class Classification(
    val label: String,
    val score: Float
)

@Singleton
class AlzheimerClassifier @Inject constructor(private val context: Context) {

    private var interpreter: Interpreter? = null
    private val labels = listOf("Mild Demented", "Moderate Demented", "Non Demented", "Very Mild Demented")

    init {
        try {
            val model = loadModelFile(context, "alzheimer_model.tflite")
            val options = Interpreter.Options().apply {
                setNumThreads(4)
            }
            interpreter = Interpreter(model, options)
            
            val inputShape = interpreter?.getInputTensor(0)?.shape()
            val outputShape = interpreter?.getOutputTensor(0)?.shape()
            android.util.Log.d("AlzheimerClassifier", "Model loaded. Input shape: ${inputShape?.contentToString()}, Output shape: ${outputShape?.contentToString()}")
            android.util.Log.d("AlzheimerClassifier", "Model loaded successfully")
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
        if (interpreter == null) return Classification("Model Not Loaded", 0f)

        return try {
            // Most Alzheimer TFLite models expect normalization to [-1, 1] 
            // and the specific order: Mild, Moderate, Non, VeryMild
            val imageProcessor = ImageProcessor.Builder()
                .add(ResizeOp(224, 224, ResizeOp.ResizeMethod.BILINEAR))
                .add(NormalizeOp(127.5f, 127.5f)) // Normalize to [-1, 1]
                .build()

            var tensorImage = TensorImage(DataType.FLOAT32)
            tensorImage.load(bitmap)
            tensorImage = imageProcessor.process(tensorImage)

            val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, 4), DataType.FLOAT32)
            interpreter?.run(tensorImage.buffer, outputBuffer.buffer)

            val scores = outputBuffer.floatArray
            
            // Log raw scores for debugging
            android.util.Log.d("AlzheimerClassifier", "Raw Scores: ${scores.joinToString(", ")}")

            var maxIndex = 0
            for (i in scores.indices) {
                if (scores[i] > scores[maxIndex]) maxIndex = i
            }

            Classification(labels[maxIndex], scores[maxIndex])
        } catch (e: Exception) {
            android.util.Log.e("AlzheimerClassifier", "Inference error: ${e.message}")
            Classification("Inference Error", 0f)
        }
    }
}
