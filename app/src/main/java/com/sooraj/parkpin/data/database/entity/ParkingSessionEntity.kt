package com.sooraj.parkpin.data.database.entity
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "parking_sessions",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vehicleId"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["vehicleId"])]
)
data class ParkingSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Int = 0,
    val vehicleId: Int?,
    val vehicleSnapshot: String,
    val latitude: Double,
    val longitude: Double,
    val parkingName: String,
    val floor: String,
    val slotNumber: String,
    val notes: String,
    val startTime: Long,
    val endTime: Long? = null,
    val isActive: Boolean = true
)