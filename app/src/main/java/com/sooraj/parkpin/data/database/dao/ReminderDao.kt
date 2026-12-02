package com.sooraj.parkpin.data.database.dao
import androidx.room.*
import com.sooraj.parkpin.data.database.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE isCompleted = 0 ORDER BY reminderTime ASC LIMIT 1")
    fun getActiveReminder(): Flow<ReminderEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET isCompleted = 1 WHERE reminderId = :reminderId")
    suspend fun markReminderCompleted(reminderId: Int)

    @Query("DELETE FROM reminders WHERE sessionId = :sessionId")
    suspend fun deleteRemindersForSession(sessionId: Int)
}