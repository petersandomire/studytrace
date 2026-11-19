package com.cs407.studytrace.data

import android.content.Context
import android.content.SharedPreferences
import com.cs407.studytrace.Helpers.CanvasEventMapper
import com.cs407.studytrace.Helpers.IcsParser
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalenderEventDao
import com.cs407.studytrace.data.local.SessionDao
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
    fun feedUrl(userId: String): String? = pref.getString(KEY_URL + userId, null)
    fun lastSyncedAt(userId: String): Long = pref.getLong(KEY_SYNCED + userId, 0L)

    private fun canvasDoc(userId: String) = firestore.collection("users").document(userId).collection("private").document("canvas")
    fun observeEvents(userId: String): Flow<List<CalendarEventEntity>> =
        eventDao.getEvents(userId)

    fun obsereveSessions(userId: String): Flow<List<Session>> =
        sessionDao.getSessionsByUser(userId).map { row ->
            row.map { it.toSession() }
        }

    suspend fun connect(userId: String, url: String) {
        val safeUrl =
            CanvasFeed().normalizeUrl(url) ?: throw IllegalArgumentException("Invalid URL")
        sync(userId, safeUrl)
        pref.edit().putString(KEY_URL + userId, safeUrl).apply()
        canvasDoc(userId).set(mapOf("feedUrl" to safeUrl)).await()
    }

    suspend fun restoreFeedUrl(userId: String): String? {
        feedUrl(userId)?.let { return it }
        if (userId.isEmpty()) return null
        val url = canvasDoc(userId).get().await().getString("feedUrl") ?: return null
        pref.edit().putString(KEY_URL + userId, url).apply()
        return url
    }

    suspend fun sync(userId: String, url: String? = feedUrl(userId)): Int {
        if (url == null) return 0
        val now = System.currentTimeMillis()
        val rows = IcsParser().parser(CanvasFeed().download(url))
            .map { CanvasEventMapper.toEntity(it, userId, now) }
        eventDao.replaceWindow(userId, rows)
        pref.edit().putLong(KEY_SYNCED + userId, now).apply()
        return rows.size
    }

    suspend fun disconnect(userId: String) {
        pref.edit().remove(KEY_URL + userId).remove(KEY_SYNCED + userId).apply()
        eventDao.deleteEvents(userId)
        canvasDoc(userId).delete().await()
    }

    companion object {
        private const val KEY_URL = "feed_url_"
        private const val KEY_SYNCED = "last_synced_"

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
