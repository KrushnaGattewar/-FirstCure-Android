package com.firstcure.app.ml

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.pow
import kotlin.math.sqrt

data class QualityResult(
    var passed: Boolean = true,
    val issues: MutableList<String> = mutableListOf(),
    val messages: MutableList<String> = mutableListOf(),
    val details: MutableMap<String, Any> = mutableMapOf()
) {
    fun fail(code: String, message: String) {
        passed = false
        issues.add(code)
        messages.add(message)
    }
}

class ImageQualityAgent {

    companion object {
        private const val BLUR_THRESHOLD = 15.0 // Adjusted for manual calculation
        private const val MIN_BRIGHTNESS = 60.0
        private const val MAX_BRIGHTNESS = 220.0
        private const val MIN_SKIN_RATIO = 0.20
    }

    /**
     * Performs image quality checks locally using pure Kotlin/Bitmap logic.
     * No external APIs or heavy libraries like OpenCV required.
     */
    fun checkQuality(bitmap: Bitmap): QualityResult {
        val result = QualityResult()
        
        // Resize for faster processing
        val scaled = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        var totalBrightness = 0.0
        var skinPixelCount = 0
        
        // For blur detection (Laplacian variance)
        val laplacians = DoubleArray(width * height)
        var laplacianSum = 0.0

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val idx = y * width + x
                val pixel = pixels[idx]
                
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                // 1. Brightness Check (Grayscale conversion)
                val gray = 0.299 * r + 0.587 * g + 0.114 * b
                totalBrightness += gray

                // 2. Skin Detection (Simple RGB range)
                // Common skin color range in RGB
                if (r > 95 && g > 40 && b > 20 && 
                    (maxOf(r, maxOf(g, b)) - minOf(r, minOf(g, b)) > 15) &&
                    Math.abs(r - g) > 15 && r > g && r > b) {
                    skinPixelCount++
                }

                // 3. Blur Detection (Manual Laplacian)
                // L = 4*P(x,y) - P(x-1,y) - P(x+1,y) - P(x,y-1) - P(x,y+1)
                val grayCenter = gray
                val grayLeft = Color.red(pixels[idx - 1]) * 0.299 + Color.green(pixels[idx - 1]) * 0.587 + Color.blue(pixels[idx - 1]) * 0.114
                val grayRight = Color.red(pixels[idx + 1]) * 0.299 + Color.green(pixels[idx + 1]) * 0.587 + Color.blue(pixels[idx + 1]) * 0.114
                val grayUp = Color.red(pixels[idx - width]) * 0.299 + Color.green(pixels[idx - width]) * 0.587 + Color.blue(pixels[idx - width]) * 0.114
                val grayDown = Color.red(pixels[idx + width]) * 0.299 + Color.green(pixels[idx + width]) * 0.587 + Color.blue(pixels[idx + width]) * 0.114
                
                val laplacian = 4 * grayCenter - grayLeft - grayRight - grayUp - grayDown
                laplacians[idx] = laplacian
                laplacianSum += laplacian
            }
        }

        val totalPixels = (width * height).toDouble()
        val avgBrightness = totalBrightness / totalPixels
        val skinRatio = skinPixelCount / totalPixels
        
        // Calculate Laplacian Variance
        val laplacianMean = laplacianSum / totalPixels
        var laplacianVarSum = 0.0
        for (l in laplacians) {
            laplacianVarSum += (l - laplacianMean).pow(2.0)
        }
        val blurScore = laplacianVarSum / totalPixels

        result.details["brightness"] = avgBrightness
        result.details["skin_ratio"] = skinRatio
        result.details["blur_score"] = blurScore

        // Validation
        if (blurScore < BLUR_THRESHOLD) {
            result.fail("BLURRY", "Image is blurry. Please hold steady and refocus.")
        }
        if (avgBrightness < MIN_BRIGHTNESS) {
            result.fail("TOO_DARK", "Image is too dark. Increase lighting.")
        } else if (avgBrightness > MAX_BRIGHTNESS) {
            result.fail("TOO_BRIGHT", "Image is too bright. Avoid direct glare.")
        }
        if (skinRatio < MIN_SKIN_RATIO) {
            result.fail("NO_SKIN", "No skin detected. Please capture the affected area.")
        }

        return result
    }
}
