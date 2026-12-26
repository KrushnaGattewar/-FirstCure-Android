package com.firstcure.app.ui.home.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.firstcure.app.databinding.ItemCancerTypeBinding
import com.firstcure.app.ui.home.models.CancerTypeItem

class CancerTypeAdapter(private val items: List<CancerTypeItem>) :
    RecyclerView.Adapter<CancerTypeAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemCancerTypeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCancerTypeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvCancerName.text = item.name
        holder.binding.tvCancerDescription.text = item.description
        holder.binding.tvClassification.text = item.classification
        holder.binding.colorBar.setBackgroundColor(
            ContextCompat.getColor(holder.itemView.context, item.colorRes)
        )
    }

    override fun getItemCount() = items.size
}
