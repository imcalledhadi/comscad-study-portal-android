package com.comscad.portal.data

import android.content.Context
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.data.remote.ApiClient
import com.comscad.portal.data.remote.FirebaseBackend
import com.comscad.portal.data.remote.toUserMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class InstructorCategoryCounts(
    val papers: Int = 0,
    val quizzes: Int = 0,
    val assignments: Int = 0,
    val labs: Int = 0,
    val lectures: Int = 0
)

data class PortalData(
    val courses: List<Course> = emptyList(),
    val instructors: List<Instructor> = listOf(UNKNOWN_INSTRUCTOR),
    /** Every resource row: approved, pending and trash. */
    val allResources: List<Resource> = emptyList(),
    val loading: Boolean = false,
    val loadedOnce: Boolean = false,
    val error: String? = null
) {
    val resources: List<Resource> = allResources.filter { it.status == "approved" }
    val pendingUploads: List<Resource> = allResources.filter { it.status == "pending" }
    val trashResources: List<Resource> = allResources.filter { it.status == "trash" }

    val courseMap: Map<String, Course> = courses.associateBy { it.id }
    val instructorMap: Map<String, Instructor> = instructors.associateBy { it.id }

    val totalDownloads: Int = resources.sumOf { it.downloadsCount }

    val resourceCountByCourse: Map<String, Int> = run {
        val map = HashMap<String, Int>(courses.size)
        for (r in resources) {
            val cId = r.courseId ?: continue
            map[cId] = (map[cId] ?: 0) + 1
        }
        map
    }

    val courseInstructorIds: Map<String, Set<String>> = run {
        val map = HashMap<String, MutableSet<String>>(courses.size)
        for (c in courses) {
            map.getOrPut(c.id) { HashSet() }.addAll(c.instructorIds)
        }
        for (r in allResources) {
            val cId = r.courseId
            val iId = r.instructorId
            if (cId != null && iId != null && (r.status == "approved" || r.status == "pending")) {
                map.getOrPut(cId) { HashSet() }.add(iId)
            }
        }
        map
    }

    val instructorCategoryCounts: Map<String, InstructorCategoryCounts> = run {
        val map = HashMap<String, IntArray>(instructors.size)
        for (r in resources) {
            val iId = r.instructorId ?: continue
            val arr = map.getOrPut(iId) { IntArray(5) }
            when {
                r.category == "past-paper" -> arr[0]++
                r.category == "quiz" -> arr[1]++
                r.category == "assignment" -> arr[2]++
                com.comscad.portal.util.Categories.isLab(r.category) -> arr[3]++
                r.category == "lecture" -> arr[4]++
            }
        }
        map.mapValues { (_, arr) ->
            InstructorCategoryCounts(arr[0], arr[1], arr[2], arr[3], arr[4])
        }
    }

    val instructorsByCourse: Map<String, List<Instructor>> = run {
        val map = HashMap<String, MutableList<Instructor>>(courses.size)
        for ((cId, ids) in courseInstructorIds) {
            val list = ArrayList<Instructor>(ids.size)
            for (inst in instructors) {
                if (ids.contains(inst.id)) list.add(inst)
            }
            map[cId] = list
        }
        map
    }

    val coursesByInstructor: Map<String, List<Course>> = run {
        val map = HashMap<String, MutableList<Course>>(instructors.size)
        for (c in courses) {
            for (iId in c.instructorIds) {
                map.getOrPut(iId) { ArrayList() }.add(c)
            }
        }
        map
    }

    val resourcesByCourse: Map<String, List<Resource>> = run {
        val map = HashMap<String, MutableList<Resource>>(courses.size)
        for (r in resources) {
            val cId = r.courseId ?: continue
            map.getOrPut(cId) { ArrayList() }.add(r)
        }
        map
    }

    val resourcesByInstructor: Map<String, List<Resource>> = run {
        val map = HashMap<String, MutableList<Resource>>(instructors.size)
        for (r in resources) {
            val iId = r.instructorId ?: continue
            map.getOrPut(iId) { ArrayList() }.add(r)
        }
        map
    }
}

data class Message(val text: String, val isError: Boolean = false)

