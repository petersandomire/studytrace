package com.cs407.studytrace.data

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.AuthError
import com.cs407.studytrace.Helpers.AuthenticatedUser
import com.cs407.studytrace.Helpers.EmailResult
import com.cs407.studytrace.Helpers.PasswordResult
import com.cs407.studytrace.Helpers.authRepository
import com.cs407.studytrace.Helpers.checkPassword
import com.cs407.studytrace.Helpers.emailChecker

import kotlinx.coroutines.launch


data class AuthUiState(
    val email:String="",
    val password:String="",
    val passwordConfirmation:String="",
    val name:String?="",
    val isLoading:Boolean=false,
    val error : AuthError? = null,
    val signInUser: AuthenticatedUser? = null,
)

class AuthViewModel : ViewModel() {
    private val repository = authRepository()

    var uiState by mutableStateOf(AuthUiState())
        private set

    fun onNameChange(name: String) { uiState = uiState.copy(name = name, error = null) }
    fun onEmailChange(email: String) { uiState = uiState.copy(email = email, error = null) }
    fun onPasswordChange(password: String) { uiState = uiState.copy(password = password, error = null) }
    fun onPasswordConfirmationChange(passwordConfirmation: String) {
        uiState = uiState.copy(passwordConfirmation = passwordConfirmation, error = null)
    }

    fun onSignInSubmit(){
        if (uiState.isLoading) return
        val inputError = when {
            emailChecker(uiState.email) != EmailResult.Valid -> AuthError.InvalidEmail
            uiState.password.isEmpty() -> AuthError.WrongCredentials
            else -> null
        }
        if (inputError != null) {
            uiState = uiState.copy(error = inputError)
            return
        }
        uiState = uiState.copy(isLoading = true, error = null)
        viewModelScope.launch {
            repository.signIn(uiState.email, uiState.password) { result ->
                result.onSuccess {
                    uiState = uiState.copy(signInUser = it, isLoading = false)
                }
                result.onFailure { e ->
                    val error = (e as? authRepository.AuthException)?.error ?: AuthError.Unknown
                    uiState = uiState.copy(error = error, isLoading = false)
                }
            }
        }
    }
    fun onSignUpSubmit() {
        if (uiState.isLoading) return
        val passwordResult = checkPassword(uiState.password)
        val inputError = when {
            emailChecker(uiState.email) != EmailResult.Valid -> AuthError.InvalidEmail
            passwordResult == PasswordResult.Empty || passwordResult == PasswordResult.Short -> AuthError.WeakPassword
            passwordResult == PasswordResult.Invalid -> AuthError.InvalidPassword
            uiState.password != uiState.passwordConfirmation -> AuthError.PasswordMismatch
            else -> null
        }
        if (inputError != null) {
            uiState = uiState.copy(error = inputError)
            return
        }
        uiState = uiState.copy(isLoading = true, error = null)
        viewModelScope.launch {
            repository.signUp(uiState.email, uiState.password, uiState.name) { result ->
                result.onSuccess {
                    uiState = uiState.copy(signInUser = it, isLoading = false)
                }
                result.onFailure { e ->
                    val error = (e as? authRepository.AuthException)?.error ?: AuthError.Unknown
                    uiState = uiState.copy(error = error, isLoading = false)
                }
            }
        }
    }
    fun signOut() {
        viewModelScope.launch {
           repository.signOut()
            uiState = AuthUiState()
        }
    }
}