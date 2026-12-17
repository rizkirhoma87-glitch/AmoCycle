package com.example.amocycle

import android.app.Application
import com.example.amocycle.data.local.TokenManager
import com.example.amocycle.data.remote.ApiClient
import com.example.amocycle.data.repository.AmoCycleRepository

class AmoCycleApp : Application() {
    lateinit var tokenManager: TokenManager
        private set

    lateinit var apiClient: ApiClient
        private set

    lateinit var repository: AmoCycleRepository
        private set

    override fun onCreate() {
        super.onCreate()
        tokenManager = TokenManager(this)
        apiClient = ApiClient(tokenManager)
        repository = AmoCycleRepository(tokenManager, apiClient)
    }
}
