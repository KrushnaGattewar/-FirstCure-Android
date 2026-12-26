package com.firstcure.app.symptoms

import org.json.JSONObject

data class QuestionOption(
    val label: String,      // shown to user, e.g. "Yes"
    val value: String,       // stored answer, e.g. "yes"
    val nextQuestionId: String? // null = end of interview
)

data class QuestionNode(
    val id: String,
    val text: String,
    val options: List<QuestionOption>
)

/**
 * Final bundle of everything the user answered. This is what gets attached
 * to a HistoryEntry locally, and later synced as the "symptoms" field on a
 * Firestore case document if the user shares with a doctor.
 */
data class SymptomAnswers(
    val answers: MutableMap<String, String> = mutableMapOf() // questionId -> selected value
) {
    fun asReadableSummary(): String {
        return answers.entries.joinToString("\n") { (qId, value) ->
            val question = SymptomTree.tree[qId]?.text ?: qId
            val label = SymptomTree.tree[qId]?.options?.find { it.value == value }?.label ?: value
            "$question → $label"
        }
    }

    fun toJsonObject(): JSONObject {
        val json = JSONObject()
        answers.forEach { (key, value) -> json.put(key, value) }
        return json
    }

    companion object {
        fun fromJsonObject(json: JSONObject): SymptomAnswers {
            val symptomAnswers = SymptomAnswers()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                symptomAnswers.answers[key] = json.getString(key)
            }
            return symptomAnswers
        }
    }
}

object SymptomTree {

    const val START_ID = "q_changed"

    val tree: Map<String, QuestionNode> = listOf(

        QuestionNode(
            id = "q_changed",
            text = "Has this spot changed in size, shape, or color recently?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_change_speed"),
                QuestionOption("No", "no", "q_duration")
            )
        ),

        QuestionNode(
            id = "q_change_speed",
            text = "How quickly did it change?",
            options = listOf(
                QuestionOption("Rapidly (within weeks)", "rapid", "q_itch"),
                QuestionOption("Gradually (months to years)", "gradual", "q_itch")
            )
        ),

        QuestionNode(
            id = "q_duration",
            text = "How long has this spot been present?",
            options = listOf(
                QuestionOption("Less than 1 month", "under_1_month", "q_itch"),
                QuestionOption("1–6 months", "1_to_6_months", "q_itch"),
                QuestionOption("More than 6 months", "over_6_months", "q_itch")
            )
        ),

        QuestionNode(
            id = "q_itch",
            text = "Is the area itchy?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_itch_severity"),
                QuestionOption("No", "no", "q_pain")
            )
        ),

        QuestionNode(
            id = "q_itch_severity",
            text = "How would you rate the itching?",
            options = listOf(
                QuestionOption("Mild", "mild", "q_pain"),
                QuestionOption("Moderate", "moderate", "q_pain"),
                QuestionOption("Severe", "severe", "q_pain")
            )
        ),

        QuestionNode(
            id = "q_pain",
            text = "Is it painful or tender when touched?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_bleeding"),
                QuestionOption("No", "no", "q_bleeding")
            )
        ),

        QuestionNode(
            id = "q_bleeding",
            text = "Has it bled or oozed without any injury?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_bleeding_freq"),
                QuestionOption("No", "no", "q_border")
            )
        ),

        QuestionNode(
            id = "q_bleeding_freq",
            text = "How often does it bleed?",
            options = listOf(
                QuestionOption("Once", "once", "q_border"),
                QuestionOption("Occasionally", "occasionally", "q_border"),
                QuestionOption("Frequently", "frequently", "q_border")
            )
        ),

        QuestionNode(
            id = "q_border",
            text = "Are the edges irregular, notched, or blurry rather than smooth and round?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_color"),
                QuestionOption("No", "no", "q_color")
            )
        ),

        QuestionNode(
            id = "q_color",
            text = "Does it have multiple colors or shades (e.g. brown, black, red, white, blue)?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_diameter"),
                QuestionOption("No", "no", "q_diameter")
            )
        ),

        QuestionNode(
            id = "q_diameter",
            text = "Is it larger than a pencil eraser (~6mm / 0.25 inch)?",
            options = listOf(
                QuestionOption("Yes", "yes", "q_family_history"),
                QuestionOption("No", "no", "q_family_history")
            )
        ),

        QuestionNode(
            id = "q_family_history",
            text = "Do you or a close family member have a history of skin cancer?",
            options = listOf(
                QuestionOption("Yes", "yes", null),   // null = end of interview
                QuestionOption("No", "no", null)
            )
        )

    ).associateBy { it.id }
}
