package com.cs407.studytrace.navigation

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Every screen (and every nested graph) gets one @Serializable route type.
// Objects = screens with no arguments. Data classes = screens that need input.
// ---------------------------------------------------------------------------

// Nested graphs
@Serializable data object AuthGraph   // sign-in / sign-up, shown before Home
@Serializable data object MainGraph   // everything after you're signed in

// Auth flow
@Serializable data object SignInRoute
@Serializable data object SignUpRoute

// Bottom-nav tabs
@Serializable data object HomeRoute
@Serializable data object CoursesRoute
@Serializable data object CalendarRoute
@Serializable data object ProfileRoute

// Screens pushed on top of the tabs (bottom bar hidden)
@Serializable data class CourseDetailRoute(val courseId: String)
@Serializable data object RecapRoute   // weekly recap charts (T-32)

// Study session flow (T-10): prep -> active timer -> photo -> review.
// SessionRoute is the prep screen; the later steps share its SessionViewModel.
@Serializable data class SessionRoute(val courseId: String? = null)
@Serializable data class LobbyRoute(val courseId: String,val code: String)
// Timer screen
@Serializable data class ActiveSessionRoute(
    val courseId: String,
    val title: String,
    val startedAtMillis: Long,
)
// Photo step: also carries the planned and studied time
@Serializable data class SessionPhotoRoute(
    val courseId: String,
    val title: String,
    val startedAtMillis: Long,
    val plannedSeconds: Int,
    val studiedSeconds: Int,
)
// Review step: everything needed to save the session
@Serializable data class SessionReviewRoute(
    val courseId: String,
    val title: String,
    val startedAtMillis: Long,
    val plannedSeconds: Int,
    val studiedSeconds: Int,
    val photoPath: String? = null,
)
