package com.example.mobileapp.data

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
internal class ApplyBody(val vacancyId: String)

@Serializable
internal class WithdrawBody(val version: Int)

@Serializable
internal class ApplicationBody(
    val id: String,
    val vacancyId: String,
    val vacancyTitle: String,
    val canonicalStage: String,
    val statusReason: String?,
    val version: Int,
    val updatedAt: String,
    val allowedActions: List<String>,
)

@Serializable
internal class ApplicationEventBody(val version: Int, val canonicalStage: String, val statusReason: String?, val occurredAt: String)

@Serializable
internal class StaffApplicationBody(
    val id: String,
    val vacancyId: String,
    val vacancyTitle: String,
    val candidateId: String,
    val candidateDisplayName: String,
    val publicationId: String?,
    val canonicalStage: String,
    val statusReason: String?,
    val version: Int,
    val updatedAt: String,
)

internal interface ApplicationApi {
    @GET("api/v1/applications")
    suspend fun staffList(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("vacancyId") vacancyId: String?,
        @Query("search") search: String?,
        @Query("stage") stage: String?,
        @Query("sort") sort: String,
    ): Response<AccountPageResponse<StaffApplicationBody>>

    @GET("api/v1/applications/{id}")
    suspend fun staffDetail(@Header("Authorization") authorization: String, @Path("id") id: String): Response<StaffApplicationBody>

    @POST("api/v1/applications")
    suspend fun apply(
        @Header("Authorization") authorization: String,
        @Header("Idempotency-Key") key: String,
        @Body body: ApplyBody,
    ): Response<ApplicationBody>

    @GET("api/v1/me/applications")
    suspend fun list(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("search") search: String?,
        @Query("stage") stage: String?,
        @Query("sort") sort: String,
    ): Response<AccountPageResponse<ApplicationBody>>

    @GET("api/v1/applications/{id}")
    suspend fun detail(@Header("Authorization") authorization: String, @Path("id") id: String): Response<ApplicationBody>

    @GET("api/v1/applications/{id}/timeline")
    suspend fun timeline(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<ApplicationEventBody>>

    @POST("api/v1/applications/{id}/withdraw")
    suspend fun withdraw(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: WithdrawBody,
    ): Response<ApplicationBody>
}
