package com.cs407.studytrace.data.model

import com.google.firebase.firestore.FirebaseFirestore

// CITE: Google Gemini Suggested changing the variable types to String and to intialize variables

data class User(
    val userId: String = "",
    val email: String = "",
    val createdAt: String = ""
)
data class Course(
    val courseId: String = "",
    val userId: String =  "",
    val courseName: String = "",
    val color: Int = 0,
    // Question: Do I even need this?
    val ownerId: String = "",
    val createdAt: String = "",
    // Optional full title shown under the short name, e.g. "Foundations of Mobile Systems"
    val courseTitle: String = "",
    // Canvas course tag this course is linked to, so its assignments and exams show on the course page
    val canvasLabel: String = ""
)

data class Session(
    val sessionId: String = "",
    val courseId: String = "",
    val userId: String = "",
    val title: String = "",
    val durationSeconds: Long = 0L,
    val plannedSeconds: Long = 0L,
    val startedAtMillis: Long = 0L,
    val createdAt: String = "",
    // Implement as array of files
    // Jiho said this should be a list of the Photo URLs returned by the Firebase Storage
    val photoUrls: List<String> = emptyList(),
    val lastUpdatedAt: Long = 0,
    val deleted: Boolean = false,
    val jointCode: String="",
    val partnerNames: List<String> =emptyList(),
)

data class Folder(
    val folderId: String = "",
    val courseId: String = "",
    val folderName: String = "",
    val createdAt: String = ""
)


class StudyTraceData {
    // Get the Firestore database
    val studyDatabase = FirebaseFirestore.getInstance()

