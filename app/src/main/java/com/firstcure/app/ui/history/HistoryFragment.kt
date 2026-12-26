package com.firstcure.app.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.firstcure.app.databinding.FragmentHistoryBinding
import com.firstcure.app.utils.HistoryManager

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var historyManager: HistoryManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        historyManager = HistoryManager(requireContext())

        binding.btnClearHistory.setOnClickListener {
            showClearHistoryDialog()
        }

        loadHistory()
    }

    private fun showClearHistoryDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Clear History")
            .setMessage("Are you sure you want to delete all scan history? This action cannot be undone.")
            .setPositiveButton("Delete All") { _, _ ->
                historyManager.clearHistory()
                loadHistory()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadHistory() {
        val entries = historyManager.getEntries()

        if (entries.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.rvHistory.visibility = View.GONE
            binding.btnClearHistory.visibility = View.GONE
        } else {
            binding.tvEmptyState.visibility = View.GONE
            binding.rvHistory.visibility = View.VISIBLE
            binding.btnClearHistory.visibility = View.VISIBLE
            binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
            binding.rvHistory.adapter = HistoryAdapter(entries)
        }
    }

    override fun onResume() {
        super.onResume()
        loadHistory() // Refresh when returning to this tab
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