data class TitleWarning(val existingTitle: String, val reason: String)

/** Parsed "custom:" course / instructor requests stored in pending uploads (website format). */
data class CustomRequest(
    val isCustomCourse: Boolean,
    val customCourseCode: String,
    val customCourseTitle: String,
    val isCustomInstructor: Boolean,
    val customInstructorName: String
)

/**
 * The app's single source of truth – the Kotlin version of the website's
 * ResourceContext.jsx + dbService.js. All data lives in Supabase.
 */
object Portal {

    private val mutex = Mutex()
    private var cacheFile: File? = null

    private val _data = MutableStateFlow(PortalData())
    val data: StateFlow<PortalData> = _data.asStateFlow()

    private val _messages = MutableSharedFlow<Message>(extraBufferCapacity = 16)
    val messages: SharedFlow<Message> = _messages.asSharedFlow()

    /** Admin unlock lasts until the app is closed (website uses sessionStorage). */
    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    fun init(context: Context) {
        cacheFile = File(context.filesDir, "portal_cache.json")
        loadCache()
    }

    fun toast(text: String, isError: Boolean = false) {
        _messages.tryEmit(Message(text, isError))
    }

    fun unlockAdmin(passkey: String): Boolean {
        val ok = passkey == com.comscad.portal.FirebaseConfig.ADMIN_PASSKEY
        _adminUnlocked.value = ok
        if (ok) toast("Admin Portal Unlocked")
        return ok
    }

    fun lockAdmin() {
        _adminUnlocked.value = false
    }

    // =====================================================================
    //  Loading
    // =====================================================================

    suspend fun refresh(showErrors: Boolean = true) {
        mutex.withLock {
            _data.update { it.copy(loading = true) }
            try {
                coroutineScope {
                    val c = async { FirebaseBackend.getCourses() }
                    val i = async { FirebaseBackend.getInstructors() }
                    val r = async { FirebaseBackend.getResources() }
                    var courses = c.await()
                    var instructors = i.await()
                    val resources = r.await().distinctBy { it.id }

                    // Push starter seed data when collections are empty
                    if (courses.isEmpty()) {
                        courses = SeedData.courses
                        runCatching {
                            courses.forEach { FirebaseBackend.saveCourse(it) }
                        }
                    }
                    if (instructors.isEmpty()) {
                        instructors = SeedData.instructors
                        runCatching {
                            instructors.forEach { FirebaseBackend.saveInstructor(it) }
                        }
                    }
                    // Keep seed bios (the database has no bio column)
                    val bios = SeedData.instructors.associate { it.id to it.bio }
                    instructors = instructors.map { if (it.bio.isBlank() && bios[it.id] != null) it.copy(bio = bios[it.id]!!) else it }
                    if (instructors.none { it.id == UNKNOWN_INSTRUCTOR.id }) instructors = listOf(UNKNOWN_INSTRUCTOR) + instructors

                    _data.value = PortalData(
                        courses = courses,
                        instructors = instructors,
                        allResources = resources,
                        loading = false,
                        loadedOnce = true,
                        error = null
                    )
                }
                saveCache()
            } catch (e: Exception) {
                val msg = e.toUserMessage()
                _data.update { it.copy(loading = false, error = msg, loadedOnce = true) }
                if (showErrors) toast(msg, true)
            }
        }
    }

    // =====================================================================
    //  Selectors (same logic as ResourceContext.jsx)
    // =====================================================================

    fun course(id: String?): Course? = if (id != null) _data.value.courseMap[id] else null
    fun instructor(id: String?): Instructor? = if (id != null) _data.value.instructorMap[id] else null

    /** Instructors of a course: listed in course.instructorIds OR has resources for the course. */
    fun instructorsForCourse(d: PortalData, courseId: String?): List<Instructor> {
        if (courseId == null) return emptyList()
        return d.instructorsByCourse[courseId] ?: emptyList()
    }

    fun instructorResources(d: PortalData, instructorId: String, courseId: String? = null): List<Resource> {
        val list = d.resourcesByInstructor[instructorId] ?: return emptyList()
        return if (courseId == null) list else list.filter { it.courseId == courseId }
    }

