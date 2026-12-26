package com.firstcure.app.ui.result

import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.firstcure.app.databinding.ItemResultPageBinding
import com.firstcure.app.ml.DetectionResult
import com.firstcure.app.triage.RiskTier
import com.firstcure.app.triage.TriageResult

class ResultPagerAdapter(private val results: List<DetectionResult>) :
    RecyclerView.Adapter<ResultPagerAdapter.ResultViewHolder>() {

    private var triageResults: MutableMap<Int, TriageResult> = mutableMapOf()

    fun updateTriage(position: Int, triage: TriageResult) {
        triageResults[position] = triage
        notifyItemChanged(position)
    }

    inner class ResultViewHolder(val binding: ItemResultPageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ResultViewHolder {
        val binding = ItemResultPageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ResultViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ResultViewHolder, position: Int) {
        val result = results[position]
        val context = holder.itemView.context

        with(holder.binding) {
            // Load image
            Glide.with(context).load(Uri.parse(result.imageUri)).into(ivScannedImage)
            tvImageBadge.text = "Image ${position + 1} of ${results.size}"

            // Handle Quality Issues
            if (!result.qualityPassed && result.qualityMessages.isNotEmpty()) {
                qualityWarningCard.visibility = View.VISIBLE
                tvQualityIssues.text = result.qualityMessages.joinToString("\n• ", "• ")
            } else {
                qualityWarningCard.visibility = View.GONE
            }

            // Setup colors based on cancerous status
            val primaryColor = if (result.isCancerous) {
                Color.parseColor("#D32F2F") // Error/Red
            } else {
                Color.parseColor("#2E7D32") // Success/Green
            }
            
            tvDiagnosisLabel.text = result.label
            tvCategory.text = if (result.isCancerous) "⚠️ Cancerous" else "✅ Non-Cancerous"
            tvCategory.setTextColor(primaryColor)
            
            resultBanner.backgroundTintList = ColorStateList.valueOf(primaryColor)
            tvBannerText.text = if (result.isCancerous) {
                "Dermatologist consultation recommended"
            } else {
                "Low risk detected. Keep monitoring."
            }

            tvConfidence.text = "${result.confidence.toInt()}%"
            tvConfidence.setTextColor(primaryColor)
            confidenceProgress.progress = result.confidence.toInt()
            confidenceProgress.progressTintList = ColorStateList.valueOf(primaryColor)

            tvConfidenceDesc.text = when {
                result.confidence >= 85 -> "High confidence analysis"
                result.confidence >= 65 -> "Moderate confidence analysis"
                else -> "Low confidence — consider rescanning"
            }

            // Bind Triage
            val triage = triageResults[position]
            if (triage != null) {
                triageCard.visibility = View.VISIBLE
                tvTriageLevel.text = triage.tier.label
                
                val triageColor = when(triage.tier) {
                    RiskTier.EMERGENCY -> Color.parseColor("#B71C1C")
                    RiskTier.URGENT -> Color.parseColor("#E65100")
                    RiskTier.ROUTINE -> Color.parseColor("#F57F17")
                    RiskTier.MONITOR -> Color.parseColor("#2E7D32")
                }
                
                tvTriageLevel.setTextColor(triageColor)
                tvTriageSummary.text = triage.tier.recommendation
                tvRecommendations.text = triage.reasons.joinToString("\n") { "• $it" }
            } else {
                triageCard.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int = results.size
}
