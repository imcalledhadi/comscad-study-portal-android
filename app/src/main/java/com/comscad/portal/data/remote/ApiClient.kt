package com.comscad.portal.data.remote

import com.comscad.portal.BuildConfig
import com.comscad.portal.SupabaseConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class NotConfiguredException : IOException(
    "Supabase is not connected yet. Open SupabaseConfig.kt and paste your Supabase URL and anon key (same as the website's .env)."
)

object ApiClient {

    private val supabaseHeaders = Interceptor { chain ->
        val original = chain.request()
        // Only Supabase requests get the API key (file downloads from R2 etc. must not).
        if (!original.url.toString().startsWith(SupabaseConfig.baseUrl)) return@Interceptor chain.proceed(original)
        if (!SupabaseConfig.isConfigured) throw NotConfiguredException()
        val key = SupabaseConfig.SUPABASE_ANON_KEY
        val builder = original.newBuilder().header("apikey", key)
        // Legacy anon keys are JWTs; new "sb_publishable_" keys must not be sent as Bearer tokens.
        if (key.startsWith("eyJ")) builder.header("Authorization", "Bearer $key")
        chain.proceed(builder.build())
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS) // uploads up to 20 MB
        .addInterceptor(supabaseHeaders)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        })
        .build()

    /** serializeNulls so that "instructor_id: null" etc. are really written. */
    val gson: Gson = GsonBuilder().serializeNulls().create()

    val api: SupabaseApi = Retrofit.Builder()
        .baseUrl(if (SupabaseConfig.isConfigured) SupabaseConfig.baseUrl else "https://example.invalid/")
        .client(http)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(SupabaseApi::class.java)

    fun publicFileUrl(path: String): String =
        SupabaseConfig.baseUrl + "storage/v1/object/public/${SupabaseConfig.STORAGE_BUCKET}/" + path

    /** Downloads any http(s) URL (Supabase Storage, Cloudflare R2 public URL, ...). */
    fun downloadBytes(url: String): ByteArray {
        val request = Request.Builder().url(url).build()
        http.newCall(request).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Download failed (${res.code})")
            return res.body?.bytes() ?: throw IOException("Empty file")
        }
    }
}

fun Response<*>.errorMessage(): String {
    val raw = try { errorBody()?.string() } catch (_: Exception) { null }
    if (!raw.isNullOrBlank()) {
        try {
            val json = Gson().fromJson(raw, JsonObject::class.java)
            for (key in listOf("message", "msg", "error_description", "error", "hint")) {
                val v = json?.get(key)
                if (v != null && v.isJsonPrimitive && v.asString.isNotBlank()) return friendly(v.asString)
            }
        } catch (_: Exception) { }
    }
    return "Server error (${code()})"
}

private fun friendly(msg: String): String = when {
    msg.contains("row-level security", true) ->
        "Permission denied by Supabase (row-level security). Run supabase_schema.sql in the Supabase SQL Editor."
    msg.contains("does not exist", true) && msg.contains("relation", true) ->
        "Database tables are missing. Run supabase_schema.sql in the Supabase SQL Editor."
    msg.contains("Bucket not found", true) ->
        "Storage bucket 'comsats-resources' is missing. Run supabase_schema.sql in the Supabase SQL Editor."
    msg.contains("Invalid API key", true) || msg.contains("No API key", true) ->
        "Invalid Supabase key. Check SUPABASE_ANON_KEY in SupabaseConfig.kt."
    else -> msg
}

fun Throwable.toUserMessage(): String = when (this) {
    is CloudinaryNotConfiguredException -> message ?: "Cloudinary not configured"
    is FirebaseNotConfiguredException -> message ?: "Firebase not configured yet"
    is com.google.firebase.firestore.FirebaseFirestoreException -> "Firestore error: ${localizedMessage ?: message}"
    is com.google.firebase.storage.StorageException -> "Firebase Storage error: ${localizedMessage ?: message}"
    is NotConfiguredException -> message ?: "Supabase not configured"
    is UnknownHostException, is ConnectException -> "No internet connection (or server unreachable)."
    is SocketTimeoutException -> "The server took too long to respond. Check your internet connection."
    is HttpException -> response()?.errorMessage() ?: "Server error (${code()})"
    is IOException -> message ?: "Network error"
    else -> message ?: "Something went wrong"
}
