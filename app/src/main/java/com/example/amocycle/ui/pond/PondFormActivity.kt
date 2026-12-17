package com.example.amocycle.ui.pond

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityPondFormBinding
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.redirectToLogin
import kotlinx.coroutines.launch

class PondFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPondFormBinding
    private var editPondId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPondFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.pondFormScroll) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        editPondId = intent.getLongExtra(EXTRA_POND_ID, -1L)
        if (editPondId > 0L) {
            binding.tvFormTitle.text = "Edit Kolam"
            binding.btnSavePond.text = "Perbarui Kolam"
            binding.etPondName.setText(intent.getStringExtra(EXTRA_POND_NAME) ?: "")
            val area = intent.getDoubleExtra(EXTRA_POND_AREA, 0.0)
            if (area > 0.0) {
                binding.etPondArea.setText(if (area % 1.0 == 0.0) area.toInt().toString() else area.toString())
            }
            val seeds = intent.getIntExtra(EXTRA_POND_SEEDS, 0)
            if (seeds > 0) {
                binding.etSeedCount.setText(seeds.toString())
            }
        }

        binding.btnBackForm.setOnClickListener { finish() }
        binding.btnSavePond.setOnClickListener { submitForm() }
    }

    private fun submitForm() {
        val name = binding.etPondName.text.toString().trim()
        val areaStr = binding.etPondArea.text.toString().trim().replace(',', '.')
        val seedsStr = binding.etSeedCount.text.toString().trim()

        binding.tvFormError.visibility = View.GONE

        if (name.isEmpty()) {
            showError("Nama kolam wajib diisi.")
            return
        }
        val area = areaStr.toDoubleOrNull()
        if (area == null || area < 1.0) {
            showError("Luas kolam minimal 1 m\u00B2.")
            return
        }
        val seedCount = seedsStr.toIntOrNull()
        if (seedCount == null || seedCount < 1) {
            showError("Jumlah bibit harus berupa angka bulat minimal 1.")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            val repo = amoApp.repository
            val res = if (editPondId > 0L) {
                repo.updatePond(editPondId, name, area, seedCount)
            } else {
                repo.createPond(name, area, seedCount)
            }

            setLoading(false)
            when (res) {
                is ApiResult.Success -> {
                    val msg = if (editPondId > 0L) "Data kolam diperbarui" else "Kolam berhasil ditambahkan"
                    Toast.makeText(this@PondFormActivity, msg, Toast.LENGTH_SHORT).show()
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
        binding.tvFormError.text = msg
        binding.tvFormError.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSavePond.isEnabled = !loading
        binding.btnSavePond.text = if (loading) "" else if (editPondId > 0L) "Perbarui Kolam" else "Simpan Kolam"
        binding.progressForm.visibility = if (loading) View.VISIBLE else View.GONE
    }

    companion object {
        const val EXTRA_POND_ID = "extra_pond_id"
        const val EXTRA_POND_NAME = "extra_pond_name"
        const val EXTRA_POND_AREA = "extra_pond_area"
        const val EXTRA_POND_SEEDS = "extra_pond_seeds"
    }
}
