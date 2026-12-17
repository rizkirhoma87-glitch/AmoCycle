package com.example.amocycle.data.repository

import com.example.amocycle.data.local.TokenManager
import com.example.amocycle.data.model.AlertDto
import com.example.amocycle.data.model.AuthResponse
import com.example.amocycle.data.model.ConfirmAlertRequest
import com.example.amocycle.data.model.ConfirmAlertResponse
import com.example.amocycle.data.model.LaravelErrorBody
import com.example.amocycle.data.model.LoginRequest
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.model.PondRealtimeResponse
import com.example.amocycle.data.model.PondRequest
import com.example.amocycle.data.model.RegisterRequest
import com.example.amocycle.data.model.SensorReadingDto
import com.example.amocycle.data.model.TreatmentLogDto
import com.example.amocycle.data.model.UpdateProfileRequest
import com.example.amocycle.data.model.UpdateTreatmentStatusRequest
import com.example.amocycle.data.model.UserDto
import com.example.amocycle.data.remote.ApiClient
import com.example.amocycle.data.remote.ApiService
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val code: Int? = null,
        val isUnauthorized: Boolean = false
    ) : ApiResult<Nothing>()
}

class AmoCycleRepository(
    private val tokenManager: TokenManager,
    private val apiProvider: () -> ApiService
) {
    constructor(tokenManager: TokenManager, apiClient: ApiClient) : this(
        tokenManager,
        { apiClient.getService() }
    )

    private val gson = Gson()

    suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        val result = safeCall { apiProvider().login(LoginRequest(email.trim(), password)) }
        if (result is ApiResult.Success) {
            tokenManager.saveAuth(result.data.token, result.data.user)
        }
        return result
    }

    suspend fun register(name: String, email: String, phone: String?, password: String): ApiResult<AuthResponse> {
        val result = safeCall {
            apiProvider().register(
                RegisterRequest(
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone?.trim()?.takeIf { it.isNotEmpty() },
                    password = password
                )
            )
        }
        if (result is ApiResult.Success) {
            tokenManager.saveAuth(result.data.token, result.data.user)
        }
        return result
    }

    suspend fun fetchMe(): ApiResult<UserDto> {
        val result = safeCall { apiProvider().me() }
        if (result is ApiResult.Success) {
            tokenManager.saveUser(result.data)
        }
        return result
    }

    suspend fun updateProfile(name: String, email: String, phone: String?, password: String?): ApiResult<UserDto> {
        val result = safeCall {
            apiProvider().updateProfile(
                UpdateProfileRequest(
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone?.trim(),
                    password = password?.takeIf { it.isNotBlank() }
                )
            )
        }
        return when (result) {
            is ApiResult.Success -> {
                tokenManager.saveUser(result.data.user)
                ApiResult.Success(result.data.user)
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun uploadAvatar(jpegBytes: ByteArray, fileName: String = "avatar.jpg"): ApiResult<UserDto> {
        val body = jpegBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("avatar", fileName, body)
        return when (val result = safeCall { apiProvider().uploadAvatar(part) }) {
            is ApiResult.Success -> {
                tokenManager.saveUser(result.data.user)
                ApiResult.Success(result.data.user)
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun deleteAvatar(): ApiResult<UserDto> {
        return when (val result = safeCall { apiProvider().deleteAvatar() }) {
            is ApiResult.Success -> {
                tokenManager.saveUser(result.data.user)
                tokenManager.saveLocalAvatarPath(result.data.user.id, null)
                ApiResult.Success(result.data.user)
            }
            is ApiResult.Error -> result
        }
    }

    suspend fun logout(): ApiResult<String> {
        val result = safeCall { apiProvider().logout() }
        if (result is ApiResult.Success || (result is ApiResult.Error && result.isUnauthorized)) {
            tokenManager.clearAuth()
        }
        return when (result) {
            is ApiResult.Success -> ApiResult.Success(result.data.message)
            is ApiResult.Error -> result
        }
    }

    suspend fun getPonds(): ApiResult<List<PondDto>> = safeCall { apiProvider().getPonds() }

    suspend fun getPond(pondId: Long): ApiResult<PondDto> = safeCall { apiProvider().getPond(pondId) }

    suspend fun createPond(name: String, areaM2: Double, seedCount: Int): ApiResult<PondDto> =
        safeCall { apiProvider().createPond(PondRequest(name.trim(), areaM2, seedCount)) }

    suspend fun updatePond(pondId: Long, name: String, areaM2: Double, seedCount: Int): ApiResult<PondDto> =
        safeCall { apiProvider().updatePond(pondId, PondRequest(name.trim(), areaM2, seedCount)) }

    suspend fun deletePond(pondId: Long): ApiResult<String> {
        return when (val res = safeCall { apiProvider().deletePond(pondId) }) {
            is ApiResult.Success -> ApiResult.Success(res.data.message)
            is ApiResult.Error -> res
        }
    }

    suspend fun getPondRealtime(pondId: Long): ApiResult<PondRealtimeResponse> =
        safeCall { apiProvider().getPondRealtime(pondId) }

    suspend fun getPondHistory(pondId: Long): ApiResult<List<SensorReadingDto>> =
        safeCall { apiProvider().getPondHistory(pondId) }

    suspend fun getAlerts(): ApiResult<List<AlertDto>> = safeCall { apiProvider().getAlerts() }

    suspend fun confirmAlert(alertId: Long, volumeLiter: Double?): ApiResult<ConfirmAlertResponse> =
        safeCall { apiProvider().confirmAlert(alertId, ConfirmAlertRequest(volumeLiter)) }

    suspend fun getTreatmentLogs(): ApiResult<List<TreatmentLogDto>> =
        safeCall { apiProvider().getTreatmentLogs() }

    suspend fun updateTreatmentStatus(
        logId: Long,
        status: String,
        volumeLiter: Double? = null
    ): ApiResult<TreatmentLogDto> {
        return when (val res = safeCall {
            apiProvider().updateTreatmentStatus(logId, UpdateTreatmentStatusRequest(status, volumeLiter))
        }) {
            is ApiResult.Success -> ApiResult.Success(res.data.log)
            is ApiResult.Error -> res
        }
    }

    private suspend fun <T> safeCall(call: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Respons server kosong.", response.code())
                }
            } else {
                parseErrorResponse(response)
            }
        } catch (_: SocketTimeoutException) {
            ApiResult.Error("Koneksi ke server (${tokenManager.getBaseUrl()}) timeout. Pastikan Laravel dan tunnel aktif.")
        } catch (e: UnknownHostException) {
            ApiResult.Error("Alamat server tidak ditemukan (${tokenManager.getBaseUrl()}). Periksa koneksi internet atau URL tunnel.")
        } catch (e: IOException) {
            val detail = e.localizedMessage?.take(80) ?: e.javaClass.simpleName
            ApiResult.Error("Gagal terhubung ke ${tokenManager.getBaseUrl()} ($detail).")
        } catch (e: Exception) {
            ApiResult.Error("Terjadi kesalahan saat memproses data.")
        }
    }

    private fun <T> parseErrorResponse(response: Response<T>): ApiResult.Error {
        val code = response.code()
        val rawError = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }

        val parsed = if (!rawError.isNullOrBlank()) {
            try {
                gson.fromJson(rawError, LaravelErrorBody::class.java)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val validationMessage = parsed?.errors?.values?.flatten()?.firstOrNull()
        val serverMessage = validationMessage ?: parsed?.message

        val userMessage = when (code) {
            401 -> {
                if (serverMessage != null && !serverMessage.contains("Unauthenticated", ignoreCase = true)) {
                    serverMessage
                } else {
                    "Sesi Anda telah berakhir. Silakan login kembali."
                }
            }
            403 -> serverMessage ?: "Anda tidak memiliki izin untuk mengakses data ini."
            404 -> serverMessage ?: "Data yang diminta tidak ditemukan."
            422 -> translateValidationError(serverMessage)
            in 500..599 -> "Server sedang mengalami gangguan. Silakan coba lagi beberapa saat."
            else -> serverMessage ?: "Permintaan gagal (kode $code)."
        }

        return ApiResult.Error(
            message = userMessage,
            code = code,
            isUnauthorized = code == 401
        )
    }

    private fun translateValidationError(msg: String?): String {
        if (msg.isNullOrBlank()) return "Periksa kembali data yang Anda masukkan."
        return when {
            msg.contains("email has already been taken", ignoreCase = true) ->
                "Email sudah terdaftar. Gunakan email lain."
            msg.contains("valid email", ignoreCase = true) ->
                "Format email tidak valid."
            msg.contains("at least 6 characters", ignoreCase = true) ->
                "Password minimal 6 karakter."
            msg.contains("field is required", ignoreCase = true) ->
                "Semua kolom wajib harus diisi."
            else -> msg
        }
    }
}
