package com.cs407.studytrace.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.cs407.studytrace.Helpers.DEFAULT_WEEKLY_GOAL_HOURS
import com.cs407.studytrace.Helpers.MAX_WEEKLY_GOAL_HOURS
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** What Home and the Profile tab show about the signed-in user. */
data class UserProfile(
    val displayName: String = "",
    val email: String = "",
    val memberSinceMillis: Long = 0L,
    val weeklyGoalHours: Int = DEFAULT_WEEKLY_GOAL_HOURS,
)

/**
 * The user's display name and weekly study goal.
 *
 * The display name lives in Firebase Auth. The weekly goal is saved to Firestore at
 * users/{uid}/private/profile (next to the Canvas feed link) so it follows the user to a new phone.
 * Both are also kept in SharedPreferences, so Home and Profile can show them offline and both
 * screens update as soon as either one is changed.
 */
class ProfileRepository(
    private val prefs: SharedPreferences,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val authRepo: authRepository = authRepository(auth),
) {
    /** Emits the profile now and again every time the saved name or goal changes. */
    fun observeProfile(userId: String): Flow<UserProfile> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            // key is null when the whole file is cleared
            if (key == null || key.endsWith(userId)) trySend(readProfile(userId))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(readProfile(userId))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /**
     * Pulls the latest name from Firebase Auth and the goal from Firestore.
     * If the phone is offline, the saved copies are kept.
     */
    suspend fun refresh(userId: String) {
        val user = auth.currentUser?.takeIf { it.uid == userId } ?: return

        bestEffort { user.reload().await() }
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.let { name ->
            prefs.edit().putString(KEY_NAME + userId, name).apply()
        }

        val goal = bestEffort { profileDoc(userId).get().await().getLong(FIELD_WEEKLY_GOAL) }
        if (goal != null && goal in 1L..MAX_WEEKLY_GOAL_HOURS.toLong()) {
            prefs.edit().putInt(KEY_GOAL + userId, goal.toInt()).apply()
        }
    }

    /** Saves a new display name to Firebase Auth. Returns false if it couldn't be saved (for example, offline). */
    suspend fun updateDisplayName(userId: String, newName: String): Boolean {
        val result = withTimeoutOrNull(TIMEOUT_MILLIS) {
            suspendCancellableCoroutine<ChangeNameRes> { continuation ->
                authRepo.changeName(newName) { if (continuation.isActive) continuation.resume(it) }
            }
        }
        if (result !is ChangeNameRes.Success) return false
        prefs.edit().putString(KEY_NAME + userId, result.user.displayName ?: newName).apply()
        return true
    }

    /**
     * Saves the weekly goal on the phone right away, then to Firestore.
     * Firestore keeps the write queued and sends it later if the phone is offline.
     */
    suspend fun updateWeeklyGoal(userId: String, hours: Int) {
        prefs.edit().putInt(KEY_GOAL + userId, hours).apply()
        bestEffort {
            profileDoc(userId).set(mapOf(FIELD_WEEKLY_GOAL to hours), SetOptions.merge()).await()
        }
    }

    // Builds the profile from the saved copy and Firebase Auth
    private fun readProfile(userId: String): UserProfile {
        val user = auth.currentUser?.takeIf { it.uid == userId }
        val email = user?.email.orEmpty()
        val name = prefs.getString(KEY_NAME + userId, null)
            ?: user?.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore('@')
        return UserProfile(
            displayName = name,
            email = email,
            memberSinceMillis = user?.metadata?.creationTimestamp ?: 0L,
            weeklyGoalHours = prefs.getInt(KEY_GOAL + userId, DEFAULT_WEEKLY_GOAL_HOURS),
        )
    }

    // The Firestore document that stores the weekly goal
    private fun profileDoc(userId: String) =
        firestore.collection("users").document(userId).collection("private").document("profile")

    /** Runs a network call with a time limit. Returns null instead of throwing if it fails or times out. */
    private suspend fun <T> bestEffort(block: suspend () -> T): T? =
        try {
            withTimeout(TIMEOUT_MILLIS) { block() }
        } catch (_: TimeoutCancellationException) {
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    companion object {
        private const val KEY_NAME = "display_name_"
        private const val KEY_GOAL = "weekly_goal_hours_"
        private const val FIELD_WEEKLY_GOAL = "weeklyGoalHours"
        private const val TIMEOUT_MILLIS = 5_000L

        // Builds the repository with its own SharedPreferences file
        fun create(context: Context): ProfileRepository =
            ProfileRepository(context.getSharedPreferences("user_profile", Context.MODE_PRIVATE))
    }
}
