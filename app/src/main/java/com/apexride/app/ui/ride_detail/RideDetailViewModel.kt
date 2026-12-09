package com.apexride.app.ui.ride_detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexride.app.data.database.ApexRideDatabase
import com.apexride.app.data.database.RideRepository
import com.apexride.app.data.preferences.PreferenceManager
import com.apexride.app.domain.models.Ride
import com.apexride.app.domain.models.RideSample
import com.apexride.app.share.ShareHelper
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RideDetailUiState(
    val ride: Ride? = null,
    val samples: List<RideSample> = emptyList(),
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val showDeleteConfirm: Boolean = false,
    val showRenameDialog: Boolean = false,
    val isDeleted: Boolean = false
)

class RideDetailViewModel(
    application: Application,
    private val rideId: Long
) : AndroidViewModel(application) {

    private val repository = RideRepository(ApexRideDatabase.getInstance(application).rideDao())
    private val preferenceManager = PreferenceManager(application)

    private val _uiState = MutableStateFlow(RideDetailUiState())
    val uiState: StateFlow<RideDetailUiState> = _uiState.asStateFlow()

    init {
        loadRide()
        observePreferences()
    }

    private fun loadRide() {
        viewModelScope.launch {
            val ride = repository.getRideById(rideId)
            val samples = repository.getSamplesForRide(rideId)
            _uiState.update { it.copy(ride = ride, samples = samples) }
        }
    }

    private fun observePreferences() {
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

    fun onShareClicked() {
        val currentRide = _uiState.value.ride ?: return
        ShareHelper.shareRideSummary(
            context = getApplication(),
            ride = currentRide,
            speedUnit = _uiState.value.speedUnit,
            distanceUnit = _uiState.value.distanceUnit
        )
    }

    fun onRequestDelete() {
        _uiState.update { it.copy(showDeleteConfirm = true) }
    }

    fun onDismissDelete() {
        _uiState.update { it.copy(showDeleteConfirm = false) }
    }

    fun onConfirmDelete() {
        viewModelScope.launch {
            repository.deleteRide(rideId)
            _uiState.update { it.copy(showDeleteConfirm = false, isDeleted = true) }
        }
    }

    fun onRequestRename() {
        _uiState.update { it.copy(showRenameDialog = true) }
    }

    fun onDismissRename() {
        _uiState.update { it.copy(showRenameDialog = false) }
    }

    fun onConfirmRename(newName: String) {
        viewModelScope.launch {
            if (newName.isNotBlank()) {
                repository.renameRide(rideId, newName.trim())
                val updated = repository.getRideById(rideId)
                _uiState.update { it.copy(ride = updated, showRenameDialog = false) }
            }
        }
    }
}
