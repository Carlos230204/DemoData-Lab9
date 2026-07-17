package com.illareklab.demodata.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.illareklab.demodata.data.remote.NetworkConstants
import com.illareklab.demodata.data.remote.RetrofitClient
import com.illareklab.demodata.data.remote.model.ErrorResponse
import com.illareklab.demodata.data.remote.model.GoogleLoginRequest
import com.illareklab.demodata.data.remote.model.LoginRequest
import com.illareklab.demodata.data.remote.model.RefreshTokenRequest
import com.illareklab.demodata.data.remote.model.RegisterRequest
import com.illareklab.demodata.data.session.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

class SessionViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    init {
        RetrofitClient.initialize(sessionManager)
    }

    private val errorJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    val isLoggedIn = sessionManager.isLoggedIn.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val username = sessionManager.currentUsername.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val userId = sessionManager.userId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val isDarkMode = sessionManager.isDarkMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val projectSlug = sessionManager.projectSlug.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NetworkConstants.DEFAULT_PROJECT_SLUG
    )

    fun login(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val slug = currentProjectSlug()

                val response = RetrofitClient.apiService.login(
                    projectSlug = slug,
                    request = LoginRequest(
                        email = email.trim(),
                        password = password,
                        deviceId = sessionManager.getDeviceId()
                    )
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!

                    val currentUser = resolveCurrentUser(
                        projectSlug = slug,
                        accessToken = body.accessToken
                    )

                    sessionManager.login(
                        username = currentUser?.email ?: email.trim(),
                        access = body.accessToken,
                        refresh = body.refreshToken,
                        userId = currentUser?.userId?.let {
                            toStableUuid(
                                projectSlug = slug,
                                rawUserId = it
                            )
                        }
                    )

                    onResult(true, null)
                } else {
                    val errorMessage = parseServerError(
                        response.errorBody()?.string()
                    ) ?: "Credenciales incorrectas. Revisa tu email y contraseña."

                    onResult(false, errorMessage)
                }
            } catch (e: Exception) {
                onResult(
                    false,
                    "No se pudo conectar con el servidor. Verifica tu conexión e intenta nuevamente."
                )
            }
        }
    }

    fun register(
        email: String,
        password: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.register(
                    projectSlug = currentProjectSlug(),
                    request = RegisterRequest(
                        email = email.trim(),
                        password = password
                    )
                )

                onResult(response.isSuccessful)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    private suspend fun currentProjectSlug(): String {
        return sessionManager.projectSlug.firstOrNull()
            ?: NetworkConstants.DEFAULT_PROJECT_SLUG
    }

    fun setProjectSlug(slug: String) {
        viewModelScope.launch {
            sessionManager.setProjectSlug(slug)
        }
    }

    fun loginWithGoogle(
        googleToken: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val slug = currentProjectSlug()

                val response = RetrofitClient.apiService.loginWithGoogle(
                    projectSlug = slug,
                    request = GoogleLoginRequest(
                        token = googleToken,
                        deviceId = sessionManager.getDeviceId()
                    )
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!

                    val currentUser = resolveCurrentUser(
                        projectSlug = slug,
                        accessToken = body.accessToken
                    )

                    sessionManager.login(
                        username = currentUser?.email ?: "Google User",
                        access = body.accessToken,
                        refresh = body.refreshToken,
                        userId = currentUser?.userId?.let {
                            toStableUuid(
                                projectSlug = slug,
                                rawUserId = it
                            )
                        }
                    )

                    onResult(true)
                } else {
                    onResult(false)
                }
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    private suspend fun resolveCurrentUser(
        projectSlug: String,
        accessToken: String
    ) = try {
        val response = RetrofitClient.apiService.me(
            projectSlug = projectSlug,
            token = "Bearer $accessToken"
        )

        if (response.isSuccessful) {
            response.body()?.user
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

    private fun toStableUuid(
        projectSlug: String,
        rawUserId: String
    ): String {
        val cleanUserId = rawUserId.trim()

        return runCatching {
            UUID.fromString(cleanUserId).toString()
        }.getOrElse {
            UUID.nameUUIDFromBytes(
                "$projectSlug:user:$cleanUserId".toByteArray()
            ).toString()
        }
    }

    fun refreshSession(
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val currentRefresh = sessionManager.refreshToken.firstOrNull()

                if (currentRefresh != null) {
                    val response = RetrofitClient.refreshApiService.refreshToken(
                        projectSlug = currentProjectSlug(),
                        request = RefreshTokenRequest(
                            refreshToken = currentRefresh,
                            deviceId = sessionManager.getDeviceId()
                        )
                    )

                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!

                        sessionManager.updateTokens(
                            access = body.accessToken,
                            refresh = body.refreshToken
                        )

                        onResult(true)
                        return@launch
                    }
                }

                onResult(false)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setDarkMode(enabled)
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
        }
    }

    private fun parseServerError(
        body: String?
    ): String? {
        if (body.isNullOrBlank()) {
            return null
        }

        return try {
            val parsed = errorJson.decodeFromString<ErrorResponse>(body)

            parsed.message
                ?: parsed.detail
                ?: parsed.error
                ?: body
        } catch (e: Exception) {
            body
        }
    }

    class Factory(
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SessionViewModel(sessionManager) as T
        }
    }
}