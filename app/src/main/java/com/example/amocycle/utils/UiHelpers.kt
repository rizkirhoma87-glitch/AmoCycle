package com.example.amocycle.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.amocycle.AmoCycleApp
import com.example.amocycle.BuildConfig
import com.example.amocycle.R
import com.example.amocycle.data.local.TokenManager
import com.example.amocycle.data.model.UserDto
import com.example.amocycle.ui.auth.LoginActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

val Context.amoApp: AmoCycleApp
    get() = applicationContext as AmoCycleApp

fun Context.redirectToLogin() {
    amoApp.tokenManager.clearAuth()
    val intent = Intent(this, LoginActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    startActivity(intent)
}

fun bindStatusBadge(
    badgeContainer: android.view.View,
    iconView: ImageView,
    textView: TextView,
    status: String?
) {
    val ctx = badgeContainer.context
    when (status?.lowercase(Locale.ROOT)) {
        "danger" -> {
            badgeContainer.setBackgroundResource(R.drawable.bg_status_danger)
            iconView.setImageResource(R.drawable.ic_danger)
            textView.setTextColor(ContextCompat.getColor(ctx, R.color.status_danger_text))
            textView.text = ctx.getString(R.string.status_danger)
        }
        "warning" -> {
            badgeContainer.setBackgroundResource(R.drawable.bg_status_warning)
            iconView.setImageResource(R.drawable.ic_warning)
            textView.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning_text))
            textView.text = ctx.getString(R.string.status_warning)
        }
        else -> {
            badgeContainer.setBackgroundResource(R.drawable.bg_status_safe)
            iconView.setImageResource(R.drawable.ic_check_circle)
            textView.setTextColor(ContextCompat.getColor(ctx, R.color.status_safe_text))
            textView.text = ctx.getString(R.string.status_safe)
        }
    }
}

fun showConfirmHandlingDialog(
    context: Context,
    pondName: String,
    onConfirm: (volumeLiter: Double?) -> Unit
) {
    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(52, 24, 52, 8)
    }
    val input = EditText(context).apply {
        hint = "Volume limbah dalam liter (opsional)"
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }
    container.addView(input)

    AlertDialog.Builder(context)
        .setTitle("Konfirmasi Penanganan")
        .setMessage("Tandai peringatan bahaya pada $pondName sudah ditangani. Anda dapat mengisi perkiraan volume limbah yang diolah.")
        .setView(container)
        .setPositiveButton("Konfirmasi") { _, _ ->
            val raw = input.text.toString().trim().replace(',', '.')
            val volume = raw.toDoubleOrNull()?.takeIf { it >= 0.0 }
            onConfirm(volume)
        }
        .setNegativeButton("Batal", null)
        .show()
}

fun showServerSettingsDialog(context: Context, onSaved: (() -> Unit)? = null) {
    val tokenManager = context.amoApp.tokenManager
    val input = EditText(context).apply {
        setText(tokenManager.getBaseUrl())
        hint = BuildConfig.LAN_BASE_URL
        setPadding(48, 32, 48, 32)
    }
    AlertDialog.Builder(context)
        .setTitle("Alamat Server Laravel API")
        .setMessage(
            "Jika HP & laptop beda Wi-Fi/pakai data seluler, masukkan URL tunnel Cloudflare (contoh: https://xxx.trycloudflare.com).\n\n" +
                "Default APK saat ini:\n${BuildConfig.LAN_BASE_URL}\n" +
                "Jika Emulator:\n${BuildConfig.BASE_URL}"
        )
        .setView(input)
        .setPositiveButton("Simpan") { _, _ ->
            val raw = input.text.toString()
            val normalized = TokenManager.normalizeBaseUrl(raw)
            if (normalized != null) {
                tokenManager.setBaseUrl(normalized)
                Toast.makeText(context, "Server diset ke ${tokenManager.getBaseUrl()}", Toast.LENGTH_SHORT).show()
                onSaved?.invoke()
            } else {
                Toast.makeText(context, "Masukkan URL atau IP server yang valid.", Toast.LENGTH_SHORT).show()
            }
        }
        .setNeutralButton("Reset Otomatis") { _, _ ->
            tokenManager.setBaseUrl("")
            Toast.makeText(context, "Menggunakan ${tokenManager.getBaseUrl()}", Toast.LENGTH_SHORT).show()
            onSaved?.invoke()
        }
        .setNegativeButton("Batal", null)
        .show()
}

fun bindUserAvatar(
    context: Context,
    scope: CoroutineScope,
    user: UserDto?,
    imageView: ImageView,
    initialView: TextView
) {
    val displayName = FormatUtils.resolveDisplayName(user?.name, user?.email)
    initialView.text = FormatUtils.avatarInitial(displayName)

    if (user == null) {
        imageView.visibility = View.GONE
        initialView.visibility = View.VISIBLE
        return
    }

    val tokenManager = context.amoApp.tokenManager
    val localPath = tokenManager.getLocalAvatarPath(user.id)
    val localFile = localPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0 }

    if (localFile != null) {
        val bmp = BitmapFactory.decodeFile(localFile.absolutePath)
        if (bmp != null) {
            imageView.setImageBitmap(bmp)
            imageView.visibility = View.VISIBLE
            initialView.visibility = View.GONE
            return
        }
    }

    val remoteUrl = tokenManager.getAvatarFullUrl(user.avatar)
    if (remoteUrl.isNullOrBlank()) {
        imageView.visibility = View.GONE
        initialView.visibility = View.VISIBLE
        return
    }

    imageView.visibility = View.GONE
    initialView.visibility = View.VISIBLE

    scope.launch {
        val downloaded = withContext(Dispatchers.IO) {
            try {
                val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 8000
                }
                if (conn.responseCode == 200) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        val cacheFile = saveLocalAvatarBytes(context, user.id, bytes)
                        tokenManager.saveLocalAvatarPath(user.id, cacheFile.absolutePath)
                    }
                    bmp
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
        if (downloaded != null) {
            imageView.setImageBitmap(downloaded)
            imageView.visibility = View.VISIBLE
            initialView.visibility = View.GONE
        }
    }
}

fun saveLocalAvatarBytes(context: Context, userId: Long, bytes: ByteArray): File {
    val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
    val outFile = File(dir, "avatar_$userId.jpg")
    FileOutputStream(outFile).use { it.write(bytes) }
    return outFile
}

fun compressAvatarUriToJpeg(context: Context, uri: Uri, maxDim: Int = 512): ByteArray? {
    return try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (targetW != original.width || targetH != original.height) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        if (scaled !== original) scaled.recycle()
        original.recycle()
        out.toByteArray()
    } catch (_: Exception) {
        null
    }
}
