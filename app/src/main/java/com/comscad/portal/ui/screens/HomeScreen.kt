package com.comscad.portal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.UNKNOWN_INSTRUCTOR
import com.comscad.portal.ui.components.ChipRow
import com.comscad.portal.ui.components.CourseCard
import com.comscad.portal.ui.components.EmptyState
import com.comscad.portal.ui.components.GradientButton
import com.comscad.portal.ui.components.InstructorCard
import com.comscad.portal.ui.components.LoadingState
import com.comscad.portal.ui.components.Pill
import com.comscad.portal.ui.components.SearchInput
import com.comscad.portal.ui.components.SectionHeader
import com.comscad.portal.ui.components.SelectChip
import com.comscad.portal.ui.components.StatBox
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.Purple
import com.comscad.portal.util.Departments
import kotlinx.coroutines.launch

private fun courseInDept(dep: String, department: String): Boolean {
    if (dep == "All") return true
    if (department == "All Majors (CE, EE & EEE)" || department == "All") return true
    val full = Departments.filters.firstOrNull { it.first == dep }?.second
    return department == full || department == dep
}

private fun instInDept(dep: String, department: String): Boolean {
    if (dep == "All") return true
    val full = Departments.filters.firstOrNull { it.first == dep }?.second
    return department.contains(dep) || department == full
}

/** Website: HomePage.jsx */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onCourse: (String) -> Unit, onInstructor: (String) -> Unit, onUpload: () -> Unit) {
    val d by Portal.data.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf("courses") }
    var dept by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }

    val q = query.trim().lowercase()
    val searchedCourses = remember(d.courses, q) {
        if (q.isEmpty()) d.courses else d.courses.filter {
            it.title.lowercase().contains(q) || it.code.lowercase().contains(q) ||
                it.department.lowercase().contains(q) || it.abbreviation.lowercase().contains(q) ||
                it.aliases.any { a -> a.lowercase().contains(q) }
        }
    }
    val realInstructors = remember(d.instructors) {
        d.instructors.filter { it.id != UNKNOWN_INSTRUCTOR.id }
    }
    val searchedInstructors = remember(realInstructors, q) {
        if (q.isEmpty()) realInstructors else realInstructors.filter {
            it.name.lowercase().contains(q) || it.title.lowercase().contains(q) ||
                it.department.lowercase().contains(q) || it.specialization.lowercase().contains(q)
        }
    }
    val courses = remember(searchedCourses, dept) {
        searchedCourses.filter { courseInDept(dept, it.department) }
    }
    val instructors = remember(searchedInstructors, dept) {
        searchedInstructors.filter { instInDept(dept, it.department) }
    }

    val deptCounts = remember(searchedCourses, searchedInstructors, mode) {
        Departments.filters.associate { (label, _) ->
            val count = if (mode == "courses") searchedCourses.count { courseInDept(label, it.department) }
            else searchedInstructors.count { instInDept(label, it.department) }
            label to count
        }
    }

    PullToRefreshBox(
        isRefreshing = d.loading && d.loadedOnce,
        onRefresh = { scope.launch { Portal.refresh() } },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Hero ----------
            item(contentType = "hero") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Blue.copy(alpha = 0.10f), Purple.copy(alpha = 0.10f))))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Public, null, tint = Purple, modifier = Modifier.size(14.dp))
                        Text(" ComsCAD Engineering Resource Portal (CE • EE • EEE)", fontSize = 11.sp, color = Purple, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        buildAnnotatedString {
                            append("Find ")
                            withStyle(SpanStyle(color = Blue)) { append("Past Papers, Quizzes, ") }
                            withStyle(SpanStyle(color = Purple)) { append("Labs & Lectures") }
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tailored study hub for CE, EE and EEE students. Past papers, quizzes, assignment solutions, lab manuals and lecture slides organized by course and instructor.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientButton("Upload Document", onUpload, icon = Icons.Filled.CloudUpload)
                }
            }

            // ---------- Stats ----------
            item(contentType = "stats") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Available Courses", "${d.courses.size}", Icons.AutoMirrored.Filled.MenuBook, Blue, Modifier.weight(1f))
                    StatBox("Files Downloaded", "${d.totalDownloads}", Icons.Filled.Download, Purple, Modifier.weight(1f))
                }
            }

            if (d.error != null && d.courses.isEmpty()) {
                item(contentType = "error") {
                    EmptyState(Icons.Filled.WifiOff, "Can't reach the database", d.error!!, "Retry") { scope.launch { Portal.refresh() } }
                }
            }

            // ---------- Directory mode ----------
            item(contentType = "mode_switch") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("Courses (${searchedCourses.size})", mode == "courses", icon = Icons.AutoMirrored.Filled.MenuBook) { mode = "courses" }
                    SelectChip("Instructors (${realInstructors.size})", mode == "instructors", icon = Icons.Filled.Group) { mode = "instructors" }
                }
            }
            item(contentType = "filter_header") {
                SectionHeader(
                    if (mode == "courses") "Explore Engineering Courses" else "Faculty Instructors Directory",
                    if (mode == "courses") "Select a course to view instructors, past papers, quizzes and solutions."
                    else "Select an instructor to view all papers, quizzes, lab manuals and lecture notes."
                )
                Spacer(Modifier.height(6.dp))
                SearchInput(query, { query = it }, if (mode == "courses") "Search course title, code, OOP, DSA..." else "Search instructor by name...")
                Spacer(Modifier.height(10.dp))
                ChipRow(Departments.filters) { (label, _) ->
                    SelectChip(label, dept == label, deptCounts[label]) { dept = label }
                }
            }

            if (!d.loadedOnce && d.courses.isEmpty()) {
                item(contentType = "loading") { LoadingState() }
            } else if (mode == "courses") {
                if (courses.isEmpty()) {
                    item(contentType = "empty") {
                        EmptyState(Icons.Filled.SearchOff, "No Courses Found", "No course matched \"$query\". Try an abbreviation like OOP, DSA, DBS or select All.", "Clear Filters") {
                            query = ""; dept = "All"
                        }
                    }
                } else {
                    items(
                        items = courses,
                        key = { it.id },
                        contentType = { "course" }
                    ) { c ->
                        val instructorCount = d.courseInstructorIds[c.id]?.size ?: c.instructorIds.size
                        val fileCount = d.resourceCountByCourse[c.id] ?: 0
                        CourseCard(c, instructorCount, fileCount) { onCourse(c.id) }
                    }
                }
            } else {
                if (instructors.isEmpty()) {
                    item(contentType = "empty") {
                        EmptyState(Icons.Filled.SearchOff, "No Instructors Found", "No instructor matched \"$query\".", "Clear Filters") {
                            query = ""; dept = "All"
                        }
                    }
                } else {
                    items(
                        items = instructors,
                        key = { it.id },
                        contentType = { "instructor" }
                    ) { i ->
                        val counts = d.instructorCategoryCounts[i.id] ?: com.comscad.portal.data.InstructorCategoryCounts()
                        InstructorCard(i, counts) { onInstructor(i.id) }
                    }
                }
            }

            item(contentType = "footer") {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Pill("ComsCAD Resource Portal • Open-access study hub", MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
