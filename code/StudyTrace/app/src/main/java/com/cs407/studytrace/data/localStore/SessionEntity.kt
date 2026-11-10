package com.cs407.studytrace.data.localStore

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.cs407.studytrace.data.Session

@Entity(tableName = "sessions")
data class SessionEntity (
    @PrimaryKey val sessionId: String,
    val courseId: String,
    val userId: String,
    val title: String,
    val createdAt: String,
    val photoUrls: List<String>,
    val updatedAt: Long,
    val deleted: Boolean,
    val pendingSync: Boolean
)


fun SessionEntity.toSession() =
    Session(sessionId, courseId, userId, title, createdAt, photoUrls, updatedAt, deleted)


fun Session.toSessionEntity(pendingSync: Boolean) = SessionEntity(sessionId, courseId, userId, title, createdAt, photoUrls, lastUpdatedAt, deleted, pendingSync)

class Converters{
    @TypeConverter
    fun fromList(list: List<String>): String = list.joinToString(SEPARATOR)
    @TypeConverter
    fun toList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        const val SEPARATOR = "\u001F"
    }
}