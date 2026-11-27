package com.comscad.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.data.remote.toUserMessage
import com.comscad.portal.ui.components.Avatar
import com.comscad.portal.ui.components.ChipRow
import com.comscad.portal.ui.components.EmptyState
import com.comscad.portal.ui.components.GradientButton
import com.comscad.portal.ui.components.LoadingState
import com.comscad.portal.ui.components.Pill
import com.comscad.portal.ui.components.PortalCard
import com.comscad.portal.ui.components.ResourceCard
import com.comscad.portal.ui.components.SearchInput
import com.comscad.portal.ui.components.SectionHeader
import com.comscad.portal.ui.components.SelectChip
import com.comscad.portal.ui.components.rememberResourceActions
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.Purple
import com.comscad.portal.util.Categories
import com.comscad.portal.util.CourseIcons
import com.comscad.portal.util.FileOps
import kotlinx.coroutines.launch

// =====================================================================
//  Global search (website: SearchBar.jsx in the navbar)
// =====================================================================
@Composable
fun SearchScreen(onCourse: (String) -> Unit, onInstructor: (String, String?) -> Unit) {
    val d by Portal.data.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val courses = remember(d.courses, q) {
        if (q.isEmpty()) emptyList() else d.courses.filter {
            it.title.lowercase().contains(q) || it.code.lowercase().contains(q) || it.department.lowercase().contains(q) ||
                it.abbreviation.lowercase().contains(q) || it.aliases.any { a -> a.lowercase().contains(q) }
        }
    }
    val instructors = remember(d.instructors, q) {
        if (q.isEmpty()) emptyList() else d.instructors.filter {
            it.id != UNKNOWN_INSTRUCTOR.id &&
                (it.name.lowercase().contains(q) || it.department.lowercase().contains(q) || it.title.lowercase().contains(q))
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(contentType = "search_input") { SearchInput(query, { query = it }, "Search OOP, DSA, DBS, Dr. Asif...") }
        if (q.isEmpty()) {
            item(contentType = "empty") { EmptyState(Icons.Filled.SearchOff, "Search courses & instructors", "Type a course code, abbreviation (OOP, DSA) or a teacher's name.") }
        } else if (courses.isEmpty() && instructors.isEmpty()) {
            item(contentType = "empty") { EmptyState(Icons.Filled.SearchOff, "No results", "Nothing matched \"$query\".") }
        }
        if (courses.isNotEmpty()) item(contentType = "courses_header") { SectionHeader("Courses", icon = Icons.AutoMirrored.Filled.MenuBook) }
        items(courses, key = { "c" + it.id }, contentType = { "course" }) { c ->
            SearchRow(c.title, "${c.code}${if (c.abbreviation.isNotBlank()) " • ${c.abbreviation}" else ""} • ${c.department}", CourseIconBox(c)) { onCourse(c.id) }
        }
        if (instructors.isNotEmpty()) item(contentType = "instructors_header") { SectionHeader("Instructors", icon = Icons.Filled.Person) }
        items(instructors, key = { "i" + it.id }, contentType = { "instructor" }) { i ->
            SearchRow(i.name, "${i.title} • ${i.department}", { Avatar(i.avatarUrl, i.name, 40) }) {
                // Website: open the instructor inside their first course
                val first = d.courses.firstOrNull { it.instructorIds.contains(i.id) }
                onInstructor(i.id, first?.id)
            }
        }
    }
}

private fun CourseIconBox(c: Course): @Composable () -> Unit = {
    androidx.compose.foundation.layout.Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(com.comscad.portal.ui.theme.BrandGradient),
        contentAlignment = Alignment.Center
    ) { Icon(CourseIcons.of(c.iconName), null, tint = Color.White, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun SearchRow(title: String, subtitle: String, leading: @Composable () -> Unit, onClick: () -> Unit) {
    PortalCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            leading()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

// =====================================================================
//  Course detail (website: CourseDetailPage.jsx)
// =====================================================================
@Composable
fun CourseDetailScreen(courseId: String, onInstructor: (String, String) -> Unit, onUpload: () -> Unit, onHome: () -> Unit) {
    val d by Portal.data.collectAsStateWithLifecycle()
    val actions = rememberResourceActions()
    var tab by rememberSaveable { mutableStateOf("instructors") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    val course = remember(d.courseMap, courseId) { d.courseMap[courseId] }
    if (course == null) {
        if (!d.loadedOnce) LoadingState() else EmptyState(Icons.Filled.SearchOff, "Course Not Found", "This course no longer exists.", "Return to Home", onHome)
        return
    }
    val instructors = remember(d, course.id) { Portal.instructorsForCourse(d, course.id) }
    val files = remember(d.resources, course.id) { d.resources.filter { it.courseId == course.id } }
    val tabs = remember(instructors.size, files) {
        val count = { cat: String -> files.count { it.category == cat } }
        buildList {
            add(Triple("instructors", "Instructors", instructors.size))
            add(Triple("all", "All Resources", files.size))
            add(Triple("past-paper", "Past Papers", count("past-paper")))
            add(Triple("quiz", "Quizzes", count("quiz")))
            add(Triple("assignment", "Assignments", count("assignment")))
            add(Triple("lab-assignment", "Lab Assignments", count("lab-assignment")))
            add(Triple("lab-manual", "Lab Manuals", count("lab-manual")))
            if (count("lab-past-paper") > 0) add(Triple("lab-past-paper", "Lab Past Papers", count("lab-past-paper")))
            add(Triple("lecture", "Lectures", count("lecture")))
        }
    }
    val shown = remember(tab, files) {
        if (tab == "all") files else files.filter { it.category == tab }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(contentType = "banner") { CourseBanner(course, instructors.size, files.size) }
        item(contentType = "tabs") {
            ChipRow(tabs) { (id, label, n) ->
                val icon = when (id) {
                    "instructors" -> Icons.Filled.Group
                    "all" -> Icons.Filled.Layers
                    else -> Categories.of(id).icon
                }
                SelectChip(label, tab == id, n, icon) { tab = id }
            }
        }
        if (tab == "instructors") {
            item(contentType = "section_header") { SectionHeader("Instructors for ${course.title}", "Tap an instructor to view their uploaded content for this course.", Icons.Filled.Group) }
            if (instructors.isEmpty()) {
                item(contentType = "empty") { EmptyState(Icons.Filled.Group, "No instructors yet", "No instructors listed for this course yet.", "Upload the first document", onUpload) }
            }
            items(instructors, key = { it.id }, contentType = { "instructor" }) { inst ->
                val instFiles = remember(files, inst.id) { files.filter { it.instructorId == inst.id } }
                InstructorExpandable(
                    inst, instFiles, expanded == inst.id,
                    onToggle = { expanded = if (expanded == inst.id) null else inst.id },
                    onFullView = { onInstructor(inst.id, course.id) },
                    courseCode = course.code,
                    actions = actions
                )
            }
        } else {
            item(contentType = "section_header") {
                SectionHeader(
                    "${tabs.firstOrNull { it.first == tab }?.second ?: "Files"} (${shown.size})",
                    "Direct single download and document preview options.",
                    Icons.Filled.Description
                )
            }
            if (shown.isEmpty()) {
                item(contentType = "empty") {
                    EmptyState(Icons.Filled.Description, "No Files Found in this Section", "There are no uploaded items for this category in ${course.title} yet. Be the first to upload!", "Upload Document Now", onUpload)
                }
            }
            items(shown, key = { it.id }, contentType = { "resource" }) { ResourceCard(it, actions) }
        }
    }
}

@Composable
private fun CourseBanner(course: Course, instructorCount: Int, fileCount: Int) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Blue.copy(alpha = 0.12f), Purple.copy(alpha = 0.12f))))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(course.code, Blue)
            Pill(course.department, Purple)
        }
        Spacer(Modifier.height(10.dp))
        Text(course.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        if (course.description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(course.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("$instructorCount Teaching Instructors", MaterialTheme.colorScheme.onSurfaceVariant)
            Pill("$fileCount Total Course Files", MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstructorExpandable(
    inst: Instructor,
    files: List<Resource>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onFullView: () -> Unit,
    courseCode: String,
    actions: com.comscad.portal.ui.components.ResourceActions
) {
    val counts = remember(files) {
        var p = 0; var qz = 0; var a = 0; var l = 0; var lec = 0
        for (f in files) {
            when {
                f.category == "past-paper" -> p++
                f.category == "quiz" -> qz++
                f.category == "assignment" -> a++
                Categories.isLab(f.category) -> l++
                f.category == "lecture" -> lec++
            }
        }
        com.comscad.portal.data.InstructorCategoryCounts(p, qz, a, l, lec)
    }

    PortalCard(Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(inst.avatarUrl, inst.name, 48)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(inst.name, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.Filled.Verified, null, tint = Blue, modifier = Modifier.padding(start = 4.dp).size(14.dp))
                    }
                    Text(inst.title, fontSize = 12.sp, color = Purple)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (counts.papers > 0) Pill("${counts.papers} Papers", Blue)
                        if (counts.quizzes > 0) Pill("${counts.quizzes} Quiz", Purple)
                        if (counts.assignments > 0) Pill("${counts.assignments} Assign", Color(0xFF2563EB))
                        if (counts.labs > 0) Pill("${counts.labs} Labs", Color(0xFF059669))
                        if (counts.lectures > 0) Pill("${counts.lectures} Lec", Color(0xFFD97706))
                        Pill("${files.size} files", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
            if (isExpanded) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (files.isEmpty()) {
                        Text("No files uploaded for this instructor in $courseCode yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Showing all ${files.size} files by ${inst.name}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            TextButton(onClick = onFullView) { Text("Full View & ZIP") }
                        }
                        files.forEach { ResourceCard(it, actions) }
                    }
                }
            }
        }
    }
}

// =====================================================================
//  Instructor detail (website: InstructorDetailPage.jsx + CategoryFilesPage.jsx)
// =====================================================================
@Composable
fun InstructorDetailScreen(instructorId: String, courseId: String?, onHome: () -> Unit) {
    val d by Portal.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val actions = rememberResourceActions()
    var tab by rememberSaveable { mutableStateOf("all") }
    var zipping by rememberSaveable { mutableStateOf(false) }
    var progress by rememberSaveable { mutableIntStateOf(0) }

    val inst = remember(d.instructorMap, instructorId) { d.instructorMap[instructorId] }
    if (inst == null) {
        if (!d.loadedOnce) LoadingState() else EmptyState(Icons.Filled.SearchOff, "Instructor Not Found", "This instructor no longer exists.", "Return to Home", onHome)
        return
    }
    val course = remember(d.courseMap, courseId) { if (courseId != null) d.courseMap[courseId] else null }
    val all = remember(d.resources, inst.id, course?.id) { Portal.instructorResources(d, inst.id, course?.id) }
    val cats = remember(all) {
        listOf(Triple("all", "All Resources", all.size)) +
            Categories.all.map { Triple(it.id, it.plural, all.count { r -> r.category == it.id }) }
    }
    val shown = remember(tab, all) {
        if (tab == "all") all else all.filter { it.category == tab }
    }

    fun zip(items: List<Resource>, label: String) {
        if (items.isEmpty()) {
            Portal.toast("No resources available for this instructor yet.")
            return
        }
        zipping = true
        progress = 0
        scope.launch {
            try {
                val name = "${inst.name.replace(Regex("[^a-zA-Z0-9]"), "_")}_${course?.code ?: "COMSATS"}_$label.zip"
                FileOps.downloadZip(context, name, items, { Categories.of(it.category).folder }) { progress = it }
                Portal.toast("Saved ZIP archive \"$name\" to Downloads/Comscad")
            } catch (e: Exception) {
                Portal.toast("Failed to generate ZIP file: ${e.toUserMessage()}", true)
            } finally {
                zipping = false
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(contentType = "banner") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Blue.copy(alpha = 0.12f), Purple.copy(alpha = 0.12f))))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                if (course != null) Text("${course.code} / ${inst.name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(inst.avatarUrl, inst.name, 72)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(inst.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                        Text(inst.title, fontSize = 13.sp, color = Purple, fontWeight = FontWeight.SemiBold)
                        Text("${inst.department} • COMSATS University", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val about = listOf(inst.bio, inst.specialization.takeIf { it.isNotBlank() }?.let { "Specialization: $it" }.orEmpty(),
                    inst.office.takeIf { it.isNotBlank() && it != "N/A" }?.let { "Office: $it" }.orEmpty(),
                    inst.email.takeIf { it.isNotBlank() }.orEmpty()).filter { it.isNotBlank() }
                if (about.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    about.forEach { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    if (zipping) "Compressing ZIP ($progress%)..." else "Download All Resources (.ZIP)",
                    { zip(all, "All_Resources") },
                    Modifier.fillMaxWidth(),
                    icon = Icons.Filled.Archive,
                    enabled = all.isNotEmpty(),
                    loading = zipping
                )
                if (zipping) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                }
                Text("Bundles ${all.size} files into 1 ZIP archive", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item(contentType = "section_header") { SectionHeader("Study Resources Repository", "Browse all study materials or select a category.", Icons.Filled.Description) }
        item(contentType = "tabs") {
            ChipRow(cats) { (id, label, n) ->
                SelectChip(label, tab == id, n, if (id == "all") Icons.Filled.Layers else Categories.of(id).icon) { tab = id }
            }
        }
        if (tab != "all" && shown.isNotEmpty()) {
            item(contentType = "zip_action") {
                // Website: CategoryFilesPage "Download <category> ZIP"
                TextButton(onClick = { zip(shown, Categories.of(tab).folder) }, enabled = !zipping) {
                    Icon(Icons.Filled.Archive, null, Modifier.size(16.dp))
                    Text("  Download ${Categories.of(tab).plural} ZIP")
                }
            }
        }
        if (shown.isEmpty()) {
            item(contentType = "empty") {
                EmptyState(
                    Icons.Filled.SearchOff,
                    "No Resources Found",
                    if (tab == "all") "No study materials uploaded for this instructor yet."
                    else "No files uploaded in the \"${Categories.of(tab).plural}\" category yet.",
                    if (tab != "all") "Show All Resources" else null,
                    if (tab != "all") ({ tab = "all" }) else null
                )
            }
        }
        items(shown, key = { it.id }, contentType = { "resource" }) { ResourceCard(it, actions) }
        item(contentType = "spacer") { Spacer(Modifier.height(8.dp)) }
    }
}
