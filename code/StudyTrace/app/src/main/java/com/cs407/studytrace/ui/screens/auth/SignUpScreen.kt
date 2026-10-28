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

/** Placeholder sign-up. "Create account" skips straight to Home for now. */
@Composable
fun SignUpScreen(
    onSignUp: () -> Unit,
    onBack: () -> Unit,
) {
    PlaceholderScaffold(title = "Create account", onBack = onBack) {
        Text("Start tracing your study time", style = MaterialTheme.typography.headlineSmall)
        PlaceholderSection("Name, email + password fields")
        Button(onClick = onSignUp, modifier = Modifier.fillMaxWidth()) {
            Text("Create account")
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Already have an account? Sign in")
        }
    }
}
