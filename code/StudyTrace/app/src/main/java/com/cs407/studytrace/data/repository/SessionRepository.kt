package com.cs407.studytrace.data.repository

import com.cs407.studytrace.data.local.SessionDao
import com.cs407.studytrace.data.local.SessionEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlinx.coroutines.withTimeout
import android.content.Context
import com.cs407.studytrace.data.Sync.SyncScheduler
import com.cs407.studytrace.data.model.Session
class SessionRepository(
    private val sessionDao: SessionDao,
    private val context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /** One user's sessions for one course. Also refreshes them from Firestore. */
    fun getSessions(courseId: String, userId: String): Flow<List<Session>> {
        refreshSessionsFromFirestore(courseId, userId)
        return sessionDao.getSessionsByCourse(userId, courseId).map { entities ->
            entities.map { it.toSession() }
        }
    }

    /** Every saved session for one user across all courses (used by Home and Profile). Also refreshes them from Firestore. */
    fun getUserSessions(userId: String): Flow<List<Session>> {
        refreshUserSessionsFromFirestore(userId)
        return sessionDao.getSessionsByUser(userId).map { entities ->
            entities.map { it.toSession() }
        }
    }

    /** Obtains sessions for one user within a specific date range (used by Weekly Recap) */
    fun getUserSessionsByDateRange(userId: String, startMillis: Long, endMillis: Long): Flow<List<Session>> {
        refreshUserSessionsFromFirestore(userId)
        return sessionDao.getSessionsByDateRange(userId, startMillis, endMillis).map { entities ->
            entities.map { it.toSession() }
        }
    }

    /** Obtains the earliest session timestamp for one user. */
    fun getEarliestSessionTimestamp(userId: String): Flow<Long?> {
        return sessionDao.getEarliestSessionTimestamp(userId)
    }

    suspend fun saveSession(session: Session): Session {
        val sessionId = if (session.sessionId.isBlank()) {
            UUID.randomUUID().toString()
        } else {
            session.sessionId
        }
        val finalSession = session.copy(sessionId = sessionId, lastUpdatedAt = System.currentTimeMillis() )
        val entity = SessionEntity.fromSession(finalSession, isSynced = false)

        sessionDao.insertSession(entity)

        try {
            withTimeout(5_000L) {
                firestore.collection("Session")
                    .document(sessionId)
                    .set(finalSession)
                    .await()
            }
            sessionDao.markAsSynced(sessionId)
        } catch (_: Exception) {
            SyncScheduler.syncNOW(context)
        }

        return finalSession
    }

    suspend fun syncUnsyncedSessions() {
        val unsyncedList = sessionDao.getUnsyncedSessions()
        for (entity in unsyncedList) {
            val session = entity.toSession()
            try {
                withTimeout(5_000L) {
                    firestore.collection("Session")
                        .document(session.sessionId)
                        .set(session)
                        .await()
                }
                sessionDao.markAsSynced(session.sessionId)
            } catch (_: Exception) {
                SyncScheduler.syncNOW(context)
            }
        }
    }

    suspend fun deleteSession(session: Session) {
        sessionDao.deleteSession(session.sessionId)
        try {
            withTimeout(5_000L) {
                firestore.collection("Session")
                    .document(session.sessionId)
                    .delete()
                    .await()
            }
        } catch (_: Exception) {
            val tombstone = session.copy(deleted = true, lastUpdatedAt = System.currentTimeMillis())
            sessionDao.insertSession(SessionEntity.fromSession(tombstone, isSynced = false))
            SyncScheduler.syncNOW(context)
        }
    }

    // Downloads this user's sessions in the background and merges them into Room
    private fun refreshUserSessionsFromFirestore(userId: String) {
        if (userId.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = firestore.collection("Session")
                    .whereEqualTo("userId", userId)
                    .get()
                    .await()

                // Room's flow then updates any screen showing these sessions
                snapshot.documents
                    .mapNotNull { it.toObject(Session::class.java) }
                    .forEach { sessionDao.mergeFromServer(SessionEntity.fromSession(it, isSynced = true)) }
            } catch (_: Exception) {
            }
        }
    }

    private fun refreshSessionsFromFirestore(courseId: String, userId: String) {
        if (userId.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = firestore.collection("Session")
                    .whereEqualTo("courseId", courseId)
                    .whereEqualTo("userId", userId)
                    .get()
                    .await()

                val sessionsFromRemote = snapshot.documents.mapNotNull { it.toObject(Session::class.java) }
                val entities = sessionsFromRemote.map { SessionEntity.fromSession(it, isSynced = true) }
                entities.forEach { sessionDao.mergeFromServer(it) }
            } catch (_: Exception) {
            }
        }
    }
}
