package com.example.amocycle.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.MainActivity
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivitySplashBinding
import com.example.amocycle.utils.amoApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.splashRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        lifecycleScope.launch {
            delay(800)
            routeNext()
        }
    }

    private suspend fun routeNext() {
        try {
            val tokenManager = amoApp.tokenManager
            val token = tokenManager.getToken()

            if (!token.isNullOrBlank()) {
                when (val res = amoApp.repository.fetchMe()) {
                    is ApiResult.Success -> {
                        openMain()
                        return
                    }
                    is ApiResult.Error -> {
                        if (res.isUnauthorized) {
                            tokenManager.clearAuth()
                        } else if (tokenManager.getUser() != null) {
                            // Tetap buka MainActivity agar layar error/offline ditampilkan dengan jelas
                            openMain()
                            return
                        }
                    }
                }
            }

            val target = if (tokenManager.isOnboardingDone()) {
                LoginActivity::class.java
            } else {
                OnboardingActivity::class.java
            }
            startActivity(Intent(this, target))
            finish()
        } catch (_: Exception) {
            val target = try {
                if (amoApp.tokenManager.isOnboardingDone()) LoginActivity::class.java else OnboardingActivity::class.java
            } catch (_: Exception) {
                LoginActivity::class.java
            }
            startActivity(Intent(this, target))
            finish()
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
