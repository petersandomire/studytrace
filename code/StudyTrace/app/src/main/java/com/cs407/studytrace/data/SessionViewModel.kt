package com.cs407.studytrace.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.TimerNotificationHelper
import com.cs407.studytrace.data.local.AppDatabase
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant

data class SessionState(
    val sessions: List<Session> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val secondsRemaining: Int = 0,
    val ringSeconds: Int = 0,
    val timerRunning: Boolean = false
)

class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SessionRepository = SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)

    private val _uiState = MutableStateFlow(SessionState())
    val uiState = _uiState.asStateFlow()

    private var timerJob: Job? = null

    private val timerWorker: TimerNotificationHelper = TimerNotificationHelper(application)

    init {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    fun loadSessions(courseId: String) {
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to loadSessions() in SessionViewModel!")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                repository.getSessions(courseId).collect { sessionList ->
                    _uiState.value = _uiState.value.copy(
                        sessions = sessionList.sortedByDescending { it.startedAtMillis },
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    fun addSession(courseId: String, userId: String, title: String, photoUrls: List<String>) {
        if (courseId.isBlank() || userId.isBlank() || title.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Invalid arguments while being passed to addSession() in SessionViewModel!")
            return
        }

        viewModelScope.launch {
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

    fun syncUnsyncedSessions() {
        viewModelScope.launch {
            repository.syncUnsyncedSessions()
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun startTimer(hours: Int, minutes: Int) {
        if (hours < 0 || hours > 23) {
            _uiState.value = _uiState.value.copy(error = "The hours entered must be nonnegative and less than or equal to 24!")
            return
        }

        if (minutes < 0 || minutes > 59) {
            _uiState.value = _uiState.value.copy(error = "The minutes entered must be nonnegative and less than or equal to 60!")
            return
        }

        val totalSeconds = (hours * 60 * 60) + (minutes * 60)

        timerJob?.cancel()

        _uiState.value = _uiState.value.copy(
            secondsRemaining = totalSeconds,
            ringSeconds = totalSeconds,
            timerRunning = true,
            error = null
        )

        timerWorker.turnOnDnd()
        runCountdown()
    }

    private fun runCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerRunning) {
                if (_uiState.value.secondsRemaining == 0) {
                    _uiState.value = _uiState.value.copy(timerRunning = false)
                    timerWorker.turnOffDnd()
                    break
                } else {
                    delay(1000L)
                    val newTime = _uiState.value.secondsRemaining - 1
                    _uiState.value = _uiState.value.copy(secondsRemaining = newTime)
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        timerWorker.turnOffDnd()
        _uiState.value = _uiState.value.copy(timerRunning = false)
    }

    fun resumeTimer() {
        val state = _uiState.value
        if (state.timerRunning || state.secondsRemaining <= 0) return
        _uiState.value = state.copy(timerRunning = true, error = null)
        timerWorker.turnOnDnd()
        runCountdown()
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerWorker.turnOffDnd()
        _uiState.value = _uiState.value.copy(secondsRemaining = 0, ringSeconds = 0, timerRunning = false)
    }

    fun formatTime(): String {
        val currentTime = _uiState.value.secondsRemaining
        val hours = currentTime / 3600
        val minutes = (currentTime % 3600) / 60
        val seconds = (currentTime % 3600) % 60

        return if (hours == 0) {
            String.format("%02d:%02d", minutes, seconds)
        } else {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        }
    }

    fun updateRingPreviewTime(hours: Int, minutes: Int) {
        if (!_uiState.value.timerRunning) {
            if ((hours < 0 || hours >= 24) || (minutes < 0 || minutes >= 60)) {
                val totalSeconds = 0
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            } else {
                val totalSeconds = (hours * 60 * 60) + (minutes * 60)
                _uiState.value = _uiState.value.copy(
                    secondsRemaining = totalSeconds,
                    ringSeconds = totalSeconds
                )
            }
        }
    }

    fun saveCompletedSession(
        courseId: String,
        title: String,
        startedAtMillis: Long,
        plannedSeconds: Int,
        studiedSeconds: Int,
        photoUrls: List<String> = emptyList(),
        onSaved: (Session) -> Unit
    ) {
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to saveCompletedSession() in SessionViewModel!")
            return
        }

        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(error = "No user was signed in while saving a session in SessionViewModel!")
            return
        }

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

        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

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

    override fun onCleared() {
        /* CITE: Gemini also suggested implementing on onCleared() method when the SessionViewModel
         * is destroyed */
        super.onCleared()
        timerWorker.turnOffDnd()
    }
}
