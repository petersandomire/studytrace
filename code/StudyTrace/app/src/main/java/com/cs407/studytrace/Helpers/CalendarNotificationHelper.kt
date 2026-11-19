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
import org.hamcrest.core.SubstringMatcher


class CalendarNotificationHelper(private val context: Context) {
    // Create a notification helper
    private val notificationHelper = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    /* Make a new companion object containing a unique channel id, channel name, channel description,
       and NOTIFICATION_ID */

    companion object {
        const val CHANNEL_ID = "study_trace_calendar_channel"

        const val CHANNEL_NAME = "Calendar notification"

        const val CHANNEL_DESC = "Notification for upcoming assignment due in 48 hours"
        const val NOTIFICATION_ID = 10000
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
            }
            // Register channel with system
            notificationHelper.createNotificationChannel(channel)
        }
    }

    fun showNotification(date: String, time: String, assignment: String, course: String,
        /* CITE: Gemini suggested NOT hardcoding a NOTIFICATION_ID because two assignments could be
         * due around the same time, so one notification could overwrite the other. Use hashcode. */
        notificationId: Int = (assignment + course).hashCode()
    ) {
        // Create an intent so that when the user taps the notification, the app is reopened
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
            .setContentTitle("Assignment Deadline Upcoming!")
            .setContentText("$assignment for $course is due on $date at $time")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        try {
            notificationHelper.notify(notificationId, notificationBuilder)
        } catch (e: SecurityException) {
            println(e.message)
        }
    }

    /* CITE: Gemini suggested implementing the following methods that cancel notifications for when
     * an assignment is completed or deleted. */

    fun cancelNotification(notificationId: Int) {
        notificationHelper.cancel(notificationId)
    }

    fun cancelNotifications() {
        notificationHelper.cancelAll()
    }
}
