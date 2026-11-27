package com.comscad.portal.ui.screens

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.data.remote.toUserMessage
import com.comscad.portal.ui.components.DropdownField
import com.comscad.portal.ui.components.GradientButton
import com.comscad.portal.ui.components.PickerField
import com.comscad.portal.ui.components.PickerOption
import com.comscad.portal.ui.components.SelectChip
import com.comscad.portal.ui.theme.Amber
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.Emerald
import com.comscad.portal.ui.theme.Purple
import com.comscad.portal.util.Categories
import com.comscad.portal.util.FileOps
import com.comscad.portal.util.PickedFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UploadState(
    val courseMode: String = "existing",
    val courseId: String = "",
    val customCourseCode: String = "",
    val customCourseTitle: String = "",
    val instructorMode: String = "existing",
    val instructorId: String = "",
    val customInstructorName: String = "",
    val category: String = "past-paper",
    val title: String = "",
    val examType: String = "Midterm",
    val semesterSession: String = "",
    val files: List<PickedFile> = emptyList(),
    val extracting: Boolean = false,
    val fileError: String? = null,
    val zipNotice: String? = null,
    val submitting: Boolean = false,
    val progressText: String? = null,
    val success: String? = null
)

/** Website: UploadPage.jsx */
class UploadViewModel(app: Application) : AndroidViewModel(app) {
    private val _s = MutableStateFlow(UploadState(semesterSession = defaultSession()))
    val state = _s.asStateFlow()

    fun update(f: (UploadState) -> UploadState) = _s.update(f)

    fun addFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _s.update { it.copy(extracting = true, fileError = null, zipNotice = null) }
            val hadZip = uris.size
            val (picked, problems) = FileOps.importPicked(getApplication(), uris)
            _s.update { st ->
                val fresh = picked.filter { p -> st.files.none { it.name == p.name && it.size == p.size } }
                st.copy(
                    files = st.files + fresh,
                    extracting = false,
                    fileError = problems.firstOrNull(),
                    zipNotice = if (picked.size > hadZip) "Extracted ZIP into ${picked.size} individual files. Each file will be reviewed and approved separately by the admin." else null
                )
            }
        }
    }

    fun removeFile(index: Int) = _s.update { it.copy(files = it.files.filterIndexed { i, _ -> i != index }, fileError = null) }

    fun submit(onDone: () -> Unit) {
        val s = _s.value
        if (s.files.isEmpty()) {
            _s.update { it.copy(fileError = "Please attach at least one document.") }
            return
        }
        if (s.courseMode == "existing" && s.courseId.isBlank()) {
            _s.update { it.copy(fileError = "Please select a course.") }
            return
        }
        if (s.courseMode == "new" && s.customCourseCode.isBlank() && s.customCourseTitle.isBlank()) {
            _s.update { it.copy(fileError = "Please enter a Course Code or Title for the unlisted course.") }
            return
        }
        if (s.instructorMode == "new" && s.customInstructorName.isBlank()) {
            _s.update { it.copy(fileError = "Please enter the Instructor Name for the unlisted instructor.") }
            return
        }
        val courseId = if (s.courseMode == "new") "custom:${s.customCourseCode.trim()}|${s.customCourseTitle.trim()}" else s.courseId
        val instructorId = when {
            s.instructorMode == "new" -> "custom:${s.customInstructorName.trim()}"
            s.instructorId.isBlank() -> UNKNOWN_INSTRUCTOR.id
            else -> s.instructorId
        }
        viewModelScope.launch {
            _s.update { it.copy(submitting = true, fileError = null) }
            try {
                s.files.forEachIndexed { i, f ->
                    _s.update { it.copy(progressText = "Uploading ${i + 1} of ${s.files.size}: ${f.name}") }
                    val uploaded = FileOps.upload(f)
                    val docTitle = when {
                        s.title.isBlank() -> FileOps.titleFromFileName(f.name)
                        s.files.size > 1 -> "${s.title.trim()} - ${FileOps.titleFromFileName(f.name)}"
                        else -> s.title.trim()
                    }
                    Portal.submitUpload(
                        courseId = courseId,
                        instructorId = instructorId,
                        category = s.category,
                        title = docTitle,
                        examType = s.examType.ifBlank { "Regular" },
                        semesterSession = s.semesterSession.ifBlank { defaultSession() },
                        fileSize = uploaded.fileSize,
                        fileType = uploaded.fileType,
                        url = uploaded.url
                    )
                    f.file.delete()
                    _s.update { st -> st.copy(files = st.files.filterNot { it.file == f.file }) }
                }
                val n = s.files.size
                Portal.toast("Document${if (n > 1) "s" else ""} uploaded successfully! Submitted for Admin approval.")
                _s.value = UploadState(
                    semesterSession = s.semesterSession,
                    success = if (n > 1) "$n Documents Submitted for Review!" else "Document Submitted for Review!"
                )
                kotlinx.coroutines.delay(1500)
                _s.update { it.copy(success = null) }
                onDone()
            } catch (e: Exception) {
                _s.update { it.copy(fileError = "Upload encountered an issue: ${e.toUserMessage()}") }
            } finally {
                _s.update { it.copy(submitting = false, progressText = null) }
            }
        }
    }

    companion object {
        fun defaultSession(): String {
            val cal = java.util.Calendar.getInstance()
            val year = cal.get(java.util.Calendar.YEAR)
            return if (cal.get(java.util.Calendar.MONTH) < 6) "Spring $year" else "Fall $year"
        }
    }
}

