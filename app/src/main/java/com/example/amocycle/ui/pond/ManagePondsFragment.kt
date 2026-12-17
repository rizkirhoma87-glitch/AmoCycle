package com.example.amocycle.ui.pond

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.amocycle.R
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.FragmentManagePondsBinding
import com.example.amocycle.ui.common.PondAdapter
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.redirectToLogin
import com.example.amocycle.utils.showServerSettingsDialog
import kotlinx.coroutines.launch

class ManagePondsFragment : Fragment() {

    private var _binding: FragmentManagePondsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: PondAdapter
    private var ponds: List<PondDto> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentManagePondsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PondAdapter(
            showEditButton = true,
            onDetailClick = { pond ->
                val intent = Intent(requireContext(), PondDetailActivity::class.java).apply {
                    putExtra(PondDetailActivity.EXTRA_POND_ID, pond.id)
                    putExtra(PondDetailActivity.EXTRA_POND_NAME, pond.name)
                }
                startActivity(intent)
            },
            onEditClick = { pond ->
                val intent = Intent(requireContext(), PondFormActivity::class.java).apply {
                    putExtra(PondFormActivity.EXTRA_POND_ID, pond.id)
                    putExtra(PondFormActivity.EXTRA_POND_NAME, pond.name)
                    putExtra(PondFormActivity.EXTRA_POND_AREA, pond.areaM2)
                    putExtra(PondFormActivity.EXTRA_POND_SEEDS, pond.seedCount)
                }
                startActivity(intent)
            }
        )

        binding.rvManagePonds.layoutManager = LinearLayoutManager(requireContext())
        binding.rvManagePonds.adapter = adapter

        binding.btnAddPond.setOnClickListener {
            startActivity(Intent(requireContext(), PondFormActivity::class.java))
        }

        binding.swipeRefreshManage.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefreshManage.setOnRefreshListener { loadPonds(showSpinner = false) }
        binding.btnRetryManage.setOnClickListener { loadPonds(showSpinner = true) }
        binding.btnServerManage.setOnClickListener {
            showServerSettingsDialog(requireContext()) {
                loadPonds(showSpinner = true)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadPonds(showSpinner = ponds.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadPonds(showSpinner: Boolean) {
        val b = _binding ?: return
        if (showSpinner) {
            b.progressManage.visibility = View.VISIBLE
            b.layoutErrorManage.visibility = View.GONE
            b.layoutEmptyManage.visibility = View.GONE
        }

        viewLifecycleOwner.lifecycleScope.launch {
            when (val res = requireContext().amoApp.repository.getPonds()) {
                is ApiResult.Success -> {
                    val cur = _binding ?: return@launch
                    cur.progressManage.visibility = View.GONE
                    cur.swipeRefreshManage.isRefreshing = false
                    cur.layoutErrorManage.visibility = View.GONE

                    ponds = res.data
                    cur.tvPondCount.text = "${ponds.size} Kolam Terdaftar"
                    adapter.submitList(ponds)

                    if (ponds.isEmpty()) {
                        cur.rvManagePonds.visibility = View.GONE
                        cur.layoutEmptyManage.visibility = View.VISIBLE
                    } else {
                        cur.layoutEmptyManage.visibility = View.GONE
                        cur.rvManagePonds.visibility = View.VISIBLE
                    }
                }
                is ApiResult.Error -> {
                    val cur = _binding ?: return@launch
                    cur.progressManage.visibility = View.GONE
                    cur.swipeRefreshManage.isRefreshing = false
                    if (res.isUnauthorized) {
                        requireContext().redirectToLogin()
                        return@launch
                    }
                    if (ponds.isEmpty()) {
                        cur.layoutEmptyManage.visibility = View.GONE
                        cur.layoutErrorManage.visibility = View.VISIBLE
                        cur.tvManageError.text = res.message
                    }
                }
            }
        }
    }
}
