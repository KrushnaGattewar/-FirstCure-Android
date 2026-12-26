package com.firstcure.app.utils

import android.content.Context
import com.firstcure.app.symptoms.SymptomAnswers
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(
    val label: String,
    val confidence: Float,
    val isCancerous: Boolean,
    val imageUri: String?,
    val date: String,
    var isSynced: Boolean = false,
    var cloudCaseId: String? = null,
    var syncStatus: String = "local_only",
    var symptoms: SymptomAnswers? = null
)

class HistoryManager(context: Context) {

    private val prefs = context.getSharedPreferences("firstcure_history", Context.MODE_PRIVATE)
    private val KEY_HISTORY = "scan_history"

    fun addEntry(label: String, confidence: Float, isCancerous: Boolean, imageUri: String?, date: String) {
        val existing = getHistoryJson()
        val entry = JSONObject().apply {
            put("label", label)
            put("confidence", confidence.toDouble())
            put("isCancerous", isCancerous)
            put("imageUri", imageUri ?: "")
            put("date", date)
            put("isSynced", false)
            put("cloudCaseId", JSONObject.NULL)
            put("syncStatus", "local_only")
            put("symptoms", JSONObject.NULL)
        }
        existing.put(entry)
        prefs.edit().putString(KEY_HISTORY, existing.toString()).apply()
    }

    fun updateEntry(updatedEntry: HistoryEntry) {
        val existing = getHistoryJson()
        val newArray = JSONArray()
        var found = false

        for (i in 0 until existing.length()) {
            val obj = existing.getJSONObject(i)
            // Match by date and label as a heuristic if no unique ID exists locally
            if (obj.getString("date") == updatedEntry.date && obj.getString("label") == updatedEntry.label) {
                val newObj = JSONObject().apply {
                    put("label", updatedEntry.label)
                    put("confidence", updatedEntry.confidence.toDouble())
                    put("isCancerous", updatedEntry.isCancerous)
                    put("imageUri", updatedEntry.imageUri ?: "")
                    put("date", updatedEntry.date)
                    put("isSynced", updatedEntry.isSynced)
                    put("cloudCaseId", updatedEntry.cloudCaseId ?: JSONObject.NULL)
                    put("syncStatus", updatedEntry.syncStatus)
                    put("symptoms", updatedEntry.symptoms?.toJsonObject() ?: JSONObject.NULL)
                }
                newArray.put(newObj)
                found = true
            } else {
                newArray.put(obj)
            }
        }
        
        if (found) {
            prefs.edit().putString(KEY_HISTORY, newArray.toString()).apply()
        }
    }

    fun getEntries(): List<HistoryEntry> {
        val json = getHistoryJson()
        val entries = mutableListOf<HistoryEntry>()
        for (i in json.length() - 1 downTo 0) { // newest first
            val obj = json.getJSONObject(i)
            entries.add(
                HistoryEntry(
                    label = obj.getString("label"),
                    confidence = obj.getDouble("confidence").toFloat(),
                    isCancerous = obj.getBoolean("isCancerous"),
                    imageUri = obj.getString("imageUri").takeIf { it.isNotEmpty() },
                    date = obj.getString("date"),
                    isSynced = obj.optBoolean("isSynced", false),
                    cloudCaseId = obj.optString("cloudCaseId", null).takeIf { it != "null" && it?.isNotEmpty() == true },
                    syncStatus = obj.optString("syncStatus", "local_only"),
                    symptoms = obj.optJSONObject("symptoms")?.let { SymptomAnswers.fromJsonObject(it) }
                )
            )
        }
        return entries
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun attachSymptoms(date: String, label: String, symptoms: SymptomAnswers) {
        val existing = getHistoryJson()
        val newArray = JSONArray()
        var found = false

        for (i in 0 until existing.length()) {
            val obj = existing.getJSONObject(i)
            if (obj.getString("date") == date && obj.getString("label") == label) {
                obj.put("symptoms", symptoms.toJsonObject())
                newArray.put(obj)
                found = true
            } else {
                newArray.put(obj)
            }
        }

        if (found) {
            prefs.edit().putString(KEY_HISTORY, newArray.toString()).apply()
        }
    }

    private fun getHistoryJson(): JSONArray {
        val str = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        return try { JSONArray(str) } catch (e: Exception) { JSONArray() }
    }
}
