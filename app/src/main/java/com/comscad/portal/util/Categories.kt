package com.comscad.portal.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.Purple

data class Category(val id: String, val label: String, val plural: String, val icon: ImageVector, val color: Color, val folder: String)

/** The website's resource categories (UploadPage.jsx / CourseDetailPage.jsx). */
object Categories {
    val all = listOf(
        Category("past-paper", "Past Paper", "Past Papers", Icons.Filled.Archive, Blue, "Past_Papers"),
        Category("quiz", "Quiz", "Quizzes", Icons.Filled.Quiz, Purple, "Quizzes"),
        Category("assignment", "Assignment", "Assignments", Icons.AutoMirrored.Filled.Assignment, Color(0xFF2563EB), "Assignments"),
        Category("lab-assignment", "Lab Assignment", "Lab Assignments", Icons.Filled.Science, Color(0xFF059669), "Lab_Assignments"),
        Category("lab-manual", "Lab Manual", "Lab Manuals", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF9333EA), "Lab_Manuals"),
        Category("lab-past-paper", "Lab Past Paper", "Lab Past Papers", Icons.Filled.Biotech, Color(0xFF0D9488), "Lab_Past_Papers"),
        Category("lecture", "Lecture", "Lectures", Icons.Filled.Slideshow, Color(0xFFD97706), "Lectures"),
        Category("other", "Other", "Other Notes", Icons.Filled.Description, Color(0xFF64748B), "Other_Notes")
    )

    /** Labels used in the upload form's category dropdown. */
    val uploadLabels = mapOf(
        "past-paper" to "📜 Past Paper (Exam Paper)",
        "quiz" to "📝 Quiz",
        "assignment" to "📑 Assignment Solution",
        "lab-assignment" to "🧪 Lab Assignment",
        "lab-manual" to "📘 Lab Manual",
        "lab-past-paper" to "🧪📜 Lab Past Paper",
        "lecture" to "🎙️ Lecture Slides / Notes",
        "other" to "📚 Other Notes & Materials"
    )

    private val byId = all.associateBy { it.id }

    fun of(id: String?): Category = (if (id != null) byId[id] else null) ?: all.last()

    fun isLab(id: String) = id == "lab-assignment" || id == "lab-manual" || id == "lab-past-paper"
}

/** Website's course departments (AddCourseModal.jsx) and home filter tabs. */
object Departments {
    val all = listOf(
        "All Majors (CE, EE & EEE)",
        "Computer Engineering (CE)",
        "Electrical Engineering (EE)",
        "Electrical & Electronics Engineering (EEE)"
    )
    val filters = listOf(
        "All" to "All",
        "CE" to "Computer Engineering (CE)",
        "EE" to "Electrical Engineering (EE)",
        "EEE" to "Electrical & Electronics Engineering (EEE)"
    )
}

/** lucide-react icon names used by the website → Material icons. */
object CourseIcons {
    val names = listOf("BookOpen", "Code", "Box", "Database", "Cpu", "Layers", "Sigma", "Globe", "Brain")
    fun of(name: String?): ImageVector = when (name) {
        "Code" -> Icons.Filled.Code
        "Box" -> Icons.Filled.Inventory2
        "Database" -> Icons.Filled.Storage
        "Cpu" -> Icons.Filled.Memory
        "Layers" -> Icons.Filled.Layers
        "Sigma" -> Icons.Filled.Functions
        "Globe" -> Icons.Filled.Public
        "Brain" -> Icons.Filled.Psychology
        else -> Icons.AutoMirrored.Filled.MenuBook
    }
}
