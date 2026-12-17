package com.example.amocycle.data.remote

import com.example.amocycle.data.model.AlertDto
import com.example.amocycle.data.model.AuthResponse
import com.example.amocycle.data.model.ConfirmAlertRequest
import com.example.amocycle.data.model.ConfirmAlertResponse
import com.example.amocycle.data.model.DeviceTokenRequest
import com.example.amocycle.data.model.LoginRequest
import com.example.amocycle.data.model.MessageResponse
import com.example.amocycle.data.model.PondDto
import com.example.amocycle.data.model.PondRealtimeResponse
import com.example.amocycle.data.model.PondRequest
import com.example.amocycle.data.model.ProfileUpdateResponse
import com.example.amocycle.data.model.RegisterRequest
import com.example.amocycle.data.model.SensorReadingDto
import com.example.amocycle.data.model.TreatmentLogDto
import com.example.amocycle.data.model.UpdateProfileRequest
import com.example.amocycle.data.model.UpdateTreatmentStatusRequest
import com.example.amocycle.data.model.UpdateTreatmentStatusResponse
import com.example.amocycle.data.model.UserDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

interface ApiService {

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("logout")
    suspend fun logout(): Response<MessageResponse>

    @GET("me")
    suspend fun me(): Response<UserDto>

    @PUT("profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ProfileUpdateResponse>

    @Multipart
    @POST("profile/avatar")
    suspend fun uploadAvatar(@Part avatar: MultipartBody.Part): Response<ProfileUpdateResponse>

    @DELETE("profile/avatar")
    suspend fun deleteAvatar(): Response<ProfileUpdateResponse>

    @GET("ponds")
    suspend fun getPonds(): Response<List<PondDto>>

    @POST("ponds")
    suspend fun createPond(@Body request: PondRequest): Response<PondDto>

    @GET("ponds/{pond}")
    suspend fun getPond(@Path("pond") pondId: Long): Response<PondDto>

    @PUT("ponds/{pond}")
    suspend fun updatePond(@Path("pond") pondId: Long, @Body request: PondRequest): Response<PondDto>

    @DELETE("ponds/{pond}")
    suspend fun deletePond(@Path("pond") pondId: Long): Response<MessageResponse>

    @GET("ponds/{pond}/realtime")
    suspend fun getPondRealtime(@Path("pond") pondId: Long): Response<PondRealtimeResponse>

    @GET("ponds/{pond}/history")
    suspend fun getPondHistory(@Path("pond") pondId: Long): Response<List<SensorReadingDto>>

    @GET("alerts")
    suspend fun getAlerts(): Response<List<AlertDto>>

    @POST("alerts/{alert}/confirm")
    suspend fun confirmAlert(
        @Path("alert") alertId: Long,
        @Body request: ConfirmAlertRequest
    ): Response<ConfirmAlertResponse>

    @GET("treatment-logs")
    suspend fun getTreatmentLogs(): Response<List<TreatmentLogDto>>

    @PUT("treatment-logs/{log}/status")
    suspend fun updateTreatmentStatus(
        @Path("log") logId: Long,
        @Body request: UpdateTreatmentStatusRequest
    ): Response<UpdateTreatmentStatusResponse>

    @POST("device-token")
    suspend fun saveDeviceToken(@Body request: DeviceTokenRequest): Response<MessageResponse>
}
