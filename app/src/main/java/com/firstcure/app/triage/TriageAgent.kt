package com.firstcure.app.triage

import com.firstcure.app.symptoms.SymptomAnswers

// =========================================================================
// 1. RISK TIER MODEL
// =========================================================================

enum class RiskTier(val order: Int, val label: String, val recommendation: String) {
    MONITOR(
        order = 0,
        label = "🟢 Monitor",
        recommendation = "No urgent signs detected. Keep an eye on this spot and re-check " +
                "in a few weeks, or sooner if anything changes."
    ),
    ROUTINE(
        order = 1,
        label = "🟡 See a Doctor Within 2-3 Weeks",
        recommendation = "Some features are worth a professional look, though nothing urgent " +
                "was detected. Schedule a routine dermatologist visit."
    ),
    URGENT(
        order = 2,
        label = "🟠 See a Doctor Within a Few Days",
        recommendation = "Several concerning features were detected. Please see a dermatologist " +
                "within the next few days rather than waiting."
    ),
    EMERGENCY(
        order = 3,
        label = "🔴 Seek Medical Attention Promptly",
        recommendation = "Multiple high-risk indicators were detected together. Please arrange " +
                "a dermatologist visit as soon as possible."
    );

    companion object {
        /** Always take the HIGHEST tier among candidates - this is the escalate-only rule. */
        fun highestOf(vararg tiers: RiskTier): RiskTier = tiers.maxByOrNull { it.order }!!
    }
}

data class TriageResult(
    val tier: RiskTier,
    val reasons: List<String>,   // plain-language explanation of WHY this tier was chosen
    val disclaimer: String = "This is an AI-generated assessment based on image analysis and " +
            "your answers. It is not a medical diagnosis. If you are ever concerned about a " +
            "skin change, please consult a dermatologist regardless of this result."
)

// =========================================================================
// 2. LESION CATEGORY MAPPING (matches your existing Home screen groupings)
// =========================================================================

object LesionCategory {
    val CANCEROUS = setOf("Melanoma", "Basal Cell Carcinoma")
    val PRECANCEROUS = setOf("Actinic Keratosis")
    val NON_CANCEROUS = setOf("Melanocytic Nevi", "Benign Keratosis")

    fun categoryOf(label: String): String = when (label) {
        in CANCEROUS -> "cancerous"
        in PRECANCEROUS -> "precancerous"
        in NON_CANCEROUS -> "non_cancerous"
        else -> "unknown" // fail safe - unrecognized label should never be treated as benign
    }
}

// =========================================================================
// 3. TRIAGE ENGINE
// =========================================================================

class TriageAgent {

    fun evaluate(
        predictedLabel: String,
        confidence: Float,           // 0.0 - 1.0 (assuming 0-100 is converted before calling or handled here)
        symptoms: SymptomAnswers
    ): TriageResult {

        val reasons = mutableListOf<String>()

        // Ensure confidence is 0.0 - 1.0 if it came in as 0-100
        val normalizedConfidence = if (confidence > 1.0f) confidence / 100f else confidence

        // --- Signal 1: CNN class-based floor ---
        val classTier = evaluateClassSignal(predictedLabel, normalizedConfidence, reasons)

        // --- Signal 2: CNN confidence uncertainty ---
        val confidenceTier = evaluateConfidenceSignal(normalizedConfidence, reasons)

        // --- Signal 3: ABCDE + clinical red flags from symptoms ---
        val symptomTier = evaluateSymptomSignal(symptoms, reasons)

        // --- Combine: ESCALATE ONLY, never average ---
        val finalTier = RiskTier.highestOf(classTier, confidenceTier, symptomTier)

        if (reasons.isEmpty()) {
            reasons.add("No significant risk indicators detected in the image or your answers.")
        }

        return TriageResult(tier = finalTier, reasons = reasons)
    }

    // -----------------------------------------------------------------
    // Signal 1: what did the CNN predict, and what category is it in?
    // -----------------------------------------------------------------
    private fun evaluateClassSignal(
        label: String,
        confidence: Float,
        reasons: MutableList<String>
    ): RiskTier {
        return when (LesionCategory.categoryOf(label)) {
            "cancerous" -> {
                reasons.add("AI prediction ($label) falls into a cancerous category.")
                RiskTier.URGENT
                // Note: even LOW confidence cancerous predictions stay URGENT, not downgraded -
                // a low-confidence "possible melanoma" is not evidence of safety, it's evidence
                // of uncertainty about something already concerning.
            }
            "precancerous" -> {
                reasons.add("AI prediction ($label) falls into a pre-cancerous category.")
                RiskTier.ROUTINE
            }
            "non_cancerous" -> {
                RiskTier.MONITOR
            }
            else -> {
                // Unknown/unrecognized label - fail safe, do not assume benign
                reasons.add("AI prediction could not be confidently categorized.")
                RiskTier.ROUTINE
            }
        }
    }

    // -----------------------------------------------------------------
    // Signal 2: how sure was the model? Low confidence = don't trust "benign"
    // -----------------------------------------------------------------
    private fun evaluateConfidenceSignal(
        confidence: Float,
        reasons: MutableList<String>
    ): RiskTier {
        return if (confidence < 0.5f) {
            reasons.add("AI confidence was low (${(confidence * 100).toInt()}%) - result is inconclusive.")
            RiskTier.ROUTINE // low confidence is never treated as reassuring
        } else {
            RiskTier.MONITOR // neutral - doesn't escalate by itself
        }
    }

    // -----------------------------------------------------------------
    // Signal 3: symptom-based ABCDE red flags (from Symptom Interview Agent)
    // -----------------------------------------------------------------
    private fun evaluateSymptomSignal(
        symptoms: SymptomAnswers,
        reasons: MutableList<String>
    ): RiskTier {
        val a = symptoms.answers
        var redFlagCount = 0

        if (a["q_changed"] == "yes" && a["q_change_speed"] == "rapid") {
            redFlagCount++
            reasons.add("Reported rapid change in size/shape/color.")
        }
        if (a["q_bleeding"] == "yes") {
            redFlagCount++
            reasons.add("Reported bleeding or oozing without injury.")
            if (a["q_bleeding_freq"] == "frequently") redFlagCount++ // extra weight
        }
        if (a["q_border"] == "yes") {
            redFlagCount++
            reasons.add("Irregular or blurry border reported.")
        }
        if (a["q_color"] == "yes") {
            redFlagCount++
            reasons.add("Multiple colors/shades reported.")
        }
        if (a["q_diameter"] == "yes") {
            redFlagCount++
            reasons.add("Diameter larger than 6mm reported.")
        }
        if (a["q_family_history"] == "yes") {
            redFlagCount++
            reasons.add("Family history of skin cancer reported.")
        }

        return when {
            redFlagCount >= 3 -> RiskTier.URGENT
            redFlagCount == 2 -> RiskTier.ROUTINE
            redFlagCount == 1 -> RiskTier.ROUTINE
            else -> RiskTier.MONITOR
        }
    }
}
