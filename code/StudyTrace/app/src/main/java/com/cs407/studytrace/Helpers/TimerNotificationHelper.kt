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
import android.provider.Settings

/**
 * This is a notification helper that manages the notifications for our StudyFetch App
 */
class TimerNotificationHelper(private val context: Context) {
    // Create a notification helper
    private val notificationHelper = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /* Make a new companion object containing a unique channel id, channel name, channel description,
       and notification id. */
    companion object {
        const val CHANNEL_ID = "study_fetch_timer_channel_v3"

        const val CHANNEL_NAME = "Timer notification"

        const val CHANNEL_DESC = "Notification for how much time is left in the study session"

        /* CITE: Gemini told me to give the notification with a fixed notification id so that the notification
         * updates in one place */

        const val NOTIFICATION_ID = 1000
    }

    // Upon initialization, create the notification's channel
    init {
        createNotificationChannel()
    }

    /**
     * Function that creates the notification channel
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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

    /**
     * Displays the "timer started" notification banner on the screens
     */
    fun showNotification(currentTime: String) {
        // Create an intent so that when the user taps the notification, the app is reopened
        // CITE: Gemini gave me the following flags to include for our app
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        // When the user taps the banner, let the user enter the app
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
            // CITE: Gemini gave me this flag to allow the first notification after 3 seconds to pop up
            .setCategory(NotificationCompat.CATEGORY_ALARM)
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

    /**
     * When the timer is up, this method shows a notification banner
     */
    fun showTimerCompleteNotification() {
        // CITE: GEMINI suggested cancelling other ongoing notification jobs when this function is called
        cancelNotification()

        // Create an intent that allows the user to enter the app when notification is tapped
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        // Verify the intent, then pass to MainActivity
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
            // CITE: Gemini gave me this flag to allow the first notification after 3 seconds to pop up
            .setCategory(NotificationCompat.CATEGORY_ALARM)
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

    /**
     * Cancel a pending notification when the timer hits zero
     */
    fun cancelNotification() {
        notificationHelper.cancel(NOTIFICATION_ID)
    }

    /**
     * Determines whether notifications from other apps can be disabled during a study session
     */
    fun hasDndPermission(): Boolean {
        /* CITE: In order to allow notifications to be enabled/disabled in a running session,
         * Gemini suggested implementing the following method. */
        // Check if StudyTrace has permission to manipulate notifications
        return notificationHelper.isNotificationPolicyAccessGranted
    }

    /**
     * Executed when the user wants to access settings for Dnd permissions
     */
    fun getDndPermissions(): Intent {
        // CITE: Gemini gave me this line to know which action to return
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    }

    /**
     * The method accepts the permission to block out notifications from other apps
     */
    fun turnOnDnd() {
        //  If the permissions for do not disturb are granted, then let the method execute
        if (hasDndPermission()) {
            // CITE: Gemini gave me the following filter to silent ALL notifications
            notificationHelper.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
    }

    /**
     * This method unblocks notifications from other
     */
    fun turnOffDnd() {
        // If the permissions for do not disturb are granted, then let this method execute
        if (hasDndPermission()) {
            // CITE: Gemini provided the following filter to restore original notification configurations
            notificationHelper.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }
}
