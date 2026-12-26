package com.firstcure.app.ui.symptoms

import android.os.Bundle
import android.view.View
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.firstcure.app.databinding.ActivitySymptomInterviewBinding
import com.firstcure.app.symptoms.SymptomInterviewEngine
import com.firstcure.app.sync.SyncManager
import com.firstcure.app.utils.HistoryManager
import kotlinx.coroutines.launch

class SymptomInterviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySymptomInterviewBinding
    private val engine = SymptomInterviewEngine()
    private lateinit var historyManager: HistoryManager
    private lateinit var syncManager: SyncManager

    private var entryDate: String? = null
    private var entryLabel: String? = null
    private var cloudCaseId: String? = null

    companion object {
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_CLOUD_ID = "extra_cloud_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySymptomInterviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        historyManager = HistoryManager(this)
        syncManager = SyncManager()

        entryDate = intent.getStringExtra(EXTRA_DATE)
        entryLabel = intent.getStringExtra(EXTRA_LABEL)
        cloudCaseId = intent.getStringExtra(EXTRA_CLOUD_ID)

        if (entryDate == null || entryLabel == null) {
            Toast.makeText(this, "Error: Missing history entry context", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.btnNext.setOnClickListener {
            val checkedId = binding.rgOptions.checkedRadioButtonId
            if (checkedId == -1) {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedOption = findViewById<RadioButton>(checkedId)
            val optionValue = selectedOption.tag as String
            
            engine.answer(optionValue)
            showNextQuestion()
        }

        showNextQuestion()
    }

    private fun showNextQuestion() {
        val question = engine.currentQuestion()

        if (question == null) {
            finishInterview()
            return
        }

        binding.tvProgress.text = "Question ${engine.questionsAnsweredCount() + 1} of ~12"
        binding.progressBar.progress = engine.questionsAnsweredCount() + 1
        binding.tvQuestion.text = question.text
        
        binding.rgOptions.removeAllViews()
        question.options.forEach { option ->
            val rb = RadioButton(this).apply {
                text = option.label
                tag = option.value
                textSize = 16f
                setPadding(16, 32, 16, 32)
            }
            binding.rgOptions.addView(rb)
        }
    }

    private fun finishInterview() {
        val results = engine.getResults()
        
        // 1. Update local history
        historyManager.attachSymptoms(entryDate!!, entryLabel!!, results)
        
        // 2. If already shared with doctor, update Firestore
        cloudCaseId?.let { id ->
            lifecycleScope.launch {
                syncManager.updateSymptoms(id, results.answers)
            }
        }

        Toast.makeText(this, "Symptoms recorded. Thank you!", Toast.LENGTH_LONG).show()
        setResult(RESULT_OK)
        finish()
    }
}
