package com.example.amocycle.ui.alert

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.amocycle.R
import com.example.amocycle.data.model.AlertDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.ActivityAlertsBinding
import com.example.amocycle.databinding.ItemAlertBinding
import com.example.amocycle.ui.pond.PondDetailActivity
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.redirectToLogin
import com.example.amocycle.utils.showConfirmHandlingDialog
import kotlinx.coroutines.launch

class AlertsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlertsBinding
    private lateinit var adapter: AlertsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAlertsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.alertsRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        adapter = AlertsAdapter(
            onDetailClick = { alert ->
                val intent = Intent(this, PondDetailActivity::class.java).apply {
                    putExtra(PondDetailActivity.EXTRA_POND_ID, alert.pondId)
                    putExtra(PondDetailActivity.EXTRA_POND_NAME, alert.pond?.name ?: "Kolam")
                }
                startActivity(intent)
            },
            onConfirmClick = { alert ->
                val pondName = alert.pond?.name ?: "kolam ini"
                showConfirmHandlingDialog(this, pondName) { volume ->
                    confirmAlert(alert.id, volume)
                }
            }
        )

        binding.rvAlerts.layoutManager = LinearLayoutManager(this)
        binding.rvAlerts.adapter = adapter
        binding.btnBackAlerts.setOnClickListener { finish() }
        binding.swipeRefreshAlerts.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefreshAlerts.setOnRefreshListener { loadAlerts(showSpinner = false) }
    }

    override fun onResume() {
        super.onResume()
        loadAlerts(showSpinner = adapter.itemCount == 0)
    }

    private fun loadAlerts(showSpinner: Boolean) {
        if (showSpinner) {
            binding.progressAlerts.visibility = View.VISIBLE
            binding.layoutEmptyAlerts.visibility = View.GONE
        }

        lifecycleScope.launch {
            when (val res = amoApp.repository.getAlerts()) {
                is ApiResult.Success -> {
                    binding.progressAlerts.visibility = View.GONE
                    binding.swipeRefreshAlerts.isRefreshing = false
                    adapter.submitList(res.data)
                    if (res.data.isEmpty()) {
                        binding.rvAlerts.visibility = View.GONE
                        binding.layoutEmptyAlerts.visibility = View.VISIBLE
                        binding.tvEmptyAlertsTitle.text = "Belum ada peringatan"
                        binding.tvEmptyAlertsDesc.text = "Peringatan akan muncul otomatis saat kadar NH3 kolam melewati batas bahaya."
                    } else {
                        binding.layoutEmptyAlerts.visibility = View.GONE
                        binding.rvAlerts.visibility = View.VISIBLE
                    }
                }
                is ApiResult.Error -> {
                    binding.progressAlerts.visibility = View.GONE
                    binding.swipeRefreshAlerts.isRefreshing = false
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    binding.rvAlerts.visibility = View.GONE
                    binding.layoutEmptyAlerts.visibility = View.VISIBLE
                    binding.tvEmptyAlertsTitle.text = "Gagal memuat peringatan"
                    binding.tvEmptyAlertsDesc.text = res.message
                }
            }
        }
    }

    private fun confirmAlert(alertId: Long, volume: Double?) {
        binding.progressAlerts.visibility = View.VISIBLE
        lifecycleScope.launch {
            when (val res = amoApp.repository.confirmAlert(alertId, volume)) {
                is ApiResult.Success -> {
                    Toast.makeText(this@AlertsActivity, res.data.message, Toast.LENGTH_SHORT).show()
                    loadAlerts(showSpinner = false)
                }
                is ApiResult.Error -> {
                    binding.progressAlerts.visibility = View.GONE
                    if (res.isUnauthorized) {
                        redirectToLogin()
                        return@launch
                    }
                    Toast.makeText(this@AlertsActivity, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private class AlertsAdapter(
        private val onDetailClick: (AlertDto) -> Unit,
        private val onConfirmClick: (AlertDto) -> Unit
    ) : RecyclerView.Adapter<AlertsAdapter.Holder>() {

        private val items = mutableListOf<AlertDto>()

        fun submitList(list: List<AlertDto>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        class Holder(val binding: ItemAlertBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val alert = items[position]
            val b = holder.binding
            val ctx = b.root.context
            b.tvAlertPondName.text = alert.pond?.name ?: "Kolam #${alert.pondId}"
            b.tvAlertMessage.text = alert.message
            b.tvAlertTime.text = FormatUtils.formatDateTime(alert.createdAt)

            val isActive = alert.status.equals("active", ignoreCase = true)
            if (isActive) {
                b.tvAlertStatus.text = "Aktif"
                b.tvAlertStatus.setBackgroundResource(R.drawable.bg_status_danger)
                b.tvAlertStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_danger_text))
                b.btnAlertConfirm.visibility = View.VISIBLE
            } else {
                b.tvAlertStatus.text = "Selesai"
                b.tvAlertStatus.setBackgroundResource(R.drawable.bg_status_safe)
                b.tvAlertStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_safe_text))
                b.btnAlertConfirm.visibility = View.GONE
            }

            b.btnAlertDetail.setOnClickListener { onDetailClick(alert) }
            b.btnAlertConfirm.setOnClickListener { onConfirmClick(alert) }
        }

        override fun getItemCount(): Int = items.size
    }
}
