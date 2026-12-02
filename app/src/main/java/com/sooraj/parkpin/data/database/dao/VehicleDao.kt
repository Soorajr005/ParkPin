package com.sooraj.parkpin.data.database.dao
import androidx.room.*
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY isDefault DESC, vehicleId DESC")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultVehicle(): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET isDefault = 0")
    suspend fun clearDefaultVehicles()

    @Query("UPDATE vehicles SET isDefault = 1 WHERE vehicleId = :vehicleId")
    suspend fun setDefaultById(vehicleId: Int)

    @Transaction
    suspend fun setAsDefault(vehicleId: Int) {
        clearDefaultVehicles()
        setDefaultById(vehicleId)
    }
}