    /** Duplicate title warning shown on the upload form. */
    fun titleWarning(d: PortalData, courseId: String?, instructorId: String?, category: String?, title: String): TitleWarning? {
        if (title.isBlank()) return null
        val normInput = title.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (normInput.length < 3) return null
        val inputNumbers = Regex("\\d+").findAll(title).joinToString("") { it.value }
        val targets = d.resources.filter {
            (courseId == null || it.courseId == courseId) &&
                (instructorId == null || it.instructorId == instructorId) &&
                (category == null || it.category == category)
        }
        for (doc in targets) {
            val normExisting = doc.title.lowercase().replace(Regex("[^a-z0-9]"), "")
            val existingNumbers = Regex("\\d+").findAll(doc.title).joinToString("") { it.value }
            if (inputNumbers.isNotEmpty() && existingNumbers.isNotEmpty() && inputNumbers != existingNumbers) continue
            if (normInput == normExisting) {
                return TitleWarning(doc.title, "A document titled \"${doc.title}\" already exists for the selected course, instructor & category.")
            }
            if (normInput.length >= 6 && normExisting.length >= 6 &&
                (normExisting.contains(normInput) || normInput.contains(normExisting))
            ) {
                return TitleWarning(doc.title, "A document with a similar title \"${doc.title}\" already exists for this instructor and category.")
            }
        }
        return null
    }

    fun findDuplicateInstructor(name: String): Instructor? {
        val norm = name.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (norm.length < 2) return null
        return _data.value.instructors.firstOrNull { it.name.lowercase().replace(Regex("[^a-z0-9]"), "") == norm }
    }

    fun findCourseByCode(code: String): Course? {
        val norm = code.lowercase().replace(Regex("[^a-z0-9]"), "")
        if (norm.isEmpty()) return null
        return _data.value.courses.firstOrNull { it.code.lowercase().replace(Regex("[^a-z0-9]"), "") == norm }
    }

    fun parseCustom(item: Resource): CustomRequest {
        val d = _data.value
        val courseId = item.courseId ?: ""
        val instId = item.instructorId ?: ""
        var code = ""
        var title = ""
        val isCustomCourse = courseId.startsWith("custom:")
        if (isCustomCourse) {
            val parts = courseId.removePrefix("custom:").split("|")
            code = parts.getOrNull(0)?.trim().orEmpty()
            title = parts.getOrNull(1)?.trim()?.ifBlank { null } ?: code
        }
        val isCustomInst = instId.startsWith("custom:")
        val instName = if (isCustomInst) instId.removePrefix("custom:").trim() else ""
        return CustomRequest(
            isCustomCourse = isCustomCourse || (courseId.isNotEmpty() && d.courses.none { it.id == courseId }),
            customCourseCode = code,
            customCourseTitle = title,
            isCustomInstructor = isCustomInst,
            customInstructorName = instName
        )
    }

    // =====================================================================
    //  Student uploads
    // =====================================================================

    /** Saves one uploaded document as a pending resource (website: submitUpload). */
    suspend fun submitUpload(
        courseId: String,
        instructorId: String,
        category: String,
        title: String,
        examType: String,
        semesterSession: String,
        fileSize: String,
        fileType: String,
        url: String
    ) {
        val id = "upload-${System.currentTimeMillis()}-${randomId(4)}"
        val row = mapOf(
            "id" to id,
            "title" to title,
            "category" to category,
            "course_id" to courseId,
            "instructor_id" to instructorId,
            "exam_type" to examType,
            "semester_session" to semesterSession,
            "file_size" to fileSize,
            "file_type" to fileType,
            "uploader_name" to "Student",
            "url" to url,
            "status" to "pending",
            "downloads_count" to 0,
            "created_at" to nowIso()
        )
        FirebaseBackend.saveResource(row)
        val local = Resource(id, title, category, courseId, instructorId, examType, semesterSession, fileSize, fileType, "Student", "pending", 0, nowIso())
        _data.update { it.copy(allResources = listOf(local) + it.allResources) }
        saveCache()
    }

