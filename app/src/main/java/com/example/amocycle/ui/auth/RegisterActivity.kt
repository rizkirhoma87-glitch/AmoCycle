package com.example.amocycle.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.MainActivity
import com.example.amocycle.R
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityRegisterBinding
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.showServerSettingsDialog
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var passwordVisible = false
    private var confirmVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.registerScroll) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.btnTogglePassword.setOnClickListener {
            passwordVisible = !passwordVisible
            togglePasswordVisibility(binding.etPassword, binding.btnTogglePassword, passwordVisible)
        }

        binding.btnToggleConfirmPassword.setOnClickListener {
            confirmVisible = !confirmVisible
            togglePasswordVisibility(binding.etConfirmPassword, binding.btnToggleConfirmPassword, confirmVisible)
        }

        binding.btnRegister.setOnClickListener {
            submitRegister()
        }

        binding.tvGoLogin.setOnClickListener {
            finish()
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

    private fun submitRegister() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirm = binding.etConfirmPassword.text.toString()

        binding.tvRegisterError.visibility = View.GONE

        when {
            name.isEmpty() || name.length > 100 -> {
                showError("Nama lengkap wajib diisi (maksimal 100 karakter).")
                return
            }
            email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                showError("Masukkan alamat email yang valid.")
                return
            }
            phone.isEmpty() || phone.length < 8 -> {
                showError("Nomor HP wajib diisi dengan benar.")
                return
            }
            password.length < 6 -> {
                showError("Password minimal 6 karakter.")
                return
            }
            password != confirm -> {
                showError("Konfirmasi password tidak cocok.")
                return
            }
            !binding.cbTerms.isChecked -> {
                showError("Anda harus menyetujui syarat dan ketentuan terlebih dahulu.")
                return
            }
        }

        setLoading(true)
        lifecycleScope.launch {
            when (val res = amoApp.repository.register(name, email, phone, password)) {
                is ApiResult.Success -> {
                    amoApp.tokenManager.setOnboardingDone(true)
                    val intent = Intent(this@RegisterActivity, MainActivity::class.java).apply {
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
        binding.tvRegisterError.text = message
        binding.tvRegisterError.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.btnRegister.isEnabled = !loading
        binding.btnRegister.text = if (loading) "" else "Register"
        binding.progressRegister.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun togglePasswordVisibility(
        editText: EditText,
        button: ImageButton,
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
