package com.cs407.studytrace.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cs407.studytrace.Helpers.AuthenticatedUser
import com.cs407.studytrace.R
import com.cs407.studytrace.Helpers.EmailResult
import com.cs407.studytrace.Helpers.PasswordResult
import com.cs407.studytrace.Helpers.emailChecker
import com.cs407.studytrace.Helpers.checkPassword
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException

@Composable
fun LoginPage(
    onAuthenticated: (AuthenticatedUser) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.email_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.password_hint)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val emailResult = emailChecker(email)
                val passwordResult = checkPassword(password)
                if (emailResult != EmailResult.Valid || passwordResult != PasswordResult.Valid) {
                    errorMessage = when{
                        emailResult != EmailResult.Valid -> when(emailResult) {
                            EmailResult.Empty -> "Email is empty"
                            EmailResult.Invalid -> "Invalid Email Format"
                            EmailResult.Valid -> "Valid Email Format"
                        }
                        passwordResult != PasswordResult.Valid -> when(passwordResult) {
                            PasswordResult.Empty -> "Password is empty"
                            PasswordResult.Invalid -> "Password should contain at least one lowercase letter, one uppercase letter, and one digit"
                            PasswordResult.Short -> "Password is too short (less than 6 characters)"
                            PasswordResult.Valid -> "Valid Password Format"
                        }
                        else -> null
                    }
                    return@Button
                }

                val auth = FirebaseAuth.getInstance()
                auth.createUserWithEmailAndPassword(email.trim(), password)
                    .addOnCompleteListener { createTask ->
                        val error = createTask.exception
                        val accountExists = error is FirebaseAuthUserCollisionException &&
                                error.errorCode == "ERROR_EMAIL_ALREADY_IN_USE"
                        if (createTask.isSuccessful) {
                            val firebaseUser  =  auth.currentUser
                            if (firebaseUser != null) {
                                val authenticatedUser = AuthenticatedUser(
                                    uid = firebaseUser.uid ,
                                    displayName = firebaseUser.displayName
                                )
                                onAuthenticated(authenticatedUser)
                            }
                            else{
                                errorMessage = "Cant read user safely"
                            }
                        } else if (accountExists) {
                            auth.signInWithEmailAndPassword(email.trim(), password)
                                .addOnCompleteListener { signInTask ->
                                    if (signInTask.isSuccessful) {
                                        val firebaseUser = auth.currentUser
                                        if (firebaseUser != null) {
                                            val authenticatedUser = AuthenticatedUser(
                                                uid = firebaseUser.uid ,
                                                displayName = firebaseUser.displayName
                                            )
                                            onAuthenticated(authenticatedUser)
                                        }
                                        else{
                                            errorMessage = "Cant read user safely"
                                        }
                                    } else {
                                        errorMessage = "Sign in failed"
                                    }
                                }
                        } else {
                            errorMessage = "Creation failed"
                        }
                    }
                // flow shown in Milestone 2, Steps 5-6 here.

            },
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(stringResource(R.string.signup_button))
        }
    }
}
