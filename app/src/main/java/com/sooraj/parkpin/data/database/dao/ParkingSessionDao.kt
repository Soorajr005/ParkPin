package com.sooraj.parkpin.data.database.dao
import androidx.room.*
import com.sooraj.parkpin.data.database.entity.ParkingSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkingSessionDao {
    @Query("SELECT * FROM parking_sessions WHERE isActive = 1 ORDER BY startTime DESC LIMIT 1")
    fun getActiveSession(): Flow<ParkingSessionEntity?>

    @Query("SELECT * FROM parking_sessions WHERE isActive = 1 ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): ParkingSessionEntity?

    @Query("SELECT * FROM parking_sessions WHERE isActive = 0 ORDER BY endTime DESC")
    fun getCompletedSessions(): Flow<List<ParkingSessionEntity>>

    @Query("SELECT * FROM parking_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<ParkingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ParkingSessionEntity): Long

    @Query("UPDATE parking_sessions SET isActive = 0, endTime = :endTime WHERE sessionId = :sessionId")
    suspend fun markSessionRetrieved(sessionId: Int, endTime: Long)

    @Delete
    suspend fun deleteSession(session: ParkingSessionEntity)
}