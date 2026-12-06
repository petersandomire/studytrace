package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.ThemeMode
import com.cs407.studytrace.Helpers.cleanDisplayName
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.Helpers.parseWeeklyGoal
import com.cs407.studytrace.data.repository.CalenderRepository
import com.cs407.studytrace.data.repository.ProfileRepository
import com.cs407.studytrace.data.repository.SessionRepository
import com.cs407.studytrace.data.repository.ThemeRepository
import com.cs407.studytrace.data.repository.UserProfile
import com.cs407.studytrace.Helpers.sessionsInWeek
import com.cs407.studytrace.Helpers.startOfWeek
import com.cs407.studytrace.Helpers.studyStreakDays
import com.cs407.studytrace.Helpers.totalStudySeconds
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

/** One-time messages the Profile tab shows in a snackbar. */
enum class ProfileMessage { NameSaved, NameNotSaved, InvalidName, GoalSaved, InvalidGoal }

/** Everything the Profile tab shows. */
data class ProfileState(
    val isLoading: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val weekSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val totalSessions: Int = 0,
    val streakDays: Int = 0,
    val canvasConnected: Boolean = false,
    val isSavingName: Boolean = false,
)

/** State for the Profile tab (#21): account details, study totals, the weekly goal, and the Appearance setting. */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    private val zone = ZoneId.systemDefault()
    // Where the profile's data comes from
    private val sessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)
    private val calendarRepository = CalenderRepository.create(application)
    private val profileRepository = ProfileRepository.create(application)
    private val themeRepository = ThemeRepository.create(application)

    // Updated by refresh() so "this week" and the streak are worked out again when the tab reopens
    private val now = MutableStateFlow(System.currentTimeMillis())
    private val savingName = MutableStateFlow(false)

    private val _message = MutableStateFlow<ProfileMessage?>(null)
    val message: StateFlow<ProfileMessage?> = _message.asStateFlow()

    // Rebuilt whenever sessions, the profile, the time or the saving flag change
    val uiState: StateFlow<ProfileState> = if (userId.isBlank()) {
        MutableStateFlow(ProfileState(isLoading = false))
    } else {
        combine(
            sessionRepository.getUserSessions(userId),
            profileRepository.observeProfile(userId),
            now,
            savingName,
        ) { sessions, profile, nowMillis, isSavingName ->
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val weekStart = startOfWeek(today, WeekFields.of(Locale.getDefault()).firstDayOfWeek)
            ProfileState(
                isLoading = false,
                profile = profile,
                weekSeconds = totalStudySeconds(sessionsInWeek(sessions, weekStart, zone)),
                totalSeconds = totalStudySeconds(sessions),
                totalSessions = sessions.size,
                streakDays = studyStreakDays(sessions, today, zone),
                canvasConnected = calendarRepository.feedUrl(userId) != null,
                isSavingName = isSavingName,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileState())
    }

    /** The Appearance setting (T-39). It belongs to the phone, so it is shown even when signed out. */
    val themeMode: StateFlow<ThemeMode> = themeRepository.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), themeRepository.currentThemeMode())

    /** Saves the new Appearance setting; the whole app switches right away. */
    fun updateThemeMode(mode: ThemeMode) {
        themeRepository.setThemeMode(mode)
    }

    /** Called whenever the Profile tab comes into view. */
    fun refresh() {
        if (userId.isBlank()) return
        now.value = System.currentTimeMillis()
        viewModelScope.launch { profileRepository.refresh(userId) }
    }

    // Checks the new name, saves it, then reports the result
    fun updateDisplayName(text: String) {
        val name = cleanDisplayName(text)
        if (name == null) {
            _message.value = ProfileMessage.InvalidName
            return
        }
        if (userId.isBlank() || savingName.value) return
        viewModelScope.launch {
            savingName.value = true
            val saved = profileRepository.updateDisplayName(userId, name)
            savingName.value = false
            _message.value = if (saved) ProfileMessage.NameSaved else ProfileMessage.NameNotSaved
        }
    }

    // Checks the new goal, saves it, then reports the result
    fun updateWeeklyGoal(text: String) {
        val hours = parseWeeklyGoal(text)
        if (hours == null) {
            _message.value = ProfileMessage.InvalidGoal
            return
        }
        if (userId.isBlank()) return
        viewModelScope.launch {
            profileRepository.updateWeeklyGoal(userId, hours)
            _message.value = ProfileMessage.GoalSaved
        }
    }

    /** The screen calls this once it has shown the current message. */
    fun messageShown() {
        _message.value = null
    }
}
