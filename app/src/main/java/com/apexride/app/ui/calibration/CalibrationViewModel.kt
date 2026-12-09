package com.apexride.app.ui.calibration

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexride.app.ApexRideApp
import com.apexride.app.data.sensors.SensorAvailability
import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.MountingOrientation
import com.apexride.app.domain.telemetry.ImuSample
import com.apexride.app.domain.telemetry.LeanAngleCalculator
import com.apexride.app.domain.telemetry.LiveLeanState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class CalibrationStep {
    PARKED_CHECK,
    MOUNT_ORIENTATION,
    SAMPLING,
    SUCCESS,
    FAILED_UNSTABLE
}

data class CalibrationUiState(
    val currentStep: CalibrationStep = CalibrationStep.PARKED_CHECK,
    val sensorAvailability: SensorAvailability = SensorAvailability(false, false, false),
    val currentSample: ImuSample? = null,
    val liveLean: LiveLeanState = LiveLeanState(),
    val savedCalibration: CalibrationData = CalibrationData(),
    val selectedOrientation: MountingOrientation = MountingOrientation.AUTO,
    val invertLeanSign: Boolean = false,
    val sampleProgress: Float = 0f,
    val isSampling: Boolean = false,
    val errorMessage: String? = null
)

class CalibrationViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ApexRideApp
    private val preferenceManager = app.preferenceManager
    private val liveLeanRepository = app.liveLeanRepository
    private val calculator = LeanAngleCalculator()

    private val _uiState = MutableStateFlow(
        CalibrationUiState(
            sensorAvailability = liveLeanRepository.sensorAvailability,
            liveLean = liveLeanRepository.leanState.value
        )
    )
    val uiState: StateFlow<CalibrationUiState> = _uiState.asStateFlow()

    private var samplingJob: Job? = null
    private val collectedSamples = mutableListOf<ImuSample>()
    private var sensorAcquiredByViewModel = false

    init {
        viewModelScope.launch {
            preferenceManager.calibrationFlow.collect { calib ->
                _uiState.update {
                    it.copy(
                        savedCalibration = calib,
                        selectedOrientation = calib.mountingOrientation,
                        invertLeanSign = calib.invertLeanSign
                    )
                }
            }
        }

        viewModelScope.launch {
            liveLeanRepository.leanState.collect { lean ->
                _uiState.update { it.copy(liveLean = lean) }
            }
        }

        viewModelScope.launch {
            liveLeanRepository.imuSamples.collect { sample ->
                _uiState.update { it.copy(currentSample = sample) }
                if (_uiState.value.isSampling) {
                    synchronized(collectedSamples) {
                        collectedSamples.add(sample)
                    }
                }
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

    fun selectMountingOrientation(orientation: MountingOrientation) {
        viewModelScope.launch {
            preferenceManager.setMountingOrientation(orientation)
            _uiState.update { it.copy(selectedOrientation = orientation) }
        }
    }

    fun toggleInvertLeanSign() {
        viewModelScope.launch {
            val updated = !_uiState.value.invertLeanSign
            preferenceManager.setInvertLeanSign(updated)
            _uiState.update { it.copy(invertLeanSign = updated) }
        }
    }

    fun proceedToMountCheck() {
        _uiState.update { it.copy(currentStep = CalibrationStep.MOUNT_ORIENTATION) }
    }

    fun startCalibrationSampling() {
        synchronized(collectedSamples) {
            collectedSamples.clear()
        }
        _uiState.update {
            it.copy(
                currentStep = CalibrationStep.SAMPLING,
                isSampling = true,
                sampleProgress = 0f,
                errorMessage = null
            )
        }

        samplingJob?.cancel()
        samplingJob = viewModelScope.launch {
            for (i in 1..20) {
                delay(100L) // 2 seconds total sampling
                _uiState.update { it.copy(sampleProgress = i / 20f) }
            }
            evaluateSamples()
        }
    }

    private fun evaluateSamples() {
        _uiState.update { it.copy(isSampling = false) }
        val snapshot = synchronized(collectedSamples) { collectedSamples.toList() }

        when (val result = calculator.buildCalibration(
            samples = snapshot,
            mountingOrientation = _uiState.value.selectedOrientation,
            invertLeanSign = _uiState.value.invertLeanSign
        )) {
            is LeanAngleCalculator.CalibrationBuildResult.Failure -> {
                _uiState.update {
                    it.copy(
                        currentStep = CalibrationStep.FAILED_UNSTABLE,
                        errorMessage = result.reason
                    )
                }
            }
            is LeanAngleCalculator.CalibrationBuildResult.Success -> {
                viewModelScope.launch {
                    preferenceManager.saveCalibration(result.calibration)
                    _uiState.update {
                        it.copy(
                            currentStep = CalibrationStep.SUCCESS,
                            savedCalibration = result.calibration
                        )
                    }
                }
            }
        }
    }

    fun resetCalibration() {
        viewModelScope.launch {
            preferenceManager.resetCalibration()
            _uiState.update {
                it.copy(
                    currentStep = CalibrationStep.PARKED_CHECK,
                    savedCalibration = CalibrationData()
                )
            }
        }
    }

    fun recalibrate() {
        _uiState.update { it.copy(currentStep = CalibrationStep.PARKED_CHECK, errorMessage = null) }
    }

    fun retry() {
        _uiState.update { it.copy(currentStep = CalibrationStep.PARKED_CHECK, errorMessage = null) }
    }
}
