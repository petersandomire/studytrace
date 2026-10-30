package com.cs407.studytrace.data

import androidx.lifecycle.ViewModel
import com.cs407.studytrace.ui.placeholderCourses
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SessionState(
    // A list of sessions to be displayed
    val sessions: List<Session> = emptyList(),
    // Indicates whether the sessions are being loaded or not
    val isLoading: Boolean = false,
    // Stores error messages if any occur
    val error:String? = null
)

class SessionViewModel(private val dataRepository: StudyTraceData = StudyTraceData()) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionState())

    val uiState = _uiState.asStateFlow()

    fun loadSessions(courseId: String) {
        if (courseId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseId was blank while being passed to loadSessions() in SessionViewModel!")
            return
        }

        try {
            _uiState.value = _uiState.value.copy(isLoading =  true)
            _uiState.value = _uiState.value.copy(error = null)

            dataRepository.getSessions(courseId, onComplete = { sessionList ->
                _uiState.value = _uiState.value.copy(sessions = sessionList, isLoading = false)
            })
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
}