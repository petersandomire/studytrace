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

    fun onEmailChange(email: String) { uiState = uiState.copy(email = email, error = null) }
    fun onPasswordChange(password: String) {uiState=uiState.copy(password=password)}
    fun onPasswordConfirmationChange(passwordConfirmation: String) {uiState=uiState.copy(passwordConfirmation=passwordConfirmation)}

    fun onSignInSubmit(){
        if (uiState.isLoading) return
        if (emailChecker(uiState.email) != EmailResult.Valid) {
            uiState = uiState.copy(error = AuthError.WrongCredentials)
            return
        }
        if (uiState.password.isEmpty()) {
            uiState = uiState.copy(error = AuthError.WrongCredentials)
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
        val emailRes = emailChecker(uiState.email)
        if (emailRes != EmailResult.Valid) {
            when (emailRes) {
                EmailResult.Empty -> uiState.copy(error = AuthError.WrongCredentials)
                EmailResult.Invalid -> uiState.copy(error = AuthError.WrongCredentials)
                EmailResult.Valid -> {uiState.copy(email = uiState.email)}
            }
        } else {
            when (checkPassword(uiState.password)) {
                PasswordResult.Valid -> {}
                PasswordResult.Short -> {
                    uiState = uiState.copy(error = AuthError.WeakPassword); return
                }

                else -> {
                    uiState = uiState.copy(error = AuthError.WrongCredentials); return
                }
            }
            if (uiState.password != uiState.passwordConfirmation) {
                uiState = uiState.copy(error = AuthError.PasswordMismatch)
                return
            }
            uiState = uiState.copy(isLoading = true, error = null)
            viewModelScope.launch {
                repository.signUp(uiState.email, uiState.password) { result ->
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
    }
}