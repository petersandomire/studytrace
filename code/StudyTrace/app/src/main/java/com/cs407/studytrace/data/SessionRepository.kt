package com.cs407.studytrace.data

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

class SessionRepository(
    private val sessionDao: SessionDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun getSessions(courseId: String): Flow<List<Session>> {
        refreshSessionsFromFirestore(courseId)
        return sessionDao.getSessionsByCourse(courseId).map { entities ->
            entities.map { it.toSession() }
        }
    }

    suspend fun saveSession(session: Session): Session {
        val sessionId = if (session.sessionId.isBlank()) {
            UUID.randomUUID().toString()
        } else {
            session.sessionId
        }
        val finalSession = session.copy(sessionId = sessionId)
        val entity = SessionEntity.fromSession(finalSession, isSynced = false)

        sessionDao.insertSession(entity)

        try {
            firestore.collection("Session")
                .document(sessionId)
                .set(finalSession)
                .await()
            sessionDao.markAsSynced(sessionId)
        } catch (_: Exception) {
        }

        return finalSession
    }

    suspend fun syncUnsyncedSessions() {
        val unsyncedList = sessionDao.getUnsyncedSessions()
        for (entity in unsyncedList) {
            val session = entity.toSession()
            try {
                firestore.collection("Session")
                    .document(session.sessionId)
                    .set(session)
                    .await()
                sessionDao.markAsSynced(session.sessionId)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun deleteSession(session: Session) {
        sessionDao.deleteSession(session.sessionId)
        try {
            firestore.collection("Session")
                .document(session.sessionId)
                .delete()
                .await()
        } catch (_: Exception) {
        }
    }

    private fun refreshSessionsFromFirestore(courseId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = firestore.collection("Session")
                    .whereEqualTo("courseId", courseId)
                    .get()
                    .await()

                val sessionsFromRemote = snapshot.documents.mapNotNull { it.toObject(Session::class.java) }
                val entities = sessionsFromRemote.map { SessionEntity.fromSession(it, isSynced = true) }
                sessionDao.insertSessions(entities)
            } catch (_: Exception) {
            }
        }
    }
}