    fun addCourse(course: Course, onComplete: (Course) -> Unit = {}) {
        // Question to ask group: Should I do null checks and throw an exception?
        // If the course is null, throw an IllegalArgumentException
        if (course == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // CITE: Gemini told me to comment this check out, because the CourseViewModel will
        // create a new Course with an empty courseId

        // If the course id is null, throw an IllegalArgumentException
        /* if (course.courseId.isBlank()) {
            throw IllegalArgumentException("The Course id cannot be null!")
        } */

        // If the user id is null, throw an IllegalArgumentException
        if (course.userId.isBlank()) {
            throw IllegalArgumentException("The User id cannot be null!")
        }

        // For second implementation, Jiho reccommended saving a document instance so that
        // the document id can be accessed by other methods later
        // CITE: These corrections were suggested by Gemini. I used Gemini to explain what both
        // of these lines are doing so that I understand how these tie into the add

        // Create an empty document with a unique document ID
        val documentReference = studyDatabase.collection("Course").document()
        // .copy() creates copy of the course object so that the courseId matches the documentID
        val courseCopy = course.copy(courseId =  documentReference.id)

        // Now instead to avoid blocking, use an addOnSuccessListener
        documentReference.set(courseCopy)
            .addOnSuccessListener {
                onComplete(courseCopy)
            }
    }

    fun getCourses(userId: String, onComplete: (List<Course>) -> Unit) {
        // Check if the user id is null or empty
        if (userId.isNullOrBlank()) {
            throw IllegalArgumentException("The userId passed to getCourses was null!")
        }

        // Store a list of courses to be passed into the callback function
        val courseList = mutableListOf<Course>()

        // CITE: I used Gemini to come up with this line while obtaining all courses
        studyDatabase.collection("Course").whereEqualTo("userId", userId).get()
            .addOnSuccessListener { task ->
                // For all Courses that match the user id, add the course to the mutable list
                for (document in task.documents) {
                    // CITE: I used Gemini to determine how I should convert the document
                    // fetched by the database to a Course object
                    val course = document.toObject(Course::class.java)
                    if (course != null) {
                        courseList.add(course)
                    }
                }
                // Let the callback return the mutable list of courses
                onComplete(courseList)
            }
    }

    // CITE: Gemini said to do the same thing, pass onComplete as a parameter
    fun deleteCourse(course: Course, onComplete: () -> Unit = {}) {
        // If the course is null, throw an IllegalArgumentException
        if (course == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // If the course id is null, throw an IllegalArgumentException
        if (course.courseId.isBlank()) {
            throw IllegalArgumentException("The Course id cannot be null!")
        }

        // CITE: I used Gemini to figure out how to use the database to delete a course with matching courseId
        studyDatabase.collection("Course").document(course.courseId).delete()
            .addOnSuccessListener {
                onComplete()
            }
    }

    // CITE: Gemini told me to have an onComplete parameter for .addOnSuccessListener
    fun getSessions(
        courseId: String,
        userId: String? = null,
        onFailure: (Exception) -> Unit = {},
        onComplete: (List<Session>) -> Unit
    ) {
        if (courseId == null) {
            throw IllegalArgumentException("The courseId passed to getSessions() was null!")
        }

        if (courseId.isBlank()) {
            throw IllegalArgumentException("The courseId passed to getSessions() was blank!")
        }
        // Store a list of courses to be passed into the callback function
        val sessionList = mutableListOf<Session>()

        // Implemented similar logic to getCourses()
        var query = studyDatabase.collection("Session").whereEqualTo("courseId", courseId)
        if (!userId.isNullOrBlank()) {
            query = query.whereEqualTo("userId", userId)
        }
        query.get()
            .addOnSuccessListener { task ->
                for (document in task.documents) {
                    val session = document.toObject(Session::class.java)
                    if (session != null) {
                        sessionList.add(session)
                    }
                }
                onComplete(sessionList)
            }
            .addOnFailureListener { e -> onFailure(e) }
    }

    // For the second implementation, used an addOnSuccessListener instead
    // CITE: Gemini suggested using an onComplete lambda
    fun addSession(
        session: Session,
        onFailure: (Exception) -> Unit = {},
        onComplete: (Session) -> Unit = {}
    ) {
        // If the session is null, throw an IllegalArgumentException
        if (session == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // CITE: Gemini suggested commenting this out because the SessionViewModel creates
        // a new Session with an empty sessionId

        // If the session id is null, throw an IllegalArgumentException
        /* if (session.sessionId.isBlank()) {
            throw IllegalArgumentException("The Course id cannot be null!")
        } */


        if (session.courseId.isBlank()) {
            throw IllegalArgumentException("The Session id cannot be null!")
        }

        val documentReference = studyDatabase.collection("Session").document()
        val sessionCopy = session.copy(sessionId =  documentReference.id)

        documentReference.set(sessionCopy)
            .addOnSuccessListener {
                onComplete(sessionCopy)
            }
            .addOnFailureListener { e -> onFailure(e) }
    }


    // Considered Jiho's comments and added onComplete parameter to implement .addOnSuccessListener() functionality
    // CITE: Most likely Gemini generated these suggestions, so Gemini gave these corrections
    fun deleteSession(session: Session, onComplete: () -> Unit) {

        if (session.sessionId.isBlank()) {
            throw IllegalArgumentException("The Course passed to createCourse() was blank!")
        }

        studyDatabase.collection("Session").document(session.sessionId).delete()
            .addOnSuccessListener {
                onComplete()
            }
    }

    fun addFolder(folder: Folder, onComplete: (Folder) -> Unit = {}) {
        if (folder == null) {
            throw IllegalArgumentException("The folder passed to addFolder() was null!")
        }

        if (folder.folderId.isBlank()) {
            throw IllegalArgumentException("The folderId of the folder object passed to addFolder() was null!")
        }

        if (folder.courseId.isBlank()) {
            throw IllegalArgumentException("The courseId of the folder object passed to addFolder() was null!")
        }

        val documentReference = studyDatabase.collection("Folder").document()
        val folderCopy = folder.copy(folderId = documentReference.id)

        documentReference.set(folderCopy)
            .addOnSuccessListener {
                onComplete(folderCopy)
            }
    }

    fun getFolders(courseId: String, onComplete: (List<Folder>) -> Unit) {
        if (courseId == null) {
            throw IllegalArgumentException("The courseId passed to getFolders() was null!")
        }

        if (courseId.isBlank()) {
            throw IllegalArgumentException("The courseId passed to getFolders() was blank!")
        }

        val folderList = mutableListOf<Folder>()

        studyDatabase.collection("Folder").whereEqualTo("courseId", courseId).get()
            .addOnSuccessListener { task ->
                for (document in task.documents) {
                    val folder = document.toObject(Folder::class.java)
                    if (folder != null) {
                        folderList.add(folder)
                    }
                }
                onComplete(folderList)
            }
    }
}