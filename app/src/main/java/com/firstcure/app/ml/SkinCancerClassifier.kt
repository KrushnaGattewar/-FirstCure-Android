package com.firstcure.app.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class ClassificationResult(
    val label: String,
    val confidence: Float,
    val isCancerous: Boolean
)

class SkinCancerClassifier(private val context: Context) {

    companion object {
        private const val MODEL_FILE = "skin_cancer_model.tflite"
        private const val INPUT_SIZE = 224
        private const val NUM_CLASSES = 7
        private const val PIXEL_SIZE = 3

        val LABELS = arrayOf(
            "Actinic Keratosis",
            "Basal Cell Carcinoma",
            "Benign Keratosis",
            "Dermatofibroma",
            "Melanoma",
            "Melanocytic Nevi",
            "Vascular Lesion"
        )

        val CANCEROUS_LABELS = setOf(
            "Actinic Keratosis",
            "Basal Cell Carcinoma",
            "Melanoma"
        )
    }

    private var interpreter: Interpreter? = null

    init {
        interpreter = Interpreter(loadModelFile())
    }

    private fun loadModelFile(): MappedByteBuffer {
        val assetFileDescriptor = context.assets.openFd(MODEL_FILE)
        val inputStream = FileInputStream(assetFileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = assetFileDescriptor.startOffset
        val declaredLength = assetFileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    fun classify(inputStream: InputStream): ClassificationResult {
        val bitmap = BitmapFactory.decodeStream(inputStream)
        val processedBitmap = preprocessImage(bitmap)
        val byteBuffer = convertBitmapToByteBuffer(processedBitmap)

        val output = Array(1) { FloatArray(NUM_CLASSES) }
        interpreter?.run(byteBuffer, output)

        val probabilities = output[0]
        val maxIndex = probabilities.indices.maxByOrNull { probabilities[it] } ?: 0
        val confidence = probabilities[maxIndex] * 100f
        val label = LABELS[maxIndex]
        val isCancerous = CANCEROUS_LABELS.contains(label)

        return ClassificationResult(label, confidence, isCancerous)
    }

    private fun preprocessImage(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val cropSize = minOf(width, height)
        val xOffset = (width - cropSize) / 2
        val yOffset = (height - cropSize) / 2
        val cropped = Bitmap.createBitmap(bitmap, xOffset, yOffset, cropSize, cropSize)
        return Bitmap.createScaledBitmap(cropped, INPUT_SIZE, INPUT_SIZE, true)
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val byteBuffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE)
        byteBuffer.order(ByteOrder.nativeOrder())

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixel in pixels) {
            val r = (pixel shr 16 and 0xFF)
            val g = (pixel shr 8 and 0xFF)
            val b = (pixel and 0xFF)

            byteBuffer.putFloat(r.toFloat())
            byteBuffer.putFloat(g.toFloat())
            byteBuffer.putFloat(b.toFloat())
        }

        return byteBuffer
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
