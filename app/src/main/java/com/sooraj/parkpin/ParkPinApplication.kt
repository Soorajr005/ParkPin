package com.sooraj.parkpin

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.sooraj.parkpin.data.database.ParkPinDatabase
import com.sooraj.parkpin.data.repository.ParkPinRepository

class ParkPinApplication : Application() {
    val database by lazy { ParkPinDatabase.getDatabase(this) }
    val repository by lazy {
        ParkPinRepository(
            database.vehicleDao(),
            database.parkingSessionDao(),
            database.reminderDao()
        )
    }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
    }
}