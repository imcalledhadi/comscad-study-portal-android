package com.comscad.portal.data.remote

import com.comscad.portal.data.model.CountRow
import com.comscad.portal.data.model.CourseRow
import com.comscad.portal.data.model.InstructorRow
import com.comscad.portal.data.model.ResourceRow
import com.comscad.portal.data.model.UrlRow
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The same Supabase calls the website makes with supabase-js
 * (src/services/dbService.js + cloudStorage.js), as plain REST.
 */
interface SupabaseApi {

    @GET("rest/v1/courses")
    suspend fun courses(@Query("select") select: String = "*"): List<CourseRow>

    @GET("rest/v1/instructors")
    suspend fun instructors(@Query("select") select: String = "*"): List<InstructorRow>

    /** Everything except the (possibly huge base64) url column – that is loaded on demand. */
    @GET("rest/v1/resources")
    suspend fun resources(
        @Query("select") select: String = RESOURCE_COLUMNS,
        @Query("order") order: String = "created_at.desc"
    ): List<ResourceRow>

    @GET("rest/v1/resources")
    suspend fun resourceUrl(
        @Query("id") idEq: String,
        @Query("select") select: String = "url"
    ): List<UrlRow>

    @GET("rest/v1/resources")
    suspend fun resourceDownloads(
        @Query("id") idEq: String,
        @Query("select") select: String = "downloads_count"
    ): List<CountRow>

    /** upsert (insert or update by id) – same as supabase.from(table).upsert(rows, { onConflict: 'id' }) */
    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/{table}")
    suspend fun upsert(
        @Path("table") table: String,
        @Body rows: List<Map<String, @JvmSuppressWildcards Any?>>,
        @Query("on_conflict") onConflict: String = "id"
    ): Response<ResponseBody>

    @Headers("Prefer: return=minimal")
    @PATCH("rest/v1/{table}")
    suspend fun update(
        @Path("table") table: String,
        @Query("id") idEq: String,
        @Body values: Map<String, @JvmSuppressWildcards Any?>
    ): Response<ResponseBody>

    @Headers("Prefer: return=minimal")
    @DELETE("rest/v1/{table}")
    suspend fun delete(
        @Path("table") table: String,
        @Query("id") idEq: String
    ): Response<ResponseBody>

    /** Supabase Storage upload (bucket "comsats-resources"). */
    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadFile(
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Body file: RequestBody,
        @Header("x-upsert") upsert: String = "false"
    ): Response<ResponseBody>

    companion object {
        const val RESOURCE_COLUMNS =
            "id,title,category,course_id,instructor_id,exam_type,semester_session,file_size,file_type,uploader_name,status,downloads_count,created_at"
    }
}
