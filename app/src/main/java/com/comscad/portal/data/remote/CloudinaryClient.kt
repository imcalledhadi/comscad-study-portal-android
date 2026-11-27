package com.comscad.portal.data.remote

import com.comscad.portal.CloudinaryConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class CloudinaryNotConfiguredException :
    IOException("Cloudinary is not configured yet. Set CLOUD_NAME and UPLOAD_PRESET in CloudinaryConfig.kt.")

object CloudinaryClient {

    private val gson = Gson()

    suspend fun upload(bytes: ByteArray, filename: String, mimeType: String): String = withContext(Dispatchers.IO) {
        if (!CloudinaryConfig.isConfigured) {
            throw CloudinaryNotConfiguredException()
        }

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", CloudinaryConfig.UPLOAD_PRESET)
            .addFormDataPart(
                "file",
                filename,
                bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/${CloudinaryConfig.CLOUD_NAME}/auto/upload")
            .post(requestBody)
            .build()

        ApiClient.http.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val json = gson.fromJson(bodyString, JsonObject::class.java)
                    json.getAsJsonObject("error")?.get("message")?.asString ?: "Upload failed (${response.code})"
                } catch (_: Exception) {
                    "Upload failed (${response.code})"
                }
                throw IOException(errorMsg)
            }

            val json = gson.fromJson(bodyString, JsonObject::class.java)
            val secureUrl = json?.get("secure_url")?.asString
                ?: json?.get("url")?.asString
                ?: throw IOException("No download URL returned by Cloudinary")

            secureUrl
        }
    }
}