    /** Loads the file URL (Firebase Storage download URL or base64 data URL) for one resource. */
    suspend fun fetchUrl(resourceId: String): String? =
        runCatching { FirebaseBackend.getResourceUrl(resourceId)?.takeIf { it.isNotBlank() } }.getOrNull()

    /** Increments download counter in Firebase Firestore. */
    suspend fun incrementDownloads(resourceId: String) {
        _data.update { d ->
            d.copy(allResources = d.allResources.map { if (it.id == resourceId) it.copy(downloadsCount = it.downloadsCount + 1) else it })
        }
        runCatching {
            FirebaseBackend.incrementDownloads(resourceId)
        }
    }

    // =====================================================================
    //  Admin: moderation queue
    // =====================================================================

    suspend fun approveUpload(uploadId: String, silent: Boolean = false) {
        val target = _data.value.allResources.firstOrNull { it.id == uploadId } ?: return
        val custom = parseCustom(target)
        var finalCourseId = target.courseId
        var finalInstructorId = target.instructorId

        // 1. Requested new course -> reuse an existing course with the same code, else create it
        if (target.courseId?.startsWith("custom:") == true && (custom.customCourseCode.isNotBlank() || custom.customCourseTitle.isNotBlank())) {
            val existing = findCourseByCode(custom.customCourseCode)
            finalCourseId = existing?.id ?: addCourse(
                code = custom.customCourseCode.ifBlank { "CRS-${(100..999).random()}" },
                title = custom.customCourseTitle.ifBlank { custom.customCourseCode },
                abbreviation = "",
                department = "All Majors (CE, EE & EEE)",
                iconName = "BookOpen",
                silent = true
            )?.id ?: finalCourseId
        }

        // 2. Requested new instructor -> reuse a same-name instructor, else create it
        if (custom.isCustomInstructor && custom.customInstructorName.isNotBlank()) {
            val existing = findDuplicateInstructor(custom.customInstructorName)
            finalInstructorId = existing?.id ?: addInstructor(
                name = custom.customInstructorName,
                courseIds = listOfNotNull(finalCourseId),
                silent = true
            )?.id ?: finalInstructorId
        }
        // Make sure the instructor is linked to the course so it shows on the course page
        val fc = course(finalCourseId)
        if (fc != null && finalInstructorId != null && finalInstructorId != UNKNOWN_INSTRUCTOR.id && !fc.instructorIds.contains(finalInstructorId)) {
            saveCourse(fc.copy(instructorIds = fc.instructorIds + finalInstructorId))
        }

        patchResource(uploadId, mapOf("status" to "approved", "course_id" to finalCourseId, "instructor_id" to finalInstructorId)) {
            it.copy(status = "approved", courseId = finalCourseId, instructorId = finalInstructorId)
        }
        if (!silent) toast("Approved \"${target.title}\"! Now live on the course page.")
    }

    suspend fun approveAll() {
        val items = _data.value.pendingUploads
        for (item in items) approveUpload(item.id, silent = true)
        toast("Approved all ${items.size} pending documents!")
    }

    /** Website: rejectUpload deletes the row permanently. */
    suspend fun rejectUpload(uploadId: String) {
        val target = _data.value.allResources.firstOrNull { it.id == uploadId }
        FirebaseBackend.deleteResource(uploadId)
        _data.update { d -> d.copy(allResources = d.allResources.filterNot { it.id == uploadId }) }
        toast("Rejected upload \"${target?.title ?: ""}\".")
    }

    /** Edit any resource (pending or live). created_at is preserved. */
    suspend fun updateResource(
        resourceId: String,
        title: String,
        category: String,
        courseId: String?,
        instructorId: String?,
        examType: String?,
        semesterSession: String?
    ) {
        patchResource(
            resourceId,
            mapOf(
                "title" to title,
                "category" to category,
                "course_id" to courseId,
                "instructor_id" to instructorId,
                "exam_type" to examType,
                "semester_session" to semesterSession
            )
        ) { it.copy(title = title, category = category, courseId = courseId, instructorId = instructorId, examType = examType, semesterSession = semesterSession) }
        toast("Updated document \"$title\"")
    }

