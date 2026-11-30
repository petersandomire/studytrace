package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.DEFAULT_WEEKLY_GOAL_HOURS
import com.cs407.studytrace.Helpers.WeekRecap
import com.cs407.studytrace.Helpers.maxWeeksBack
import com.cs407.studytrace.Helpers.recapWeekStart
import com.cs407.studytrace.Helpers.weekRecap
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.repository.ProfileRepository
import com.cs407.studytrace.data.repository.SessionRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

/** Everything the Weekly recap screen shows. */
data class RecapState(
    val isLoading: Boolean = true,
    // The week being shown, or null before sessions have loaded
    val recap: WeekRecap? = null,
    // 0 = this week, 1 = last week, ...
    val weeksBack: Int = 0,
    // How far back the user can go (the week of their first session)
    val maxWeeksBack: Int = 0,
    val weeklyGoalHours: Int = DEFAULT_WEEKLY_GOAL_HOURS,
    // Today's date, so the chart can mark it
    val today: LocalDate = LocalDate.now(),
) {
    val canGoBack: Boolean get() = weeksBack < maxWeeksBack
    val canGoForward: Boolean get() = weeksBack > 0
}

/**
 * State for the Weekly recap (T-32): study time for one week by course and by day, compared with the week
 * before and with the weekly goal. Sessions come from Room, so the recap also works offline.
 */
class RecapViewModel(application: Application) : AndroidViewModel(application) {
    private val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    private val zone = ZoneId.systemDefault()
    // Sunday or Monday, depending on the phone's locale (same as Home)
    private val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    // Where the recap's data comes from
    private val sessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)
    private val profileRepository = ProfileRepository.create(application)

    // Which week is showing, and the time used to work out "this week"
    private val weeksBack = MutableStateFlow(0)
    private val now = MutableStateFlow(System.currentTimeMillis())

    // Rebuilt whenever sessions, the goal, the chosen week or the time change
    val uiState: StateFlow<RecapState> = if (userId.isBlank()) {
        MutableStateFlow(RecapState(isLoading = false))
    } else {
        combine(
            sessionRepository.getUserSessions(userId),
            profileRepository.observeProfile(userId),
            weeksBack,
            now,
        ) { sessions, profile, back, nowMillis ->
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val maxBack = maxWeeksBack(sessions, today, firstDayOfWeek, zone)
            // Never show a week before the first session, even if sessions were deleted
            val shownBack = back.coerceIn(0, maxBack)
            RecapState(
                isLoading = false,
                recap = weekRecap(sessions, recapWeekStart(today, shownBack, firstDayOfWeek), zone),
                weeksBack = shownBack,
                maxWeeksBack = maxBack,
                weeklyGoalHours = profile.weeklyGoalHours,
                today = today,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecapState())
    }

    /** Shows the week before the current one. */
    fun previousWeek() {
        val state = uiState.value
        if (state.canGoBack) weeksBack.value = state.weeksBack + 1
    }

    /** Shows the week after the current one (up to this week). */
    fun nextWeek() {
        val state = uiState.value
        if (state.canGoForward) weeksBack.value = state.weeksBack - 1
    }

    /** Called whenever the recap comes into view, so "this week" is worked out from today's date. */
    fun refresh() {
        now.value = System.currentTimeMillis()
    }
}
