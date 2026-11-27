package com.comscad.portal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.comscad.portal.data.Portal
import com.comscad.portal.data.PortalData
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.remote.toUserMessage
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.BrandGradient
import com.comscad.portal.ui.theme.Purple
import com.comscad.portal.util.Categories
import com.comscad.portal.util.CourseIcons
import com.comscad.portal.util.FileOps
import kotlinx.coroutines.launch

@Composable
fun CourseCard(
    course: Course,
    instructorCount: Int,
    fileCount: Int,
    onClick: () -> Unit
) {
    PortalCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(course.code, Blue)
                if (course.abbreviation.isNotBlank()) Pill(course.abbreviation, Purple)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(BrandGradient),
                    contentAlignment = Alignment.Center
                ) { Icon(CourseIcons.of(course.iconName), null, tint = Color.White) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(course.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(course.department, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Group, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(" $instructorCount Instructors", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(14.dp))
                Icon(Icons.Filled.Description, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(" $fileCount Files", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun CourseCard(course: Course, data: PortalData, onClick: () -> Unit) {
    val instructorCount = data.courseInstructorIds[course.id]?.size ?: course.instructorIds.size
    val fileCount = data.resourceCountByCourse[course.id] ?: 0
    CourseCard(course, instructorCount, fileCount, onClick)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstructorCard(
    instructor: Instructor,
    categoryCounts: com.comscad.portal.data.InstructorCategoryCounts,
    onClick: () -> Unit
) {
    PortalCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(instructor.avatarUrl, instructor.name, 54)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(instructor.name, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.Verified, null, tint = Blue, modifier = Modifier.size(16.dp))
                    }
                    if (instructor.title.isNotBlank()) Text(instructor.title, fontSize = 12.sp, color = Purple, fontWeight = FontWeight.SemiBold)
                    if (instructor.department.isNotBlank()) Text(instructor.department, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            val about = instructor.bio.ifBlank { instructor.specialization }
            if (about.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(about, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("Papers ${categoryCounts.papers}", Blue)
                Pill("Quizzes ${categoryCounts.quizzes}", Purple)
                Pill("Assign ${categoryCounts.assignments}", Color(0xFF2563EB))
                Pill("Labs ${categoryCounts.labs}", Color(0xFF059669))
                Pill("Lectures ${categoryCounts.lectures}", Color(0xFFD97706))
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("View Resources & Bulk ZIP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Blue, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Blue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun InstructorCard(instructor: Instructor, data: PortalData, courseId: String?, onClick: () -> Unit) {
    val counts = if (courseId == null) {
        data.instructorCategoryCounts[instructor.id] ?: com.comscad.portal.data.InstructorCategoryCounts()
    } else {
        val res = Portal.instructorResources(data, instructor.id, courseId)
        var p = 0; var q = 0; var a = 0; var l = 0; var lec = 0
        for (r in res) {
            when {
                r.category == "past-paper" -> p++
                r.category == "quiz" -> q++
                r.category == "assignment" -> a++
                Categories.isLab(r.category) -> l++
                r.category == "lecture" -> lec++
            }
        }
        com.comscad.portal.data.InstructorCategoryCounts(p, q, a, l, lec)
    }
    InstructorCard(instructor, counts, onClick)
}

/** Download + preview actions shared by every resource list. */
class ResourceActions(
    val download: (Resource) -> Unit,
    val preview: (Resource) -> Unit,
    val busyId: String?
)

@Composable
fun rememberResourceActions(): ResourceActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var previewing by remember { mutableStateOf<Resource?>(null) }

    previewing?.let { r -> FilePreviewDialog(r, onDismiss = { previewing = null }) }

    return remember(busy) {
        ResourceActions(
            download = { r ->
                if (busy == null) {
                    busy = r.id
                    scope.launch {
                        try {
                            val name = FileOps.download(context, r)
                            Portal.toast("Downloading \"$name\" to Downloads/Comscad")
                        } catch (e: Exception) {
                            Portal.toast("Download failed: ${e.toUserMessage()}", true)
                        } finally {
                            busy = null
                        }
                    }
                }
            },
            preview = { previewing = it },
            busyId = busy
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResourceCard(resource: Resource, actions: ResourceActions, extra: (@Composable () -> Unit)? = null) {
    val cat = Categories.of(resource.category)
    val instructor = Portal.instructor(resource.instructorId)
    PortalCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(cat.label, cat.color)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Filled.CalendarMonth, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(" ${resource.semesterSession ?: "—"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Text(resource.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            if (instructor != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, null, Modifier.size(14.dp), tint = Purple)
                    Text(" ${instructor.name}", fontSize = 12.sp, color = Purple, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Meta(Icons.Filled.SdStorage, resource.fileSize ?: "—")
                Meta(Icons.Filled.Person, resource.uploaderName ?: "Student")
                Meta(Icons.Filled.Download, "${resource.downloadsCount} Downloads")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { actions.preview(resource) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Visibility, null, Modifier.size(16.dp))
                    Text(" Preview", fontSize = 13.sp)
                }
                if (actions.busyId == resource.id) {
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else {
                    GradientButton("Download", { actions.download(resource) }, Modifier.weight(1f), icon = Icons.Filled.Download)
                }
            }
            if (extra != null) {
                Spacer(Modifier.height(8.dp))
                extra()
            }
        }
    }
}

@Composable
private fun Meta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(" $text", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
