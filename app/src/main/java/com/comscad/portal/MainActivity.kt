package com.comscad.portal

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.comscad.portal.data.Portal
import com.comscad.portal.ui.screens.CourseDetailScreen
import com.comscad.portal.ui.screens.HomeScreen
import com.comscad.portal.ui.screens.InstructorDetailScreen
import com.comscad.portal.ui.screens.SearchScreen
import com.comscad.portal.ui.screens.UploadScreen
import com.comscad.portal.ui.screens.admin.AdminScreen
import com.comscad.portal.ui.theme.Blue
import com.comscad.portal.ui.theme.PortalTheme
import com.comscad.portal.ui.theme.Purple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val UPLOAD = "upload"
    const val ADMIN = "admin"
    const val COURSE = "course/{courseId}"
    const val INSTRUCTOR = "instructor/{instructorId}?course={courseId}"

    fun course(id: String) = "course/${Uri.encode(id)}"
    fun instructor(id: String, courseId: String?) =
        "instructor/${Uri.encode(id)}" + (courseId?.let { "?course=${Uri.encode(it)}" } ?: "")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Website re-syncs with Supabase on focus and every 10 s; the app does it while visible.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                Portal.refresh(showErrors = true)
                while (true) {
                    delay(30_000)
                    Portal.refresh(showErrors = false)
                }
            }
        }

        setContent {
            val prefs = PortalApp.instance.prefs
            val dark by prefs.darkMode.collectAsStateWithLifecycle(initialValue = false)
            PortalTheme(dark) { PortalRoot(dark) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortalRoot(dark: Boolean) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val data by Portal.data.collectAsStateWithLifecycle()
    val pendingCount = data.pendingUploads.size

    LaunchedEffect(Unit) {
        Portal.messages.collect { m ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(m.text, duration = if (m.isError) SnackbarDuration.Long else SnackbarDuration.Short)
        }
    }

    val isDetail = route == Routes.COURSE || route == Routes.INSTRUCTOR || route == Routes.SEARCH

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (isDetail) {
                        IconButton(onClick = { nav.navigateUp() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        coil.compose.AsyncImage(
                            model = R.drawable.comsats_logo,
                            contentDescription = "COMSATS logo",
                            modifier = Modifier.size(36.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("ComsCAD", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Blue)
                                Text(" Portal", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Purple)
                            }
                            Text("University Past Papers & Resources", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    if (route != Routes.SEARCH) {
                        IconButton(onClick = { nav.navigate(Routes.SEARCH) }) { Icon(Icons.Filled.Search, "Search") }
                    }
                    IconButton(onClick = { scope.launch { PortalApp.instance.prefs.setDarkMode(!dark) } }) {
                        Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Toggle theme")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val items = listOf(
                    Triple(Routes.HOME, "Courses", Icons.Filled.Home),
                    Triple(Routes.UPLOAD, "Upload", Icons.Filled.CloudUpload),
                    Triple(Routes.ADMIN, "Admin", Icons.Filled.AdminPanelSettings)
                )
                items.forEach { (r, label, icon) ->
                    val selected = route == r || (r == Routes.HOME && isDetail)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (r == Routes.HOME && isDetail) {
                                nav.popBackStack(Routes.HOME, inclusive = false)
                            } else {
                                nav.navigate(r) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            if (r == Routes.ADMIN && pendingCount > 0) {
                                BadgedBox(badge = { Badge { Text("$pendingCount") } }) { Icon(icon, label) }
                            } else {
                                Icon(icon, label)
                            }
                        },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            indicatorColor = Blue,
                            selectedTextColor = Blue
                        )
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize().padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(
                    onCourse = { nav.navigate(Routes.course(it)) },
                    onInstructor = { nav.navigate(Routes.instructor(it, null)) },
                    onUpload = { nav.navigate(Routes.UPLOAD) }
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    onCourse = { nav.navigate(Routes.course(it)) },
                    onInstructor = { id, course -> nav.navigate(Routes.instructor(id, course)) }
                )
            }
            composable(Routes.COURSE, arguments = listOf(navArgument("courseId") { type = NavType.StringType })) { e ->
                CourseDetailScreen(
                    courseId = e.arguments?.getString("courseId").orEmpty(),
                    onInstructor = { id, course -> nav.navigate(Routes.instructor(id, course)) },
                    onUpload = { nav.navigate(Routes.UPLOAD) },
                    onHome = { nav.popBackStack(Routes.HOME, inclusive = false) }
                )
            }
            composable(
                Routes.INSTRUCTOR,
                arguments = listOf(
                    navArgument("instructorId") { type = NavType.StringType },
                    navArgument("courseId") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { e ->
                InstructorDetailScreen(
                    instructorId = e.arguments?.getString("instructorId").orEmpty(),
                    courseId = e.arguments?.getString("courseId"),
                    onHome = { nav.popBackStack(Routes.HOME, inclusive = false) }
                )
            }
            composable(Routes.UPLOAD) {
                UploadScreen(onDone = {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                })
            }
            composable(Routes.ADMIN) { AdminScreen() }
        }
    }
}
