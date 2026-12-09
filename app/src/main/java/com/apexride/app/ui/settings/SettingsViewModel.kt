package com.apexride.app.ui.settings

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexride.app.ApexRideApp
import com.apexride.app.data.database.ApexRideDatabase
import com.apexride.app.data.database.RideRepository
import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SettingsUiState(
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val calibration: CalibrationData = CalibrationData(),
    val totalRidesRecorded: Int = 0,
    val showDeleteAllConfirm: Boolean = false,
    val showResetCalibConfirm: Boolean = false,
    val esp32Status: Esp32ConnectionStatus = Esp32ConnectionStatus.DISCONNECTED,
    val esp32DeviceName: String? = null,
    val esp32ZeroOffset: Float = 0f,
    val esp32InvertAxis: Boolean = false,
    val pairedDevices: List<BluetoothDevice> = emptyList()
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ApexRideApp
    private val repository = RideRepository(ApexRideDatabase.getInstance(application).rideDao())
    private val preferenceManager = app.preferenceManager
    private val esp32BluetoothManager = app.esp32BluetoothManager

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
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

        viewModelScope.launch {
            preferenceManager.calibrationFlow.collect { calib ->
                _uiState.update { it.copy(calibration = calib) }
            }
        }

        viewModelScope.launch {
            repository.rideCount.collect { count ->
                _uiState.update { it.copy(totalRidesRecorded = count) }
            }
        }

        viewModelScope.launch {
            preferenceManager.esp32ZeroOffsetFlow.collect { offset ->
                esp32BluetoothManager.zeroOffsetDeg = offset.toDouble()
                _uiState.update { it.copy(esp32ZeroOffset = offset) }
            }
        }

        viewModelScope.launch {
            preferenceManager.esp32InvertAxisFlow.collect { invert ->
                esp32BluetoothManager.invertAxis = invert
                _uiState.update { it.copy(esp32InvertAxis = invert) }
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

        refreshPairedDevices()
    }

    fun refreshPairedDevices() {
        val devices = esp32BluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch {
            preferenceManager.setSpeedUnit(unit)
        }
    }

    fun onConnectEsp32(device: BluetoothDevice? = null) {
        viewModelScope.launch {
            device?.address?.let {
                preferenceManager.saveEsp32Address(it)
            }
            val savedAddress = preferenceManager.esp32AddressFlow.firstOrNull()
            esp32BluetoothManager.connectToEsp32(savedAddress)
        }
    }

    fun onDisconnectEsp32() {
        esp32BluetoothManager.disconnect()
    }

    fun onTareEsp32() {
        viewModelScope.launch {
            val newOffset = esp32BluetoothManager.tareZero()
            preferenceManager.saveEsp32ZeroOffset(newOffset.toFloat())
        }
    }

    fun onToggleInvertAxis() {
        viewModelScope.launch {
            val newInvert = !_uiState.value.esp32InvertAxis
            preferenceManager.setEsp32InvertAxis(newInvert)
        }
    }

    fun onRequestDeleteAll() {
        _uiState.update { it.copy(showDeleteAllConfirm = true) }
    }

    fun onDismissDeleteAll() {
        _uiState.update { it.copy(showDeleteAllConfirm = false) }
    }

    fun onConfirmDeleteAll() {
        viewModelScope.launch {
            repository.deleteAllRides()
            _uiState.update { it.copy(showDeleteAllConfirm = false) }
        }
    }

    fun onRequestResetCalib() {
        _uiState.update { it.copy(showResetCalibConfirm = true) }
    }

    fun onDismissResetCalib() {
        _uiState.update { it.copy(showResetCalibConfirm = false) }
    }

    fun onConfirmResetCalib() {
        viewModelScope.launch {
            preferenceManager.resetCalibration()
            _uiState.update { it.copy(showResetCalibConfirm = false) }
        }
    }
}
