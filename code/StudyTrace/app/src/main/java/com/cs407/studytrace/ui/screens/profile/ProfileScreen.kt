package com.cs407.studytrace.ui.screens.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection

@Composable
fun ProfileScreen(
    onSignOut: () -> Unit,
) {
    PlaceholderScaffold(title = "Profile") {
        PlaceholderSection("Account info")
        PlaceholderSection("Weekly goal + settings")
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}
