package com.cs407.studytrace.data.local.CalenderData

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
@Dao
abstract class CalenderEventDao {

    @Query("SELECT * FROM calendar_items WHERE userId = :userId ORDER BY startMillis DESC")
    abstract fun getEvents(userId: String): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertEvent(event: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_items WHERE userId = :userId")
    abstract suspend fun deleteEvents(userId: String)
    @Query("DELETE FROM calendar_items WHERE userId = :userId AND startMillis >= :fromMillis")
    abstract suspend fun deleteEvent(userId: String, fromMillis: Long)

// Atomically swaps in the fresh feed from its earliest date onward, so events deleted in Canvas disappear.
    @Transaction
    open suspend fun replaceWindow(userId: String,events: List<CalendarEventEntity>) {
        if(events.isEmpty()) return
        deleteEvent(userId,events.minOf { it.startMillis })
        upsertEvent(events)
    }
}