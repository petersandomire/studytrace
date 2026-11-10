package com.cs407.studytrace.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.data.local.AppDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SessionState(
    val sessions: List<Session> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class SessionViewModel(
    application: Application,
    private val repository: SessionRepository = SessionRepository(AppDatabase.getDatabase(application).sessionDao())
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SessionState())
    val uiState = _uiState.asStateFlow()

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
                    _uiState.value = _uiState.value.copy(sessions = sessionList, isLoading = false)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    fun addSession(
        courseId: String,
        userId: String,
        title: String,
        durationSeconds: Long = 0L,
        targetDurationSeconds: Long = 0L,
        startTimeMillis: Long = 0L,
        endTimeMillis: Long = 0L,
        photoUrls: List<String> = emptyList()
    ) {
        if (courseId.isBlank() || userId.isBlank() || title.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Invalid session arguments")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val newSession = Session(
                    courseId = courseId,
                    userId = userId,
                    title = title,
                    durationSeconds = durationSeconds,
                    targetDurationSeconds = targetDurationSeconds,
                    startTimeMillis = startTimeMillis,
                    endTimeMillis = endTimeMillis,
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
}
