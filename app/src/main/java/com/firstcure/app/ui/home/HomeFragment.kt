package com.firstcure.app.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.firstcure.app.R
import com.firstcure.app.databinding.FragmentHomeBinding
import com.firstcure.app.ui.home.adapters.CancerTypeAdapter
import com.firstcure.app.ui.home.adapters.PrecautionAdapter
import com.firstcure.app.ui.home.models.CancerTypeItem
import com.firstcure.app.ui.home.models.PrecautionItem

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPrecautionsSlider()
        setupCancerTypesList()
    }

    private fun setupPrecautionsSlider() {
        val precautions = listOf(
            PrecautionItem("☀️ Apply Sunscreen", "Use SPF 30+ sunscreen daily, even on cloudy days. Reapply every 2 hours."),
            PrecautionItem("🧢 Wear Protection", "Wear hats and protective clothing when outdoors between 10am–4pm."),
            PrecautionItem("🔍 Self-Examine Monthly", "Check your skin monthly for new or changing moles or lesions."),
            PrecautionItem("🚫 Avoid Tanning Beds", "UV radiation from tanning beds significantly increases skin cancer risk."),
            PrecautionItem("👁️ Protect Your Eyes", "Wear UV-blocking sunglasses to protect the delicate skin around your eyes.")
        )

        binding.viewPagerPrecautions.adapter = PrecautionAdapter(precautions)
        binding.dotsIndicator.attachTo(binding.viewPagerPrecautions)
    }

    private fun setupCancerTypesList() {
        val cancerTypes = listOf(
            CancerTypeItem("Melanoma", "The most dangerous form of skin cancer. Often appears as a dark, irregular mole.", R.color.melanoma_color, "🔴 Cancerous"),
            CancerTypeItem("Basal Cell Carcinoma", "Most common skin cancer. Appears as a pearly bump or flat flesh-colored lesion.", R.color.bcc_color, "🔴 Cancerous"),
            CancerTypeItem("Actinic Keratosis", "Pre-cancerous rough patch from sun damage. Can progress to squamous cell carcinoma.", R.color.ak_color, "⚠️ Pre-Cancerous"),
            CancerTypeItem("Melanocytic Nevi", "Common benign moles. Usually harmless but should be monitored for changes.", R.color.nevi_color, "🟢 Benign"),
            CancerTypeItem("Benign Keratosis", "Non-cancerous skin growth. Looks waxy and stuck-on. Very common in older adults.", R.color.bk_color, "🟢 Benign"),
            CancerTypeItem("Dermatofibroma", "Harmless skin growths that often appear on legs. Firm to the touch.", R.color.df_color, "🟢 Benign"),
            CancerTypeItem("Vascular Lesions", "Abnormalities of blood vessels in skin. Usually harmless but can indicate conditions.", R.color.vl_color, "🟢 Benign")
        )

        binding.rvCancerTypes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCancerTypes.adapter = CancerTypeAdapter(cancerTypes)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
