package com.example.amocycle.data.remote

import com.example.amocycle.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("Accept", "application/json")
        if (original.url.host.contains("ngrok", ignoreCase = true)) {
            builder.header("ngrok-skip-browser-warning", "true")
        }

        val token = tokenManager.getToken()
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
