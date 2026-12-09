package com.apexride.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexride.app.ApexRideApp
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.domain.models.TelemetryState
import com.apexride.app.domain.telemetry.LiveLeanState
import com.apexride.app.service.recording.RecordingService
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardUiState(
    val telemetry: TelemetryState = TelemetryState(),
    val liveLean: LiveLeanState = LiveLeanState(),
    val esp32Status: Esp32ConnectionStatus = Esp32ConnectionStatus.DISCONNECTED,
    val esp32DeviceName: String? = null,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val hasLocationPermission: Boolean = true,
    val hasBluetoothPermission: Boolean = true,
    val showEndConfirmDialog: Boolean = false
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ApexRideApp
    private val preferenceManager = app.preferenceManager
    private val liveLeanRepository = app.liveLeanRepository
    private val esp32BluetoothManager = app.esp32BluetoothManager

    private val _uiState = MutableStateFlow(
        DashboardUiState(liveLean = liveLeanRepository.leanState.value)
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var sensorAcquiredByViewModel = false

    init {
        viewModelScope.launch {
            RecordingService.telemetryFlow.collect { telemetry ->
                _uiState.update { it.copy(telemetry = telemetry) }
            }
        }

        // Always observe live lean telemetry independently of RecordingService!
        viewModelScope.launch {
            liveLeanRepository.leanState.collect { lean ->
                _uiState.update { it.copy(liveLean = lean) }
            }
        }

        viewModelScope.launch {
            esp32BluetoothManager.connectionStatus.collect { status ->
                _uiState.update { it.copy(esp32Status = status) }
            }
        }

        viewModelScope.launch {
            esp32BluetoothManager.connectedDeviceName.collect { name ->
                _uiState.update { it.copy(esp32DeviceName = name) }
            }
        }

        viewModelScope.launch {
            preferenceManager.speedUnitFlow.collect { unit ->
                _uiState.update { it.copy(speedUnit = unit) }
            }
        }

        viewModelScope.launch {
            preferenceManager.distanceUnitFlow.collect { unit ->
                _uiState.update { it.copy(distanceUnit = unit) }
            }
        }
    }

    fun onScreenVisible() {
        if (!sensorAcquiredByViewModel) {
            liveLeanRepository.acquire()
            sensorAcquiredByViewModel = true
        }
    }

    fun onScreenHidden() {
        if (sensorAcquiredByViewModel) {
            liveLeanRepository.release()
            sensorAcquiredByViewModel = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        onScreenHidden()
    }

    fun onStartRideClicked() {
        RecordingService.startService(getApplication())
    }

    fun onPauseRideClicked() {
        RecordingService.pauseService(getApplication())
    }

    fun onResumeRideClicked() {
        RecordingService.resumeService(getApplication())
    }

    fun onEndRideClicked() {
        _uiState.update { it.copy(showEndConfirmDialog = true) }
    }

    fun onConfirmEndRide() {
        _uiState.update { it.copy(showEndConfirmDialog = false) }
        RecordingService.stopService(getApplication())
    }

    fun onDismissEndRideDialog() {
        _uiState.update { it.copy(showEndConfirmDialog = false) }
    }

    fun setLocationPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun setBluetoothPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasBluetoothPermission = granted) }
    }

    fun onConnectEsp32Clicked() {
        viewModelScope.launch {
            val savedAddress = preferenceManager.esp32AddressFlow.firstOrNull()
            esp32BluetoothManager.connectToEsp32(savedAddress)
        }
    }

    fun onDisconnectEsp32Clicked() {
        esp32BluetoothManager.disconnect()
    }
}
