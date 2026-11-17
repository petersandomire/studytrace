package com.cs407.studytrace.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CancellationException
import java.time.Instant

data class CalendarItem(
    val id: String,
    val type: CalendarItemType,
    val title: String,
    val courseLabel: String,
    val date: LocalDate,
    val timeMillis: Long?,
    val durationSeconds: Long = 0,
    val url: String = "",
)

data class CalenderState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val itemsByDate: Map<LocalDate, List<CalendarItem>> = emptyMap(),
    val feedConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val error: String? = null,
)

class CalenderViewModel(application: Application): AndroidViewModel(application){
    private val repository= CalenderRepository.create(application)
    private val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    private val zone = ZoneId.systemDefault()

    private val _uiState = MutableStateFlow(
        CalenderState(
            feedConnected = repository.feedUrl(userId)!=null,
            lastSyncedAtMillis = repository.lastSyncedAt(userId)
        )
    )
    val uiState = _uiState.asStateFlow()
    init {
        viewModelScope.launch {
            combine(repository.observeEvents(userId), repository.obsereveSessions(userId)) { events, sessions ->
                val items = events.map { it.toCalItem() } +
                        sessions.filter { it.startedAtMillis > 0 }.map { it.toCalItem() }
                items.sortedBy { it.timeMillis ?: Long.MIN_VALUE }.groupBy { it.date }
            }.collect { grouped -> _uiState.update { it.copy(itemsByDate = grouped) } }
        }
        viewModelScope.launch {
            val url = runCatching { repository.restoreFeedUrl(userId) }.getOrNull()
            if (url != null) {
                _uiState.update { it.copy(feedConnected = true) }
                val stale = System.currentTimeMillis() - repository.lastSyncedAt(userId) > STALE_AFTER_MILLIS
                if (stale) refresh()
            }
        }
    }


    fun selectDate(date: LocalDate) = _uiState.update { it.copy(selectedDate = date, visibleMonth = YearMonth.from(date)) }
    fun showMonth(month: YearMonth) = _uiState.update { it.copy(visibleMonth = month) }

    fun goToToday() = selectDate(LocalDate.now())

    fun connectCanvas(pastedLink: String) = runSync { repository.connect(userId, pastedLink) }

    fun refresh() = runSync { repository.sync(userId) }

    fun disconnectCanvas() {
        viewModelScope.launch {
            repository.disconnect(userId)
            _uiState.update { it.copy(feedConnected = false, lastSyncedAtMillis = 0L) }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    private fun runSync(block: suspend () -> Unit) {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, error = null) }
            try {
                block()
                _uiState.update {
                    it.copy(isSyncing = false, feedConnected = true, lastSyncedAtMillis = repository.lastSyncedAt(userId))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSyncing = false, error = e.message ?: "Sync failed") }
            }
        }
    }
    companion object {
        private const val STALE_AFTER_MILLIS = 60 * 60 * 1000L   // refresh on open at most once an hour
    }

    // CITE: Claude  generated these two
    // mapping functions (toCalItem for Canvas events and for sessions). It suggested reading
    // all-day Canvas dates in UTC so assignments don't show up a day early. I renamed the
    // functions and adapted them to our classes
    private fun CalendarEventEntity.toCalItem() = CalendarItem(
        id = uid,
        type = type,
        title = title,
        courseLabel = courseLabel,
        date = Instant.ofEpochMilli(startMillis).atZone(if (allDay) ZoneOffset.UTC else zone).toLocalDate(),
        timeMillis = if (allDay) null else startMillis,
        url = url,
    )
    private fun Session.toCalItem() = CalendarItem(
        id = sessionId,
        type = CalendarItemType.SESSION,
        title = title,
        courseLabel = "",
        date = Instant.ofEpochMilli(startedAtMillis).atZone(zone).toLocalDate(),
        timeMillis = startedAtMillis,
        durationSeconds = durationSeconds,
    )
}
