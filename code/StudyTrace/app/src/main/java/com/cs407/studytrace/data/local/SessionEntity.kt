package com.cs407.studytrace.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.cs407.studytrace.data.Session

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey
    val sessionId: String,
    val courseId: String,
    val userId: String,
    val title: String,
    val durationSeconds: Long = 0L,
    val targetDurationSeconds: Long = 0L,
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val createdAt: String = "",
    val photoUrls: List<String> = emptyList(),
    val isSynced: Boolean = false
) {
    fun toSession(): Session {
        return Session(
            sessionId = sessionId,
            courseId = courseId,
            userId = userId,
            title = title,
            durationSeconds = durationSeconds,
            targetDurationSeconds = targetDurationSeconds,
            startTimeMillis = startTimeMillis,
            endTimeMillis = endTimeMillis,
            createdAt = createdAt,
            photoUrls = photoUrls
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
                targetDurationSeconds = session.targetDurationSeconds,
                startTimeMillis = session.startTimeMillis,
                endTimeMillis = session.endTimeMillis,
                createdAt = session.createdAt,
                photoUrls = session.photoUrls,
                isSynced = isSynced
            )
        }
    }
}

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
