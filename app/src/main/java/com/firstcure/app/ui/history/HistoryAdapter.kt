package com.firstcure.app.ui.history

import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.firstcure.app.databinding.ItemHistoryBinding
import com.firstcure.app.utils.HistoryEntry

class HistoryAdapter(private val entries: List<HistoryEntry>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = entries[position]
        holder.binding.tvHistoryLabel.text = entry.label
        holder.binding.tvHistoryDate.text = entry.date
        holder.binding.tvHistoryConfidence.text = "Confidence: ${entry.confidence.toInt()}%"

        if (entry.isCancerous) {
            holder.binding.tvHistoryStatus.text = "⚠️ Cancerous"
            holder.binding.tvHistoryStatus.setTextColor(Color.parseColor("#D32F2F"))
            holder.binding.statusIndicator.setBackgroundColor(Color.parseColor("#D32F2F"))
        } else {
            holder.binding.tvHistoryStatus.text = "✅ Benign"
            holder.binding.tvHistoryStatus.setTextColor(Color.parseColor("#2E7D32"))
            holder.binding.statusIndicator.setBackgroundColor(Color.parseColor("#2E7D32"))
        }

        entry.imageUri?.let {
            Glide.with(holder.itemView.context).load(Uri.parse(it)).centerCrop().into(holder.binding.ivHistoryThumb)
        }

        // Sync Status Badge
        when (entry.syncStatus) {
            "pending_review" -> {
                holder.binding.tvSyncStatus.visibility = android.view.View.VISIBLE
                holder.binding.tvSyncStatus.text = "Awaiting Doctor Review"
                holder.binding.tvSyncStatus.setBackgroundColor(Color.parseColor("#FF9800")) // Orange
            }
            "doctor_confirmed" -> {
                holder.binding.tvSyncStatus.visibility = android.view.View.VISIBLE
                holder.binding.tvSyncStatus.text = "Doctor Confirmed"
                holder.binding.tvSyncStatus.setBackgroundColor(Color.parseColor("#4CAF50")) // Green
            }
            else -> {
                holder.binding.tvSyncStatus.visibility = android.view.View.GONE
            }
        }
    }

    override fun getItemCount() = entries.size
}
