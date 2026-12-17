package com.example.amocycle.data.model

import com.google.gson.annotations.SerializedName

data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String? = null,
    val avatar: String? = null,
    val role: String = "owner",
    @SerializedName("created_at") val createdAt: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String? = null,
    val password: String
)

data class UpdateProfileRequest(
    val name: String,
    val email: String,
    val phone: String? = null,
    val password: String? = null
)

data class AuthResponse(
    val token: String,
    val user: UserDto
)

data class ProfileUpdateResponse(
    val message: String,
    val user: UserDto
)

data class MessageResponse(
    val message: String
)

data class PondDto(
    val id: Long,
    @SerializedName("user_id") val userId: Long? = null,
    val name: String,
    @SerializedName("area_m2") val areaM2: Double,
    @SerializedName("seed_count") val seedCount: Int,
    val status: String = "normal",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("latest_reading") val latestReading: SensorReadingDto? = null,
    @SerializedName("nh3_warning_at") val nh3WarningAt: Double? = null,
    @SerializedName("nh3_danger_at") val nh3DangerAt: Double? = null
)

data class PondRequest(
    val name: String,
    @SerializedName("area_m2") val areaM2: Double,
    @SerializedName("seed_count") val seedCount: Int
)

data class SensorReadingDto(
    val id: Long,
    @SerializedName("pond_id") val pondId: Long,
    val tan: Double,
    val nh3: Double,
    val ph: Double,
    val temperature: Double,
    @SerializedName("recorded_at") val recordedAt: String? = null
)

data class PondSummaryRef(
    val id: Long,
    val name: String
)

data class AlertDto(
    val id: Long,
    @SerializedName("pond_id") val pondId: Long,
    @SerializedName("reading_id") val readingId: Long? = null,
    val level: String = "danger",
    val message: String,
    val status: String = "active",
    @SerializedName("resolved_at") val resolvedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    val pond: PondSummaryRef? = null
)

data class ThresholdDto(
    val id: Long? = null,
    val parameter: String,
    @SerializedName("warning_at") val warningAt: Double,
    @SerializedName("danger_at") val dangerAt: Double
)

data class PondRealtimeResponse(
    val pond: PondDto,
    val reading: SensorReadingDto? = null,
    @SerializedName("active_alert") val activeAlert: AlertDto? = null,
    val thresholds: Map<String, ThresholdDto> = emptyMap()
)

data class ConfirmAlertRequest(
    @SerializedName("volume_liter") val volumeLiter: Double? = null
)

data class TreatmentLogDto(
    val id: Long,
    @SerializedName("alert_id") val alertId: Long,
    @SerializedName("pond_id") val pondId: Long,
    @SerializedName("volume_liter") val volumeLiter: Double? = null,
    val status: String = "diproses",
    @SerializedName("confirmed_by") val confirmedBy: Long? = null,
    @SerializedName("confirmed_at") val confirmedAt: String? = null,
    val pond: PondSummaryRef? = null
)

data class ConfirmAlertResponse(
    val message: String,
    val alert: AlertDto,
    @SerializedName("treatment_log") val treatmentLog: TreatmentLogDto
)

data class UpdateTreatmentStatusRequest(
    val status: String,
    @SerializedName("volume_liter") val volumeLiter: Double? = null
)

data class UpdateTreatmentStatusResponse(
    val message: String,
    val log: TreatmentLogDto
)

data class DeviceTokenRequest(
    val token: String
)

data class LaravelErrorBody(
    val message: String? = null,
    val errors: Map<String, List<String>>? = null
)
