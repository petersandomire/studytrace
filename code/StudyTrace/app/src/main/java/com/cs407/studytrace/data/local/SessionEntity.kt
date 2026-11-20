package com.cs407.studytrace.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.cs407.studytrace.data.model.Session

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey
    val sessionId: String,
    val courseId: String,
    val userId: String,
    val title: String,
    val durationSeconds: Long = 0L,
    val plannedSeconds: Long = 0L,
    val startedAtMillis: Long = 0L,
    val createdAt: String = "",
    val photoUrls: List<String> = emptyList(),
    val deleted: Boolean = false,
    val updatedAt: Long = 0L,
    val isSynced: Boolean = false
) {
    fun toSession(): Session {
        return Session(
            sessionId = sessionId,
            courseId = courseId,
            userId = userId,
            title = title,
            durationSeconds = durationSeconds,
            plannedSeconds = plannedSeconds,
            startedAtMillis = startedAtMillis,
            createdAt = createdAt,
            photoUrls = photoUrls,
            lastUpdatedAt = updatedAt,
            deleted = deleted
        )
    }

    companion object {
        fun fromSession(session: Session, isSynced: Boolean = false): SessionEntity {
            return SessionEntity(
                sessionId = session.sessionId,
                courseId = session.courseId,
                userId = session.userId,
                title = session.title,
                durationSeconds = session.durationSeconds,
                plannedSeconds = session.plannedSeconds,
                startedAtMillis = session.startedAtMillis,
                createdAt = session.createdAt,
                photoUrls = session.photoUrls,
                updatedAt = session.lastUpdatedAt,
                deleted = session.deleted,
                isSynced = isSynced
            )
        }
    }
}

fun Session.toSessionEntity(pendingSync: Boolean) = SessionEntity.fromSession(this, isSynced = !pendingSync)
class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return value?.joinToString(",") ?: ""
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        return value.split(",")
    }

}
