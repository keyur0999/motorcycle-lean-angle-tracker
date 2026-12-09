package com.apexride.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexride.app.data.database.ApexRideDatabase
import com.apexride.app.data.database.RideRepository
import com.apexride.app.data.preferences.PreferenceManager
import com.apexride.app.domain.models.Ride
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HistoryUiState(
    val rides: List<Ride> = emptyList(),
    val totalCount: Int = 0,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val isLoading: Boolean = true
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RideRepository(ApexRideDatabase.getInstance(application).rideDao())
    private val preferenceManager = PreferenceManager(application)

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.allRides.collect { list ->
                _uiState.update {
                    it.copy(
                        rides = list,
                        totalCount = list.size,
                        isLoading = false
                    )
                }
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

    fun deleteRide(id: Long) {
        viewModelScope.launch {
            repository.deleteRide(id)
        }
    }
}
