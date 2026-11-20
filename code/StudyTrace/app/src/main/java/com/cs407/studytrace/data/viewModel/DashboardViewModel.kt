package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.CourseStudyTime
import com.cs407.studytrace.Helpers.DEFAULT_WEEKLY_GOAL_HOURS
import com.cs407.studytrace.Helpers.UpcomingDeadline
import com.cs407.studytrace.Helpers.firstName
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.Helpers.mostRecentSession
import com.cs407.studytrace.data.repository.CalenderRepository
import com.cs407.studytrace.data.repository.ProfileRepository
import com.cs407.studytrace.data.repository.SessionRepository
import com.cs407.studytrace.Helpers.sessionsInWeek
import com.cs407.studytrace.Helpers.startOfWeek
import com.cs407.studytrace.Helpers.studyStreakDays
import com.cs407.studytrace.Helpers.studyTimeByCourse
import com.cs407.studytrace.Helpers.totalStudySeconds
import com.cs407.studytrace.Helpers.upcomingDeadlines
import com.cs407.studytrace.Helpers.weeklyGoalProgress
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

/** Everything the Home screen shows. */
data class DashboardState(
    val isLoading: Boolean = true,
    val firstName: String = "",
    val weekSeconds: Long = 0L,
    val weeklyGoalHours: Int = DEFAULT_WEEKLY_GOAL_HOURS,
    val weekByCourse: List<CourseStudyTime> = emptyList(),
    val streakDays: Int = 0,
    // At most MAX_UPCOMING deadlines; upcomingCount is how many are due in the next 7 days in total
    val upcoming: List<UpcomingDeadline> = emptyList(),
    val upcomingCount: Int = 0,
    val canvasConnected: Boolean = false,
    val recentSession: Session? = null,
) {
    val goalProgress: Float get() = weeklyGoalProgress(weekSeconds, weeklyGoalHours)
}

/**
 * State for the Home dashboard (#22): this week's study time against the weekly goal,
 * assignments due soon from the Canvas calendar, and the most recent session.
 * Sessions and Canvas events come from Room, so the dashboard also works offline.
 */
class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    private val zone = ZoneId.systemDefault()
    // Where the dashboard's data comes from
    private val sessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)
    private val calendarRepository = CalenderRepository.create(application)
    private val profileRepository = ProfileRepository.create(application)

    // Updated by refresh() so "this week" and "due soon" are worked out again when Home reopens
    private val now = MutableStateFlow(System.currentTimeMillis())

    // Rebuilt whenever sessions, Canvas events, the profile or the time change
    val uiState: StateFlow<DashboardState> = if (userId.isBlank()) {
        MutableStateFlow(DashboardState(isLoading = false))
    } else {
        combine(
            sessionRepository.getUserSessions(userId),
            calendarRepository.observeEvents(userId),
            profileRepository.observeProfile(userId),
            now,
        ) { sessions, events, profile, nowMillis ->
            // Work out this week's numbers
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val weekStart = startOfWeek(today, WeekFields.of(Locale.getDefault()).firstDayOfWeek)
            val weekSessions = sessionsInWeek(sessions, weekStart, zone)
            val upcoming = upcomingDeadlines(events, nowMillis, zone)
            DashboardState(
                isLoading = false,
                firstName = firstName(profile.displayName),
                weekSeconds = totalStudySeconds(weekSessions),
                weeklyGoalHours = profile.weeklyGoalHours,
                weekByCourse = studyTimeByCourse(weekSessions),
                streakDays = studyStreakDays(sessions, today, zone),
                upcoming = upcoming.take(MAX_UPCOMING),
                upcomingCount = upcoming.size,
                canvasConnected = calendarRepository.feedUrl(userId) != null,
                recentSession = mostRecentSession(sessions),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())
    }

    /** Called whenever Home comes into view. */
    fun refresh() {
        if (userId.isBlank()) return
        now.value = System.currentTimeMillis()
        viewModelScope.launch { profileRepository.refresh(userId) }
    }

    companion object {
        const val MAX_UPCOMING = 3
    }
}
