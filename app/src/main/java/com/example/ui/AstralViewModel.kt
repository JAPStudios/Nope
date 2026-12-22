package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AstralCalculator
import com.example.data.DriveFileItem
import com.example.data.GoogleArchivesRepository
import com.example.data.LocationCoordinate
import com.example.data.LocationPresets
import com.example.data.PickerSessionResponse
import com.example.data.SyncedDocument
import com.example.data.SyncedPhotoItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.TimeZone

data class ArchiveSyncState(
    val accessTokenInMemory: String? = null,
    val isLoading: Boolean = false,
    val isFetchingPicker: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val syncedDocument: SyncedDocument? = null,
    val driveFiles: List<DriveFileItem> = emptyList(),
    val activePickerSession: PickerSessionResponse? = null,
    val selectedPhotos: List<SyncedPhotoItem> = emptyList()
) {
    val isConnected: Boolean get() = !accessTokenInMemory.isNullOrBlank()
}

data class ChronometerUiState(
    val currentCoordinate: LocationCoordinate = LocationPresets.DEFAULT_FALLBACK,
    val currentMillis: Long = System.currentTimeMillis(),
    val milestones: AstralCalculator.SolarMilestones = AstralCalculator.computeMilestones(
        latitude = LocationPresets.DEFAULT_FALLBACK.latitude,
        longitude = LocationPresets.DEFAULT_FALLBACK.longitude,
        timestampMillis = System.currentTimeMillis(),
        timeZone = TimeZone.getTimeZone(LocationPresets.DEFAULT_FALLBACK.timeZoneId)
    ),
    val nextSunriseMillis: Long = System.currentTimeMillis() + AstralCalculator.FULL_SOLAR_DAY_MILLIS,
    val astralTime: AstralCalculator.AstralTime = AstralCalculator.computeAstralTime(
        currentTimeMillis = System.currentTimeMillis(),
        nanoOffset = System.nanoTime(),
        milestones = AstralCalculator.computeMilestones(
            latitude = LocationPresets.DEFAULT_FALLBACK.latitude,
            longitude = LocationPresets.DEFAULT_FALLBACK.longitude,
            timestampMillis = System.currentTimeMillis(),
            timeZone = TimeZone.getTimeZone(LocationPresets.DEFAULT_FALLBACK.timeZoneId)
        ),
        timeZone = TimeZone.getTimeZone(LocationPresets.DEFAULT_FALLBACK.timeZoneId)
    ),
    val solarPosition: AstralCalculator.SolarPosition = AstralCalculator.computeSolarPosition(
        latitude = LocationPresets.DEFAULT_FALLBACK.latitude,
        longitude = LocationPresets.DEFAULT_FALLBACK.longitude,
        timestampMillis = System.currentTimeMillis()
    ),
    val subSecondMetrics: AstralCalculator.SubSecondMetrics = AstralCalculator.computeSubSecondMetrics(
        astralTime = AstralCalculator.computeAstralTime(
            currentTimeMillis = System.currentTimeMillis(),
            nanoOffset = System.nanoTime(),
            milestones = AstralCalculator.computeMilestones(
                latitude = LocationPresets.DEFAULT_FALLBACK.latitude,
                longitude = LocationPresets.DEFAULT_FALLBACK.longitude,
                timestampMillis = System.currentTimeMillis(),
                timeZone = TimeZone.getTimeZone(LocationPresets.DEFAULT_FALLBACK.timeZoneId)
            )
        ),
        elapsedSeconds = 0.0,
        nanoOffset = System.nanoTime()
    ),
    val isPrecisionExpanded: Boolean = false,
    val isHorizonDialogOpen: Boolean = false,
    val isArchivesSheetOpen: Boolean = false,
    val locationNotice: String? = null,
    val archiveState: ArchiveSyncState = ArchiveSyncState()
)

