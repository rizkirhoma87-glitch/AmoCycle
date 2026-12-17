package com.example.amocycle.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.amocycle.MainActivity
import com.example.amocycle.R
import com.example.amocycle.data.model.AlertDto
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.BottomSheetNotificationsBinding
import com.example.amocycle.databinding.FragmentDashboardBinding
import com.example.amocycle.databinding.ItemNotificationSheetBinding
import com.example.amocycle.ui.alert.AlertsActivity
import com.example.amocycle.ui.common.PondAdapter
import com.example.amocycle.ui.pond.PondDetailActivity
import com.example.amocycle.ui.profile.UserProfileActivity
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.bindUserAvatar
import com.example.amocycle.utils.redirectToLogin
import com.example.amocycle.utils.showServerSettingsDialog
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: PondAdapter
    private var allPonds: List<PondDto> = emptyList()
    private var allAlerts: List<AlertDto> = emptyList()
    private var selectedFilter: String = "all"
    private var pollingJob: Job? = null

    private data class NotificationEntry(
        val pondId: Long,
        val pondName: String,
        val badgeText: String,
        val isDanger: Boolean,
        val isResolved: Boolean,
        val timeText: String,
        val message: String
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PondAdapter(
            showEditButton = false,
            onDetailClick = { pond ->
                openPondDetail(pond.id, pond.name)
            }
        )

        binding.rvPonds.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPonds.adapter = adapter

        bindHeaderUser()
        setupFilters()

        binding.swipeRefresh.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefresh.setOnRefreshListener { loadData(showSpinner = false) }
        binding.btnRetryDashboard.setOnClickListener { loadData(showSpinner = true) }
        binding.btnServerDashboard.setOnClickListener {
            showServerSettingsDialog(requireContext()) {
                loadData(showSpinner = true)
            }
        }

        binding.btnAvatarProfile.setOnClickListener {
            startActivity(Intent(requireContext(), UserProfileActivity::class.java))
        }

        binding.btnAlerts.setOnClickListener {
            showNotificationsBottomSheet()
        }

        binding.btnAddFromEmpty.setOnClickListener {
            (activity as? MainActivity)?.selectTab(MainActivity.TAB_PONDS)
        }
    }

    override fun onResume() {
        super.onResume()
        bindHeaderUser()
        loadData(showSpinner = allPonds.isEmpty())
        startPolling()
    }

    override fun onPause() {
        super.onPause()
        pollingJob?.cancel()
        pollingJob = null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun openPondDetail(pondId: Long, pondName: String) {
        val intent = Intent(requireContext(), PondDetailActivity::class.java).apply {
            putExtra(PondDetailActivity.EXTRA_POND_ID, pondId)
            putExtra(PondDetailActivity.EXTRA_POND_NAME, pondName)
        }
        startActivity(intent)
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                delay(5000)
                loadData(showSpinner = false)
            }
        }
    }

    private fun bindHeaderUser() {
        val user = requireContext().amoApp.tokenManager.getUser()
        binding.tvGreeting.text = FormatUtils.greetingByHour()
        val displayName = FormatUtils.resolveDisplayName(user?.name, user?.email)
        binding.tvOwnerName.text = displayName
        bindUserAvatar(
            requireContext(),
            viewLifecycleOwner.lifecycleScope,
            user,
            binding.ivDashboardAvatar,
            binding.tvAvatarInitial
        )
    }

    private fun setupFilters() {
        binding.chipAll.setOnClickListener { applyFilter("all") }
        binding.chipSafe.setOnClickListener { applyFilter("normal") }
        binding.chipWarning.setOnClickListener { applyFilter("warning") }
        binding.chipDanger.setOnClickListener { applyFilter("danger") }
        updateChipStyles()
    }

    private fun applyFilter(filter: String) {
        selectedFilter = filter
        updateChipStyles()
        renderPondList()
    }

    private fun updateChipStyles() {
        styleChip(binding.chipAll, binding.tvChipAll, selectedFilter == "all")
        binding.ivChipAll.setColorFilter(
            ContextCompat.getColor(
                requireContext(),
                if (selectedFilter == "all") R.color.white else R.color.amo_teal_button
            )
        )
        styleChip(binding.chipSafe, binding.tvChipSafe, selectedFilter == "normal")
        styleChip(binding.chipWarning, binding.tvChipWarning, selectedFilter == "warning")
        styleChip(binding.chipDanger, binding.tvChipDanger, selectedFilter == "danger")
    }

    private fun styleChip(container: LinearLayout, label: TextView, active: Boolean) {
        val ctx = requireContext()
        container.setBackgroundResource(if (active) R.drawable.bg_chip_active else R.drawable.bg_chip_inactive)
        label.setTextColor(ContextCompat.getColor(ctx, if (active) R.color.white else R.color.amo_text_primary))
    }

    private fun loadData(showSpinner: Boolean) {
        val b = _binding ?: return
        if (showSpinner) {
            b.progressDashboard.visibility = View.VISIBLE
            b.layoutErrorDashboard.visibility = View.GONE
            b.layoutEmptyDashboard.visibility = View.GONE
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val repo = requireContext().amoApp.repository
            val pondsDeferred = async { repo.getPonds() }
            val alertsDeferred = async { repo.getAlerts() }
            val meDeferred = async { repo.fetchMe() }

            val pondsRes = pondsDeferred.await()
            val alertsRes = alertsDeferred.await()
            val meRes = meDeferred.await()

            val currentBinding = _binding ?: return@launch
            currentBinding.progressDashboard.visibility = View.GONE
            currentBinding.swipeRefresh.isRefreshing = false

            if (meRes is ApiResult.Success) {
                bindHeaderUser()
            }

            if (alertsRes is ApiResult.Success) {
                allAlerts = alertsRes.data
            }

            when (pondsRes) {
                is ApiResult.Success -> {
                    allPonds = pondsRes.data
                    currentBinding.layoutErrorDashboard.visibility = View.GONE
                    renderPondList()
                }
                is ApiResult.Error -> {
                    if (pondsRes.isUnauthorized) {
                        requireContext().redirectToLogin()
                        return@launch
                    }
                    if (allPonds.isEmpty()) {
                        currentBinding.layoutEmptyDashboard.visibility = View.GONE
                        currentBinding.layoutErrorDashboard.visibility = View.VISIBLE
                        currentBinding.tvDashboardError.text = pondsRes.message
                    }
                }
            }

            updateAlertBadgeCount()
        }
    }

    private fun updateAlertBadgeCount() {
        val b = _binding ?: return
        val activeAlertPondIds = allAlerts
            .filter { it.status.equals("active", ignoreCase = true) }
            .map { it.pondId }
            .toSet()

        val warningOrDangerExtras = allPonds.count { pond ->
            val st = pond.status.lowercase(Locale.ROOT)
            (st == "warning" || st == "danger") && pond.id !in activeAlertPondIds
        }

        val totalCount = allAlerts.count { it.status.equals("active", ignoreCase = true) } + warningOrDangerExtras
        if (totalCount > 0) {
            b.tvAlertBadge.visibility = View.VISIBLE
            b.tvAlertBadge.text = if (totalCount > 9) "9+" else totalCount.toString()
        } else {
            b.tvAlertBadge.visibility = View.GONE
        }
    }

    private fun buildNotificationEntries(): List<NotificationEntry> {
        val list = mutableListOf<NotificationEntry>()
        val activeAlertPondIds = allAlerts
            .filter { it.status.equals("active", ignoreCase = true) }
            .map { it.pondId }
            .toSet()

        // Kolam berstatus Waspada atau Bahaya yang belum memiliki entri peringatan aktif
        allPonds.forEach { pond ->
            val st = pond.status.lowercase(Locale.ROOT)
            if ((st == "warning" || st == "danger") && pond.id !in activeAlertPondIds) {
                val nh3Text = FormatUtils.formatNh3(pond.latestReading?.nh3)
                val isDanger = st == "danger"
                list.add(
                    NotificationEntry(
                        pondId = pond.id,
                        pondName = pond.name,
                        badgeText = if (isDanger) "Bahaya" else "Waspada",
                        isDanger = isDanger,
                        isResolved = false,
                        timeText = FormatUtils.formatDateTime(pond.latestReading?.recordedAt ?: pond.updatedAt),
                        message = if (isDanger) {
                            "Status kolam Bahaya dengan kadar NH3 $nh3Text. Segera periksa kondisi kolam."
                        } else {
                            "Status kolam Waspada dengan kadar NH3 $nh3Text. Pantau kualitas air kolam."
                        }
                    )
                )
            }
        }

        // Daftar peringatan aktual dari /api/alerts
        allAlerts.forEach { alert ->
            val isActive = alert.status.equals("active", ignoreCase = true)
            list.add(
                NotificationEntry(
                    pondId = alert.pondId,
                    pondName = alert.pond?.name ?: "Kolam #${alert.pondId}",
                    badgeText = if (isActive) "Bahaya • Aktif" else "Selesai",
                    isDanger = isActive,
                    isResolved = !isActive,
                    timeText = FormatUtils.formatDateTime(alert.createdAt),
                    message = alert.message
                )
            )
        }

        return list
    }

    private fun showNotificationsBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetNotificationsBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val entries = buildNotificationEntries()
        if (entries.isEmpty()) {
            sheetBinding.layoutEmptyNotifSheet.visibility = View.VISIBLE
            sheetBinding.rvNotifSheet.visibility = View.GONE
        } else {
            sheetBinding.layoutEmptyNotifSheet.visibility = View.GONE
            sheetBinding.rvNotifSheet.visibility = View.VISIBLE
            sheetBinding.rvNotifSheet.layoutManager = LinearLayoutManager(requireContext())
            sheetBinding.rvNotifSheet.adapter = NotificationSheetAdapter(entries) { entry ->
                dialog.dismiss()
                openPondDetail(entry.pondId, entry.pondName)
            }
        }

        sheetBinding.btnOpenAllAlerts.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(requireContext(), AlertsActivity::class.java))
        }

        dialog.show()
    }

    private fun renderPondList() {
        val b = _binding ?: return
        val filtered = if (selectedFilter == "all") {
            allPonds
        } else {
            allPonds.filter { it.status.lowercase(Locale.ROOT) == selectedFilter }
        }

        adapter.submitList(filtered)
        if (filtered.isEmpty()) {
            b.rvPonds.visibility = View.GONE
            b.layoutEmptyDashboard.visibility = View.VISIBLE
            if (allPonds.isEmpty()) {
                b.tvEmptyTitle.text = "Belum ada kolam"
                b.tvEmptyDesc.text = "Tambahkan kolam tambak pertama Anda di menu Kelola Kolam untuk mulai memantau NH3."
                b.btnAddFromEmpty.visibility = View.VISIBLE
            } else {
                b.tvEmptyTitle.text = "Tidak ada kolam dengan status ${FormatUtils.statusLabel(selectedFilter)}"
                b.tvEmptyDesc.text = "Pilih filter Semua untuk melihat seluruh kolam Anda."
                b.btnAddFromEmpty.visibility = View.GONE
            }
        } else {
            b.layoutEmptyDashboard.visibility = View.GONE
            b.rvPonds.visibility = View.VISIBLE
        }
    }

    private class NotificationSheetAdapter(
        private val items: List<NotificationEntry>,
        private val onClick: (NotificationEntry) -> Unit
    ) : RecyclerView.Adapter<NotificationSheetAdapter.Holder>() {

        class Holder(val binding: ItemNotificationSheetBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemNotificationSheetBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            val b = holder.binding
            val ctx = b.root.context

            b.tvNotifPond.text = item.pondName
            b.tvNotifBadge.text = item.badgeText
            b.tvNotifTime.text = item.timeText
            b.tvNotifMessage.text = item.message

            when {
                item.isResolved -> {
                    b.tvNotifBadge.setBackgroundResource(R.drawable.bg_status_safe)
                    b.tvNotifBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_safe_text))
                }
                item.isDanger -> {
                    b.tvNotifBadge.setBackgroundResource(R.drawable.bg_status_danger)
                    b.tvNotifBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_danger_text))
                }
                else -> {
                    b.tvNotifBadge.setBackgroundResource(R.drawable.bg_status_warning)
                    b.tvNotifBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_text))
                }
            }

            b.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
