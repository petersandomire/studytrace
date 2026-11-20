package com.cs407.studytrace.data.repository

import com.cs407.studytrace.Helpers.AuthenticatedUser
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest

sealed class ChangeNameRes{
    data class Success(val user: AuthenticatedUser) : ChangeNameRes()
    data object Failed : ChangeNameRes()
}

enum class AuthError {
    EmailInUse,
    WrongCredentials,
    WeakPassword,
    TooManyAttempts,
    Unknown,
    PasswordMismatch,
    InvalidEmail,
    InvalidPassword
}

class authRepository( private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    suspend fun signUp(
        email: String,
        password: String,
        name: String? = null,
        onResult: (Result<AuthenticatedUser>) -> Unit
    ) {
        val trimmedEmail = email.trim()
        auth.createUserWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val authUser = auth.currentUser
                    if (authUser != null) {
                        val displayName = name?.trim()?.takeIf { it.isNotEmpty() } ?: trimmedEmail.split("@")[0]
                        changeName(displayName) { nameResult ->
                            val name = when (nameResult) {
                                is ChangeNameRes.Success -> nameResult.user.displayName
                                else -> null
                            }
                            onResult(Result.success(AuthenticatedUser(authUser.uid, name)))
                        }
                    }
                    else {
                        onResult(Result.failure(AuthException(AuthError.Unknown)))
                    }
                } else {
                    onResult(Result.failure(AuthException(task.exception.toAuthError())))
                }
            }
    }


    suspend fun signIn(
        email: String,
        password: String,
        onResult: (Result<AuthenticatedUser>) -> Unit
    ) {
        val trimmedEmail = email.trim()
        auth.signInWithEmailAndPassword(trimmedEmail, password).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val authUser = auth.currentUser
                if (authUser != null) {
                    onResult(
                        Result.success(
                            AuthenticatedUser(
                                authUser.uid,
                                authUser.displayName
                            )
                        )
                    )
                }else{
                    onResult(Result.failure(AuthException(AuthError.Unknown)))
                }
            } else {
                onResult(Result.failure(AuthException(task.exception.toAuthError())))
            }
        }
    }

    suspend fun signOut(){
        auth.signOut()
    }

    suspend fun getCurrentUser(): AuthenticatedUser? {
        val user = auth.currentUser
        if (user != null) {
            return AuthenticatedUser(user.uid, user.displayName)
        } else{ return null }
    }

    fun changeName(newName: String, onResult: (ChangeNameRes) -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            onResult(ChangeNameRes.Failed)
            return
        }
        val trimmedName = newName.trim()
        val request = UserProfileChangeRequest.Builder().setDisplayName(trimmedName).build()

        user.updateProfile(request).addOnCompleteListener { task ->
            when {
                task.isSuccessful -> onResult(
                    ChangeNameRes.Success(
                        AuthenticatedUser(uid = user.uid, displayName = trimmedName)
                    )
                )
                else -> onResult(ChangeNameRes.Failed)
            }
        }
    }

    class AuthException(val error: AuthError) : Exception(error.name)

    private fun Exception?.toAuthError() = when (this) {
        is FirebaseAuthUserCollisionException -> AuthError.EmailInUse
        is FirebaseAuthWeakPasswordException -> AuthError.WeakPassword
        is FirebaseAuthInvalidCredentialsException -> AuthError.WrongCredentials
        is FirebaseTooManyRequestsException -> AuthError.TooManyAttempts
        is FirebaseAuthInvalidUserException -> AuthError.WrongCredentials
        else -> AuthError.Unknown
    }

}

