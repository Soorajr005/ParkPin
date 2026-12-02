package com.sooraj.parkpin.data.database.entity
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val reminderId: Int = 0,
    val sessionId: Int,
    val reminderTime: Long,
    val isCompleted: Boolean = false
)