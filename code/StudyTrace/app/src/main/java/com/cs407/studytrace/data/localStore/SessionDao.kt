package com.cs407.studytrace.data.localStore

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow


@Dao
abstract class SessionDao {
    @Query("SELECT * FROM sessions WHERE courseId = :courseId AND deleted = 0 ORDER BY createdAt DESC")
    abstract fun getSessions(courseId: String): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId")
    abstract suspend fun getSessionById(sessionId: String): SessionEntity?

    @Upsert
    abstract suspend fun upsertSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE userId = :userId AND pendingSync =1")
    abstract suspend fun getPendingSessions(userId: String): List<SessionEntity>

    @Query("UPDATE sessions SET pendingSync = 0 WHERE sessionId = :sessionId AND updatedAt = :updatedAt")
    abstract suspend fun markSynced(sessionId: String, updatedAt: Long)

    @Transaction
    open suspend fun mergeFromServer(remote: SessionEntity){
        val local = getSessionById(remote.sessionId)
        if (local == null|| (!local.pendingSync && local != remote)){
            upsertSession(remote)
        }
    }
}
