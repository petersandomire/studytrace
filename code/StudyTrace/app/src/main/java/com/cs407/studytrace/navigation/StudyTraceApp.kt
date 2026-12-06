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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cs407.studytrace.data.viewModel.AuthViewModel
import com.cs407.studytrace.data.viewModel.CourseViewModel
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.ui.screens.auth.SignInScreen
import com.cs407.studytrace.ui.screens.auth.SignUpScreen
import com.cs407.studytrace.ui.screens.calendar.CalendarScreen
import com.cs407.studytrace.ui.screens.courses.CourseDetailScreen
import com.cs407.studytrace.ui.screens.courses.CoursesScreen
import com.cs407.studytrace.ui.screens.courses.courseLabel
import com.cs407.studytrace.ui.screens.home.HomeScreen
import com.cs407.studytrace.ui.screens.profile.ProfileScreen
import com.cs407.studytrace.ui.screens.recap.RecapScreen
import com.cs407.studytrace.ui.screens.session.ActiveSessionScreen
import com.cs407.studytrace.ui.screens.session.LobbyScreen
import com.cs407.studytrace.ui.screens.session.SessionPhotoScreen
import com.cs407.studytrace.ui.screens.session.SessionPrepScreen
import com.cs407.studytrace.ui.screens.session.SessionReviewScreen
import com.google.firebase.auth.FirebaseAuth

