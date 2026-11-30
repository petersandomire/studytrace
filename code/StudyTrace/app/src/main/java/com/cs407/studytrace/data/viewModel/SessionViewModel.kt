package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.notifications.TimerNotificationHelper
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.data.repository.SessionRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * This is the data class that allows the SessionViewModel to update the UI
 */
data class SessionState(
    // A list of sessions to be displayed
    val sessions: List<Session> = emptyList(),
    // Indicates whether the sessions are being loaded or not
    val isLoading: Boolean = false,
    // Stores error messages if any occur
    val error: String? = null,
    // Number of seconds remaining on the timer
    val secondsRemaining: Int = 0,
    // CITE: In Milestone 2, Gemini suggested adding a field for the duration of the timer ring
    val ringSeconds: Int = 0,
    // Indicates whether the timer is running or not
    val timerRunning: Boolean = false
)

/**
 * This is the main viewmodel class that manages the app's database repository for the saved
 * sessions
 */
class SessionViewModel(application: Application) : AndroidViewModel(application) {
    // The user's unique repository
    private val repository: SessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)

    // Update UI state via stateflow
    private val _uiState = MutableStateFlow(SessionState())
    val uiState = _uiState.asStateFlow()

    // CITE Google Gemini suggested using a timerJob to indicate when the timer needs to be safely reset
    private var timerJob: Job? = null

    // The course list being watched, so reopening a course doesn't start a second copy
    private var sessionsJob: Job? = null

    // Create a notificationHelper that posts the notifications
    private val timerWorker: TimerNotificationHelper = TimerNotificationHelper(getApplication())

    // Always update the repository's sessions by syncing from the database
    init {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    /**
     * Display all the user's sessions from the database repository by newest to oldest
     */
    fun loadSessions(courseId: String) {
        // Verify that the courseId is valid
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to loadSessions() in SessionViewModel!")
            return
        }

        // Only show the signed-in user's sessions, even if other accounts used this phone
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(error = "No user was signed in while loading sessions in SessionViewModel!")
            return
        }

        sessionsJob?.cancel()
        sessionsJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                // Fetch the sessions from the course from newest to oldest
                repository.getSessions(courseId, userId).collect { sessionList ->
                    _uiState.value = _uiState.value.copy(
                        sessions = sessionList.sortedByDescending { it.startedAtMillis },
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                // Stopped on purpose (a newer loadSessions call took over), not an error
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Add a session to a user's specific course, including the title and associated photos
     */
    fun addSession(courseId: String, userId: String, title: String, photoUrls: List<String>) {
        if (courseId.isBlank() || userId.isBlank() || title.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Invalid arguments while being passed to addSession() in SessionViewModel!")
            return
        }

        // Create a new session, save the session in the repository, update the UI
        viewModelScope.launch {
            // CITE: After implementing this on my own and asking Gemini for any potential issue
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val newSession = Session(
                    courseId = courseId,
                    userId = userId,
                    title = title,
                    createdAt = Instant.now().toString(),
                    photoUrls = photoUrls
                )
                repository.saveSession(newSession)
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Remove a session from the repository, update the UI
     */
    fun deleteSession(session: Session) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                repository.deleteSession(session)
                _uiState.value = _uiState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    /**
     * Consistently retrieve sessions stored in the database to be displayed to the UI
     */
    fun syncUnsyncedSessions() {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    /**
     * In error-handling, clear error if properly handled and UI needs to persist
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /**
     * This method calculates the total time the user enters by converting to secondes, and then
     * notifications are silenced.
     */
    fun startTimer(hours: Int, minutes: Int) {
        // Limit the hours to 23 or less, do not allow negative inputs
        if (hours < 0 || hours > 23) {
            _uiState.value = _uiState.value.copy(error = "The hours entered must be nonnegative and less than or equal to 24!")
            return
        }

        // Limit the minutes to 59 or less, do not allow negative inputs
        if (minutes < 0 || minutes > 59) {
            _uiState.value = _uiState.value.copy(error = "The minutes entered must be nonnegative and less than or equal to 60!")
            return
        }

        /* CITE: Gemini suggested converting the minutes and the hours into total seconds so that
         * it is much easier to convert the seconds into minutes, hours, and seconds while
         * displaying the timer. */
        val totalSeconds = (hours * 60 * 60) + (minutes * 60)

        // Before starting the timer, make sure the existing worker is cancelled
        timerJob?.cancel()

        // Update the UI
        _uiState.value = _uiState.value.copy(
            secondsRemaining = totalSeconds,
            ringSeconds = totalSeconds,
            timerRunning = true,
            error = null
        )

        timerWorker.turnOnDnd()
        runCountdown()
    }

    /**
     * This is a function that consistently displays the seconds remaining as time rolls down the
     * clock.
     */
    private fun runCountdown() {
        // If a current notificationHelper exists, cancel so this new one can occur
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            // Use a variable to track when the notification banner should show when the timer starts
            var secondsPassed = 0
            // At the timer is running, consistently update the UI every second to match the time remaining
            while (_uiState.value.timerRunning) {
                // If the timer hits zero, display a notification and turn off do not disturb
                if (_uiState.value.secondsRemaining == 0) {
                    _uiState.value = _uiState.value.copy(timerRunning = false)
                    timerWorker.showTimerCompleteNotification()
                    timerWorker.turnOffDnd()
                    break
                } else {
                    /* If the timer is still running, every second decrement the time remaining
                     * by one and let the UI update. */
                    delay(1000L)
                    val newTime = _uiState.value.secondsRemaining - 1
                    _uiState.value = _uiState.value.copy(secondsRemaining = newTime)
                    secondsPassed++

                    // If three seconds have passed by, show a notification banner
                    if (secondsPassed == 3) {
                        /* CITE: Gemini provided this fix in order to show a banner after three
                         * seconds within this coroutine */
                        timerWorker.showNotification(formatTime())
                    }
                }
            }
        }
    }

    /**
     * When the pause button is pressed, this method executes.
     */
    fun pauseTimer() {
        // CITE: Gemini reminded Nick to cancel the current job safely
        timerJob?.cancel()
        // Turn off do not disturb and cancel any pending notifications
        timerWorker.turnOffDnd()
        timerWorker.cancelNotification()
        _uiState.value = _uiState.value.copy(timerRunning = false)
    }

    /**
     * Starts the countdown again from where it was paused.
     */
    fun resumeTimer() {
        val state = _uiState.value
        // If the timer is still running, this method should not execute
        if (state.timerRunning || state.secondsRemaining <= 0) return
        _uiState.value = state.copy(timerRunning = true, error = null)
        // Turn do not disturb back one and continue running the countdown
        timerWorker.turnOnDnd()
        runCountdown()
    }

    /**
     * Executed when the reset button for the timer is reset.
     */
    fun resetTimer() {
        // Remove existing timer notification helper, if it exists
        timerJob?.cancel()
        // Turn off do not disturb, and cancel any pending notifications
        timerWorker.turnOffDnd()
        timerWorker.cancelNotification()
        _uiState.value = _uiState.value.copy(secondsRemaining = 0, ringSeconds = 0, timerRunning = false)
    }

    /**
     * Format the time to be displayed on the UI screen
     */
    fun formatTime(): String {
        // Convert the hours and minutes into seconds
        val currentTime = _uiState.value.secondsRemaining
        val hours = currentTime / 3600
        val minutes = (currentTime % 3600) / 60
        val seconds = (currentTime % 3600) % 60

        // CITE: Gemini gave Nick the time formatting string to display
        return if (hours == 0) {
            String.format("%02d:%02d", minutes, seconds)
        } else {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        }
    }

    /**
     * Updates the time displayed in the progress ring
     */
    fun updateRingPreviewTime(hours: Int, minutes: Int) {
        /* CITE: Gemini suggested implementing a new method in SessionViewModel to update the time
         * on the timer ring when the user enters in the values - Nick */
        if (!_uiState.value.timerRunning) {
            // If the hours and minutes are out of bounds, let 0 seconds be displayed
            if ((hours < 0 || hours >= 24) || (minutes < 0 || minutes >= 60)) {
                val totalSeconds = 0
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            } else {
                // Consistently update UI state based on time
                val totalSeconds = (hours * 60 * 60) + (minutes * 60)
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            }
        }
    }

    /**
     * Saves a finished session for the signed-in user, then calls onSaved
     */
    fun saveCompletedSession(
        courseId: String,
        title: String,
        startedAtMillis: Long,
        plannedSeconds: Int,
        studiedSeconds: Int,
        photoUrls: List<String> = emptyList(),
        onSaved: (Session) -> Unit
    ) {
        // Verify that a valid courseId is passed to this method
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to saveCompletedSession() in SessionViewModel!")
            return
        }

        // Get the user's ID via Firebase authentication
        val userId = FirebaseAuth.getInstance().currentUser?.uid

        // Verify that a valid userID is passed to this method
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(error = "No user was signed in while saving a session in SessionViewModel!")
            return
        }

        // Build the session record from the timer results
        val newSession = Session(
            courseId = courseId,
            userId = userId,
            title = title,
            createdAt = Instant.now().toString(),
            startedAtMillis = startedAtMillis,
            durationSeconds = studiedSeconds.toLong(),
            plannedSeconds = plannedSeconds.toLong(),
            photoUrls = photoUrls
        )

        // Show a loading state while saving
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        // Save a session in the database repository, and cancel any existing timer notificationHelpers
        viewModelScope.launch {
            try {
                val savedSession = repository.saveSession(newSession)
                timerJob?.cancel()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    timerRunning = false
                )
                onSaved(savedSession)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Saving the session failed in SessionViewModel!",
                    isLoading = false
                )
            }
        }
    }

    /**
     * When the viewModel is destroyed, clear all notification helpers
     */
    override fun onCleared() {
        /* CITE: Gemini also suggested implementing on onCleared() method when the SessionViewModel
         * is destroyed */
        super.onCleared()
        timerWorker.turnOffDnd()
    }
}
