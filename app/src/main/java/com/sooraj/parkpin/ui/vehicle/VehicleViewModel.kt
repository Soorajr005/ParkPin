package com.sooraj.parkpin.ui.vehicle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import com.sooraj.parkpin.data.repository.ParkPinRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VehicleViewModel(private val repository: ParkPinRepository) : ViewModel() {

    val vehicles: StateFlow<List<VehicleEntity>> = repository.allVehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveVehicle(
        id: Int = 0,
        name: String,
        number: String,
        type: String,
        color: String,
        isDefault: Boolean
    ) {
        if (name.isBlank() || number.isBlank()) return
        viewModelScope.launch {
            val makeDefault = isDefault || vehicles.value.isEmpty()
            repository.saveVehicle(
                VehicleEntity(
                    vehicleId = id,
                    vehicleName = name.trim(),
                    vehicleNumber = number.trim().uppercase(),
                    vehicleType = type,
                    vehicleColor = color.trim().ifBlank { "Standard" },
                    isDefault = makeDefault
                )
            )
        }
    }

    fun setDefault(vehicleId: Int) {
        viewModelScope.launch { repository.setDefaultVehicle(vehicleId) }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch { repository.deleteVehicle(vehicle) }
    }

    companion object {
        fun provideFactory(repository: ParkPinRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return VehicleViewModel(repository) as T
                }
            }
    }
}