@Composable
fun StudyTraceApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val startDestination: Any = remember {
        if (FirebaseAuth.getInstance().currentUser != null) MainGraph else AuthGraph
    }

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
            startDestination = startDestination,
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
                composable<HomeRoute> { entry ->
                    // Keyed by user so each account gets its own dashboard
                    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    val courseVm = navController.courseViewModel(entry)
                    val courseState by courseVm.uiState.collectAsStateWithLifecycle()
                    HomeScreen(
                        onStartSession = { courseId -> navController.navigate(SessionRoute(courseId)) },
                        onOpenProfile = { navController.navigateToTab(ProfileRoute) },
                        onOpenCourse = { courseId -> navController.navigate(CourseDetailRoute(courseId)) },
                        onOpenCalendar = { navController.navigateToTab(CalendarRoute) },
                        onOpenCourses = { navController.navigateToTab(CoursesRoute) },
                        onOpenRecap = { navController.navigate(RecapRoute) },
                        courses = courseState.courses,
                        coursesLoading = courseState.isLoading,
                        coursesLoadFailed = courseState.loadFailed,
                        onRetryCourses = courseVm::retry,
                        viewModel = viewModel(key = "dashboard-$uid"),
                    )
                }
                composable<CoursesRoute> { entry ->
                    CoursesScreen(
                        onCourseClick = { courseId -> navController.navigate(CourseDetailRoute(courseId)) },
                        courseViewModel = navController.courseViewModel(entry),
                    )
                }
                composable<CalendarRoute> {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    CalendarScreen(viewModel = viewModel(key = "calendar-$uid"))
                }
                composable<ProfileRoute> {
                    val authViewModel: AuthViewModel = viewModel()
                    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    ProfileScreen(
                        onSignOut = {
                            authViewModel.signOut()
                            navController.signOut()
                        },
                        onOpenCalendar = { navController.navigateToTab(CalendarRoute) },
                        onOpenRecap = { navController.navigate(RecapRoute) },
                        // Keyed by user like the Calendar tab, so a saved tab state never shows the last account's profile
                        viewModel = viewModel(key = "profile-$uid"),
                    )
                }

                // Pushed on top of the tabs
                composable<CourseDetailRoute> { entry ->
                    val route = entry.toRoute<CourseDetailRoute>()
                    CourseDetailScreen(
                        courseId = route.courseId,
                        onBack = { navController.popBackStack() },
                        onStartSession = { courseId -> navController.navigate(SessionRoute(courseId)) },
                        courseViewModel = navController.courseViewModel(entry),
                    )
                }

                composable<RecapRoute> { entry ->
                    val courseState by navController.courseViewModel(entry).uiState.collectAsStateWithLifecycle()
                    RecapScreen(
                        onBack = { navController.popBackStack() },
                        courses = courseState.courses,
                    )
                }

                // ---------------- Study session flow (T-10) ----------------
                // Prep -> active timer -> photo -> review. All four share the SessionViewModel that
                // belongs to the prep screen, so the running timer carries across the screens.
                composable<SessionRoute> { entry ->
                    val route = entry.toRoute<SessionRoute>()
                    val courseVm = navController.courseViewModel(entry)
                    val courseState by courseVm.uiState.collectAsStateWithLifecycle()
                    SessionPrepScreen(
                        initialCourseId = route.courseId,
                        courses = courseState.courses,
                        coursesLoading = courseState.isLoading,
                        coursesLoadFailed = courseState.loadFailed,
                        onRetryCourses = courseVm::retry,
                        onStart = { courseId, title, startedAtMillis ->
                            navController.navigate(ActiveSessionRoute(courseId, title, startedAtMillis))
                        },
                        onOpenLobby = { courseId, code -> navController.navigate(LobbyRoute(courseId, code)) },
                        onBack = { navController.popBackStack() },
                        // No courses yet: close the session flow and open the Courses tab
                        onOpenCourses = {
                            navController.leaveSession()
                            navController.navigateToTab(CoursesRoute)
                        },
                    )
                }
                composable<LobbyRoute> { entry ->
                    val route = entry.toRoute<LobbyRoute>()
                    LobbyScreen(
                        onStarted = { title, startedAtMillis ->
                            navController.navigate(ActiveSessionRoute(route.courseId, title, startedAtMillis)) {
                                popUpTo<LobbyRoute> { inclusive = true }
                            }
                        },
                        onLeft = { navController.leaveSession() },
                        sessionViewModel = navController.sessionFlowViewModel(entry),
                    )
                }
                composable<ActiveSessionRoute> { entry ->
                    val route = entry.toRoute<ActiveSessionRoute>()
                    val courseState by navController.courseViewModel(entry).uiState.collectAsStateWithLifecycle()
                    ActiveSessionScreen(
                        courseName = courseLabel(route.courseId, courseState.courses),
                        title = route.title,
                        onFinished = { plannedSeconds, studiedSeconds ->
                            navController.navigate(
                                SessionPhotoRoute(
                                    route.courseId,
                                    route.title,
                                    route.startedAtMillis,
                                    plannedSeconds,
                                    studiedSeconds,
                                )
                            ) {
                                // The timer is over, so Back from the photo step shouldn't reopen it
                                popUpTo<ActiveSessionRoute> { inclusive = true }
                            }
                        },
                        onDiscard = { navController.leaveSession() },
                        sessionViewModel = navController.sessionFlowViewModel(entry),
                    )
                }
                composable<SessionPhotoRoute> { entry ->
                    val route = entry.toRoute<SessionPhotoRoute>()
                    SessionPhotoScreen(
                        onContinue = { photoPath ->
                            navController.navigate(
                                SessionReviewRoute(
                                    route.courseId,
                                    route.title,
                                    route.startedAtMillis,
                                    route.plannedSeconds,
                                    route.studiedSeconds,
                                    photoPath = photoPath,
                                )
                            )
                        },
                        onDiscard = { navController.leaveSession() },
                    )
                }
                composable<SessionReviewRoute> { entry ->
                    val route = entry.toRoute<SessionReviewRoute>()
                    val courseState by navController.courseViewModel(entry).uiState.collectAsStateWithLifecycle()
                    SessionReviewScreen(
                        courseId = route.courseId,
                        courseName = courseLabel(route.courseId, courseState.courses),
                        title = route.title,
                        startedAtMillis = route.startedAtMillis,
                        plannedSeconds = route.plannedSeconds,
                        studiedSeconds = route.studiedSeconds,
                        photoPath = route.photoPath,
                        onSaved = { navController.finishSession(route.courseId) },
                        onBack = { navController.popBackStack() },
                        onDiscard = { navController.leaveSession() },
                        sessionViewModel = navController.sessionFlowViewModel(entry),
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

/**
 * The SessionViewModel shared by every screen in the session flow. It belongs to the prep
 * screen's back stack entry, so it (and the running timer) lives until the whole flow is closed.
 */
@Composable
private fun NavHostController.sessionFlowViewModel(entry: NavBackStackEntry): SessionViewModel {
    val prepEntry = remember(entry) { getBackStackEntry<SessionRoute>() }
    return viewModel(viewModelStoreOwner = prepEntry)
}



/**
 * The CourseViewModel shared by every screen in the main app (T-38). It belongs to the MainGraph
 * back stack entry, so there is one course list per signed-in user, and it is cleared on sign out.
 */
@Composable
private fun NavHostController.courseViewModel(entry: NavBackStackEntry): CourseViewModel {
    val mainEntry = remember(entry) { getBackStackEntry<MainGraph>() }
    return viewModel(viewModelStoreOwner = mainEntry)
}

/** Close the whole session flow (prep screen included) without saving. */
private fun NavHostController.leaveSession() {
    popBackStack<SessionRoute>(inclusive = true)
}

/**
 * After a session is saved: close the session flow, then show the course it was saved under.
 * If the flow was started from that course's detail screen, this just returns to it.
 */
private fun NavHostController.finishSession(courseId: String) {
    popBackStack<SessionRoute>(inclusive = true)
    val current = currentBackStackEntry
    val alreadyOnCourse = current != null &&
            current.destination.hasRoute(CourseDetailRoute::class) &&
            current.toRoute<CourseDetailRoute>().courseId == courseId
    if (!alreadyOnCourse) {
        navigate(CourseDetailRoute(courseId))
    }
}