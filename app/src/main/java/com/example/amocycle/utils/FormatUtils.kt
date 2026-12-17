package com.example.amocycle.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

object FormatUtils {

    private val idLocale = Locale.forLanguageTag("id-ID")
    private val decimalSymbols = DecimalFormatSymbols(idLocale).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }

    private val sha256HexRegex = Regex("^[0-9a-fA-F]{64}$")

    fun resolveDisplayName(name: String?, email: String?): String {
        val cleanName = name?.trim().orEmpty()
        if (cleanName.isNotEmpty() && !sha256HexRegex.matches(cleanName)) {
            return cleanName
        }

        val emailPrefix = email?.trim()?.substringBefore('@')?.trim().orEmpty()
        if (emailPrefix.isNotEmpty()) {
            val firstWord = emailPrefix
                .split('.', '_', '-', ' ')
                .firstOrNull { it.isNotBlank() }
                ?: emailPrefix
            return firstWord.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(idLocale) else ch.toString()
            }
        }

        return "Pemilik Tambak"
    }

    fun avatarInitial(displayName: String?): String {
        val ch = displayName?.trim()?.firstOrNull { it.isLetterOrDigit() }
        return ch?.uppercaseChar()?.toString() ?: "A"
    }

    fun statusLabel(status: String?): String = when (status?.lowercase(Locale.ROOT)) {
        "danger" -> "Bahaya"
        "warning" -> "Waspada"
        else -> "Aman"
    }

    fun treatmentStatusLabel(status: String?): String = when (status?.lowercase(Locale.ROOT)) {
        "menunggu" -> "Menunggu"
        "selesai" -> "Selesai"
        else -> "Diproses"
    }

    fun greetingByHour(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String = when (hour) {
        in 4..10 -> "Selamat Pagi,"
        in 11..14 -> "Selamat Siang,"
        in 15..17 -> "Selamat Sore,"
        else -> "Selamat Malam,"
    }

    fun formatNh3(value: Double?): String {
        if (value == null) return "- mg/L"
        val df = DecimalFormat("0.###", decimalSymbols).apply { minimumFractionDigits = 2 }
        return "${df.format(value)} mg/L"
    }

    fun formatDecimal(value: Double?, decimals: Int = 2): String {
        if (value == null) return "-"
        val pattern = if (decimals <= 0) "#,##0" else "0." + "0".repeat(decimals)
        return DecimalFormat(pattern, decimalSymbols).format(value)
    }

    fun formatThreshold(value: Double?): String {
        if (value == null) return "-"
        val df = DecimalFormat("0.##", decimalSymbols).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 4
        }
        return "${df.format(value)} mg/L"
    }

    fun formatArea(areaM2: Double): String {
        val df = DecimalFormat("#,##0.##", decimalSymbols)
        return "${df.format(areaM2)} m\u00B2"
    }

    fun formatSeedCount(seedCount: Int): String {
        val df = DecimalFormat("#,##0", decimalSymbols)
        return "${df.format(seedCount)} ekor"
    }

    fun formatStockingDensity(seedCount: Int, areaM2: Double): String {
        if (areaM2 <= 0.0) return "-"
        val density = (seedCount / areaM2).roundToInt()
        val df = DecimalFormat("#,##0", decimalSymbols)
        return "${df.format(density)} ekor/m\u00B2"
    }

    fun parseIsoDate(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (!pattern.contains("XXX")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                return sdf.parse(raw)
            } catch (_: Exception) {
                // Coba pola berikutnya
            }
        }
        return null
    }

    fun formatRelativeTime(raw: String?): String {
        val date = parseIsoDate(raw) ?: return "Belum ada pembacaan"
        val diffSec = max(0L, (System.currentTimeMillis() - date.time) / 1000L)
        return when {
            diffSec < 60 -> "Baru saja diperbarui"
            diffSec < 3600 -> "Diperbarui ${diffSec / 60} menit lalu"
            diffSec < 86400 -> "Diperbarui ${diffSec / 3600} jam lalu"
            else -> "Diperbarui ${diffSec / 86400} hari lalu"
        }
    }

    fun formatShortDate(raw: String?): String {
        val date = parseIsoDate(raw) ?: return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(date)
    }

    fun formatTimeHourMinute(raw: String?): String {
        val date = parseIsoDate(raw) ?: return "-"
        val sdf = SimpleDateFormat("HH:mm", idLocale)
        sdf.timeZone = TimeZone.getDefault()
        return "${sdf.format(date)} WIB"
    }

    fun formatDateTime(raw: String?): String {
        val date = parseIsoDate(raw) ?: return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
        sdf.timeZone = TimeZone.getDefault()
        return sdf.format(date)
    }
}