    // ---------------- Trash box ----------------
    suspend fun moveToTrash(resourceId: String) {
        val r = _data.value.allResources.firstOrNull { it.id == resourceId } ?: return
        patchResource(resourceId, mapOf("status" to "trash")) { it.copy(status = "trash") }
        toast("Moved \"${r.title}\" to Trash Box")
    }

    suspend fun restore(ids: Collection<String>) {
        for (id in ids) patchResource(id, mapOf("status" to "approved")) { it.copy(status = "approved") }
        toast(if (ids.size == 1) "Restored document to live resources" else "Restored ${ids.size} documents")
    }

    /** Permanently deletes database rows. */
    suspend fun hardDelete(ids: Collection<String>) {
        for (id in ids) {
            FirebaseBackend.deleteResource(id)
            _data.update { d -> d.copy(allResources = d.allResources.filterNot { it.id == id }) }
        }
        saveCache()
        toast(if (ids.size == 1) "Permanently deleted document" else "Permanently deleted ${ids.size} documents")
    }

    // =====================================================================
    //  Admin: courses
    // =====================================================================

    suspend fun addCourse(
        code: String,
        title: String,
        abbreviation: String,
        department: String,
        iconName: String,
        creditHours: Int = 3,
        description: String = "",
        silent: Boolean = false
    ): Course? {
        val existing = findCourseByCode(code)
        if (existing != null) {
            if (!silent) toast("Course code \"${existing.code}\" already exists: ${existing.title}", true)
            return if (silent) existing else null
        }
        val abbr = abbreviation.trim().uppercase()
        val course = Course(
            id = "course-${System.currentTimeMillis()}",
            code = code.trim().uppercase(),
            title = title.trim(),
            abbreviation = abbr,
            aliases = listOf(abbr.lowercase(), code.trim().lowercase(), title.trim().lowercase()).filter { it.isNotBlank() },
            department = department,
            semester = 1,
            creditHours = creditHours,
            description = description.ifBlank { "Course study materials and papers repository." },
            iconName = iconName,
            instructorIds = emptyList()
        )
        saveCourse(course)
        if (!silent) toast("Added new course \"${course.code} - ${course.title}\"!")
        return course
    }

    suspend fun updateCourse(updated: Course) {
        val withAliases = updated.copy(
            aliases = listOf(updated.abbreviation.lowercase(), updated.code.lowercase(), updated.title.lowercase()).filter { it.isNotBlank() }
        )
        saveCourse(withAliases)
        toast("Updated course \"${updated.code} - ${updated.title}\"")
    }

    suspend fun deleteCourse(courseId: String) {
        val c = course(courseId) ?: return
        FirebaseBackend.deleteCourse(courseId)
        _data.update { d -> d.copy(courses = d.courses.filterNot { it.id == courseId }) }
        saveCache()
        toast("Deleted course \"${c.code} - ${c.title}\"")
    }

    private suspend fun saveCourse(course: Course) {
        FirebaseBackend.saveCourse(course)
        _data.update { d ->
            val list = if (d.courses.any { it.id == course.id }) d.courses.map { if (it.id == course.id) course else it } else listOf(course) + d.courses
            d.copy(courses = list)
        }
        saveCache()
    }

    // =====================================================================
    //  Admin: instructors
    // =====================================================================

    suspend fun addInstructor(
        name: String,
        courseIds: List<String>,
        title: String = "Lecturer",
        department: String = "Computer Engineering (CE)",
        silent: Boolean = false
    ): Instructor? {
        findDuplicateInstructor(name)?.let { dup ->
            if (!silent) toast("An instructor named \"${dup.name}\" is already registered.", true)
            return if (silent) dup else null
        }
        val inst = Instructor(
            id = "inst-${System.currentTimeMillis()}",
            name = name.trim(),
            title = title,
            department = department,
            email = "${name.trim().lowercase().replace(Regex("\\s+"), ".")}@comsats.edu.pk",
            office = "Department Block",
            specialization = "General Studies",
            rating = 5.0,
            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&auto=format&fit=crop&q=80"
        )
        saveInstructor(inst)
        for (cid in courseIds) {
            val c = course(cid) ?: continue
            if (!c.instructorIds.contains(inst.id)) saveCourse(c.copy(instructorIds = c.instructorIds + inst.id))
        }
        if (!silent) toast("Added new instructor \"${inst.name}\"!")
        return inst
    }

