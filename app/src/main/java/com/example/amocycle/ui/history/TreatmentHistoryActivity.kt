package com.example.amocycle.ui.history

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.amocycle.R
import com.example.amocycle.data.model.TreatmentLogDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityTreatmentHistoryBinding
import com.example.amocycle.databinding.ItemTreatmentLogBinding
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.redirectToLogin
import kotlinx.coroutines.launch
import java.util.Locale

class TreatmentHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTreatmentHistoryBinding
    private lateinit var adapter: TreatmentLogsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTreatmentHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.historyRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        adapter = TreatmentLogsAdapter { log ->
            showUpdateStatusDialog(log)
        }

        binding.rvTreatmentHistory.layoutManager = LinearLayoutManager(this)
        binding.rvTreatmentHistory.adapter = adapter
        binding.btnBackHistory.setOnClickListener { finish() }
        binding.swipeRefreshHistory.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefreshHistory.setOnRefreshListener { loadLogs(showSpinner = false) }
    }

    override fun onResume() {
        super.onResume()
        loadLogs(showSpinner = adapter.itemCount == 0)
    }

    private fun loadLogs(showSpinner: Boolean) {
        if (showSpinner) {
            binding.progressHistory.visibility = View.VISIBLE
            binding.layoutEmptyHistory.visibility = View.GONE
        }

        lifecycleScope.launch {
            when (val res = amoApp.repository.getTreatmentLogs()) {
                is ApiResult.Success -> {
                    binding.progressHistory.visibility = View.GONE
                    binding.swipeRefreshHistory.isRefreshing = false
                    adapter.submitList(res.data)
                    if (res.data.isEmpty()) {
                        binding.rvTreatmentHistory.visibility = View.GONE
                        binding.layoutEmptyHistory.visibility = View.VISIBLE
                        binding.tvEmptyHistoryTitle.text = "Belum ada riwayat penanganan"
                        binding.tvEmptyHistoryDesc.text =
                            "Riwayat tercatat otomatis setelah Anda mengonfirmasi penanganan pada peringatan kolam."
                    } else {
                        binding.layoutEmptyHistory.visibility = View.GONE
                        binding.rvTreatmentHistory.visibility = View.VISIBLE
                    }
                }
                is ApiResult.Error -> {
                    binding.progressHistory.visibility = View.GONE
                    binding.swipeRefreshHistory.isRefreshing = false
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    binding.rvTreatmentHistory.visibility = View.GONE
                    binding.layoutEmptyHistory.visibility = View.VISIBLE
                    binding.tvEmptyHistoryTitle.text = "Gagal memuat riwayat"
                    binding.tvEmptyHistoryDesc.text = res.message
                }
            }
        }
    }

    private fun showUpdateStatusDialog(log: TreatmentLogDto) {
        val statuses = listOf("menunggu", "diproses", "selesai")
        val labels = listOf("Menunggu", "Diproses", "Selesai")

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(52, 24, 52, 8)
        }

        val radioGroup = RadioGroup(this)
        statuses.forEachIndexed { idx, value ->
            val rb = RadioButton(this).apply {
                id = View.generateViewId()
                text = labels[idx]
                tag = value
                isChecked = log.status.equals(value, ignoreCase = true)
            }
            radioGroup.addView(rb)
        }
        container.addView(radioGroup)

        val etVolume = EditText(this).apply {
            hint = "Volume limbah dalam liter (opsional)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            log.volumeLiter?.let {
                setText(if (it % 1.0 == 0.0) it.toInt().toString() else it.toString())
            }
        }
        container.addView(etVolume)

        AlertDialog.Builder(this)
            .setTitle("Status Pengolahan Limbah")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                val checkedId = radioGroup.checkedRadioButtonId
                val selectedStatus = radioGroup.findViewById<RadioButton>(checkedId)?.tag?.toString()
                    ?: log.status
                val volText = etVolume.text.toString().trim().replace(',', '.')
                val volume = if (volText.isEmpty()) null else volText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                updateLogStatus(log.id, selectedStatus, volume)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateLogStatus(logId: Long, status: String, volumeLiter: Double?) {
        binding.progressHistory.visibility = View.VISIBLE
        lifecycleScope.launch {
            when (val res = amoApp.repository.updateTreatmentStatus(logId, status, volumeLiter)) {
                is ApiResult.Success -> {
                    Toast.makeText(
                        this@TreatmentHistoryActivity,
                        "Status pengolahan diperbarui menjadi ${FormatUtils.treatmentStatusLabel(res.data.status)}",
                        Toast.LENGTH_SHORT
                    ).show()
                    loadLogs(showSpinner = false)
                }
                is ApiResult.Error -> {
                    binding.progressHistory.visibility = View.GONE
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    Toast.makeText(this@TreatmentHistoryActivity, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private class TreatmentLogsAdapter(
        private val onUpdateClick: (TreatmentLogDto) -> Unit
    ) : RecyclerView.Adapter<TreatmentLogsAdapter.Holder>() {

        private val items = mutableListOf<TreatmentLogDto>()

        fun submitList(list: List<TreatmentLogDto>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        class Holder(val binding: ItemTreatmentLogBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemTreatmentLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val log = items[position]
            val b = holder.binding
            val ctx = b.root.context

            b.tvLogPondName.text = log.pond?.name ?: "Kolam #${log.pondId}"
            b.tvLogDate.text = FormatUtils.formatDateTime(log.confirmedAt)
            b.tvLogVolume.text = log.volumeLiter?.let { "${FormatUtils.formatDecimal(it, 1)} Liter" } ?: "Belum diisi"

            val status = log.status.lowercase(Locale.ROOT)
            b.tvLogStatus.text = FormatUtils.treatmentStatusLabel(status)
            when (status) {
                "selesai" -> {
                    b.tvLogStatus.setBackgroundResource(R.drawable.bg_status_safe)
                    b.tvLogStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_safe_text))
                }
                "menunggu" -> {
                    b.tvLogStatus.setBackgroundResource(R.drawable.bg_status_warning)
                    b.tvLogStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_text))
                }
                else -> {
                    b.tvLogStatus.setBackgroundResource(R.drawable.bg_nh3_card)
                    b.tvLogStatus.setTextColor(ContextCompat.getColor(ctx, R.color.amo_teal_dark))
                }
            }

            b.btnUpdateLogStatus.setOnClickListener { onUpdateClick(log) }
        }

        override fun getItemCount(): Int = items.size
    }
}
