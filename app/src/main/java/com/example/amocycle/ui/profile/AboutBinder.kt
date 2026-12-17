package com.example.amocycle.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.amocycle.BuildConfig
import com.example.amocycle.R
import com.example.amocycle.databinding.ActivityAboutBinding
import com.example.amocycle.databinding.ItemTeamMemberBinding

/**
 * Shared binder for the About screen so both AboutFragment (bottom-nav tab)
 * and AboutActivity share the exact team data, layout, and contact intents.
 */
object AboutBinder {

    private data class TeamMember(
        val initials: String,
        val photoRes: Int,
        val name: String,
        val nim: String,
        val role: String,
        val email: String,
        val instagramHandle: String,
        val responsibilities: List<String>
    )

    private val teamMembers = listOf(
        TeamMember(
            initials = "RR",
            photoRes = R.drawable.team_member_1,
            name = "Rizki Rhoma Dhani Prajuna",
            nim = "NIM: 6304240026",
            role = "Frontend Developer",
            email = "rizkirhoma87@gmail.com",
            instagramHandle = "@rizkirhomadhaniprajuna",
            responsibilities = listOf(
                "Mengembangkan tampilan antarmuka aplikasi mobile (Kotlin).",
                "Membuat komponen UI/UX dan halaman SplashScreen.",
                "Mengimplementasikan navigasi dan operasi CRUD di sisi mobile.",
                "Mengintegrasikan tampilan frontend dengan API backend."
            )
        ),
        TeamMember(
            initials = "MT",
            photoRes = R.drawable.team_member_2,
            name = "Muhamad Taufiqurahman",
            nim = "NIM: 6304240004",
            role = "Backend Developer",
            email = "muhamadtaufiqurahman246@gmail.com",
            instagramHandle = "@mtaufiqrhmann",
            responsibilities = listOf(
                "Mengembangkan backend REST API menggunakan Laravel.",
                "Merancang ERD dan mengelola integrasi database MySQL.",
                "Mengelola autentikasi dan pengolahan data endpoint API.",
                "Melakukan pengujian endpoint API menggunakan Postman."
            )
        ),
        TeamMember(
            initials = "MR",
            photoRes = R.drawable.team_member_3,
            name = "Muhammad Reno Aljabbar",
            nim = "NIM: 6304240005",
            role = "Documentation & UI/UX",
            email = "renoaljabbarreno@gmail.com",
            instagramHandle = "@mrenoaljbr_",
            responsibilities = listOf(
                "Membuat desain antarmuka aplikasi di Figma.",
                "Menyusun dokumentasi pengembangan, fitur, dan sistem.",
                "Mendokumentasikan proses pengujian aplikasi.",
                "Menyusun laporan proyek, poster, dan video demo aplikasi."
            )
        )
    )

    fun bind(
        context: Context,
        inflater: LayoutInflater,
        binding: ActivityAboutBinding,
        showBackButton: Boolean,
        onBackClick: (() -> Unit)? = null
    ) {
        if (showBackButton) {
            binding.btnBackAbout.visibility = View.VISIBLE
            binding.btnBackAbout.setOnClickListener { onBackClick?.invoke() }
        } else {
            binding.btnBackAbout.visibility = View.GONE
            (binding.ivAboutLogo.layoutParams as? ViewGroup.MarginLayoutParams)?.marginStart = 0
        }

        binding.tvMemberCountBadge.text = "${teamMembers.size} Anggota"
        binding.tvAppVersionBadge.text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

        binding.containerTeamMembers.removeAllViews()
        teamMembers.forEach { member ->
            val cardBinding = ItemTeamMemberBinding.inflate(
                inflater,
                binding.containerTeamMembers,
                false
            )
            cardBinding.tvMemberAvatar.text = member.initials
            cardBinding.ivMemberAvatar.setImageResource(member.photoRes)
            cardBinding.tvMemberName.text = member.name
            cardBinding.tvMemberNim.text = member.nim
            cardBinding.tvMemberRole.text = member.role
            cardBinding.tvMemberEmail.text = member.email
            cardBinding.tvMemberInstagram.text = member.instagramHandle
            cardBinding.tvMemberResponsibilities.text = member.responsibilities
                .joinToString("\n") { "\u2022 $it" }

            cardBinding.rowMemberEmail.setOnClickListener {
                openEmailIntent(context, member.email, member.name)
            }
            cardBinding.rowMemberInstagram.setOnClickListener {
                openInstagramIntent(context, member.instagramHandle)
            }

            binding.containerTeamMembers.addView(cardBinding.root)
        }
    }

    private fun openEmailIntent(context: Context, email: String, memberName: String) {
        if (email.contains('[') || email.contains(']')) {
            Toast.makeText(context, "Email $memberName belum diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
            putExtra(Intent.EXTRA_SUBJECT, "Kontak Tim AmoCycle")
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Kirim Email ke $memberName"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Aplikasi email tidak ditemukan.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInstagramIntent(context: Context, handle: String) {
        val clean = handle.trim().removePrefix("@")
        if (clean.isEmpty() || clean.contains('[') || clean.contains(']')) {
            Toast.makeText(context, "Akun Instagram belum diisi.", Toast.LENGTH_SHORT).show()
            return
        }
        val appUri = Uri.parse("http://instagram.com/_u/$clean")
        val webUri = Uri.parse("https://instagram.com/$clean")
        val appIntent = Intent(Intent.ACTION_VIEW, appUri).setPackage("com.instagram.android")
        try {
            context.startActivity(appIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "Browser tidak ditemukan.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
