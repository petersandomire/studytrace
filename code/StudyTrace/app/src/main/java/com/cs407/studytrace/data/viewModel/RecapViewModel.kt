package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.DEFAULT_WEEKLY_GOAL_HOURS
import com.cs407.studytrace.Helpers.WeekRecap
import com.cs407.studytrace.Helpers.startOfWeek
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale
import java.time.temporal.ChronoUnit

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

    /* CITE: The following edit to the uiState in order to optimize queries was suggested
     * by GEMINI. I edited parts of the implementation that GEMINI suggested - Nick */

    // Optimized Query implementation that obtains items for the current week and previous week
    @OptIn(ExperimentalCoroutinesApi::class)
    /* Use OptIn annotation to suppress any warnings or errors about experimental APIs
     * because flatMap is being used. */
    val uiState: StateFlow<RecapState> = if (userId.isBlank()) {
        MutableStateFlow(RecapState(isLoading = false))
    } else {
        combine(
            sessionRepository.getEarliestSessionTimestamp(userId),
            profileRepository.observeProfile(userId),
            weeksBack,
            now,
        ) { earliestMillis, profile, back, nowMillis ->
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            // Obtain  the maximum number of weeks the user is allowed to navigate backwards in
            // the Weekly Recap screen.
            val maxBack = if (earliestMillis != null && earliestMillis > 0) {
                // Find first day where the user saved their first study session in the database
                val firstDay = Instant.ofEpochMilli(earliestMillis).atZone(zone).toLocalDate()
                /* Count the exact number of weeks between the date of the user's first study session
                 * and the start date of the current week */
                ChronoUnit.WEEKS.between(
                    startOfWeek(firstDay, firstDayOfWeek),
                    startOfWeek(today, firstDayOfWeek)
                ).toInt().coerceAtLeast(0)
            } else 0
            // Never show a week before the first session, even if sessions were deleted
            val shownBack = back.coerceIn(0, maxBack)

            // Obtain the start date of the current week
            val weekStart = recapWeekStart(today, shownBack, firstDayOfWeek)
            // Obtain the start date of previous week
            val prevWeekStart = weekStart.minusWeeks(1)

            // Create a 2-week window in milliseconds (the start of last week to the end of this week)
            val startMillis = prevWeekStart.atStartOfDay(zone).toInstant().toEpochMilli()
            val endMillis = weekStart.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()

            // Package and flatten time constraints into a single object
            RecapWindowParams(today, maxBack, shownBack, weekStart, profile.weeklyGoalHours, startMillis, endMillis)
            // Call Room query to fetch the current two week window of study sessions
        }.flatMapLatest { params ->
            sessionRepository.getUserSessionsByDateRange(userId, params.startMillis, params.endMillis)
                .map { windowSessions ->
                    RecapState(
                        isLoading = false,
                        recap = weekRecap(windowSessions, params.weekStart, zone),
                        weeksBack = params.shownBack,
                        maxWeeksBack = params.maxBack,
                        weeklyGoalHours = params.weeklyGoalHours,
                        today = params.today,
                    )
                }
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

/**
 * This is a helper class for the flapMapLatest parameters
 * CITE: GEMINI suggested created this class to make the implementation simpler - Nick
 */
private data class RecapWindowParams(
    val today: LocalDate,
    val maxBack: Int,
    val shownBack: Int,
    val weekStart: LocalDate,
    val weeklyGoalHours: Int,
    val startMillis: Long,
    val endMillis: Long
)
