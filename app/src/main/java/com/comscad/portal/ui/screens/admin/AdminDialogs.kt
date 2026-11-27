package com.comscad.portal.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.data.remote.toUserMessage
import com.comscad.portal.ui.components.DropdownField
import com.comscad.portal.ui.components.PickerField
import com.comscad.portal.ui.components.PickerOption
import com.comscad.portal.ui.components.SearchInput
import com.comscad.portal.ui.components.SelectChip
import com.comscad.portal.util.Categories
import com.comscad.portal.util.CourseIcons
import com.comscad.portal.util.Departments
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Runs an admin action and shows errors as a snackbar. */
fun CoroutineScope.adminAction(block: suspend () -> Unit, after: () -> Unit = {}) {
    launch {
        try {
            block()
            after()
        } catch (e: Exception) {
            Portal.toast("Error: ${e.toUserMessage()}", true)
            Portal.refresh(showErrors = false)
        }
    }
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String = "Delete", onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DialogField(value: String, onChange: (String) -> Unit, label: String, number: Boolean = false, singleLine: Boolean = true) {
    OutlinedTextField(
        value, onChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = singleLine,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth()
    )
}

// ---------------------------------------------------------------------
//  Courses (AddCourseModal / EditCourseModal)
// ---------------------------------------------------------------------
@Composable
fun CourseDialog(existing: Course?, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var abbr by remember { mutableStateOf(existing?.abbreviation ?: "") }
    var dept by remember { mutableStateOf(existing?.department ?: Departments.all.first()) }
    var icon by remember { mutableStateOf(existing?.iconName ?: "Cpu") }
    var credits by remember { mutableStateOf((existing?.creditHours ?: 3).toString()) }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add New Course" else "Edit Course") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogField(code, { code = it; error = null }, "Course Code (e.g. CE301, EE202)")
                DialogField(title, { title = it }, "Course Title")
                DialogField(abbr, { abbr = it }, "Abbreviation (e.g. MSA, DLD, EDC)")
                DropdownField("Department / Major", Departments.all.map { it to it }, dept, { dept = it })
                DropdownField("Icon", CourseIcons.names.map { it to it }, icon, { icon = it })
                DialogField(credits, { credits = it.filter(Char::isDigit) }, "Credit Hours", number = true)
                DialogField(desc, { desc = it }, "Description", singleLine = false)
                val dup = Portal.findCourseByCode(code)
                if (dup != null && dup.id != existing?.id) {
                    Text("Course code \"${dup.code}\" already exists: ${dup.title}", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (code.isBlank() || title.isBlank()) {
                    error = "Course code and title are required."
                    return@TextButton
                }
                val dup = Portal.findCourseByCode(code)
                if (dup != null && dup.id != existing?.id) {
                    error = "Course code already exists."
                    return@TextButton
                }
                scope.adminAction({
                    if (existing == null) {
                        Portal.addCourse(code, title, abbr, dept, icon, credits.toIntOrNull() ?: 3, desc)
                    } else {
                        Portal.updateCourse(
                            existing.copy(
                                code = code.trim().uppercase(), title = title.trim(), abbreviation = abbr.trim().uppercase(),
                                department = dept, iconName = icon, creditHours = credits.toIntOrNull() ?: 3, description = desc
                            )
                        )
                    }
                }, onDismiss)
            }) { Text(if (existing == null) "Add Course" else "Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------------
//  Instructors (AddInstructorModal / EditInstructorModal / ManageInstructorCoursesModal)
// ---------------------------------------------------------------------
@Composable
fun AddInstructorDialog(courses: List<Course>, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Lecturer") }
    var dept by remember { mutableStateOf("Computer Engineering (CE)") }
    var selected by remember { mutableStateOf(setOf<String>()) }
    val dup = Portal.findDuplicateInstructor(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Instructor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogField(name, { name = it }, "Full Name (e.g. Dr. Kamran Ali)")
                if (dup != null) Text("An instructor named \"${dup.name}\" is already registered.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                DialogField(title, { title = it }, "Title (Lecturer, Assistant Professor...)")
                DropdownField("Department", Departments.all.drop(1).map { it to it }, dept, { dept = it })
                Text("Assign to courses", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                CourseMultiSelect(courses, selected) { selected = it }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && dup == null, onClick = {
                scope.adminAction({ Portal.addInstructor(name, selected.toList(), title.ifBlank { "Lecturer" }, dept) }, onDismiss)
            }) { Text("Add Instructor") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditInstructorDialog(inst: Instructor, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(inst.name) }
    var title by remember { mutableStateOf(inst.title) }
    var dept by remember { mutableStateOf(inst.department) }
    var email by remember { mutableStateOf(inst.email) }
    var office by remember { mutableStateOf(inst.office) }
    var spec by remember { mutableStateOf(inst.specialization) }
    var avatar by remember { mutableStateOf(inst.avatarUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Instructor") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogField(name, { name = it }, "Full Name")
                DialogField(title, { title = it }, "Title")
                DialogField(dept, { dept = it }, "Department")
                DialogField(email, { email = it }, "Email")
                DialogField(office, { office = it }, "Office (e.g. Room 201, Block A)")
                DialogField(spec, { spec = it }, "Specialization")
                DialogField(avatar, { avatar = it }, "Photo URL (optional)")
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                scope.adminAction({
                    Portal.updateInstructor(inst.copy(name = name.trim(), title = title, department = dept, email = email, office = office, specialization = spec, avatarUrl = avatar))
                }, onDismiss)
            }) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ManageCoursesDialog(inst: Instructor, courses: List<Course>, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(courses.filter { it.instructorIds.contains(inst.id) }.map { it.id }.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Courses taught by ${inst.name}") },
        text = { CourseMultiSelect(courses, selected) { selected = it } },
        confirmButton = {
            TextButton(onClick = { scope.adminAction({ Portal.updateInstructorCourses(inst.id, selected) }, onDismiss) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CourseMultiSelect(courses: List<Course>, selected: Set<String>, onChange: (Set<String>) -> Unit) {
    var q by remember { mutableStateOf("") }
    val needle = q.trim().lowercase()
    val list = courses.filter {
        needle.isEmpty() || it.code.lowercase().contains(needle) || it.title.lowercase().contains(needle) ||
            it.aliases.any { a -> a.contains(needle) }
    }
    Column {
        SearchInput(q, { q = it }, "Filter course by code, title...")
        LazyColumn(Modifier.heightIn(max = 280.dp)) {
            items(list, key = { it.id }) { c ->
                Row(
                    Modifier.fillMaxWidth().clickable { onChange(if (c.id in selected) selected - c.id else selected + c.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = c.id in selected, onCheckedChange = { onChange(if (it) selected + c.id else selected - c.id) })
                    Text("${c.code} - ${c.title}", fontSize = 13.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
//  Resources (EditResourceModal + queue "edit pending upload")
// ---------------------------------------------------------------------
@Composable
fun EditResourceDialog(resource: Resource, courses: List<Course>, instructors: List<Instructor>, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val custom = remember(resource.id) { Portal.parseCustom(resource) }
    var title by remember { mutableStateOf(resource.title) }
    var category by remember { mutableStateOf(resource.category) }
    var customCourse by remember { mutableStateOf(resource.courseId?.startsWith("custom:") == true) }
    var courseId by remember { mutableStateOf(if (customCourse) courses.firstOrNull()?.id ?: "" else resource.courseId ?: "") }
    var cCode by remember { mutableStateOf(custom.customCourseCode) }
    var cTitle by remember { mutableStateOf(custom.customCourseTitle) }
    var customInst by remember { mutableStateOf(custom.isCustomInstructor) }
    var instructorId by remember { mutableStateOf(if (customInst) UNKNOWN_INSTRUCTOR.id else resource.instructorId ?: UNKNOWN_INSTRUCTOR.id) }
    var iName by remember { mutableStateOf(custom.customInstructorName) }
    var exam by remember { mutableStateOf(resource.examType ?: "") }
    var session by remember { mutableStateOf(resource.semesterSession ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Document") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogField(title, { title = it }, "Document title")
                DropdownField("Category", Categories.uploadLabels.toList(), category, { category = it })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("Listed course", !customCourse) { customCourse = false }
                    SelectChip("New course", customCourse) { customCourse = true }
                }
                if (customCourse) {
                    DialogField(cCode, { cCode = it }, "Course Code")
                    DialogField(cTitle, { cTitle = it }, "Course Title")
                } else {
                    PickerField("Course", "Select course", courses.map { PickerOption(it.id, "${it.code} - ${it.title}", it.department, it.aliases) }, courseId, { courseId = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip("Listed instructor", !customInst) { customInst = false }
                    SelectChip("New instructor", customInst) { customInst = true }
                }
                if (customInst) {
                    DialogField(iName, { iName = it }, "Instructor name")
                } else {
                    PickerField("Instructor", "Select instructor", instructors.map { PickerOption(it.id, it.name, it.department) }, instructorId, { instructorId = it })
                }
                DialogField(exam, { exam = it }, "Exam type (Midterm, Terminal, Quiz 1...)")
                DialogField(session, { session = it }, "Semester session (Spring 2024...)")
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                val finalCourse = if (customCourse) "custom:${cCode.trim()}|${cTitle.trim()}" else courseId
                val finalInst = if (customInst) "custom:${iName.trim()}" else instructorId
                scope.adminAction({
                    Portal.updateResource(resource.id, title.trim(), category, finalCourse, finalInst, exam.ifBlank { null }, session.ifBlank { null })
                }, onDismiss)
            }) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminHint(text: String) {
    Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
}