@Composable
fun UploadScreen(onDone: () -> Unit, vm: UploadViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val d by Portal.data.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> vm.addFiles(uris) }

    // Default course / instructor like the website
    LaunchedEffect(d.courses) {
        if (s.courseId.isBlank() || d.courses.none { it.id == s.courseId }) {
            d.courses.firstOrNull()?.let { c -> vm.update { it.copy(courseId = c.id) } }
        }
    }
    val courseInstructors = remember(d, s.courseId) {
        Portal.instructorsForCourse(d, s.courseId).filter { it.id != UNKNOWN_INSTRUCTOR.id }
    }
    val courseInstIds = remember(courseInstructors) { courseInstructors.map { it.id }.toSet() }
    val unknown = remember(d.instructors) {
        d.instructors.firstOrNull { it.id == UNKNOWN_INSTRUCTOR.id } ?: UNKNOWN_INSTRUCTOR
    }
    val orderedInstructors = remember(unknown, courseInstructors, d.instructors, courseInstIds) {
        listOf(unknown) + courseInstructors + d.instructors.filter { it.id != UNKNOWN_INSTRUCTOR.id && it.id !in courseInstIds }
    }
    val courseOptions = remember(d.courses) {
        d.courses.map { PickerOption(it.id, "${it.code} - ${it.title}", it.department, it.aliases + it.abbreviation) }
    }
    val instructorOptions = remember(orderedInstructors, courseInstIds) {
        orderedInstructors.map {
            PickerOption(
                it.id,
                if (it.id == UNKNOWN_INSTRUCTOR.id) "❓ Unknown Instructor" else it.name,
                when {
                    it.id == UNKNOWN_INSTRUCTOR.id -> "Select if instructor is unknown / unlisted"
                    it.id in courseInstIds -> "⭐ Course Faculty • ${it.title} (${it.department})"
                    else -> "${it.title} (${it.department})"
                }
            )
        }
    }
    LaunchedEffect(s.courseId) {
        if (orderedInstructors.none { it.id == s.instructorId }) {
            val def = courseInstructors.firstOrNull() ?: unknown
            vm.update { it.copy(instructorId = def.id) }
        }
    }

    val warning = if (s.title.isNotBlank() && s.courseMode == "existing" && s.instructorMode == "existing")
        Portal.titleWarning(d, s.courseId, s.instructorId, s.category, s.title) else null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Upload Past Papers, Quizzes, Assignments, Labs & Lectures", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
            Text("Help fellow COMSATS students. Uploaded documents are reviewed by admins before publishing.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        s.success?.let {
            Banner(Icons.Filled.CheckCircle, it, "Sent to the Admin Review Queue. Redirecting to home...", Emerald)
        }

        // ---------- Course ----------
        Label(Icons.AutoMirrored.Filled.MenuBook, "Course")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip("Select Listed Course", s.courseMode == "existing") { vm.update { it.copy(courseMode = "existing") } }
            SelectChip("+ Request New Course", s.courseMode == "new") { vm.update { it.copy(courseMode = "new") } }
        }
        if (s.courseMode == "existing") {
            PickerField(
                label = "Course",
                placeholder = "Type or select course (e.g. CSC211, OOP, DSA)...",
                options = courseOptions,
                selected = s.courseId,
                onSelect = { id -> vm.update { it.copy(courseId = id) } }
            )
        } else {
            Text("Request Unlisted Course (sent to Admin for review & approval)", fontSize = 12.sp, color = Amber)
            Field(s.customCourseCode, { v -> vm.update { it.copy(customCourseCode = v) } }, "Course Code (e.g. CE301, MGT250)")
            Field(s.customCourseTitle, { v -> vm.update { it.copy(customCourseTitle = v) } }, "Course Title (e.g. Microprocessor Systems)")
        }

        // ---------- Instructor ----------
        Label(Icons.Filled.Person, "Instructor")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectChip("Select Listed Instructor", s.instructorMode == "existing") { vm.update { it.copy(instructorMode = "existing") } }
            SelectChip("+ Request New", s.instructorMode == "new") { vm.update { it.copy(instructorMode = "new") } }
        }
        if (s.instructorMode == "existing") {
            PickerField(
                label = "Instructor",
                placeholder = "Type or select instructor name...",
                options = instructorOptions,
                selected = s.instructorId,
                onSelect = { id -> vm.update { it.copy(instructorId = id) } }
            )
        } else {
            Text("Request Unlisted Instructor (sent to Admin for review & approval)", fontSize = 12.sp, color = Amber)
            Field(s.customInstructorName, { v -> vm.update { it.copy(customInstructorName = v) } }, "Instructor Full Name (e.g. Dr. Sharjeel Wyne)")
        }

        // ---------- Category ----------
        DropdownField(
            label = "Resource Category",
            options = Categories.uploadLabels.toList(),
            selected = s.category,
            onSelect = { v -> vm.update { it.copy(category = v) } }
        )

        // ---------- Title / exam / session ----------
        Field(s.title, { v -> vm.update { it.copy(title = v) } }, "Document Title (optional – auto-named from file)")
        warning?.let {
            Banner(Icons.Filled.Warning, "Title Warning", it.reason + "\nIf your document is a different version, you can still upload it.", Amber)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(s.examType, { v -> vm.update { it.copy(examType = v) } }, "Exam Type (Midterm, Final, Quiz 1...)", Modifier.weight(1f))
            Field(s.semesterSession, { v -> vm.update { it.copy(semesterSession = v) } }, "Session (Spring 2024)", Modifier.weight(1f))
        }

        // ---------- Files ----------
        Label(Icons.Filled.Description, "Attach Documents (PDF, DOCX, ZIP, images)")
        Card(
            modifier = Modifier.fillMaxWidth().clickable(enabled = !s.extracting && !s.submitting) {
                picker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/zip", "application/x-zip-compressed", "image/png", "image/jpeg"))
            },
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, if (s.fileError != null) MaterialTheme.colorScheme.error else Blue.copy(alpha = 0.4f)),
            colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.05f))
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (s.extracting) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                    Text("Reading files / extracting ZIP...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Icon(Icons.Filled.CloudUpload, null, tint = Blue, modifier = Modifier.size(40.dp))
                    Text("Tap to select document files", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("PDF, DOCX, ZIP, PNG, JPG up to 20 MB each — select multiple at once", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Archive, null, Modifier.size(12.dp), tint = Purple)
                        Text(" ZIP files are automatically extracted into individual files", fontSize = 11.sp, color = Purple)
                    }
                }
            }
        }
        s.fileError?.let { Text("⚠️ $it", color = MaterialTheme.colorScheme.error, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        s.zipNotice?.let { Text(it, color = Purple, fontSize = 12.sp) }

        if (s.files.isNotEmpty()) {
            Text(
                "${s.files.size} file${if (s.files.size > 1) "s" else ""} selected — each will be submitted separately for admin approval",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            s.files.forEachIndexed { index, f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Description, null, tint = Blue)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        Text(
                            FileOps.sizeLabel(f.size) + if (s.title.isBlank()) "  → Title: \"${FileOps.titleFromFileName(f.name)}\"" else "",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                        )
                    }
                    IconButton(onClick = { vm.removeFile(index) }, enabled = !s.submitting) { Icon(Icons.Filled.Close, "Remove") }
                }
            }
        }

        s.progressText?.let { Text(it, fontSize = 12.sp, color = Blue) }
        GradientButton(
            if (s.files.size > 1) "Submit ${s.files.size} Documents for Admin Approval" else "Submit Document for Admin Approval",
            { vm.submit(onDone) },
            Modifier.fillMaxWidth(),
            icon = Icons.Filled.CloudUpload,
            enabled = s.success == null && !s.extracting,
            loading = s.submitting
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Label(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Blue, modifier = Modifier.size(16.dp))
        Text("  $text", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(value, onChange, modifier = modifier, label = { Text(label, fontSize = 12.sp) }, singleLine = true, shape = RoundedCornerShape(14.dp))
}

@Composable
private fun Banner(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, message: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp)).padding(12.dp)
    ) {
        Icon(icon, null, tint = color)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, color = color, fontSize = 14.sp)
            Text(message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
