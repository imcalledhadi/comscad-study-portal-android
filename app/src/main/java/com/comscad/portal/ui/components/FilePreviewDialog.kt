package com.comscad.portal.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.remote.toUserMessage
import com.comscad.portal.util.Categories
import com.comscad.portal.util.FileOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface PreviewState {
    data object Loading : PreviewState
    data object NoFile : PreviewState
    data class Ready(val file: File) : PreviewState
    data class Failed(val message: String) : PreviewState
}

/** Website: FilePreviewModal.jsx – metadata + in-app document viewer. */
@Composable
fun FilePreviewDialog(resource: Resource, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var state by remember(resource.id) { mutableStateOf<PreviewState>(PreviewState.Loading) }

    LaunchedEffect(resource.id) {
        state = try {
            FileOps.previewFile(context, resource)?.let { PreviewState.Ready(it) } ?: PreviewState.NoFile
        } catch (e: Exception) {
            PreviewState.Failed(e.toUserMessage())
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(resource.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 2)
                        Text(resource.fileName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") }
                }
                // Metadata
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(Categories.of(resource.category).label, Categories.of(resource.category).color)
                    Pill(resource.semesterSession ?: "—", Color(0xFF64748B))
                    Pill(resource.fileSize ?: "—", Color(0xFF64748B))
                    Pill(resource.uploaderName ?: "Student", Color(0xFF64748B))
                }
                Spacer(Modifier.height(8.dp))

                Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)) {
                    when (val s = state) {
                        PreviewState.Loading -> LoadingState("Opening document...")
                        PreviewState.NoFile -> InfoBox("No file is attached to this record", "This entry has no uploaded document (demo/seed data).")
                        is PreviewState.Failed -> InfoBox("Could not open file", s.message)
                        is PreviewState.Ready -> {
                            val ext = (resource.fileType ?: s.file.extension).lowercase()
                            when {
                                ext in listOf("png", "jpg", "jpeg", "gif", "webp") -> AsyncImage(
                                    model = s.file,
                                    contentDescription = resource.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(8.dp)
                                )
                                ext == "pdf" -> PdfViewer(s.file)
                                else -> Column(
                                    Modifier.fillMaxSize().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.Description, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.height(8.dp))
                                    Text(".${ext.uppercase()} files can't be shown inside the app.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(onClick = { FileOps.openWithOtherApp(context, s.file, FileOps.mimeFor(ext)) }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                                        Text("  Open with another app")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Close Preview") }
                    GradientButton(
                        "Download (${resource.fileSize ?: "file"})",
                        {
                            if (!downloading) {
                                downloading = true
                                scope.launch {
                                    try {
                                        val name = FileOps.download(context, resource)
                                        Portal.toast("Downloading \"$name\" to Downloads/Comscad")
                                    } catch (e: Exception) {
                                        Portal.toast("Download failed: ${e.toUserMessage()}", true)
                                    } finally {
                                        downloading = false
                                    }
                                }
                            }
                        },
                        Modifier.weight(1f),
                        icon = Icons.Filled.Download,
                        loading = downloading
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBox(title: String, message: String) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Filled.Description, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Text(message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Renders PDF pages with Android's built-in PdfRenderer. */
@Composable
private fun PdfViewer(file: File) {
    val renderer = remember(file) {
        try {
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        } catch (_: Exception) {
            null
        }
    }
    val lock = remember { Mutex() }
    DisposableEffect(renderer) { onDispose { try { renderer?.close() } catch (_: Exception) { } } }
    if (renderer == null) {
        InfoBox("Could not read this PDF", "Use Download to open it in your PDF app.")
        return
    }
    val pageCount = renderer.pageCount
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(pageCount) { index ->
            val bitmap by produceState<Bitmap?>(null, index) {
                value = withContext(Dispatchers.IO) {
                    lock.withLock {
                        try {
                            renderer.openPage(index).use { page ->
                                if (page.width <= 0 || page.height <= 0) return@use null
                                val width = 1080
                                val height = maxOf(1, (width.toFloat() * page.height / page.width).toInt())
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bmp.asImageBitmap(),
                    contentDescription = "Page ${index + 1}",
                    modifier = Modifier.fillMaxWidth().aspectRatio(bmp.width.toFloat() / bmp.height)
                )
            } else {
                Box(Modifier.fillMaxWidth().height(400.dp).background(Color.White), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

