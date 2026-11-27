package com.comscad.portal.util

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.comscad.portal.SupabaseConfig
import com.comscad.portal.data.Portal
import com.comscad.portal.data.model.Course
import com.comscad.portal.data.model.Instructor
import com.comscad.portal.data.model.Resource
import com.comscad.portal.data.remote.ApiClient
import com.comscad.portal.data.remote.errorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A file picked (or extracted from a ZIP) on the upload screen. */
data class PickedFile(val name: String, val size: Long, val mimeType: String, val file: File)

data class UploadedFile(val url: String, val fileSize: String, val fileType: String, val storage: String)

object FileOps {

    const val MAX_FILE_SIZE = 20L * 1024 * 1024 // 20 MB – same as the website

    private val mimeMap = mapOf(
        "pdf" to "application/pdf",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "doc" to "application/msword",
        "png" to "image/png",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "zip" to "application/zip",
        "txt" to "text/plain",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )

    fun mimeFor(ext: String): String =
        mimeMap[ext.lowercase()] ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase()) ?: "application/octet-stream"

    fun sizeLabel(bytes: Long): String = String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))

    fun titleFromFileName(name: String): String =
        name.substringBeforeLast('.').replace(Regex("[_-]"), " ").trim()

    private fun safe(name: String) = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(120)

    // =====================================================================
    //  Picking files (with automatic ZIP extraction, like the website)
    // =====================================================================

    /** Copies picked documents into the cache. ZIP files are extracted (recursively) into separate files. */
    suspend fun importPicked(context: Context, uris: List<Uri>): Pair<List<PickedFile>, List<String>> = withContext(Dispatchers.IO) {
        val out = mutableListOf<PickedFile>()
        val problems = mutableListOf<String>()
        val dir = File(context.cacheDir, "upload").apply { mkdirs() }
        for (uri in uris) {
            var name = "document"
            var size = -1L
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val si = c.getColumnIndex(OpenableColumns.SIZE)
                        if (ni >= 0) name = c.getString(ni) ?: name
                        if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                    }
                }
            } catch (_: Exception) { }
            if (size > MAX_FILE_SIZE) {
                problems += "File \"$name\" (${sizeLabel(size)}) exceeds the maximum allowed limit of 20 MB."
                continue
            }
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IOException("Cannot read $name")
                if (bytes.size > MAX_FILE_SIZE) {
                    problems += "File \"$name\" exceeds the maximum allowed limit of 20 MB."
                    continue
                }
                if (name.lowercase().endsWith(".zip")) {
                    val extracted = extractZip(bytes, dir)
                    if (extracted.isEmpty()) problems += "ZIP file \"$name\" is empty or contains no supported files."
                    out += extracted
                } else {
                    val f = File(dir, "${System.nanoTime()}_${safe(name)}")
                    f.writeBytes(bytes)
                    out += PickedFile(name, bytes.size.toLong(), mimeFor(name.substringAfterLast('.', "")), f)
                }
            } catch (e: Exception) {
                problems += "Could not read \"$name\": ${e.message}"
            }
        }
        out to problems
    }

    private fun extractZip(bytes: ByteArray, dir: File, depth: Int = 0): List<PickedFile> {
        if (depth > 3) return emptyList()
        val result = mutableListOf<PickedFile>()
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val fullName = entry.name
                    val base = fullName.substringAfterLast('/')
                    val skip = entry.isDirectory || fullName.startsWith("__MACOSX") || fullName.startsWith(".") ||
                        fullName.contains("/.") || base.isBlank() || base.startsWith(".")
                    if (!skip) {
                        val data = zis.readBytes()
                        if (base.lowercase().endsWith(".zip")) {
                            result += extractZip(data, dir, depth + 1) // nested ZIP
                        } else if (data.size <= MAX_FILE_SIZE) {
                            val f = File(dir, "${System.nanoTime()}_${safe(base)}")
                            f.writeBytes(data)
                            result += PickedFile(base, data.size.toLong(), mimeFor(base.substringAfterLast('.', "")), f)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            throw IOException("Failed to extract ZIP file. It may be corrupted or password-protected.")
        }
        return result
    }

    // =====================================================================
    //  Uploading (Firebase Storage → fallback base64 data URL)
    // =====================================================================

    suspend fun upload(file: PickedFile): UploadedFile = withContext(Dispatchers.IO) {
        var bytes = file.file.readBytes()
        var ext = file.name.substringAfterLast('.', "pdf").lowercase().ifBlank { "pdf" }
        var mime = file.mimeType

        // Image compression (max 1200 px, JPEG quality 45) – same idea as fileCompressor.js
        if (ext in listOf("png", "jpg", "jpeg")) {
            compressImage(bytes)?.let {
                bytes = it
                ext = "jpg"
                mime = "image/jpeg"
            }
        }

        val path = "${System.currentTimeMillis()}_${Portal.randomId(6)}.$ext"
        var storageError: String? = null
        try {
            val downloadUrl = com.comscad.portal.data.remote.CloudinaryClient.upload(bytes, path, mime)
            return@withContext UploadedFile(downloadUrl, sizeLabel(bytes.size.toLong()), ext, "cloudinary")
        } catch (e: Exception) {
            storageError = e.message
        }

        // Fallback: store the file as a base64 data URL inside the database row
        if (bytes.size > 8 * 1024 * 1024) {
            throw IOException("Upload failed ($storageError) and the file is too large to store inline.")
        }
        val dataUrl = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        UploadedFile(dataUrl, sizeLabel(bytes.size.toLong()), ext, "base64")
    }

    private fun compressImage(original: ByteArray): ByteArray? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1200 || bounds.outHeight / (sample * 2) >= 1200) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(original, 0, original.size, BitmapFactory.Options().apply { inSampleSize = sample })
        if (bmp == null) null else {
            val maxDim = 1200
            val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height))
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 45, out)
            val result = out.toByteArray()
            if (result.size < original.size) result else null
        }
    } catch (_: Exception) {
        null
    }

    // =====================================================================
    //  Getting a resource's file
    // =====================================================================

    /** Returns the file bytes, or null when the resource has no file attached (seed/demo rows). */
    suspend fun fetchBytes(resource: Resource): ByteArray? = withContext(Dispatchers.IO) {
        val url = Portal.fetchUrl(resource.id) ?: return@withContext null
        when {
            url.startsWith("data:") -> Base64.decode(url.substringAfter(","), Base64.DEFAULT)
            url.startsWith("http") -> ApiClient.downloadBytes(url)
            else -> null
        }
    }

    /** Writes a placeholder text when a resource has no stored file (same as the website). */
    private fun placeholderText(r: Resource, course: Course?, instructor: Instructor?): ByteArray = (
        "====================================================\n" +
            "COMSATS UNIVERSITY ISLAMABAD - STUDY RESOURCE PORTAL\n" +
            "====================================================\n" +
            "Title: ${r.title}\n" +
            "Course: ${course?.let { "${it.title} (${it.code})" } ?: "N/A"}\n" +
            "Instructor: ${instructor?.name ?: "N/A"}\n" +
            "Category: ${r.category}\n" +
            "Exam Type: ${r.examType ?: "N/A"}\n" +
            "Semester: ${r.semesterSession ?: "N/A"}\n" +
            "Uploader: ${r.uploaderName ?: "Anonymous"}\n" +
            "Date: ${r.createdDate}\n" +
            "====================================================\n\n" +
            "No file is attached to this record."
        ).toByteArray()

    // =====================================================================
    //  Download to the phone's Downloads/Comscad folder
    // =====================================================================

    /** Downloads one resource. Returns the saved file name. */
    suspend fun download(context: Context, r: Resource): String {
        val url = withContext(Dispatchers.IO) { runCatching { Portal.fetchUrl(r.id) }.getOrNull() }
        val name = r.fileName
        if (url != null && url.startsWith("http")) {
            // Use Android's Download Manager (progress notification, survives app close)
            val req = DownloadManager.Request(Uri.parse(url))
                .setTitle(r.title)
                .setDescription("ComsCAD Portal")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            if (SupabaseConfig.isConfigured && url.startsWith(SupabaseConfig.baseUrl)) {
                val key = SupabaseConfig.SUPABASE_ANON_KEY
                req.addRequestHeader("apikey", key)
                if (key.startsWith("eyJ")) req.addRequestHeader("Authorization", "Bearer $key")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "ComsCAD/$name")
            } else {
                req.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
            }
            (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
        } else {
            val bytes = if (url != null && url.startsWith("data:")) {
                Base64.decode(url.substringAfter(","), Base64.DEFAULT)
            } else {
                val name2 = name.substringBeforeLast('.') + ".txt"
                saveToDownloads(context, name2, "text/plain") { it.write(placeholderText(r, Portal.course(r.courseId), Portal.instructor(r.instructorId))) }
                Portal.incrementDownloads(r.id)
                return name2
            }
            saveToDownloads(context, name, mimeFor(r.fileType ?: "pdf")) { it.write(bytes) }
        }
        Portal.incrementDownloads(r.id)
        return name
    }

    /** Website: "Download All Resources (.ZIP)" – real files, organised in category folders. */
    suspend fun downloadZip(
        context: Context,
        zipName: String,
        items: List<Resource>,
        folderFor: (Resource) -> String,
        onProgress: (Int) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            val used = mutableSetOf<String>()
            items.forEachIndexed { index, r ->
                val bytes = try { fetchBytes(r) } catch (_: Exception) { null }
                var entryName = "${folderFor(r)}/${if (bytes != null) r.fileName else r.fileName.substringBeforeLast('.') + ".txt"}"
                var n = 2
                while (!used.add(entryName)) {
                    entryName = entryName.substringBeforeLast('.') + "_$n." + entryName.substringAfterLast('.')
                    n++
                }
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(bytes ?: placeholderText(r, Portal.course(r.courseId), Portal.instructor(r.instructorId)))
                zip.closeEntry()
                withContext(Dispatchers.Main) { onProgress(((index + 1) * 100) / items.size) }
            }
        }
        saveToDownloads(context, zipName, "application/zip") { it.write(buffer.toByteArray()) }
        zipName
    }

    private fun saveToDownloads(context: Context, name: String, mime: String, write: (OutputStream) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Comscad")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create file in Downloads")
            context.contentResolver.openOutputStream(uri)?.use(write) ?: throw IOException("Could not write file")
        } else {
            val dir = (context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir).apply { mkdirs() }
            File(dir, name).outputStream().use(write)
        }
    }

    // =====================================================================
    //  Preview
    // =====================================================================

    /** Saves the file into the cache for in-app preview. Returns null when no file is attached. */
    suspend fun previewFile(context: Context, r: Resource): File? = withContext(Dispatchers.IO) {
        val bytes = fetchBytes(r) ?: return@withContext null
        val dir = File(context.cacheDir, "preview").apply { mkdirs() }
        File(dir, "${r.id.take(40)}_${r.fileName}").apply { writeBytes(bytes) }
    }

    fun openWithOtherApp(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(Intent.createChooser(intent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Portal.toast("No app installed to open this file type.", true)
        }
    }
}
