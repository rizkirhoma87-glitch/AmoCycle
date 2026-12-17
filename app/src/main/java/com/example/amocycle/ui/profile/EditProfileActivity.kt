package com.example.amocycle.ui.profile

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityEditProfileBinding
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.bindUserAvatar
import com.example.amocycle.utils.compressAvatarUriToJpeg
import com.example.amocycle.utils.redirectToLogin
import com.example.amocycle.utils.saveLocalAvatarBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private var pendingAvatarBytes: ByteArray? = null
    private var removeExistingAvatar: Boolean = false

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                compressAvatarUriToJpeg(this@EditProfileActivity, uri)
            }
            if (bytes == null) {
                Toast.makeText(this@EditProfileActivity, "Gagal membaca gambar yang dipilih.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            pendingAvatarBytes = bytes
            removeExistingAvatar = false
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            binding.ivEditAvatar.setImageBitmap(bmp)
            binding.ivEditAvatar.visibility = View.VISIBLE
            binding.tvEditAvatarInitial.visibility = View.GONE
            binding.btnRemoveAvatar.visibility = View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.editProfileScroll) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val user = amoApp.tokenManager.getUser()
        val resolvedName = FormatUtils.resolveDisplayName(user?.name, user?.email)
        binding.etEditName.setText(if (user != null) resolvedName else "")
        binding.etEditEmail.setText(user?.email ?: "")
        binding.etEditPhone.setText(user?.phone ?: "")

        bindUserAvatar(this, lifecycleScope, user, binding.ivEditAvatar, binding.tvEditAvatarInitial)
        val hasSavedAvatar = user != null && (
            !user.avatar.isNullOrBlank() ||
                !amoApp.tokenManager.getLocalAvatarPath(user.id).isNullOrBlank()
            )
        binding.btnRemoveAvatar.visibility = if (hasSavedAvatar) View.VISIBLE else View.GONE

        binding.etEditName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val display = FormatUtils.resolveDisplayName(s?.toString(), binding.etEditEmail.text?.toString())
                binding.tvEditAvatarInitial.text = FormatUtils.avatarInitial(display)
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnPickAvatar.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnRemoveAvatar.setOnClickListener {
            pendingAvatarBytes = null
            removeExistingAvatar = true
            binding.ivEditAvatar.visibility = View.GONE
            binding.tvEditAvatarInitial.visibility = View.VISIBLE
            binding.btnRemoveAvatar.visibility = View.GONE
        }

        binding.btnBackEditProfile.setOnClickListener { finish() }
        binding.btnSaveProfile.setOnClickListener { submitProfile() }
    }

    private fun submitProfile() {
        val name = binding.etEditName.text.toString().trim()
        val email = binding.etEditEmail.text.toString().trim()
        val phone = binding.etEditPhone.text.toString().trim()
        val password = binding.etEditPassword.text.toString()

        binding.tvEditProfileError.visibility = View.GONE

        when {
            name.isEmpty() || name.length > 100 -> {
                showError("Nama wajib diisi (maksimal 100 karakter).")
                return
            }
            email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                showError("Format email tidak valid.")
                return
            }
            password.isNotEmpty() && password.length < 6 -> {
                showError("Password baru minimal 6 karakter.")
                return
            }
        }

        setLoading(true)
        lifecycleScope.launch {
            val repo = amoApp.repository
            val tokenManager = amoApp.tokenManager

            val avatarBytes = pendingAvatarBytes
            if (avatarBytes != null) {
                when (val avatarRes = repo.uploadAvatar(avatarBytes)) {
                    is ApiResult.Success -> {
                        val file = saveLocalAvatarBytes(this@EditProfileActivity, avatarRes.data.id, avatarBytes)
                        tokenManager.saveLocalAvatarPath(avatarRes.data.id, file.absolutePath)
                    }
                    is ApiResult.Error -> {
                        setLoading(false)
                        if (avatarRes.isUnauthorized) {
                            redirectToLogin()
                            return@launch
                        }
                        showError(avatarRes.message)
                        return@launch
                    }
                }
            } else if (removeExistingAvatar) {
                when (val delRes = repo.deleteAvatar()) {
                    is ApiResult.Success -> Unit
                    is ApiResult.Error -> {
                        setLoading(false)
                        if (delRes.isUnauthorized) {
                            redirectToLogin()
                            return@launch
                        }
                        showError(delRes.message)
                        return@launch
                    }
                }
            }

            val res = repo.updateProfile(
                name = name,
                email = email,
                phone = phone.ifEmpty { null },
                password = password.ifEmpty { null }
            )
            setLoading(false)
            when (res) {
                is ApiResult.Success -> {
                    Toast.makeText(this@EditProfileActivity, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    setResult(Activity.RESULT_OK)
                    finish()
                }
                is ApiResult.Error -> {
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    showError(res.message)
                }
            }
        }
    }

    private fun showError(msg: String) {
        binding.tvEditProfileError.text = msg
        binding.tvEditProfileError.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSaveProfile.isEnabled = !loading
        binding.btnSaveProfile.text = if (loading) "" else "Simpan Perubahan"
        binding.progressEditProfile.visibility = if (loading) View.VISIBLE else View.GONE
    }
}
