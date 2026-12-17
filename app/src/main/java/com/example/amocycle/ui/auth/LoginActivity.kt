package com.example.amocycle.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.View
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.MainActivity
import com.example.amocycle.R
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityLoginBinding
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.showServerSettingsDialog
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private var passwordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.loginScroll) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.btnTogglePassword.setOnClickListener {
            passwordVisible = !passwordVisible
            togglePasswordVisibility(binding.etPassword, binding.btnTogglePassword, passwordVisible)
        }

        binding.tvForgotPassword.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Lupa Kata Sandi")
                .setMessage(
                    "Reset kata sandi mandiri belum tersedia pada API backend saat ini. " +
                        "Silakan hubungi administrator AmoCycle untuk bantuan pemulihan akun."
                )
                .setPositiveButton("Mengerti", null)
                .show()
        }

        binding.btnLogin.setOnClickListener {
            submitLogin()
        }

        binding.tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvServerSettings.setOnClickListener {
            showServerSettingsDialog(this) {
                refreshServerLabel()
            }
        }
        refreshServerLabel()
    }

    override fun onResume() {
        super.onResume()
        refreshServerLabel()
    }

    private fun refreshServerLabel() {
        val host = android.net.Uri.parse(amoApp.tokenManager.getBaseUrl()).host ?: "server"
        binding.tvServerSettings.text = "Pengaturan Server API ($host)"
    }

    private fun submitLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()

        binding.tvLoginError.visibility = View.GONE

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Masukkan alamat email yang valid.")
            return
        }
        if (password.isEmpty()) {
            showError("Kata sandi wajib diisi.")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            when (val res = amoApp.repository.login(email, password)) {
                is ApiResult.Success -> {
                    amoApp.tokenManager.setOnboardingDone(true)
                    val intent = Intent(this@LoginActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is ApiResult.Error -> {
                    setLoading(false)
                    showError(res.message)
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.tvLoginError.text = message
        binding.tvLoginError.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "" else "Masuk"
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun togglePasswordVisibility(
        editText: EditText,
        button: android.widget.ImageButton,
        visible: Boolean
    ) {
        val selection = editText.selectionEnd
        editText.inputType = if (visible) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        } else {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        editText.setSelection(selection.coerceAtLeast(0))
        button.setImageResource(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye)
    }
}