    suspend fun updateInstructor(updated: Instructor) {
        if (updated.id == UNKNOWN_INSTRUCTOR.id) {
            toast("Cannot edit the Unknown Instructor entry.", true)
            return
        }
        saveInstructor(updated)
        toast("Updated instructor \"${updated.name}\"")
    }

    suspend fun deleteInstructor(instructorId: String) {
        val inst = instructor(instructorId) ?: return
        FirebaseBackend.deleteInstructor(instructorId)
        _data.update { d -> d.copy(instructors = d.instructors.filterNot { it.id == instructorId }) }
        // Also unlink from courses (saved to the database, unlike the website)
        for (c in _data.value.courses.filter { it.instructorIds.contains(instructorId) }) {
            saveCourse(c.copy(instructorIds = c.instructorIds - instructorId))
        }
        saveCache()
        toast("Deleted instructor \"${inst.name}\"")
    }

    suspend fun updateInstructorCourses(instructorId: String, newCourseIds: Set<String>) {
        val inst = instructor(instructorId) ?: return
        for (c in _data.value.courses) {
            val has = c.instructorIds.contains(instructorId)
            val should = newCourseIds.contains(c.id)
            if (should && !has) saveCourse(c.copy(instructorIds = c.instructorIds + instructorId))
            if (!should && has) saveCourse(c.copy(instructorIds = c.instructorIds - instructorId))
        }
        toast("Updated assigned courses for instructor \"${inst.name}\"")
    }

    private suspend fun saveInstructor(inst: Instructor) {
        FirebaseBackend.saveInstructor(inst)
        _data.update { d ->
            val list = if (d.instructors.any { it.id == inst.id }) d.instructors.map { if (it.id == inst.id) inst else it }
            else d.instructors.take(1) + inst + d.instructors.drop(1)
            d.copy(instructors = list)
        }
        saveCache()
    }

    // =====================================================================
    //  Helpers
    // =====================================================================

    private suspend fun patchResource(id: String, values: Map<String, Any?>, local: (Resource) -> Resource) {
        FirebaseBackend.updateResource(id, values)
        _data.update { d -> d.copy(allResources = d.allResources.map { if (it.id == id) local(it) else it }) }
        saveCache()
    }

    fun randomId(len: Int): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        return (1..len).map { chars.random() }.joinToString("")
    }

    fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    // ---------------- Offline cache ----------------
    private data class CacheBlob(
        val courses: List<Course>? = null,
        val instructors: List<Instructor>? = null,
        val resources: List<Resource>? = null
    )

    private fun loadCache() {
        val f = cacheFile ?: return
        try {
            if (!f.exists()) {
                _data.value = PortalData(
                    courses = SeedData.courses,
                    instructors = listOf(UNKNOWN_INSTRUCTOR) + SeedData.instructors,
                    allResources = emptyList(),
                    loadedOnce = true
                )
                return
            }
            val blob = ApiClient.gson.fromJson(f.readText(), CacheBlob::class.java) ?: return
            val courses = blob.courses?.takeIf { it.isNotEmpty() } ?: SeedData.courses
            val instructors = blob.instructors?.takeIf { it.isNotEmpty() } ?: (listOf(UNKNOWN_INSTRUCTOR) + SeedData.instructors)
            _data.value = PortalData(
                courses = courses,
                instructors = instructors,
                allResources = blob.resources.orEmpty(),
                loadedOnce = true
            )
        } catch (_: Exception) {
            f.delete()
            _data.value = PortalData(
                courses = SeedData.courses,
                instructors = listOf(UNKNOWN_INSTRUCTOR) + SeedData.instructors,
                allResources = emptyList(),
                loadedOnce = true
            )
        }
    }

    private suspend fun saveCache() = withContext(Dispatchers.IO) {
        val f = cacheFile ?: return@withContext
        try {
            val d = _data.value
            f.writeText(ApiClient.gson.toJson(CacheBlob(d.courses, d.instructors, d.allResources)))
        } catch (_: Exception) { }
    }

}
