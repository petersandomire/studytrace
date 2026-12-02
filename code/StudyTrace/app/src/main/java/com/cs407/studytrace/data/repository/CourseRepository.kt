package com.cs407.studytrace.data.repository

import android.content.Context
import com.cs407.studytrace.Helpers.sortCourses
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.local.SessionDao
import com.cs407.studytrace.data.model.Course
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant

/**
 * The signed-in user's courses, stored in the Firestore "Course" collection (one document per course).
 *
 * Firestore keeps a copy of these documents on the phone, so the list still loads offline and
 * add/rename/delete show up right away. Changes made offline are sent once the phone reconnects.
 */
class CourseRepository(
    private val sessionDao: SessionDao,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /** Emits this user's courses (A to Z) now and again every time one is added, changed or deleted. */
    fun observeCourses(userId: String): Flow<List<Course>> = callbackFlow {
        val registration = courses()
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // e.g. permission denied; the ViewModel shows an error and can retry
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { document ->
                    // Use the document id, in case an older course was saved without its courseId
                    document.toObject(Course::class.java)?.copy(courseId = document.id)
                }
                trySend(sortCourses(list))
            }
        awaitClose { registration.remove() }
    }

    /** Creates a course. The document id is made on the phone, so this works offline too. */
    suspend fun addCourse(
        userId: String,
        name: String,
        title: String,
        color: Int,
        canvasLabel: String,
    ): Course {
        val document = courses().document()
        val course = Course(
            courseId = document.id,
            userId = userId,
            courseName = name,
            color = color,
            ownerId = userId,
            createdAt = Instant.now().toString(),
            courseTitle = title,
            canvasLabel = canvasLabel,
        )
        waitForServer(document.set(course))
        return course
    }

    /** Saves a renamed or recolored course over its old document. */
    suspend fun updateCourse(course: Course) {
        waitForServer(courses().document(course.courseId).set(course))
    }

    /**
     * Deletes a course and every session saved under it, from the phone (Room) and from Firestore.
     * Sessions are removed from Room first so Home, the course list and the recap update right away.
     */
    suspend fun deleteCourse(course: Course) {
        sessionDao.deleteSessionsForCourse(course.userId, course.courseId)

        // One batch, so the course and its sessions are removed together
        val batch = firestore.batch()
        batch.delete(courses().document(course.courseId))
        // Offline, this reads the phone's copy instead of the server
        val sessions = withTimeoutOrNull(TIMEOUT_MILLIS) {
            firestore.collection("Session")
                .whereEqualTo("userId", course.userId)
                .whereEqualTo("courseId", course.courseId)
                .get()
                .await()
        }
        sessions?.documents?.forEach { batch.delete(it.reference) }
        waitForServer(batch.commit())
    }

    // The Firestore collection that holds every course
    private fun courses() = firestore.collection("Course")

    /**
     * Firestore applies a write on the phone right away, but its task only finishes once the server has it.
     * Wait a few seconds for that; if the phone is offline the write stays queued and is sent later.
     * Real failures (like permission denied) still throw so the screen can say it wasn't saved.
     */
    private suspend fun waitForServer(task: Task<*>) {
        withTimeoutOrNull(TIMEOUT_MILLIS) { task.await() }
    }

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L

        // Builds the repository with the app's Room database
        fun create(context: Context): CourseRepository =
            CourseRepository(AppDatabase.getDatabase(context).sessionDao())
    }
}
