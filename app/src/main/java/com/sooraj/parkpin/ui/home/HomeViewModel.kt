package com.sooraj.parkpin.ui.home
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sooraj.parkpin.data.database.entity.ParkingSessionEntity
import com.sooraj.parkpin.data.database.entity.ReminderEntity
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import com.sooraj.parkpin.data.repository.ParkPinRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val activeSession: ParkingSessionEntity? = null,
    val vehicles: List<VehicleEntity> = emptyList(),
    val completedSessions: List<ParkingSessionEntity> = emptyList(),
    val activeReminder: ReminderEntity? = null
) {
    val totalSavedSpots: Int get() = completedSessions.size + (if (activeSession != null) 1 else 0)

    val averageStayFormatted: String
        get() {
            val finished = completedSessions.filter { it.endTime != null }
            if (finished.isEmpty()) return "0m"
            val avgMillis = finished.map { (it.endTime!! - it.startTime).coerceAtLeast(0L) }.average().toLong()
            val totalMins = avgMillis / 60_000
            val hours = totalMins / 60
            val mins = totalMins % 60
            return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
        }
}

class HomeViewModel(private val repository: ParkPinRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.activeSession,
        repository.allVehicles,
        repository.completedSessions,
        repository.activeReminder
    ) { active, vehicles, completed, reminder ->
        HomeUiState(
            activeSession = active,
            vehicles = vehicles,
            completedSessions = completed,
            activeReminder = reminder
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun markActiveSessionRetrieved() {
        val session = uiState.value.activeSession ?: return
        viewModelScope.launch {
            repository.markSessionRetrieved(session.sessionId)
        }
    }

    companion object {
        fun provideFactory(repository: ParkPinRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository) as T
                }
            }
    }
}