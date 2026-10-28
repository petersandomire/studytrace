package com.cs407.studytrace.ui.screens.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection

/**
 * Placeholder sign-in. "Sign in" skips straight to Home for now; the
 * Firebase Auth work replaces the section below with real fields.
 */
@Composable
fun SignInScreen(
    onSignIn: () -> Unit,
    onCreateAccount: () -> Unit,
) {
    PlaceholderScaffold(title = "Sign in") {
        Text("Welcome back to StudyTrace", style = MaterialTheme.typography.headlineSmall)
        PlaceholderSection("Email + password fields")
        Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
            Text("Sign in")
        }
        TextButton(onClick = onCreateAccount, modifier = Modifier.fillMaxWidth()) {
            Text("Don't have an account? Sign up")
        }
    }
}
