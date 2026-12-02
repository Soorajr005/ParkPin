package com.sooraj.parkpin.data.database.entity
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val vehicleId: Int = 0,
    val vehicleName: String,
    val vehicleNumber: String,
    val vehicleType: String, // "Car", "Bike", "Scooter"
    val vehicleColor: String,
    val isDefault: Boolean = false
)