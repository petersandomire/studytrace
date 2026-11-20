package com.cs407.studytrace.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.cs407.studytrace.Helpers.ical.CanvasEventMapper
import com.cs407.studytrace.Helpers.ical.IcsParser
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalenderEventDao
import com.cs407.studytrace.data.local.SessionDao
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.data.remote.CanvasFeed
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CalenderRepository(
    private val eventDao: CalenderEventDao,
    private val sessionDao: SessionDao,
    private val pref : SharedPreferences,
    private val firestore: FirebaseFirestore
) {

    // Returns the saved Canvas feed link for this user, or null if they haven't connected.
    fun feedUrl(userId: String): String? = pref.getString(KEY_URL + userId, null)

    // Returns when this user's feed last synced successfully (0 if never).
    fun lastSyncedAt(userId: String): Long = pref.getLong(KEY_SYNCED + userId, 0L)

    // Points at users/{uid}/private/canvas, where the feed link is backed up.
    private fun canvasDoc(userId: String) = firestore.collection("users").document(userId).collection("private").document("canvas")

    // Streams this user's stored Canvas events.
    fun observeEvents(userId: String): Flow<List<CalendarEventEntity>> =
        eventDao.getEvents(userId)

    // Streams this user's study sessions so they can sit on the calendar next to deadlines.
    fun obsereveSessions(userId: String): Flow<List<Session>> =
        sessionDao.getSessionsByUser(userId).map { row ->
            row.map { it.toSession() }
        }

    // Validates the link, syncs once, and only then saves it locally and in Firestore.
    suspend fun connect(userId: String, url: String) {
        val safeUrl =
            CanvasFeed().normalizeUrl(url) ?: throw IllegalArgumentException("Invalid URL")
        sync(userId, safeUrl)
        pref.edit().putString(KEY_URL + userId, safeUrl).apply()
        canvasDoc(userId).set(mapOf("feedUrl" to safeUrl)).await()
    }

    // Gets the feed link from local prefs, or from Firestore on a new install, and caches it.
    suspend fun restoreFeedUrl(userId: String): String? {
        feedUrl(userId)?.let { return it }
        if (userId.isEmpty()) return null
        val url = canvasDoc(userId).get().await().getString("feedUrl") ?: return null
        pref.edit().putString(KEY_URL + userId, url).apply()
        return url
    }

    // Download → parse → map → save; returns how many events were stored.
    suspend fun sync(userId: String, url: String? = feedUrl(userId)): Int {
        if (url == null) return 0
        val now = System.currentTimeMillis()
        val rows = IcsParser().parser(CanvasFeed().download(url))
            .map { CanvasEventMapper.toEntity(it, userId, now) }
        eventDao.replaceWindow(userId, rows)
        pref.edit().putLong(KEY_SYNCED + userId, now).apply()
        return rows.size
    }

    // Forgets the feed everywhere: prefs, Room rows and the Firestore backup.
    suspend fun disconnect(userId: String) {
        pref.edit().remove(KEY_URL + userId).remove(KEY_SYNCED + userId).apply()
        eventDao.deleteEvents(userId)
        canvasDoc(userId).delete().await()
    }

    companion object {
        private const val KEY_URL = "feed_url_"
        private const val KEY_SYNCED = "last_synced_"

        // Builds the repository from the app database, the canvas_feed prefs and Firestore.
        fun create(context: Context): CalenderRepository {
            val db = AppDatabase.getDatabase(context)
            return CalenderRepository(
                db.calenderEventDao(),
                db.sessionDao(),
                context.getSharedPreferences("canvas_feed", Context.MODE_PRIVATE),
                FirebaseFirestore.getInstance()
            )
        }
    }

}
