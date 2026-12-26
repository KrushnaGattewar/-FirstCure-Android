package com.firstcure.app.ui.splash

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.firstcure.app.databinding.ActivitySplashBinding
import com.firstcure.app.ui.auth.LoginActivity
import com.firstcure.app.utils.SessionManager

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        animateSplash()

        Handler(Looper.getMainLooper()).postDelayed({
            navigateNext()
        }, 2800)
    }

    private fun animateSplash() {
        binding.logoImage.alpha = 0f
        binding.appName.alpha = 0f
        binding.tagline.alpha = 0f
        binding.aiPoweredBadge.alpha = 0f

        val logoFadeIn = ObjectAnimator.ofFloat(binding.logoImage, View.ALPHA, 0f, 1f).apply {
            duration = 600
        }
        val logoScaleX = ObjectAnimator.ofFloat(binding.logoImage, View.SCALE_X, 0.5f, 1f).apply {
            duration = 600
        }
        val logoScaleY = ObjectAnimator.ofFloat(binding.logoImage, View.SCALE_Y, 0.5f, 1f).apply {
            duration = 600
        }
        val nameFadeIn = ObjectAnimator.ofFloat(binding.appName, View.ALPHA, 0f, 1f).apply {
            duration = 500
            startDelay = 400
        }
        val taglineFadeIn = ObjectAnimator.ofFloat(binding.tagline, View.ALPHA, 0f, 1f).apply {
            duration = 500
            startDelay = 700
        }
        val badgeFadeIn = ObjectAnimator.ofFloat(binding.aiPoweredBadge, View.ALPHA, 0f, 1f).apply {
            duration = 500
            startDelay = 1000
        }

        AnimatorSet().apply {
            playTogether(logoFadeIn, logoScaleX, logoScaleY, nameFadeIn, taglineFadeIn, badgeFadeIn)
            start()
        }
    }

    private fun navigateNext() {
        val intent = if (sessionManager.isLoggedIn()) {
            Intent(this, com.firstcure.app.ui.MainActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
