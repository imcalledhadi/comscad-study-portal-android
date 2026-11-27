package com.comscad.portal.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/* ============================================================
 *  Database rows (exact columns of supabase_schema.sql)
 * ============================================================ */

data class CourseRow(
    @SerializedName("id") val id: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("abbreviation") val abbreviation: String? = null,
    @SerializedName("aliases") val aliases: JsonElement? = null,
    @SerializedName("department") val department: String? = null,
    @SerializedName("semester") val semester: Int? = null,
    @SerializedName("credit_hours") val creditHours: Int? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("icon_name") val iconName: String? = null,
    @SerializedName("instructor_ids") val instructorIds: JsonElement? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class InstructorRow(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("department") val department: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("office") val office: String? = null,
    @SerializedName("specialization") val specialization: String? = null,
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class ResourceRow(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("course_id") val courseId: String? = null,
    @SerializedName("instructor_id") val instructorId: String? = null,
    @SerializedName("exam_type") val examType: String? = null,
    @SerializedName("semester_session") val semesterSession: String? = null,
    @SerializedName("file_size") val fileSize: String? = null,
    @SerializedName("file_type") val fileType: String? = null,
    @SerializedName("uploader_name") val uploaderName: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("downloads_count") val downloadsCount: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class UrlRow(@SerializedName("url") val url: String? = null)

data class CountRow(@SerializedName("downloads_count") val downloadsCount: Int? = null)

/* ============================================================
 *  App models (same shape as the website's React state)
 * ============================================================ */

data class Course(
    val id: String,
    val code: String,
    val title: String,
    val abbreviation: String = "",
    val aliases: List<String> = emptyList(),
    val department: String = "",
    val semester: Int = 1,
    val creditHours: Int = 3,
    val description: String = "",
    val iconName: String = "BookOpen",
    val instructorIds: List<String> = emptyList()
)

data class Instructor(
    val id: String,
    val name: String,
    val title: String = "Lecturer",
    val department: String = "",
    val email: String = "",
    val office: String = "",
    val specialization: String = "",
    val rating: Double = 5.0,
    val avatarUrl: String = "",
    val bio: String = ""
)

data class Resource(
    val id: String,
    val title: String,
    val category: String,
    val courseId: String?,
    val instructorId: String?,
    val examType: String?,
    val semesterSession: String?,
    val fileSize: String?,
    val fileType: String?,
    val uploaderName: String?,
    val status: String,
    val downloadsCount: Int,
    /** ISO timestamp from the database (kept unchanged when editing). */
    val createdAt: String?
) {
    /** The database has no file_name column: derive it from title + type like the website. */
    val fileName: String
        get() {
            val ext = (fileType ?: "pdf").lowercase().ifBlank { "pdf" }
            val base = title.replace(Regex("[^a-zA-Z0-9_ -]"), "").trim().replace(Regex("\\s+"), "_").ifBlank { "document" }
            return "$base.$ext"
        }

    val createdDate: String get() = createdAt?.take(10) ?: ""
}

/** Website's permanent "Unknown Instructor" entry. */
val UNKNOWN_INSTRUCTOR = Instructor(
    id = "unknown-instructor",
    name = "Unknown Instructor",
    title = "Instructor",
    department = "General",
    email = "unknown@comsats.edu.pk",
    office = "N/A",
    specialization = "General",
    rating = 0.0,
    avatarUrl = ""
)
