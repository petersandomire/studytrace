package com.cs407.studytrace.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cs407.studytrace.data.AuthViewModel
import com.cs407.studytrace.ui.screens.auth.SignInScreen
import com.cs407.studytrace.ui.screens.auth.SignUpScreen
import com.cs407.studytrace.ui.screens.calendar.CalendarScreen
import com.cs407.studytrace.ui.screens.courses.CourseDetailScreen
import com.cs407.studytrace.ui.screens.courses.CoursesScreen
import com.cs407.studytrace.ui.screens.home.HomeScreen
import com.cs407.studytrace.ui.screens.profile.ProfileScreen
import com.cs407.studytrace.ui.screens.session.SessionScreen

@Composable
fun StudyTraceApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Only the four tabs show the bottom bar. Sign-in, sign-up, course detail
    // and session are full-screen.
    val showBottomBar = topLevelTabs.any { tab ->
        currentDestination?.hasRoute(tab.route::class) == true
    }

    Scaffold(
        // Each screen draws its own top bar and handles the status bar itself,
        // so this outer Scaffold should only reserve space for the bottom bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy
                            ?.any { it.hasRoute(tab.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            // TODO (auth milestone): start at MainGraph when a Firebase user is already signed in.
            startDestination = AuthGraph,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            // ---------------- Auth flow ----------------
            navigation<AuthGraph>(startDestination = SignInRoute) {
                composable<SignInRoute> {
                    SignInScreen(
                        onSignIn = { navController.enterMainApp() },
                        onCreateAccount = { navController.navigate(SignUpRoute) },
                    )
                }
                composable<SignUpRoute> {
                    SignUpScreen(
                        onSignUp = { navController.enterMainApp() },
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            // ---------------- Main app ----------------
            navigation<MainGraph>(startDestination = HomeRoute) {
                composable<HomeRoute> {
                    HomeScreen(
                        onStartSession = { courseId -> navController.navigate(SessionRoute(courseId)) },
                        onOpenProfile = { navController.navigateToTab(ProfileRoute) },
                    )
                }
                composable<CoursesRoute> {
                    CoursesScreen(
                        onCourseClick = { courseId -> navController.navigate(CourseDetailRoute(courseId)) },
                    )
                }
                composable<CalendarRoute> {
                    CalendarScreen()
                }
                composable<ProfileRoute> {
                    val authViewModel: AuthViewModel = viewModel()
                    ProfileScreen(
                        onSignOut = {
                            authViewModel.signOut()
                            navController.signOut()
                        },
                    )
                }

                // Pushed on top of the tabs
                composable<CourseDetailRoute> { entry ->
                    val route = entry.toRoute<CourseDetailRoute>()
                    CourseDetailScreen(
                        courseId = route.courseId,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable<SessionRoute> { entry ->
                    val route = entry.toRoute<SessionRoute>()
                    SessionScreen(
                        courseId = route.courseId,
                        onEndSession = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}

/**
 * Standard bottom-nav behavior:
 * - pop back to Home so tabs don't pile up on the back stack
 * - save the tab you're leaving and restore the one you're going to
 *   (e.g. an open course detail is still there when you return to Courses)
 * - don't push a second copy of a tab you're already on
 */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo<HomeRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Leave the auth flow for good, so Back from Home exits the app instead of returning to sign-in. */
private fun NavHostController.enterMainApp() {
    navigate(MainGraph) {
        popUpTo<AuthGraph> { inclusive = true }
    }
}

/** Clear the whole main app off the back stack and return to sign-in. */
private fun NavHostController.signOut() {
    navigate(AuthGraph) {
        popUpTo<MainGraph> { inclusive = true }
    }
}
