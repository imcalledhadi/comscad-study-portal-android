package com.comscad.portal.data.remote

import com.comscad.portal.FirebaseConfig
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirebaseNotConfiguredException :
    IllegalStateException("Firebase is not configured yet. Download your google-services.json from the Firebase Console and place it in the app/ folder.")

object FirebaseBackend {

    val firestore: FirebaseFirestore
        get() {
            if (!FirebaseConfig.isConfigured) throw FirebaseNotConfiguredException()
            return FirebaseFirestore.getInstance()
        }

    private const val COLLECTION_COURSES = "courses"
    private const val COLLECTION_INSTRUCTORS = "instructors"
    private const val COLLECTION_RESOURCES = "resources"

    // =========================================================================
    //  Courses
    // =========================================================================

    suspend fun getCourses(): List<Course> {
        val snapshot = firestore.collection(COLLECTION_COURSES).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: doc.id
            val code = doc.getString("code") ?: return@mapNotNull null
            val title = doc.getString("title") ?: code
            @Suppress("UNCHECKED_CAST")
            val aliases = (doc.get("aliases") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            val instructorIds = (doc.get("instructor_ids") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

            Course(
                id = id,
                code = code,
                title = title,
                abbreviation = doc.getString("abbreviation") ?: "",
                aliases = aliases,
                department = doc.getString("department") ?: "",
                semester = (doc.getLong("semester") ?: 1L).toInt(),
                creditHours = (doc.getLong("credit_hours") ?: 3L).toInt(),
                description = doc.getString("description") ?: "",
                iconName = doc.getString("icon_name") ?: "BookOpen",
                instructorIds = instructorIds
            )
        }
    }

    suspend fun saveCourse(course: Course) {
        val data = mapOf(
            "id" to course.id,
            "code" to course.code,
            "title" to course.title,
            "abbreviation" to course.abbreviation,
            "aliases" to course.aliases,
            "department" to course.department,
            "semester" to course.semester,
            "credit_hours" to course.creditHours,
            "description" to course.description,
            "icon_name" to course.iconName,
            "instructor_ids" to course.instructorIds
        )
        firestore.collection(COLLECTION_COURSES).document(course.id).set(data, SetOptions.merge()).await()
    }

    suspend fun deleteCourse(courseId: String) {
        firestore.collection(COLLECTION_COURSES).document(courseId).delete().await()
    }

    // =========================================================================
    //  Instructors
    // =========================================================================

    suspend fun getInstructors(): List<Instructor> {
        val snapshot = firestore.collection(COLLECTION_INSTRUCTORS).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: doc.id
            val name = doc.getString("name") ?: return@mapNotNull null
            Instructor(
                id = id,
                name = name,
                title = doc.getString("title") ?: "Lecturer",
                department = doc.getString("department") ?: "",
                email = doc.getString("email") ?: "",
                office = doc.getString("office") ?: "",
                specialization = doc.getString("specialization") ?: "",
                rating = doc.getDouble("rating") ?: 5.0,
                avatarUrl = doc.getString("avatar_url") ?: ""
            )
        }
    }

    suspend fun saveInstructor(inst: Instructor) {
        val data = mapOf(
            "id" to inst.id,
            "name" to inst.name,
            "title" to inst.title,
            "department" to inst.department,
            "email" to inst.email,
            "office" to inst.office,
            "specialization" to inst.specialization,
            "rating" to inst.rating,
            "avatar_url" to inst.avatarUrl
        )
        firestore.collection(COLLECTION_INSTRUCTORS).document(inst.id).set(data, SetOptions.merge()).await()
    }

    suspend fun deleteInstructor(instructorId: String) {
        firestore.collection(COLLECTION_INSTRUCTORS).document(instructorId).delete().await()
    }

    // =========================================================================
    //  Resources
    // =========================================================================

    suspend fun getResources(): List<Resource> {
        val snapshot = firestore.collection(COLLECTION_RESOURCES).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: doc.id
            val title = doc.getString("title") ?: "Untitled"
            Resource(
                id = id,
                title = title,
                category = doc.getString("category") ?: "other",
                courseId = doc.getString("course_id"),
                instructorId = doc.getString("instructor_id"),
                examType = doc.getString("exam_type"),
                semesterSession = doc.getString("semester_session"),
                fileSize = doc.getString("file_size"),
                fileType = doc.getString("file_type"),
                uploaderName = doc.getString("uploader_name"),
                status = doc.getString("status") ?: "approved",
                downloadsCount = (doc.getLong("downloads_count") ?: 0L).toInt(),
                createdAt = doc.getString("created_at")
            )
        }
    }

    suspend fun getResourceUrl(resourceId: String): String? {
        val doc = firestore.collection(COLLECTION_RESOURCES).document(resourceId).get().await()
        return doc.getString("url")
    }

    suspend fun saveResource(resourceData: Map<String, Any?>) {
        val id = resourceData["id"] as? String ?: return
        firestore.collection(COLLECTION_RESOURCES).document(id).set(resourceData, SetOptions.merge()).await()
    }

    suspend fun updateResource(resourceId: String, updates: Map<String, Any?>) {
        firestore.collection(COLLECTION_RESOURCES).document(resourceId).update(updates).await()
    }

    suspend fun deleteResource(resourceId: String) {
        firestore.collection(COLLECTION_RESOURCES).document(resourceId).delete().await()
    }

    suspend fun incrementDownloads(resourceId: String) {
        firestore.collection(COLLECTION_RESOURCES).document(resourceId)
            .update("downloads_count", FieldValue.increment(1))
            .await()
    }
}

