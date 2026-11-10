package com.cs407.studytrace.data


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.ui.placeholderCourses
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant


data class SessionState(
    // A list of sessions to be displayed
    val sessions: List<Session> = emptyList(),
    // Indicates whether the sessions are being loaded or not
    val isLoading: Boolean = false,
    // Stores error messages if any occur
    val error:String? = null,
    // Stores the amount of seconds remaining
    val secondsRemaining: Int = 0,
    // CITE: In Milestone 2, Gemini suggested adding a field that tracks duration for progress ring
    val ringSeconds: Int = 0,
    // Indicates whether the timer is running or not
    val timerRunning: Boolean = false
)


class SessionViewModel(private val dataRepository: StudyTraceData = StudyTraceData()) : ViewModel() {


    private val _uiState = MutableStateFlow(SessionState())


    val uiState = _uiState.asStateFlow()


    // CITE: Google Gemini suggested using a job for the timer to indicate when the timer needs to safely be reset
    private var timerJob: Job? = null


    fun loadSessions(courseId: String) {
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to loadSessions() in SessionViewModel!")
            return
        }


        try {
            _uiState.value = _uiState.value.copy(isLoading =  true)
            _uiState.value = _uiState.value.copy(error = null)


            dataRepository.getSessions(
                courseId,
                userId = FirebaseAuth.getInstance().currentUser?.uid,
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
                },
                onComplete = { sessionList ->
                    _uiState.value = _uiState.value.copy(
                        sessions = sessionList.sortedByDescending { it.startedAtMillis },
                        isLoading = false
                    )
                }
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }


    fun addSession(courseId: String, userId: String, title: String, photoUrls: List<String>) {
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The userId was blank while being passed to addSession() in SessionViewModel!")
            return
        }
        if (userId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The userId was blank while being passed to addSession() in SessionViewModel!")
            return
        }


        if (title.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The title was blank while being passed to addSession() in SessionViewModel!")
            return
        }


        // CITE: After implementing this on my own and asking Gemini for any potential issues, and Gemini said this check
        // was not necessary because type List<String> is non-nullable
        /*
        if (photoUrls == null) {
            _uiState.value = _uiState.value.copy(error = "The photoUrls were null while being passed to addSession() in SessionViewModel!")
        } */


        try {
            // CITE: Gemini said the sessionId is created with Firebase, so leave this as an empty string
            // I decided to keep createdAt empty for now since we have not used time in our 1st milestone
            val newSession = Session("", courseId, userId, title, "", photoUrls)


            _uiState.value = _uiState.value.copy(isLoading =  true)
            _uiState.value = _uiState.value.copy(error = null)


            dataRepository.addSession(newSession, onComplete =  { session ->
                _uiState.value = _uiState.value.copy(sessions = _uiState.value.sessions + session, isLoading = false)
            })
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading =  false)
        }
    }


    fun deleteSession(session: Session) {
        if (session == null) {
            _uiState.value = _uiState.value.copy(error = "The session was null while being passed to deleteSession() in SessionViewModel!")
            return
        }


        try {
            _uiState.value = _uiState.value.copy(isLoading = true)
            _uiState.value = _uiState.value.copy(error = null)


            dataRepository.deleteSession(session, onComplete =  {
                _uiState.value = _uiState.value.copy(sessions = _uiState.value.sessions - session, isLoading = false)
            })
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }


    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }


    fun startTimer(hours: Int, minutes: Int) {
        // Validate the inputs, make sure the numbers entered are appropriate
        // Make sure the hours are nonnegative and measure a realistic study session
        if (hours < 0 || hours > 23) {
            _uiState.value = _uiState.value.copy(error = "The hours entered must be nonnegative and less than or equal to 24!")
            return
        }


        // Make sure the minutes are nonnegative and capped at 60
        if (minutes < 0 || minutes > 59) {
            _uiState.value = _uiState.value.copy(error = "The minutes entered must be nonnegative and less than or equal to 60!")
            return
        }


        /* CITE: Gemini suggested converting the minutes and the hours into total seconds so that
                 it is much easier to convert the seconds into minutes, hours, and seconds while
                 displaying the time. */
        val totalSeconds = (hours * 60 * 60) + (minutes * 60)


        // Before starting the timer, make sure an existing one is cancelled
        timerJob?.cancel()


        // Start the timer, set timerRunning equal to true
        // CITE: During MileStone 2, Gemini suggested adding ringSeconds for the Timer Ring
        _uiState.value = _uiState.value.copy(secondsRemaining = totalSeconds, ringSeconds = totalSeconds,
            timerRunning = true, error = null)


        // Use a coroutine on timerJob to consistently change the seconds
        runCountdown()
    }


    private fun runCountdown() {
        // Before counting down, make sure an existing countdown is cancelled
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerRunning) {
                // If the total seconds hit zero, break out of the loop
                if (_uiState.value.secondsRemaining == 0) {
                    _uiState.value = _uiState.value.copy(timerRunning =  false)
                    break
                } else {
                    // Wait for one second to pass by, then update the time
                    delay(1000L)
                    val newTime = _uiState.value.secondsRemaining - 1
                    _uiState.value = _uiState.value.copy(secondsRemaining = newTime)
                }
            }
        }
    }


    fun pauseTimer() {
        // CITE: Gemini reminded me to cancel the current job safely before setting timerRunning = false
        timerJob?.cancel()
        _uiState.value = _uiState.value.copy(timerRunning = false)
    }


    fun resumeTimer() {
        val state = _uiState.value
        if (state.timerRunning || state.secondsRemaining <= 0) return
        _uiState.value = state.copy(timerRunning = true, error = null)
        runCountdown()
    }


    fun resetTimer() {
        timerJob?.cancel()
        // CITE: Google Gemini suggested resetting ringSeconds while working on Milestone 2
        _uiState.value = _uiState.value.copy(secondsRemaining =  0, ringSeconds = 0, timerRunning = false)
    }


    fun formatTime(): String {
        val currentTime = _uiState.value.secondsRemaining


        // Convert the current time to hours, minutes, and seconds
        val hours = currentTime / 3600


        val minutes = (currentTime % 3600) / 60


        val seconds = (currentTime % 3600) % 60


        // CITE: Gemini gave me the time formatting strings to display
        // If the there are no hours remaining, just return the minutes and seconds
        if (hours == 0) {
            val formattedTime = String.format("%02d:%02d", minutes, seconds)
            return formattedTime
        }
        // Otherwise, return normal time formatted string
        else {
            val formattedTime = String.format("%d:%02d:%02d", hours, minutes, seconds)
            return formattedTime
        }
    }


    /* CITE: Google Gemini suggested implementing a new method in SessionViewModel to update
       the time on the timer ring when the user enters in values */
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
            plannedSeconds = plannedSeconds.toLong()
        )

        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        try {
            dataRepository.addSession(
                newSession,
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(
                        error = e.message ?: "Saving the session failed in SessionViewModel!",
                        isLoading = false
                    )
                },
                onComplete = { session ->
                    // The session is saved, so stop the timer before the screen moves on
                    timerJob?.cancel()
                    _uiState.value = _uiState.value.copy(
                        sessions = _uiState.value.sessions + session,
                        isLoading = false,
                        timerRunning = false
                    )
                    onSaved(session)
                }
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }
}
