package com.cs407.studytrace.data.local.CalenderData

import androidx.room.Entity

// One Canvas event stored in Room, keyed by user + iCal UID so re-syncs overwrite instead of duplicating.
enum class CalendarItemType { ASSIGNMENT, EXAM, EVENT, SESSION }
@Entity(tableName = "calendar_items",primaryKeys = ["userId","uid"])
data class CalendarEventEntity(
    val userId: String,
    val uid: String,
    val type: CalendarItemType,
    val title: String,
    val courseLabel: String,
    val canvasContextId: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String,
    val description: String,
    val url: String,
    val fetchedAtMillis: Long,
)