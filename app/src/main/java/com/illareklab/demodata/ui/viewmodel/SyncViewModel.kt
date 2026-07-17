package com.illareklab.demodata.ui.viewmodel

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.illareklab.demodata.data.remote.RetrofitClient
import com.illareklab.demodata.data.remote.model.GeoEventRequest
import com.illareklab.demodata.data.remote.model.GeoEventResponse
import com.illareklab.demodata.data.repository.AudioRepository
import com.illareklab.demodata.data.repository.GpsRepository
import com.illareklab.demodata.data.repository.MediaRepository
import com.illareklab.demodata.data.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

data class SyncCounts(
    val gpsGoogle: Int = 0,
    val gpsSensors: Int = 0,
    val photos: Int = 0,
    val videos: Int = 0,
    val audios: Int = 0
) {
    val total: Int
        get() = gpsGoogle + gpsSensors + photos + videos + audios
}

class SyncViewModel(
    private val gpsRepository: GpsRepository,
    mediaRepository: MediaRepository,
    audioRepository: AudioRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val counts = combine(
        gpsRepository.googleCount,
        gpsRepository.sensorsCount,
        mediaRepository.photoCount,
        mediaRepository.videoCount,
        audioRepository.count
    ) { google, sensors, photos, videos, audios ->
        SyncCounts(
            gpsGoogle = google,
            gpsSensors = sensors,
            photos = photos,
            videos = videos,
            audios = audios
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SyncCounts()
    )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage = _syncMessage.asStateFlow()

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress = _syncProgress.asStateFlow()

    private val _cloudRecords =
        MutableStateFlow<List<GeoEventResponse>>(emptyList())

    val cloudRecords = _cloudRecords.asStateFlow()

    private val _isLoadingCloud = MutableStateFlow(false)
    val isLoadingCloud = _isLoadingCloud.asStateFlow()

    fun sync(
        onResult: (Boolean) -> Unit
    ) {
        if (_isSyncing.value) {
            return
        }

        viewModelScope.launch {
            _isSyncing.value = true
            _syncProgress.value = 0f
            _syncMessage.value = "Iniciando sincronización..."

            try {
                val googlePoints = gpsRepository.googlePoints.first()
                val sensorsPoints = gpsRepository.sensorsPoints.first()

                val userId = sessionManager.userId.first()
                val accessToken = sessionManager.accessToken.first()
                val projectSlug = sessionManager.projectSlug.first()

                if (userId.isNullOrBlank()) {
                    _syncMessage.value =
                        "Error: no se encontró el ID del usuario. Cierra sesión e inicia nuevamente."
                    onResult(false)
                    return@launch
                }

                if (accessToken.isNullOrBlank()) {
                    _syncMessage.value =
                        "Error: la sesión no contiene un token de acceso válido."
                    onResult(false)
                    return@launch
                }

                val validGooglePoints = googlePoints.filter { point ->
                    isValidCoordinate(
                        latitude = point.latitude,
                        longitude = point.longitude
                    )
                }

                val validSensorsPoints = sensorsPoints.filter { point ->
                    isValidCoordinate(
                        latitude = point.latitude,
                        longitude = point.longitude
                    )
                }

                val totalLocalRecords =
                    googlePoints.size + sensorsPoints.size

                val totalToSync =
                    validGooglePoints.size + validSensorsPoints.size

                val invalidRecords =
                    totalLocalRecords - totalToSync

                if (totalLocalRecords == 0) {
                    _syncMessage.value = "No hay datos GPS para sincronizar."
                    _syncProgress.value = 1f
                    onResult(true)
                    return@launch
                }

                if (totalToSync == 0) {
                    _syncMessage.value =
                        "Error: no hay puntos GPS con coordenadas válidas."
                    _syncProgress.value = 1f
                    onResult(false)
                    return@launch
                }

                val authorizationHeader = "Bearer $accessToken"
                val deviceId = sessionManager.getDeviceId()
                val deviceModel =
                    "${Build.MANUFACTURER} ${Build.MODEL}"

                val formatter = DateTimeFormatter.ISO_INSTANT

                var processedItems = 0
                var successCount = 0

                validGooglePoints.forEach { point ->
                    val request = GeoEventRequest(
                        userId = userId,
                        latitude = point.latitude!!,
                        longitude = point.longitude!!,
                        accuracy = point.accuracy?.toDouble(),
                        speed = point.speed?.toDouble(),
                        heading = point.bearing?.toDouble(),
                        eventType = "gps_google",
                        deviceId = deviceId,
                        appVersion = "1.0.0",
                        deviceModel = deviceModel,
                        recordedAt = formatter.format(
                            Instant.ofEpochMilli(point.timestamp)
                        )
                    )

                    try {
                        val response =
                            RetrofitClient.apiService.createGeoEventORM(
                                projectSlug = projectSlug,
                                token = authorizationHeader,
                                request = request
                            )

                        if (response.isSuccessful) {
                            successCount++
                        }
                    } catch (_: Exception) {
                        // Continúa con el siguiente punto.
                    } finally {
                        processedItems++
                        _syncProgress.value =
                            processedItems.toFloat() / totalToSync
                    }
                }

                validSensorsPoints.forEach { point ->
                    val request = GeoEventRequest(
                        userId = userId,
                        latitude = point.latitude!!,
                        longitude = point.longitude!!,
                        altitude = point.altitude,
                        eventType = "gps_sensors",
                        deviceId = deviceId,
                        appVersion = "1.0.0",
                        deviceModel = deviceModel,
                        recordedAt = formatter.format(
                            Instant.ofEpochMilli(point.timestamp)
                        )
                    )

                    try {
                        val response =
                            RetrofitClient.apiService.createGeoEventORM(
                                projectSlug = projectSlug,
                                token = authorizationHeader,
                                request = request
                            )

                        if (response.isSuccessful) {
                            successCount++
                        }
                    } catch (_: Exception) {
                        // Continúa con el siguiente punto.
                    } finally {
                        processedItems++
                        _syncProgress.value =
                            processedItems.toFloat() / totalToSync
                    }
                }

                val allRecordsSynchronized =
                    successCount == totalToSync &&
                            invalidRecords == 0

                when {
                    allRecordsSynchronized -> {
                        gpsRepository.clearAll()

                        _syncMessage.value =
                            "Sincronizados $successCount registros correctamente."

                        refreshCloudData()
                        onResult(true)
                    }

                    successCount > 0 -> {
                        _syncMessage.value =
                            "Sincronización parcial: $successCount de $totalToSync registros enviados. Los datos locales se conservaron."

                        onResult(false)
                    }

                    else -> {
                        _syncMessage.value =
                            "Error: el servidor no confirmó ningún registro."

                        onResult(false)
                    }
                }
            } catch (e: Exception) {
                _syncMessage.value =
                    "Error: ${e.localizedMessage ?: "falló la sincronización"}"

                onResult(false)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun refreshCloudData() {
        viewModelScope.launch {
            if (_isLoadingCloud.value) {
                return@launch
            }

            _isLoadingCloud.value = true

            try {
                val userId = sessionManager.userId.first()
                val accessToken = sessionManager.accessToken.first()
                val projectSlug = sessionManager.projectSlug.first()

                if (userId.isNullOrBlank()) {
                    _cloudRecords.value = emptyList()
                    return@launch
                }

                val authorizationHeader = accessToken
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "Bearer $it" }

                val response =
                    RetrofitClient.apiService.listGeoEventsORM(
                        projectSlug = projectSlug,
                        token = authorizationHeader,
                        userId = userId,
                        limit = 10,
                        offset = 0
                    )

                if (response.isSuccessful) {
                    _cloudRecords.value =
                        response.body() ?: emptyList()
                } else {
                    _cloudRecords.value = emptyList()
                }
            } catch (_: Exception) {
                _cloudRecords.value = emptyList()
            } finally {
                _isLoadingCloud.value = false
            }
        }
    }

    private fun isValidCoordinate(
        latitude: Double?,
        longitude: Double?
    ): Boolean {
        if (latitude == null || longitude == null) {
            return false
        }

        if (latitude !in -90.0..90.0) {
            return false
        }

        if (longitude !in -180.0..180.0) {
            return false
        }

        return !(latitude == 0.0 && longitude == 0.0)
    }

    class Factory(
        private val gpsRepository: GpsRepository,
        private val mediaRepository: MediaRepository,
        private val audioRepository: AudioRepository,
        private val sessionManager: SessionManager
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            return SyncViewModel(
                gpsRepository = gpsRepository,
                mediaRepository = mediaRepository,
                audioRepository = audioRepository,
                sessionManager = sessionManager
            ) as T
        }
    }
}