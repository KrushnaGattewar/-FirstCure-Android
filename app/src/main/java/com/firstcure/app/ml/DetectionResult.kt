package com.firstcure.app.ml

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DetectionResult(
    val label: String,
    val confidence: Float,
    val isCancerous: Boolean,
    val imageUri: String,
    val qualityPassed: Boolean = true,
    val qualityMessages: List<String> = emptyList()
) : Parcelable