class AstralViewModel(
    private val archivesRepository: GoogleArchivesRepository = GoogleArchivesRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChronometerUiState())
    val uiState: StateFlow<ChronometerUiState> = _uiState.asStateFlow()

    init {
        startChronometerLoop()
    }

    private fun startChronometerLoop() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val nanos = System.nanoTime()
                val loc = _uiState.value.currentCoordinate
                val tz = TimeZone.getTimeZone(loc.timeZoneId)

                val todayMilestones = AstralCalculator.computeMilestones(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timestampMillis = now,
                    timeZone = tz
                )
                val tomorrowMilestones = AstralCalculator.computeMilestones(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timestampMillis = now + AstralCalculator.FULL_SOLAR_DAY_MILLIS,
                    timeZone = tz
                )
                val yesterdayMilestones = AstralCalculator.computeMilestones(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timestampMillis = now - AstralCalculator.FULL_SOLAR_DAY_MILLIS,
                    timeZone = tz
                )

                val activeMilestones = if (now < todayMilestones.sunriseStartMillis) {
                    yesterdayMilestones
                } else {
                    todayMilestones
                }
                val nextSunrise = if (now < todayMilestones.sunriseStartMillis) {
                    todayMilestones.sunriseStartMillis
                } else {
                    tomorrowMilestones.sunriseStartMillis
                }

                val astralTime = AstralCalculator.computeAstralTime(
                    currentTimeMillis = now,
                    nanoOffset = nanos,
                    milestones = activeMilestones,
                    nextSunriseMillis = nextSunrise,
                    timeZone = tz
                )
                val solarPos = AstralCalculator.computeSolarPosition(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timestampMillis = now
                )
                val subSecond = AstralCalculator.computeSubSecondMetrics(
                    astralTime = astralTime,
                    elapsedSeconds = astralTime.totalSecondsFromSunrise,
                    nanoOffset = nanos
                )

                _uiState.update { state ->
                    state.copy(
                        currentMillis = now,
                        milestones = activeMilestones,
                        nextSunriseMillis = nextSunrise,
                        astralTime = astralTime,
                        solarPosition = solarPos,
                        subSecondMetrics = subSecond
                    )
                }

                delay(33L)
            }
        }
    }

    fun selectCoordinate(coordinate: LocationCoordinate) {
        _uiState.update {
            it.copy(
                currentCoordinate = coordinate,
                isHorizonDialogOpen = false,
                locationNotice = null
            )
        }
    }

    fun applyCustomCoordinates(latitude: Double, longitude: Double, label: String) {
        val cleanLat = latitude.coerceIn(-89.9, 89.9)
        val cleanLon = longitude.coerceIn(-180.0, 180.0)
        val coord = LocationCoordinate(
            name = label.ifBlank { "Custom Horizon" },
            region = "Manual Coordinates",
            latitude = cleanLat,
            longitude = cleanLon,
            timeZoneId = TimeZone.getDefault().id,
            isDeviceGps = false
        )
        selectCoordinate(coord)
    }

    fun setGpsCoordinate(latitude: Double, longitude: Double) {
        val coord = LocationCoordinate(
            name = "Live Horizon",
            region = "Device GPS",
            latitude = latitude,
            longitude = longitude,
            timeZoneId = TimeZone.getDefault().id,
            isDeviceGps = true
        )
        _uiState.update {
            it.copy(
                currentCoordinate = coord,
                locationNotice = "Synchronized with live GPS horizon.",
                isHorizonDialogOpen = false
            )
        }
    }

    fun setLocationNotice(message: String?) {
        _uiState.update { it.copy(locationNotice = message) }
    }

    fun togglePrecisionExpanded() {
        _uiState.update { it.copy(isPrecisionExpanded = !it.isPrecisionExpanded) }
    }

    fun setHorizonDialogOpen(open: Boolean) {
        _uiState.update { it.copy(isHorizonDialogOpen = open) }
    }

    fun setArchivesSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isArchivesSheetOpen = open) }
    }

    // --- Google OAuth & Workspace / Photos Picker Actions ---

    fun onOAuthTokenReceived(accessToken: String) {
        _uiState.update {
            it.copy(
                archiveState = it.archiveState.copy(
                    accessTokenInMemory = accessToken,
                    errorMessage = null,
                    statusMessage = "Google Account authorized. Fetching linked archives..."
                )
            )
        }
        refreshArchives()
    }

    fun onOAuthError(message: String) {
        _uiState.update {
            it.copy(
                archiveState = it.archiveState.copy(
                    isLoading = false,
                    isFetchingPicker = false,
                    errorMessage = message,
                    statusMessage = null
                )
            )
        }
    }

    fun disconnectGoogleAccount() {
        _uiState.update {
            it.copy(
                archiveState = ArchiveSyncState(
                    statusMessage = "Disconnected. In-memory access token cleared."
                )
            )
        }
    }

    fun refreshArchives() {
        val token = _uiState.value.archiveState.accessTokenInMemory ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    archiveState = it.archiveState.copy(
                        isLoading = true,
                        errorMessage = null,
                        statusMessage = "Syncing Google Doc and Drive folder..."
                    )
                )
            }

            val docResult = archivesRepository.fetchSpecDocument(token)
            val driveResult = archivesRepository.fetchDriveFolder(token)

            val errors = buildList {
                docResult.exceptionOrNull()?.message?.let { add(it) }
                driveResult.exceptionOrNull()?.message?.let { add(it) }
            }

            _uiState.update { state ->
                state.copy(
                    archiveState = state.archiveState.copy(
                        isLoading = false,
                        syncedDocument = docResult.getOrNull() ?: state.archiveState.syncedDocument,
                        driveFiles = driveResult.getOrNull() ?: state.archiveState.driveFiles,
                        errorMessage = errors.takeIf { it.isNotEmpty() }?.joinToString("\n"),
                        statusMessage = if (errors.isEmpty()) "Archive synchronized." else null
                    )
                )
            }
        }
    }

    fun startPhotosPickerSession(onPickerUriReady: (String) -> Unit) {
        val token = _uiState.value.archiveState.accessTokenInMemory ?: run {
            onOAuthError("Connect a Google Account first to launch the Photos Picker.")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    archiveState = it.archiveState.copy(
                        isFetchingPicker = true,
                        errorMessage = null,
                        statusMessage = "Creating Google Photos Picker session..."
                    )
                )
            }
            val result = archivesRepository.createPhotosPickerSession(token)
            result.onSuccess { session ->
                _uiState.update {
                    it.copy(
                        archiveState = it.archiveState.copy(
                            isFetchingPicker = false,
                            activePickerSession = session,
                            statusMessage = "Picker opened. Confirm photos, then tap Load Selected Photos."
                        )
                    )
                }
                onPickerUriReady(session.pickerUri)
            }.onFailure { err ->
                onOAuthError(err.message ?: "Unable to start Google Photos Picker session.")
            }
        }
    }

    fun loadSelectedPhotosFromSession() {
        val state = _uiState.value.archiveState
        val token = state.accessTokenInMemory ?: return
        val sessionId = state.activePickerSession?.id ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    archiveState = it.archiveState.copy(
                        isFetchingPicker = true,
                        errorMessage = null,
                        statusMessage = "Loading selected media items..."
                    )
                )
            }
            val result = archivesRepository.fetchSelectedPhotos(token, sessionId)
            result.onSuccess { photos ->
                _uiState.update {
                    it.copy(
                        archiveState = it.archiveState.copy(
                            isFetchingPicker = false,
                            selectedPhotos = photos,
                            activePickerSession = null,
                            statusMessage = if (photos.isEmpty()) {
                                "No photos were selected in the picker."
                            } else {
                                "Loaded ${photos.size} selected photo${if (photos.size == 1) "" else "s"}."
                            }
                        )
                    )
                }
            }.onFailure { err ->
                onOAuthError(err.message ?: "Unable to fetch selected photos.")
            }
        }
    }
}
