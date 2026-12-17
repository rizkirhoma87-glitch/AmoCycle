package com.example.amocycle.data.remote

import com.example.amocycle.BuildConfig
import com.example.amocycle.data.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(private val tokenManager: TokenManager) {

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: ApiService? = null

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            // Jangan pernah mencatat token otorisasi di logcat
            redactHeader("Authorization")
            redactHeader("Cookie")
        }

        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .retryOnConnectionFailure(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun getService(): ApiService {
        val targetUrl = tokenManager.getBaseUrl()
        val existing = cachedService
        if (existing != null && cachedBaseUrl == targetUrl) {
            return existing
        }

        synchronized(this) {
            val recheck = cachedService
            if (recheck != null && cachedBaseUrl == targetUrl) {
                return recheck
            }
            val retrofit = Retrofit.Builder()
                .baseUrl(targetUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            val created = retrofit.create(ApiService::class.java)
            cachedBaseUrl = targetUrl
            cachedService = created
            return created
        }
    }
}
