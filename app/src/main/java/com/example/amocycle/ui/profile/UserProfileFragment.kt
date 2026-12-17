package com.example.amocycle.ui.profile

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.amocycle.R
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.model.UserDto
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.databinding.FragmentProfileBinding
import com.example.amocycle.ui.history.TreatmentHistoryActivity
import com.example.amocycle.utils.FormatUtils
import com.example.amocycle.utils.amoApp
import com.example.amocycle.utils.bindUserAvatar
import com.example.amocycle.utils.redirectToLogin
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.Locale

class UserProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val editProfileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && _binding != null) {
            bindUser(requireContext().amoApp.tokenManager.getUser())
            loadProfileData()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindUser(requireContext().amoApp.tokenManager.getUser())

        binding.btnBackProfile.setOnClickListener {
            activity?.onBackPressedDispatcher?.onBackPressed()
        }

        binding.swipeRefreshProfile.setColorSchemeResources(R.color.amo_teal_button)
        binding.swipeRefreshProfile.setOnRefreshListener { loadProfileData() }

        binding.btnEditProfile.setOnClickListener {
            editProfileLauncher.launch(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.btnTreatmentHistory.setOnClickListener {
            startActivity(Intent(requireContext(), TreatmentHistoryActivity::class.java))
        }
        binding.btnFaq.setOnClickListener {
            startActivity(Intent(requireContext(), FaqActivity::class.java))
        }
        binding.btnLogout.setOnClickListener {
            confirmLogout()
        }
    }

    override fun onResume() {
        super.onResume()
        bindUser(requireContext().amoApp.tokenManager.getUser())
        loadProfileData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadProfileData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val repo = requireContext().amoApp.repository
            val meDeferred = async { repo.fetchMe() }
            val pondsDeferred = async { repo.getPonds() }

            val meRes = meDeferred.await()
            val pondsRes = pondsDeferred.await()

            val b = _binding ?: return@launch
            b.swipeRefreshProfile.isRefreshing = false

            when (meRes) {
                is ApiResult.Success -> bindUser(meRes.data)
                is ApiResult.Error -> if (meRes.isUnauthorized) {
                    requireContext().redirectToLogin()
                    return@launch
                }
            }

            if (pondsRes is ApiResult.Success) {
                bindPondStats(pondsRes.data)
            } else if (pondsRes is ApiResult.Error && pondsRes.isUnauthorized) {
                requireContext().redirectToLogin()
            }
        }
    }

    private fun bindUser(user: UserDto?) {
        val b = _binding ?: return
        val displayName = FormatUtils.resolveDisplayName(user?.name, user?.email)
        b.tvProfileName.text = displayName
        b.tvProfileEmail.text = user?.email ?: "-"
        if (!user?.phone.isNullOrBlank()) {
            b.tvProfilePhone.visibility = View.VISIBLE
            b.tvProfilePhone.text = user?.phone
        } else {
            b.tvProfilePhone.visibility = View.GONE
        }
        b.tvProfileRole.text = if (user?.role == "admin") "Administrator" else "Pemilik Tambak"
        bindUserAvatar(
            requireContext(),
            viewLifecycleOwner.lifecycleScope,
            user,
            b.ivProfileAvatar,
            b.tvProfileAvatar
        )
    }

    private fun bindPondStats(ponds: List<PondDto>) {
        val b = _binding ?: return
        val safe = ponds.count { it.status.lowercase(Locale.ROOT) == "normal" }
        val warning = ponds.count { it.status.lowercase(Locale.ROOT) == "warning" }
        val danger = ponds.count { it.status.lowercase(Locale.ROOT) == "danger" }

        b.tvTotalPonds.text = "${ponds.size} Kolam"
        b.tvCountSafe.text = safe.toString()
        b.tvCountWarning.text = warning.toString()
        b.tvCountDanger.text = danger.toString()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Keluar Akun")
            .setMessage("Apakah Anda yakin ingin keluar dari akun AmoCycle?")
            .setPositiveButton("Keluar") { _, _ ->
                performLogout()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun performLogout() {
        binding.btnLogout.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val res = requireContext().amoApp.repository.logout()
            val ctx = context ?: return@launch
            if (res is ApiResult.Error && !res.isUnauthorized) {
                Toast.makeText(ctx, res.message, Toast.LENGTH_SHORT).show()
                _binding?.btnLogout?.isEnabled = true
                return@launch
            }
            ctx.redirectToLogin()
        }
    }
}
