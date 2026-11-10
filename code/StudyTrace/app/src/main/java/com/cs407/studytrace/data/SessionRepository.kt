package com.cs407.studytrace.data

import android.content.Context
import com.cs407.studytrace.data.Sync.SyncScheduler
import com.cs407.studytrace.data.localStore.SessionDatabase
import com.cs407.studytrace.data.localStore.toSession
import com.cs407.studytrace.data.localStore.toSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SessionRepository(context: Context) {
    private val appContext = context.applicationContext
    private val sessionDao = SessionDatabase.getDatabase(appContext).sessionDao()

    private fun now() = System.currentTimeMillis()
    fun getSessions(courseId: String): Flow<List<Session>> = sessionDao.getSessions(courseId).map{rows ->rows.map {it.toSession()}}

    suspend fun addSession(courseId: String, userId: String, title: String, photoUrls: List<String>): Session {
        val time = now()
        val session = Session(
            sessionId = UUID.randomUUID().toString(),
            courseId = courseId,
            userId = userId,
            title = title,
            createdAt = time.toString(),
            photoUrls = photoUrls,
            lastUpdatedAt = time
        )
        sessionDao.upsertSession(session.toSessionEntity(pendingSync = true))
        SyncScheduler.syncNOW(appContext)
        return session
    }
    suspend fun deleteSession(session: Session){
        sessionDao.upsertSession(session.copy(deleted = true, lastUpdatedAt = now()).toSessionEntity(pendingSync = true))
        SyncScheduler.syncNOW(appContext)
    }
}