package com.comscad.portal.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comscad.portal.data.Portal
import com.comscad.portal.data.PortalData
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.ui.components.Avatar
import com.comscad.portal.ui.components.ChipRow
import com.comscad.portal.ui.components.DropdownField
import com.comscad.portal.ui.components.EmptyState
import com.comscad.portal.ui.components.GradientButton
import com.comscad.portal.ui.components.Pill
import com.comscad.portal.ui.components.PortalCard
import com.comscad.portal.ui.components.ResourceActions
import com.comscad.portal.ui.components.SearchInput
import com.comscad.portal.ui.components.SelectChip
import com.comscad.portal.ui.components.StatBox
import com.comscad.portal.ui.components.rememberResourceActions
import com.comscad.portal.ui.theme.Amber
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.Emerald
import com.comscad.portal.ui.theme.Purple
import com.comscad.portal.ui.theme.Rose
import com.comscad.portal.util.Categories
import com.comscad.portal.util.CourseIcons

/** Website: AdminPage.jsx and the components in components/admin. */
@Composable
fun AdminScreen() {
    val unlocked by Portal.adminUnlocked.collectAsStateWithLifecycle()
    if (!unlocked) AdminLogin() else AdminDashboard()
}

@Composable
private fun AdminLogin() {
    var key by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    val submit = { error = !Portal.unlockAdmin(key) }
    Column(
        Modifier.fillMaxSize().imePadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Purple.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Lock, null, tint = Purple, modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.height(14.dp))
        Text("Admin Authentication", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        Text("Enter admin passkey to access the document moderation queue.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = key,
            onValueChange = { key = it; error = false },
            leadingIcon = { Icon(Icons.Filled.Key, null) },
            placeholder = { Text("Enter admin passkey") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            isError = error,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth()
        )
        if (error) {
            Text("Incorrect admin passkey. Please try again.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(14.dp))
        GradientButton("Unlock Portal", { submit() }, Modifier.fillMaxWidth())
    }
}

private val adminTabs = listOf(
    "queue" to "Review Queue",
    "explorer" to "Nested Explorer",
    "resources" to "All Live Resources",
    "courses" to "Manage Courses",
    "instructors" to "Manage Instructors",
    "trash" to "Trash Box"
)

@Composable
private fun AdminDashboard() {
    val d by Portal.data.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val actions = rememberResourceActions()
    var tab by rememberSaveable { mutableStateOf("queue") }

    // dialog state
    var addCourse by remember { mutableStateOf(false) }
    var addInstructor by remember { mutableStateOf(false) }
    var editCourse by remember { mutableStateOf<Course?>(null) }
    var editInstructor by remember { mutableStateOf<Instructor?>(null) }
    var manageCourses by remember { mutableStateOf<Instructor?>(null) }
    var editResource by remember { mutableStateOf<Resource?>(null) }
    var confirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    val ask: (String, String, () -> Unit) -> Unit = { title, msg, action -> confirm = Triple(title, msg, action) }

    var liveQ by rememberSaveable { mutableStateOf("") }
    var liveCat by rememberSaveable { mutableStateOf("all") }
    var liveCourse by rememberSaveable { mutableStateOf("all") }

    var expQ by rememberSaveable { mutableStateOf("") }
    var openCourse by rememberSaveable { mutableStateOf<String?>(null) }
    var openInst by rememberSaveable { mutableStateOf<String?>(null) }

    var coursesQ by rememberSaveable { mutableStateOf("") }
    var instructorsQ by rememberSaveable { mutableStateOf("") }
    var trashQ by rememberSaveable { mutableStateOf("") }
    var trashSelected by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column {
                Pill("ComsCAD Resource Moderation Portal", Purple)
                Spacer(Modifier.height(6.dp))
                Text("Admin Dashboard & Catalog Manager", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                Text("Add or delete courses, manage instructors and review student uploads.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton("Course", { addCourse = true }, icon = Icons.Filled.PlaylistAdd)
                    GradientButton("Instructor", { addInstructor = true }, icon = Icons.Filled.PersonAdd)
                    OutlinedButton(onClick = { Portal.lockAdmin() }, shape = RoundedCornerShape(14.dp)) { Text("Lock") }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("Pending", "${d.pendingUploads.size}", Icons.Filled.HourglassTop, Amber, Modifier.weight(1f))
                StatBox("Approved", "${d.resources.size}", Icons.Filled.CheckCircle, Emerald, Modifier.weight(1f))
            }
        }
        item(contentType = "downloads_stat") {
            StatBox("Total Student Downloads", "${d.totalDownloads}", Icons.Filled.Download, Blue, Modifier.fillMaxWidth())
        }
        item(contentType = "tabs") {
            ChipRow(adminTabs) { (id, label) ->
                val n = when (id) {
                    "queue" -> d.pendingUploads.size
                    "resources" -> d.resources.size
                    "courses" -> d.courses.size
                    "instructors" -> d.instructors.size
                    "trash" -> d.trashResources.size
                    else -> null
                }
                SelectChip(label, tab == id, n) { tab = id }
            }
        }

        when (tab) {
            "queue" -> queueTab(d, actions, scope, onEdit = { editResource = it }, ask = ask)
            "explorer" -> explorerTab(d, actions, expQ, { expQ = it }, openCourse, { openCourse = it }, openInst, { openInst = it }, onEditCourse = { editCourse = it }, onEditInstructor = { editInstructor = it }, onEditResource = { editResource = it }, ask = ask, scope = scope)
            "resources" -> liveResourcesTab(d, actions, liveQ, { liveQ = it }, liveCat, { liveCat = it }, liveCourse, { liveCourse = it }, onEdit = { editResource = it }, ask = ask, scope = scope)
            "courses" -> coursesTab(d, coursesQ, { coursesQ = it }, onEdit = { editCourse = it }, ask = ask, scope = scope)
            "instructors" -> instructorsTab(d, instructorsQ, { instructorsQ = it }, onEdit = { editInstructor = it }, onManage = { manageCourses = it }, ask = ask, scope = scope)
            "trash" -> trashTab(d, actions, trashQ, { trashQ = it }, trashSelected, { trashSelected = it }, ask = ask, scope = scope)
        }
        item(contentType = "spacer") { Spacer(Modifier.height(24.dp)) }
    }

    if (addCourse) CourseDialog(null) { addCourse = false }
    editCourse?.let { CourseDialog(it) { editCourse = null } }
    if (addInstructor) AddInstructorDialog(d.courses) { addInstructor = false }
    editInstructor?.let { EditInstructorDialog(it) { editInstructor = null } }
    manageCourses?.let { ManageCoursesDialog(it, d.courses) { manageCourses = null } }
    editResource?.let { EditResourceDialog(it, d.courses, d.instructors) { editResource = null } }
    confirm?.let { (t, m, a) -> ConfirmDialog(t, m, onDismiss = { confirm = null }, onConfirm = a) }
}

// ---------------------------------------------------------------------
//  Shared row widgets
// ---------------------------------------------------------------------
@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(icon, null, Modifier.size(16.dp), tint = color)
        Text(" $label", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminResourceRow(r: Resource, d: PortalData, actions: ResourceActions, content: @Composable () -> Unit) {
    val cat = Categories.of(r.category)
    val course = d.courseMap[r.courseId]
    val inst = d.instructorMap[r.instructorId]
    val custom = Portal.parseCustom(r)
    PortalCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Description, null, tint = Blue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(r.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            }
            Text("${r.fileName} • ${r.fileSize ?: "?"} • ${r.createdDate}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(cat.label, cat.color)
                when {
                    course != null -> Pill("${course.code} - ${course.title}", Blue)
                    custom.customCourseCode.isNotBlank() || custom.customCourseTitle.isNotBlank() ->
                        Pill("NEW COURSE: ${custom.customCourseCode} ${custom.customCourseTitle}".trim(), Amber)
                    else -> Pill("Unknown course", Amber)
                }
                when {
                    custom.isCustomInstructor -> Pill("NEW INSTRUCTOR: ${custom.customInstructorName}", Amber)
                    inst != null -> Pill(inst.name, Purple)
                    else -> Pill("Unknown instructor", Amber)
                }
                Pill("By ${r.uploaderName ?: "Student"}", MaterialTheme.colorScheme.onSurfaceVariant)
                if (r.status == "approved") Pill("${r.downloadsCount} downloads", Emerald)
            }
            FlowRow {
                SmallAction(Icons.Filled.Visibility, "Preview", Blue) { actions.preview(r) }
                content()
            }
        }
    }
}

// ---------------------------------------------------------------------
//  Tabs
// ---------------------------------------------------------------------
private fun LazyListScope.queueTab(
    d: PortalData,
    actions: ResourceActions,
    scope: kotlinx.coroutines.CoroutineScope,
    onEdit: (Resource) -> Unit,
    ask: (String, String, () -> Unit) -> Unit
) {
    val pending = d.pendingUploads
    if (pending.isEmpty()) {
        item { EmptyState(Icons.Filled.CheckCircle, "Moderation Queue is All Clear!", "There are no pending documents waiting for admin approval.") }
        return
    }
    if (pending.size > 1) {
        item {
            GradientButton("Approve All (${pending.size}) Documents", {
                ask("Approve all?", "Publish all ${pending.size} pending documents?") { scope.adminAction({ Portal.approveAll() }) }
            }, Modifier.fillMaxWidth(), icon = Icons.Filled.CheckCircle)
        }
    }
    items(
        items = pending,
        key = { "q" + it.id },
        contentType = { "pending_resource" }
    ) { r ->
        AdminResourceRow(r, d, actions) {
            SmallAction(Icons.Filled.CheckCircle, "Approve", Emerald) { scope.adminAction({ Portal.approveUpload(r.id) }) }
            SmallAction(Icons.Filled.Edit, "Edit", Blue) { onEdit(r) }
            SmallAction(Icons.Filled.Delete, "Reject", Rose) {
                ask("Reject upload?", "\"${r.title}\" will be permanently removed.") { scope.adminAction({ Portal.rejectUpload(r.id) }) }
            }
        }
    }
}

private fun LazyListScope.liveResourcesTab(
    d: PortalData,
    actions: ResourceActions,
    q: String,
    onQChange: (String) -> Unit,
    cat: String,
    onCatChange: (String) -> Unit,
    course: String,
    onCourseChange: (String) -> Unit,
    onEdit: (Resource) -> Unit,
    ask: (String, String, () -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val needle = q.trim().lowercase()
    val list = d.resources.filter {
        (cat == "all" || it.category == cat) && (course == "all" || it.courseId == course) &&
            (needle.isEmpty() || it.title.lowercase().contains(needle) || (it.uploaderName ?: "").lowercase().contains(needle))
    }
    item(key = "live_controls", contentType = "live_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SearchInput(q, onQChange, "Search documents by title or uploader...")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField("Category", listOf("all" to "All categories") + Categories.all.map { it.id to it.plural }, cat, onCatChange, Modifier.weight(1f))
                DropdownField("Course", listOf("all" to "All courses") + d.courses.map { it.id to it.code }, course, onCourseChange, Modifier.weight(1f))
            }
            Text("${list.size} live documents", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (list.isEmpty()) EmptyState(Icons.Filled.Description, "No documents", "No live documents match these filters.")
        }
    }
    items(
        items = list,
        key = { "lr_" + it.id },
        contentType = { "admin_resource" }
    ) { r ->
        AdminResourceRow(r, d, actions) {
            SmallAction(Icons.Filled.Download, "Download", Purple) { actions.download(r) }
            SmallAction(Icons.Filled.Edit, "Edit", Blue) { onEdit(r) }
            SmallAction(Icons.Filled.Delete, "Delete", Rose) {
                ask("Move to Trash?", "\"${r.title}\" will be moved to the Trash Box.") { scope.adminAction({ Portal.moveToTrash(r.id) }) }
            }
        }
    }
}

private fun LazyListScope.explorerTab(
    d: PortalData,
    actions: ResourceActions,
    q: String,
    onQChange: (String) -> Unit,
    openCourse: String?,
    onToggleCourse: (String) -> Unit,
    openInst: String?,
    onToggleInst: (String) -> Unit,
    onEditCourse: (Course) -> Unit,
    onEditInstructor: (Instructor) -> Unit,
    onEditResource: (Resource) -> Unit,
    ask: (String, String, () -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val needle = q.trim().lowercase()
    val courses = d.courses.filter { c ->
        needle.isEmpty() || c.code.lowercase().contains(needle) || c.title.lowercase().contains(needle) ||
            Portal.instructorsForCourse(d, c.id).any { it.name.lowercase().contains(needle) } ||
            (d.resourcesByCourse[c.id]?.any { it.title.lowercase().contains(needle) } == true)
    }
    item(key = "explorer_search", contentType = "search") {
        SearchInput(q, onQChange, "Filter courses, teachers, documents...")
    }
    items(
        items = courses,
        key = { "exp_" + it.id },
        contentType = { "explorer_course" }
    ) { c ->
        val insts = Portal.instructorsForCourse(d, c.id)
        val fileCount = d.resourceCountByCourse[c.id] ?: 0
        val isCourseOpen = openCourse == c.id
        PortalCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable { onToggleCourse(c.id) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(CourseIcons.of(c.iconName), null, tint = Blue)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${c.code} - ${c.title}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${insts.size} teachers • $fileCount files", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEditCourse(c) }) { Icon(Icons.Filled.Edit, "Edit", tint = Blue) }
                    IconButton(onClick = { ask("Delete course?", "Delete \"${c.code} - ${c.title}\"?") { scope.adminAction({ Portal.deleteCourse(c.id) }) } }) {
                        Icon(Icons.Filled.Delete, "Delete", tint = Rose)
                    }
                    Icon(if (isCourseOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                }
                if (isCourseOpen) {
                    Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (insts.isEmpty()) Text("No teachers linked to this course.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val files = d.resourcesByCourse[c.id] ?: emptyList()
                        insts.forEach { inst ->
                            val key = c.id + "|" + inst.id
                            val isInstOpen = openInst == key
                            val instFiles = files.filter { it.instructorId == inst.id }
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onToggleInst(key) }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Avatar(inst.avatarUrl, inst.name, 32)
                                Spacer(Modifier.width(8.dp))
                                Text("${inst.name} (${instFiles.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                                if (inst.id != UNKNOWN_INSTRUCTOR.id) {
                                    IconButton(onClick = { onEditInstructor(inst) }) { Icon(Icons.Filled.Edit, "Edit", tint = Blue, modifier = Modifier.size(18.dp)) }
                                }
                                Icon(if (isInstOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                            }
                            if (isInstOpen) {
                                if (instFiles.isEmpty()) Text("No documents.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                instFiles.forEach { r ->
                                    AdminResourceRow(r, d, actions) {
                                        SmallAction(Icons.Filled.Edit, "Edit", Blue) { onEditResource(r) }
                                        SmallAction(Icons.Filled.Delete, "Delete", Rose) {
                                            ask("Move to Trash?", "\"${r.title}\" will be moved to the Trash Box.") { scope.adminAction({ Portal.moveToTrash(r.id) }) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.coursesTab(
    d: PortalData,
    q: String,
    onQChange: (String) -> Unit,
    onEdit: (Course) -> Unit,
    ask: (String, String, () -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val needle = q.trim().lowercase()
    val list = d.courses.filter {
        needle.isEmpty() || it.code.lowercase().contains(needle) || it.title.lowercase().contains(needle) ||
            it.department.lowercase().contains(needle) || it.abbreviation.lowercase().contains(needle)
    }
    item(key = "courses_search", contentType = "search") {
        SearchInput(q, onQChange, "Search courses...")
    }
    items(
        items = list,
        key = { "c_" + it.id },
        contentType = { "admin_course" }
    ) { c ->
        val instructorCount = d.courseInstructorIds[c.id]?.size ?: c.instructorIds.size
        val fileCount = d.resourceCountByCourse[c.id] ?: 0
        PortalCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(CourseIcons.of(c.iconName), null, tint = Blue)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${c.code}${if (c.abbreviation.isNotBlank()) " (${c.abbreviation})" else ""} - ${c.title}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("${c.department} • $instructorCount instructors • $fileCount files", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onEdit(c) }) { Icon(Icons.Filled.Edit, "Edit", tint = Blue) }
                IconButton(onClick = { ask("Delete course?", "Delete \"${c.code} - ${c.title}\"? Its documents stay in the database.") { scope.adminAction({ Portal.deleteCourse(c.id) }) } }) {
                    Icon(Icons.Filled.Delete, "Delete", tint = Rose)
                }
            }
        }
    }
}

private fun LazyListScope.instructorsTab(
    d: PortalData,
    q: String,
    onQChange: (String) -> Unit,
    onEdit: (Instructor) -> Unit,
    onManage: (Instructor) -> Unit,
    ask: (String, String, () -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val needle = q.trim().lowercase()
    val list = d.instructors.filter {
        it.id != UNKNOWN_INSTRUCTOR.id &&
            (needle.isEmpty() || it.name.lowercase().contains(needle) || it.department.lowercase().contains(needle))
    }
    item(key = "instructors_search", contentType = "search") {
        SearchInput(q, onQChange, "Search instructors...")
    }
    items(
        items = list,
        key = { "i_" + it.id },
        contentType = { "admin_instructor" }
    ) { inst ->
        val courseCodes = d.coursesByInstructor[inst.id]?.joinToString(", ") { it.code } ?: ""
        PortalCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(inst.avatarUrl, inst.name, 40)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(inst.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${inst.title} • ${inst.department}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (courseCodes.isBlank()) "No courses assigned" else "Courses: $courseCodes", fontSize = 11.sp, color = Purple)
                    }
                }
                Row {
                    SmallAction(Icons.Filled.Edit, "Edit", Blue) { onEdit(inst) }
                    SmallAction(Icons.AutoMirrored.Filled.MenuBook, "Courses", Purple) { onManage(inst) }
                    SmallAction(Icons.Filled.Delete, "Delete", Rose) {
                        ask("Delete instructor?", "Delete \"${inst.name}\"?") { scope.adminAction({ Portal.deleteInstructor(inst.id) }) }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.trashTab(
    d: PortalData,
    actions: ResourceActions,
    q: String,
    onQChange: (String) -> Unit,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    ask: (String, String, () -> Unit) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    if (d.trashResources.isEmpty()) {
        item(contentType = "empty") {
            EmptyState(Icons.Filled.Delete, "Trash Box is empty", "Deleted documents appear here and can be restored.")
        }
        return
    }
    val needle = q.trim().lowercase()
    val list = if (needle.isEmpty()) d.trashResources else d.trashResources.filter { it.title.lowercase().contains(needle) }

    item(key = "trash_controls", contentType = "trash_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchInput(q, onQChange, "Search deleted resources...")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SmallAction(Icons.Filled.Restore, "Restore all", Emerald) {
                    ask("Restore all?", "Restore all ${d.trashResources.size} documents?") { scope.adminAction({ Portal.restore(d.trashResources.map { it.id }) }) }
                }
                SmallAction(Icons.Filled.DeleteForever, "Empty trash", Rose) {
                    ask("Empty Trash Box?", "Permanently delete ${d.trashResources.size} documents? This cannot be undone.") {
                        scope.adminAction({ Portal.hardDelete(d.trashResources.map { it.id }) })
                    }
                }
            }
            if (selected.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmallAction(Icons.Filled.Restore, "Restore ${selected.size}", Emerald) {
                        val ids = selected.filter { id -> d.trashResources.any { it.id == id } }
                        scope.adminAction({ Portal.restore(ids) }, { onSelectedChange(emptySet()) })
                    }
                    SmallAction(Icons.Filled.DeleteForever, "Delete ${selected.size}", Rose) {
                        ask("Delete selected?", "Permanently delete ${selected.size} documents?") {
                            scope.adminAction({ Portal.hardDelete(selected) }, { onSelectedChange(emptySet()) })
                        }
                    }
                }
            }
        }
    }
    items(
        items = list,
        key = { "t_" + it.id },
        contentType = { "trash_resource" }
    ) { r ->
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = r.id in selected,
                onCheckedChange = { isChecked ->
                    onSelectedChange(if (isChecked) selected + r.id else selected - r.id)
                }
            )
            Box(Modifier.weight(1f)) {
                AdminResourceRow(r, d, actions) {
                    SmallAction(Icons.Filled.Restore, "Restore", Emerald) { scope.adminAction({ Portal.restore(listOf(r.id)) }) }
                    SmallAction(Icons.Filled.DeleteForever, "Delete forever", Rose) {
                        ask("Delete permanently?", "\"${r.title}\" will be deleted forever.") { scope.adminAction({ Portal.hardDelete(listOf(r.id)) }) }
                    }
                }
            }
        }
    }
}

