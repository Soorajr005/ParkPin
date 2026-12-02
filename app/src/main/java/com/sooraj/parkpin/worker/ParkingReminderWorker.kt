package com.sooraj.parkpin.worker
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.sooraj.parkpin.MainActivity
import com.sooraj.parkpin.ParkPinApplication
import com.sooraj.parkpin.R
import java.util.concurrent.TimeUnit

class ParkingReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getInt(KEY_REMINDER_ID, -1)
        val parkingName = inputData.getString(KEY_PARKING_NAME) ?: "your parked vehicle"
        val slotInfo = inputData.getString(KEY_SLOT_INFO).orEmpty()

        showNotification(parkingName, slotInfo)

        if (reminderId != -1) {
            val app = applicationContext as ParkPinApplication
            app.repository.completeReminder(reminderId)
        }
        return Result.success()
    }

    private fun showNotification(parkingName: String, slotInfo: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Parking Time Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts before your parking timer or meter expires"
        }
        manager.createNotificationChannel(channel)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            append("Your parking timer at $parkingName is ending soon.")
            if (slotInfo.isNotBlank()) append(" ($slotInfo)")
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ParkPin Reminder")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "parkpin_reminders"
        private const val NOTIFICATION_ID = 2026
        private const val UNIQUE_WORK_NAME = "active_parking_reminder"
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_PARKING_NAME = "parking_name"
        const val KEY_SLOT_INFO = "slot_info"

        fun schedule(
            context: Context,
            reminderId: Int,
            delayMinutes: Int,
            parkingName: String,
            slotInfo: String
        ) {
            val data = workDataOf(
                KEY_REMINDER_ID to reminderId,
                KEY_PARKING_NAME to parkingName,
                KEY_SLOT_INFO to slotInfo
            )
            val request = OneTimeWorkRequestBuilder<ParkingReminderWorker>()
                .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                .setInputData(data)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}