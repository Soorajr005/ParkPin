package com.sooraj.parkpin.data.database
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.sooraj.parkpin.data.database.dao.*
import com.sooraj.parkpin.data.database.entity.*

@Database(
    entities = [VehicleEntity::class, ParkingSessionEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ParkPinDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun parkingSessionDao(): ParkingSessionDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: ParkPinDatabase? = null

        fun getDatabase(context: Context): ParkPinDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ParkPinDatabase::class.java,
                    "parkpin_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}