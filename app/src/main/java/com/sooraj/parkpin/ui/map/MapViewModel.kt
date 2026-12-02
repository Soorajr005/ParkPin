package com.sooraj.parkpin.ui.map

import android.content.Context
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sooraj.parkpin.data.database.entity.ParkingSessionEntity
import com.sooraj.parkpin.data.database.entity.ReminderEntity
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import com.sooraj.parkpin.data.repository.ParkPinRepository
import com.sooraj.parkpin.location.LocationHelper
import com.sooraj.parkpin.worker.ParkingReminderWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MapUiState(
    val currentLocation: Location? = null,
    val detectedPlaceName: String? = null,
    val activeSession: ParkingSessionEntity? = null,
    val vehicles: List<VehicleEntity> = emptyList(),
    val isFetchingLocation: Boolean = false,
    val errorMessage: String? = null
) {
    val distanceToVehicleText: String?
        get() {
            val current = currentLocation ?: return null
            val parked = activeSession ?: return null
            val meters = LocationHelper.calculateDistanceMeters(
                current.latitude,
                current.longitude,
                parked.latitude,
                parked.longitude
            )
            return LocationHelper.formatDistance(meters)
        }
}

class MapViewModel(
    private val repository: ParkPinRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _currentLocation = MutableStateFlow<Location?>(null)
    private val _detectedPlaceName = MutableStateFlow<String?>(null)
    private val _isFetching = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MapUiState> = combine(
        _currentLocation,
        _detectedPlaceName,
        repository.activeSession,
        repository.allVehicles,
        _isFetching
    ) { loc, placeName, active, vehicles, fetching ->
        MapUiState(
            currentLocation = loc,
            detectedPlaceName = placeName,
            activeSession = active,
            vehicles = vehicles,
            isFetchingLocation = fetching,
            errorMessage = _errorMessage.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MapUiState())

    fun refreshCurrentLocation() {
        viewModelScope.launch {
            _isFetching.value = true
            _errorMessage.value = null
            val loc = locationHelper.getCurrentLocation()
            if (loc != null) {
                _currentLocation.value = loc
                _detectedPlaceName.value = locationHelper.getPlaceName(loc.latitude, loc.longitude)
            } else {
                _errorMessage.value = "Unable to get GPS fix. Make sure Location is enabled."
            }
            _isFetching.value = false
        }
    }

    fun saveParkingSpot(
        context: Context,
        vehicle: VehicleEntity?,
        parkingName: String,
        floor: String,
        slotNumber: String,
        notes: String,
        reminderMinutes: Int?
    ) {
        val loc = _currentLocation.value ?: return
        viewModelScope.launch {
            val snapshot = if (vehicle != null) {
                "${vehicle.vehicleName} · ${vehicle.vehicleNumber}"
            } else {
                "My Vehicle"
            }
            val resolvedName = parkingName.trim()
                .ifBlank { _detectedPlaceName.value ?: "Pinned Location" }

            val sessionId = repository.startParkingSession(
                ParkingSessionEntity(
                    vehicleId = vehicle?.vehicleId,
                    vehicleSnapshot = snapshot,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    parkingName = resolvedName,
                    floor = floor.trim(),
                    slotNumber = slotNumber.trim(),
                    notes = notes.trim(),
                    startTime = System.currentTimeMillis(),
                    isActive = true
                )
            ).toInt()

            if (reminderMinutes != null && reminderMinutes > 0) {
                val triggerAt = System.currentTimeMillis() + reminderMinutes * 60_000L
                val reminderId = repository.saveReminder(
                    ReminderEntity(
                        sessionId = sessionId,
                        reminderTime = triggerAt,
                        isCompleted = false
                    )
                ).toInt()

                val slotInfo = listOfNotNull(
                    floor.trim().takeIf { it.isNotBlank() }?.let { "Floor $it" },
                    slotNumber.trim().takeIf { it.isNotBlank() }?.let { "Slot $it" }
                ).joinToString(", ")

                ParkingReminderWorker.schedule(
                    context = context,
                    reminderId = reminderId,
                    delayMinutes = reminderMinutes,
                    parkingName = resolvedName,
                    slotInfo = slotInfo
                )
            } else {
                ParkingReminderWorker.cancel(context)
            }
        }
    }

    fun markRetrieved(context: Context) {
        val active = uiState.value.activeSession ?: return
        viewModelScope.launch {
            repository.markSessionRetrieved(active.sessionId)
            ParkingReminderWorker.cancel(context)
        }
    }

    companion object {
        fun provideFactory(
            repository: ParkPinRepository,
            locationHelper: LocationHelper
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MapViewModel(repository, locationHelper) as T
            }
        }
    }
}