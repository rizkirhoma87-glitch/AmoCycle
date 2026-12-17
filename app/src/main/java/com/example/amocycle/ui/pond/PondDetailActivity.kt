package com.example.amocycle.ui.pond

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.R
import com.example.amocycle.data.model.AlertDto
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.model.PondRealtimeResponse
import com.example.amocycle.data.model.SensorReadingDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityPondDetailBinding
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.bindStatusBadge
import com.example.amocycle.utils.redirectToLogin
import com.example.amocycle.utils.showConfirmHandlingDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class PondDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPondDetailBinding
    private var pondId: Long = -1L
    private var currentPond: PondDto? = null
    private var currentActiveAlert: AlertDto? = null
    private var pollingJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPondDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.detailRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        pondId = intent.getLongExtra(EXTRA_POND_ID, -1L)
        if (pondId <= 0L) {
            finish()
            return
        }
        binding.tvTitlePondName.text = intent.getStringExtra(EXTRA_POND_NAME) ?: "Detail Kolam"

        binding.btnBack.setOnClickListener { finish() }
        binding.btnRetryDetail.setOnClickListener { loadAll(showSpinner = true) }
        binding.swipeRefreshDetail.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefreshDetail.setOnRefreshListener { loadAll(showSpinner = false) }

        binding.btnEditPond.setOnClickListener {
            val pond = currentPond ?: return@setOnClickListener
            val intent = Intent(this, PondFormActivity::class.java).apply {
                putExtra(PondFormActivity.EXTRA_POND_ID, pond.id)
                putExtra(PondFormActivity.EXTRA_POND_NAME, pond.name)
                putExtra(PondFormActivity.EXTRA_POND_AREA, pond.areaM2)
                putExtra(PondFormActivity.EXTRA_POND_SEEDS, pond.seedCount)
            }
            startActivity(intent)
        }

        binding.btnDeletePond.setOnClickListener { confirmDeletePond() }
        binding.btnMarkHandled.setOnClickListener {
            val alert = currentActiveAlert ?: return@setOnClickListener
            val pondName = currentPond?.name ?: "kolam ini"
            showConfirmHandlingDialog(this, pondName) { volumeLiter ->
                confirmAlertHandling(alert.id, volumeLiter)
            }
        }
        binding.overlayHandledSuccess.setOnClickListener {
            binding.overlayHandledSuccess.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        loadAll(showSpinner = currentPond == null)
        startPolling()
    }

    override fun onPause() {
        super.onPause()
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = lifecycleScope.launch {
            while (isActive) {
                delay(5000)
                loadAll(showSpinner = false)
            }
        }
    }

    private fun loadAll(showSpinner: Boolean) {
        if (showSpinner) {
            binding.progressDetail.visibility = View.VISIBLE
            binding.layoutErrorDetail.visibility = View.GONE
        }

        lifecycleScope.launch {
            val repo = amoApp.repository
            val pondDeferred = async { repo.getPondRealtime(pondId) }
            val fullPondDeferred = async { repo.getPond(pondId) }
            val historyDeferred = async { repo.getPondHistory(pondId) }

            val realtimeRes = pondDeferred.await()
            val fullRes = fullPondDeferred.await()
            val historyRes = historyDeferred.await()

            binding.progressDetail.visibility = View.GONE
            binding.swipeRefreshDetail.isRefreshing = false

            when (realtimeRes) {
                is ApiResult.Success -> {
                    binding.layoutErrorDetail.visibility = View.GONE
                    val pondFromShow = (fullRes as? ApiResult.Success)?.data
                    bindRealtime(realtimeRes.data, pondFromShow)
                }
                is ApiResult.Error -> {
                    if (realtimeRes.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    binding.layoutErrorDetail.visibility = View.VISIBLE
                    binding.tvDetailError.text = realtimeRes.message
                }
            }

            if (historyRes is ApiResult.Success) {
                val dangerAt = (realtimeRes as? ApiResult.Success)?.data?.thresholds?.get("nh3")?.dangerAt
                bindHistory(historyRes.data, dangerAt)
            }
        }
    }

    private fun bindRealtime(realtime: PondRealtimeResponse, pondMetadata: PondDto?) {
        val pond = pondMetadata ?: realtime.pond
        currentPond = pond
        currentActiveAlert = realtime.activeAlert

        binding.tvTitlePondName.text = pond.name
        bindStatusBadge(
            binding.badgeDetailStatus,
            binding.ivDetailStatusIcon,
            binding.tvDetailStatusLabel,
            realtime.pond.status
        )

        binding.tvArea.text = FormatUtils.formatArea(pond.areaM2)
        binding.tvSeedCount.text = FormatUtils.formatSeedCount(pond.seedCount)
        binding.tvDensity.text = FormatUtils.formatStockingDensity(pond.seedCount, pond.areaM2)
        binding.tvCreatedAt.text = FormatUtils.formatShortDate(pond.createdAt)

        val reading = realtime.reading
        binding.tvTan.text = FormatUtils.formatDecimal(reading?.tan, 2)
        binding.tvPh.text = FormatUtils.formatDecimal(reading?.ph, 2)
        binding.tvTemp.text = if (reading != null) "${FormatUtils.formatDecimal(reading.temperature, 1)} \u00B0C" else "-"

        val nh3Threshold = realtime.thresholds["nh3"]
        val dangerAt = nh3Threshold?.dangerAt ?: 0.05
        binding.tvDangerLimit.text = FormatUtils.formatThreshold(dangerAt)
        binding.tvNh3Main.text = FormatUtils.formatNh3(reading?.nh3)
        binding.tvLastReadingTime.text = FormatUtils.formatRelativeTime(reading?.recordedAt)

        val progress = if (reading != null && dangerAt > 0.0) {
            ((reading.nh3 / dangerAt) * 100.0).roundToInt().coerceIn(4, 100)
        } else {
            0
        }
        binding.progressNh3Bar.progress = progress

        val barColorRes = when (realtime.pond.status.lowercase(Locale.ROOT)) {
            "danger" -> R.color.status_danger_bar
            "warning" -> R.color.status_warning_text
            else -> R.color.amo_teal_button
        }
        binding.progressNh3Bar.progressTintList = ColorStateList.valueOf(ContextCompat.getColor(this, barColorRes))

        val activeAlert = realtime.activeAlert
        if (activeAlert != null) {
            binding.cardActiveAlert.visibility = View.VISIBLE
            val timeStr = FormatUtils.formatTimeHourMinute(activeAlert.createdAt)
            binding.tvActiveAlertMessage.text =
                "${activeAlert.message} (Sejak $timeStr)"
        } else {
            binding.cardActiveAlert.visibility = View.GONE
        }
    }

    private fun bindHistory(items: List<SensorReadingDto>, dangerAt: Double?) {
        binding.chartNh3.setData(items, dangerAt)
        binding.tvHistorySummary.text = if (items.isEmpty()) {
            "Belum ada riwayat pembacaan sensor yang tersimpan."
        } else {
            val latest = items.last()
            "Menampilkan ${items.size} pembacaan terakhir. Terakhir: NH3 ${FormatUtils.formatNh3(latest.nh3)} pada ${FormatUtils.formatDateTime(latest.recordedAt)}"
        }
    }

    private fun confirmAlertHandling(alertId: Long, volumeLiter: Double?) {
        binding.btnMarkHandled.isEnabled = false
        binding.btnMarkHandled.text = ""
        binding.progressConfirmAlert.visibility = View.VISIBLE

        lifecycleScope.launch {
            val res = amoApp.repository.confirmAlert(alertId, volumeLiter)
            binding.btnMarkHandled.isEnabled = true
            binding.btnMarkHandled.text = "Tandai Sudah Ditangani"
            binding.progressConfirmAlert.visibility = View.GONE

            when (res) {
                is ApiResult.Success -> {
                    binding.overlayHandledSuccess.visibility = View.VISIBLE
                    loadAll(showSpinner = false)
                    lifecycleScope.launch {
                        delay(1800)
                        if (!isFinishing) {
                            binding.overlayHandledSuccess.visibility = View.GONE
                        }
                    }
                }
                is ApiResult.Error -> {
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    Toast.makeText(this@PondDetailActivity, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun confirmDeletePond() {
        val pond = currentPond ?: return
        AlertDialog.Builder(this)
            .setTitle("Hapus Kolam")
            .setMessage("Yakin ingin menghapus ${pond.name}? Seluruh data pembacaan sensor, peringatan, dan riwayat penanganan kolam ini juga akan terhapus.")
            .setPositiveButton("Hapus") { _, _ ->
                deletePond()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deletePond() {
        binding.btnDeletePond.isEnabled = false
        lifecycleScope.launch {
            when (val res = amoApp.repository.deletePond(pondId)) {
                is ApiResult.Success -> {
                    Toast.makeText(this@PondDetailActivity, res.data, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is ApiResult.Error -> {
                    binding.btnDeletePond.isEnabled = true
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    Toast.makeText(this@PondDetailActivity, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        const val EXTRA_POND_ID = "extra_pond_id"
        const val EXTRA_POND_NAME = "extra_pond_name"
    }
}
