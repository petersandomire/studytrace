package com.cs407.studytrace

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.studytrace.Helpers.useDarkTheme
import com.cs407.studytrace.data.repository.ThemeRepository
import com.cs407.studytrace.ui.theme.StudyTraceTheme
import com.cs407.studytrace.navigation.StudyTraceApp
import android.Manifest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Need this for notifications
        // CITE: Gemini provided this permission check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)

            }
        }
        enableEdgeToEdge()
        // The Appearance setting from the Profile tab (T-39)
        val themeRepository = ThemeRepository.create(this)
        setContent {
            val themeModeFlow = remember { themeRepository.observeThemeMode() }
            val themeMode by themeModeFlow.collectAsStateWithLifecycle(themeRepository.currentThemeMode())
            StudyTraceTheme(darkTheme = useDarkTheme(themeMode, isSystemInDarkTheme())) {
                StudyTraceApp()
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    StudyTraceTheme {
        Greeting("Android")
    }
}
