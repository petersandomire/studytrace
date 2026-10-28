package com.cs407.studytrace.data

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
    val ownerId: String = "",
    val createdAt: String = ""
)

data class Session(
    val sessionId: String = "",
    val courseId: String = "",
    val userId: String = "",
    val title: String = "",
    val createdAt: String = "",
    // Implement as array of files
    // Jiho said this should be a list of the Photo URLs returned by the Firebase Storage
    val photoUrls: List<String> = emptyList()
)

data class Folder(
    val folderId: String = "",
    val courseId: String = "",
    val folderName: String = "",
    val createdAt: String = ""
)

class DocumentV1 {
    // Get the Firestore database
    val studyDatabase = FirebaseFirestore.getInstance()

    fun addCourse(course: Course) {
        // Question to ask group: Should I do null checks and throw an exception?
        // If the course is null, throw an IllegalArgumentException
        if (course == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // If the course id is null, throw an IllegalArgumentException
        if (course.courseId == null) {
            throw IllegalArgumentException("The Course id cannot be null!")
        }

        // If the user id is null, throw an IllegalArgumentException
        if (course.userId == null) {
            throw IllegalArgumentException("The User id cannot be null!")
        }

        // Cite: I used Gemini to explain this line so that I could understand how Firebase works
        // Adds the course to the Course table in the Firestore database
        studyDatabase.collection("Course").add(course)
    }

    fun getCourses(userId: String, onComplete: (List<Course>) -> Unit) {
        // Check if the user id is null or empty
        if (userId.isNullOrEmpty()) {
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

    fun deleteCourse(course: Course) {
        // If the course is null, throw an IllegalArgumentException
        if (course == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // If the course id is null, throw an IllegalArgumentException
        if (course.courseId == null) {
            throw IllegalArgumentException("The Course id cannot be null!")
        }

        // CITE: I used Gemini to figure out how to use the database to delete a course with matching courseId
        studyDatabase.collection("Course").document(course.courseId.toString()).delete()
            .addOnSuccessListener {
                // Functionality?
            }
    }

    fun getSessions(courseId: String, onComplete: (List<Session>) -> Unit) {
        // Store a list of courses to be passed into the callback function
        val sessionList = mutableListOf<Session>()

        // Implemented similar logic to getCourses()
        studyDatabase.collection("Session").whereEqualTo("courseId", courseId).get()
            .addOnSuccessListener { task ->
                for (document in task.documents) {
                    val session = document.toObject(Session::class.java)
                    if (session != null) {
                        sessionList.add(session)
                    }
                }

                onComplete(sessionList)
            }
    }


    fun addSession(session: Session) {
        // If the session is null, throw an IllegalArgumentException
        if (session == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        // If the session id is null, throw an IllegalArgumentException
        if (session.sessionId == null) {
            throw IllegalArgumentException("The Course id cannot be null!")
        }

        if (session.courseId == null) {
            throw IllegalArgumentException("The Session id cannot be null!")
        }

        studyDatabase.collection("Course").add(session)
    }


    fun deleteSession(session: Session) {

        if (session.sessionId == null) {
            throw IllegalArgumentException("The Course passed to createCourse() was null!")
        }

        if (session.courseId == null) {
            throw IllegalArgumentException("The Course id cannot be null!")
        }

        studyDatabase.collection("Session").document(session.sessionId.toString()).delete()
            .addOnSuccessListener {
                // Functionality?
            }
    }
}