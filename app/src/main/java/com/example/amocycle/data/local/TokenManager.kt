package com.example.amocycle.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.amocycle.BuildConfig
import com.example.amocycle.data.model.UserDto
import com.google.gson.Gson
import java.io.File

class TokenManager(private val context: Context) {

    private val appContext: Context = context.applicationContext
    private val gson = Gson()

    @Volatile
    private var prefs: SharedPreferences = createPrefsWithSafety(appContext)

    private fun createPrefsWithSafety(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            clearCorruptedEncryptedPrefs(context)
            context.getSharedPreferences(PREFS_NAME_FALLBACK, Context.MODE_PRIVATE)
        }
    }

    private fun clearCorruptedEncryptedPrefs(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                context.deleteSharedPreferences(PREFS_NAME)
            } else {
                val file = File(context.filesDir.parent, "shared_prefs/$PREFS_NAME.xml")
                if (file.exists()) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    private inline fun <T> safePrefsAccess(block: (SharedPreferences) -> T, default: T): T {
        return try {
            block(prefs)
        } catch (_: Exception) {
            // Bila EncryptedSharedPreferences bermasalah pada Keystore (AEADBadTagException / SecurityException), fallback aman
            clearCorruptedEncryptedPrefs(appContext)
            prefs = appContext.getSharedPreferences(PREFS_NAME_FALLBACK, Context.MODE_PRIVATE)
            try {
                block(prefs)
            } catch (_: Exception) {
                default
            }
        }
    }

    fun saveAuth(token: String, user: UserDto) {
        safePrefsAccess({
            it.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USER, gson.toJson(user))
                .apply()
        }, Unit)
    }

    fun saveUser(user: UserDto) {
        safePrefsAccess({
            it.edit().putString(KEY_USER, gson.toJson(user)).apply()
        }, Unit)
    }

    fun getToken(): String? = safePrefsAccess({ it.getString(KEY_TOKEN, null) }, null)

    fun getUser(): UserDto? {
        val raw = safePrefsAccess({ it.getString(KEY_USER, null) }, null) ?: return null
        return try {
            gson.fromJson(raw, UserDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun clearAuth() {
        safePrefsAccess({
            it.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER)
                .remove(KEY_LOCAL_AVATAR)
                .apply()
        }, Unit)
    }

    fun saveLocalAvatarPath(userId: Long, path: String?) {
        val key = "${KEY_LOCAL_AVATAR}_$userId"
        safePrefsAccess({
            if (path.isNullOrBlank()) {
                it.edit().remove(key).apply()
            } else {
                it.edit().putString(key, path).apply()
            }
        }, Unit)
    }

    fun getLocalAvatarPath(userId: Long): String? {
        return safePrefsAccess({ it.getString("${KEY_LOCAL_AVATAR}_$userId", null) }, null)
    }

    fun getAvatarFullUrl(avatarPath: String?): String? {
        val clean = avatarPath?.trim()?.trimStart('/') ?: return null
        if (clean.isEmpty()) return null
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        val base = getBaseUrl()
        val root = if (base.endsWith("api/")) base.removeSuffix("api/") else base
        return root + clean
    }

    fun isOnboardingDone(): Boolean = safePrefsAccess({ it.getBoolean(KEY_ONBOARDING_DONE, false) }, false)

    fun setOnboardingDone(done: Boolean) {
        safePrefsAccess({ it.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply() }, Unit)
    }

    fun getDefaultBaseUrl(): String {
        return if (isEmulator()) BuildConfig.BASE_URL else BuildConfig.LAN_BASE_URL
    }

    fun getBaseUrl(): String {
        val lastBuiltLan = safePrefsAccess({ it.getString(KEY_BUILT_LAN_URL, null) }, null)
        if (lastBuiltLan != BuildConfig.LAN_BASE_URL) {
            safePrefsAccess({
                it.edit()
                    .putString(KEY_BUILT_LAN_URL, BuildConfig.LAN_BASE_URL)
                    .remove(KEY_BASE_URL)
                    .apply()
            }, Unit)
        }
        val saved = safePrefsAccess({ it.getString(KEY_BASE_URL, null) }, null)?.let { normalizeBaseUrl(it) }
        val url = saved ?: getDefaultBaseUrl()
        return if (url.endsWith("/")) url else "$url/"
    }

    private fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT
        val model = Build.MODEL
        val product = Build.PRODUCT
        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            model.contains("google_sdk") ||
            model.contains("Emulator") ||
            model.contains("Android SDK built for") ||
            product.contains("sdk_gphone") ||
            product.contains("emulator")
    }

    fun setBaseUrl(rawUrl: String): String {
        val normalized = normalizeBaseUrl(rawUrl)
        if (normalized == null) {
            safePrefsAccess({ it.edit().remove(KEY_BASE_URL).apply() }, Unit)
            return getBaseUrl()
        }
        safePrefsAccess({
            it.edit()
                .putString(KEY_BUILT_LAN_URL, BuildConfig.LAN_BASE_URL)
                .putString(KEY_BASE_URL, normalized)
                .apply()
        }, Unit)
        return normalized
    }

    companion object {
        private const val PREFS_NAME = "amocycle_secure_prefs"
        private const val PREFS_NAME_FALLBACK = "amocycle_prefs_fallback"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER = "auth_user"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_BASE_URL = "custom_base_url"
        private const val KEY_BUILT_LAN_URL = "built_lan_url"
        private const val KEY_LOCAL_AVATAR = "local_avatar_path"

        fun normalizeBaseUrl(rawUrl: String): String? {
            var cleaned = rawUrl.trim()
                .replace("\r", "")
                .replace("\n", "")
                .replace(" ", "")
            if (cleaned.isEmpty()) return null

            if (!cleaned.startsWith("http://", ignoreCase = true) &&
                !cleaned.startsWith("https://", ignoreCase = true)
            ) {
                val isIpOrLocal = cleaned.startsWith("localhost", ignoreCase = true) ||
                    cleaned.firstOrNull()?.isDigit() == true
                cleaned = if (isIpOrLocal) "http://$cleaned" else "https://$cleaned"
            }

            if (cleaned.startsWith("http://", ignoreCase = true) &&
                (cleaned.contains(".trycloudflare.com", ignoreCase = true) ||
                    cleaned.contains(".ngrok", ignoreCase = true))
            ) {
                cleaned = "https://" + cleaned.substring(7)
            }

            cleaned = cleaned.trimEnd('/')
            for (suffix in listOf("/up", "/login", "/register", "/admin/dashboard", "/admin/masuk", "/admin")) {
                if (cleaned.endsWith(suffix, ignoreCase = true)) {
                    cleaned = cleaned.substring(0, cleaned.length - suffix.length)
                    break
                }
            }

            return if (cleaned.endsWith("/api", ignoreCase = true)) {
                "$cleaned/"
            } else {
                "$cleaned/api/"
            }
        }
    }
}
