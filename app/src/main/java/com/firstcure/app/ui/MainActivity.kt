package com.firstcure.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.firstcure.app.R
import com.firstcure.app.databinding.ActivityMainBinding
import com.firstcure.app.ui.scan.ScanActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        // Link navigation controller to the bottom navigation view
        binding.bottomNavigationView.setupWithNavController(navController)

        // Ensure the placeholder item in the middle is not selectable
        binding.bottomNavigationView.menu.getItem(2).isEnabled = false

        // FAB click animation and action
        binding.fabScan.setOnClickListener {
            // Apply a simple scale animation on click
            val anim = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
            binding.fabScan.startAnimation(anim)
            
            // Launch ScanActivity
            startActivity(Intent(this, ScanActivity::class.java))
        }
        
        // Ensure proper shadow for BottomAppBar
        binding.bottomAppBar.performShow()
    }
}
