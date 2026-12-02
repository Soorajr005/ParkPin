package com.sooraj.parkpin.data.repository
import com.sooraj.parkpin.data.database.dao.*
import com.sooraj.parkpin.data.database.entity.*
import kotlinx.coroutines.flow.Flow

class ParkPinRepository(
    private val vehicleDao: VehicleDao,
    private val sessionDao: ParkingSessionDao,
    private val reminderDao: ReminderDao
) {
    val allVehicles: Flow<List<VehicleEntity>> = vehicleDao.getAllVehicles()

    suspend fun saveVehicle(vehicle: VehicleEntity) {
        val insertedId = vehicleDao.insertVehicle(vehicle).toInt()
        if (vehicle.isDefault) {
            vehicleDao.setAsDefault(if (vehicle.vehicleId != 0) vehicle.vehicleId else insertedId)
        }
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) = vehicleDao.deleteVehicle(vehicle)
    suspend fun setDefaultVehicle(vehicleId: Int) = vehicleDao.setAsDefault(vehicleId)
    suspend fun getDefaultVehicle(): VehicleEntity? = vehicleDao.getDefaultVehicle()

    val activeSession: Flow<ParkingSessionEntity?> = sessionDao.getActiveSession()
    val completedSessions: Flow<List<ParkingSessionEntity>> = sessionDao.getCompletedSessions()
    val allSessions: Flow<List<ParkingSessionEntity>> = sessionDao.getAllSessions()

    suspend fun getActiveSessionOnce(): ParkingSessionEntity? = sessionDao.getActiveSessionOnce()

    suspend fun startParkingSession(session: ParkingSessionEntity): Long {
        sessionDao.getActiveSessionOnce()?.let { current ->
            sessionDao.markSessionRetrieved(current.sessionId, System.currentTimeMillis())
        }
        return sessionDao.insertSession(session)
    }

    suspend fun markSessionRetrieved(sessionId: Int) {
        sessionDao.markSessionRetrieved(sessionId, System.currentTimeMillis())
        reminderDao.deleteRemindersForSession(sessionId)
    }

    suspend fun deleteSession(session: ParkingSessionEntity) = sessionDao.deleteSession(session)

    val activeReminder: Flow<ReminderEntity?> = reminderDao.getActiveReminder()
    suspend fun saveReminder(reminder: ReminderEntity): Long = reminderDao.insertReminder(reminder)
    suspend fun completeReminder(reminderId: Int) = reminderDao.markReminderCompleted(reminderId)
}