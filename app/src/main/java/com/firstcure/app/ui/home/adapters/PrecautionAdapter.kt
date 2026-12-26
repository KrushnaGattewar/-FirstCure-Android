package com.firstcure.app.ui.home.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.firstcure.app.databinding.ItemPrecautionBinding
import com.firstcure.app.ui.home.models.PrecautionItem

class PrecautionAdapter(private val items: List<PrecautionItem>) :
    RecyclerView.Adapter<PrecautionAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemPrecautionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPrecautionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvPrecautionTitle.text = item.title
        holder.binding.tvPrecautionDesc.text = item.description
    }

    override fun getItemCount() = items.size
}
