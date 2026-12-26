package com.firstcure.app.ui.result

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.firstcure.app.databinding.ActivityResultBinding
import com.firstcure.app.ml.DetectionResult
import com.firstcure.app.sync.SyncManager
import com.firstcure.app.sync.SyncResult
import com.firstcure.app.triage.RiskTier
import com.firstcure.app.triage.TriageAgent
import com.firstcure.app.ui.symptoms.SymptomInterviewActivity
import com.firstcure.app.utils.HistoryEntry
import com.firstcure.app.utils.HistoryManager
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ResultActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_RESULTS = "extra_results"
        
        // Backward compatibility
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_CONFIDENCE = "extra_confidence"
        const val EXTRA_IS_CANCEROUS = "extra_is_cancerous"
        const val EXTRA_IMAGE_URI = "extra_image_uri"
    }

    private lateinit var binding: ActivityResultBinding
    private var results: List<DetectionResult> = emptyList()
    private val syncManager = SyncManager()
    private val triageAgent = TriageAgent()
    private val creationDate = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Support both single result (old) and multiple results (new)
        val list = intent.getParcelableArrayListExtra<DetectionResult>(EXTRA_RESULTS)
        if (list != null) {
            results = list
        } else {
            // Fallback for single result
            val label = intent.getStringExtra(EXTRA_LABEL) ?: "Unknown"
            val confidence = intent.getFloatExtra(EXTRA_CONFIDENCE, 0f)
            val isCancerous = intent.getBooleanExtra(EXTRA_IS_CANCEROUS, false)
            val imageUri = intent.getStringExtra(EXTRA_IMAGE_URI) ?: ""
            results = listOf(DetectionResult(label, confidence, isCancerous, imageUri))
        }

        setupViewPager()
        setupClickListeners()
        saveAllToHistory()
    }

    private fun setupViewPager() {
        val adapter = ResultPagerAdapter(results)
        binding.viewPagerResults.adapter = adapter
        binding.dotsIndicator.attachTo(binding.viewPagerResults)
        
        // Hide dots if only one result
        binding.dotsIndicator.visibility = if (results.size > 1) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        // Refresh triage status when returning from symptom interview
        updateTriageDisplay()
    }

    private fun updateTriageDisplay() {
        val currentPos = binding.viewPagerResults.currentItem
        if (results.isEmpty() || currentPos >= results.size) return
        
        val detectionResult = results[currentPos]
        val historyManager = HistoryManager(this)
        val entry = historyManager.getEntries().find { 
            it.date == creationDate && it.label == detectionResult.label 
        }

        entry?.symptoms?.let { symptoms ->
            val triage = triageAgent.evaluate(detectionResult.label, detectionResult.confidence, symptoms)
            (binding.viewPagerResults.adapter as? ResultPagerAdapter)?.updateTriage(currentPos, triage)
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnShare.setOnClickListener { shareResults() }

        binding.btnShareWithDoctor.setOnClickListener {
            val currentPos = binding.viewPagerResults.currentItem
            val detectionResult = results[currentPos]
            
            // Map DetectionResult to HistoryEntry for sync
            val entry = HistoryEntry(
                label = detectionResult.label,
                confidence = detectionResult.confidence,
                isCancerous = detectionResult.isCancerous,
                imageUri = detectionResult.imageUri,
                date = creationDate
            )
            
            onShareWithDoctorClicked(entry, Uri.parse(detectionResult.imageUri))
        }

        binding.btnAddSymptoms.setOnClickListener {
            val currentPos = binding.viewPagerResults.currentItem
            val detectionResult = results[currentPos]
            
            // Get the latest entry state to see if it has a cloudCaseId
            val historyManager = HistoryManager(this)
            val entry = historyManager.getEntries().find { 
                it.date == creationDate && it.label == detectionResult.label 
            }
            
            val intent = Intent(this, SymptomInterviewActivity::class.java).apply {
                putExtra(SymptomInterviewActivity.EXTRA_DATE, creationDate)
                putExtra(SymptomInterviewActivity.EXTRA_LABEL, detectionResult.label)
                putExtra(SymptomInterviewActivity.EXTRA_CLOUD_ID, entry?.cloudCaseId)
            }
            startActivity(intent)
        }

        binding.btnFindDermatologist.setOnClickListener {
            val uri = Uri.parse("geo:0,0?q=dermatologist+near+me")
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            mapIntent.setPackage("com.google.android.apps.maps")
            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                val browserUri = Uri.parse("https://www.google.com/maps/search/dermatologist+near+me")
                startActivity(Intent(Intent.ACTION_VIEW, browserUri))
            }
        }

        binding.btnScanAgain.setOnClickListener {
            finish()
        }
    }

    private fun saveAllToHistory() {
        val historyManager = HistoryManager(this)
        results.forEach { result ->
            historyManager.addEntry(result.label, result.confidence, result.isCancerous, result.imageUri, creationDate)
        }
    }

    private fun shareResults() {
        try {
            val currentPos = binding.viewPagerResults.currentItem
            val result = results[currentPos]
            
            val shareText = """
                FirstCure AI Skin Analysis Report
                ---------------------------------
                Finding: ${result.label}
                Category: ${if (result.isCancerous) "Cancerous (Recommended to see a doctor)" else "Non-Cancerous"}
                Confidence: ${result.confidence.toInt()}%
                Date: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())}
                
                *Disclaimer: This is an AI-generated report and not a medical diagnosis.*
            """.trimIndent()

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Skin Analysis Report")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(intent, "Share Analysis Report"))
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to share results", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onShareWithDoctorClicked(entry: HistoryEntry, imageUri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("Share with Doctor?")
            .setMessage(
                "This image and AI result will be securely uploaded so a " +
                "dermatologist can review it. It will remain private and only " +
                "accessible to medical reviewers."
            )
            .setPositiveButton("Share") { _, _ -> performSync(entry, imageUri) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performSync(entry: HistoryEntry, imageUri: Uri) {
        binding.btnShareWithDoctor.isEnabled = false
        binding.btnShareWithDoctor.text = "Syncing..."
        
        lifecycleScope.launch {
            when (val result = syncManager.shareWithDoctor(entry, imageUri)) {
                is SyncResult.Success -> {
                    entry.isSynced = true
                    entry.cloudCaseId = result.caseId
                    entry.syncStatus = "pending_review"
                    
                    HistoryManager(this@ResultActivity).updateEntry(entry)
                    
                    binding.btnShareWithDoctor.text = "✅ Shared"
                    Toast.makeText(this@ResultActivity, "Successfully shared with doctor", Toast.LENGTH_SHORT).show()
                }
                is SyncResult.Failure -> {
                    binding.btnShareWithDoctor.isEnabled = true
                    binding.btnShareWithDoctor.text = "🩺 Share Report"
                    Toast.makeText(this@ResultActivity, "Sync failed: ${result.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
