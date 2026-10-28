package com.cs407.studytrace.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.ui.graphics.vector.ImageVector

/** One entry in the bottom navigation bar. */
data class TopLevelTab(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/** Order here = order in the bottom bar. */
val topLevelTabs = listOf(
    TopLevelTab("Home", HomeRoute, Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelTab(
        "Courses",
        CoursesRoute,
        Icons.AutoMirrored.Filled.MenuBook,
        Icons.AutoMirrored.Outlined.MenuBook,
    ),
    TopLevelTab("Calendar", CalendarRoute, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TopLevelTab("Profile", ProfileRoute, Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle),
)
