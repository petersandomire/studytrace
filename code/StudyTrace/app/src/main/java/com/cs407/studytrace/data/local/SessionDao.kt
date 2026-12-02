package com.cs407.studytrace.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction

@Dao
abstract class SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertSession(session: SessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertSessions(sessions: List<SessionEntity>)

    // Filtered by user too, so another account's sessions on the same phone never show up under this course
    @Query("SELECT * FROM sessions WHERE userId = :userId AND courseId = :courseId AND deleted = 0 ORDER BY startedAtMillis DESC")
    abstract fun getSessionsByCourse(userId: String, courseId: String): Flow<List<SessionEntity>>

    // Used when a course is deleted: removes that course's sessions from the phone
    @Query("DELETE FROM sessions WHERE userId = :userId AND courseId = :courseId")
    abstract suspend fun deleteSessionsForCourse(userId: String, courseId: String)

    @Query("SELECT * FROM sessions WHERE courseId = :courseId ORDER BY startedAtMillis DESC")
    abstract suspend fun getSessionsByCourseOnce(courseId: String): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE isSynced = 0")
    abstract suspend fun getUnsyncedSessions(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE userId = :userId AND deleted = 0 ORDER BY startedAtMillis DESC")
    abstract fun getSessionsByUser(userId: String): Flow<List<SessionEntity>>

    @Query("UPDATE sessions SET isSynced = 1 WHERE sessionId = :sessionId")
    abstract  suspend fun markAsSynced(sessionId: String)

    @Query("DELETE FROM sessions WHERE sessionId = :sessionId")
    abstract suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM sessions WHERE sessionId = :sessionId")
    abstract suspend fun getSessionById(sessionId: String): SessionEntity?

    @Query("SELECT * FROM sessions WHERE userId = :userId AND isSynced = 0")
    abstract suspend fun getPendingSessions(userId: String): List<SessionEntity>

    /* CITE: Asked Gemini to see if the queries could be made more efficiently, Gemini provided
     * the following query that obtains sessions within a certain time window. */
    @Query("""
        SELECT * FROM sessions
        WHERE userId = :userId
        AND startedAtMillis >= :startMillis
        AND startedAtMillis < :endMillis
        AND deleted = 0
        ORDER BY startedAtMillis DESC
    """)
    abstract fun getSessionsByDateRange(userId: String, startMillis: Long, endMillis: Long): Flow<List<SessionEntity>>

    /* CITE: Asked Gemini to see if the queries could be made more efficiently, Gemini provided
     * the following query so that our Room Data Access Object can obtain the user's time when they
     * had their first session. */
    @Query("""
        SELECT MIN(startedAtMillis) FROM sessions
        WHERE userId = :userId AND deleted = 0
    """)
    abstract fun getEarliestSessionTimestamp(userId: String): Flow<Long?>

    @Query("UPDATE sessions SET isSynced = 1 WHERE sessionId = :sessionId AND updatedAt = :updatedAt")
    abstract suspend fun markSynced(sessionId: String, updatedAt: Long)

    @Transaction
    open suspend fun mergeFromServer(remote: SessionEntity) {
        val local = getSessionById(remote.sessionId)
        if (local == null || (local.isSynced && local != remote)) {
            insertSession(remote)
        }
    }
}
