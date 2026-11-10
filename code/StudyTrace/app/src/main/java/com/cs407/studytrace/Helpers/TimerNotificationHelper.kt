package com.cs407.studytrace.Helpers
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import com.cs407.studytrace.MainActivity
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cs407.studytrace.R

/**
 * This is a notification helper that manages the notifications for our StudyFetch App
 */
class TimerNotificationHelper(private val context: Context) {
    // Create a notification helper
    private val notificationHelper = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /* Make a new companion object containing a unique channel id, channel name, channel description,
       and notification id. */
    companion object {
        const val CHANNEL_ID = "study_fetch_timer_channel_v2"

        const val CHANNEL_NAME = "Timer notification"

        const val CHANNEL_DESC = "Notification for how much time is left in the study session"

        /* CITE: Gemini told me to give the notification with a fixed notification id so that the notification
         * updates in one place */

        const val NOTIFICATION_ID = 1000
    }

    init {
        createNotificationChannel()
    }

    // Create a notificationChannel
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Question for group: Do we want importance to be high or low here?
            // High has annoying sound every time notification time
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
            }
            // Register channel with system
            notificationHelper.createNotificationChannel(channel)
        }
    }

    fun showNotification(currentTime: String) {
        // Create an intent so that when the user taps the notification, the app is reopened
        // CITE: Gemini gave me the following flags to include for our app
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build the notification that will appear on the screen
        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Study Session Time Active")
            .setContentText("Study Time Remaining: $currentTime")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            // CITE: Gemini gave me this flag to allow notifications to pop up in background
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        try {
            notificationHelper.notify(NOTIFICATION_ID, notificationBuilder)
        } catch (e: SecurityException) {
            println(e.message)
        }
    }

    fun showTimerCompleteNotification() {
        // CITE: GEMINI suggested cancelling other ongoing notification jobs when this function is called
        cancelNotification()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            // CITE: Gemini suggested incrementing the notification id by 1 (if others are running)
            NOTIFICATION_ID + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build the notification that will appear on the screen
        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Study Session Time is Up!")
            .setContentText("Session Complete!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            // CITE: Gemini gave me this flag to allow notifications to pop up in background
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        try {
            notificationHelper.notify(NOTIFICATION_ID + 1, notificationBuilder)
        } catch (e: SecurityException) {
            println(e.message)
        }
    }

    /* CITE: Gemini suggested adding a function that cancels the notification when
             the timer hits 0 */
    fun cancelNotification() {
        notificationHelper.cancel(NOTIFICATION_ID)
    }
}