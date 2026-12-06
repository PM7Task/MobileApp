package com.example.mobileapp.data

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
internal class StaffVacancyResponse(
    val id: String,
    val title: String,
    val companyName: String,
    val location: String,
    val employmentType: String,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
    val status: String,
    val version: Int,
    val departmentId: String?,
    val ownerIds: List<String>? = null,
    val hiringManagerMembershipId: String? = null,
    val description: String? = null,
    val requirements: List<String>? = null,
    val responsibilities: List<String>? = null,
    val criteria: List<String>? = null,
    val approvalRejectionReason: String? = null,
    val template: TemplateReferenceBody? = null,
)

@Serializable
internal class VacancyContentRequest(
    val description: String,
    val requirements: List<String>,
    val responsibilities: List<String>,
    val criteria: List<String>,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
)

@Serializable
internal class CreateStaffVacancyRequest(
    val title: String,
    val location: String,
    val employmentType: String,
    val content: VacancyContentRequest,
    val hiringManagerMembershipId: String,
    val departmentId: String?,
)

@Serializable
internal class ReviseStaffVacancyRequest(
    val version: Int,
    val title: String,
    val location: String,
    val employmentType: String,
    val content: VacancyContentRequest,
    val hiringManagerMembershipId: String,
)

@Serializable
internal class StaffVacancyActionRequest(val version: Int, val reason: String? = null)

@Serializable
internal class PublicationCostBody(val amountMinor: Long?, val currency: String?)

@Serializable
internal class CreatePublicationBody(val source: String, val url: String, val cost: PublicationCostBody? = null)

@Serializable
internal class RevisePublicationBody(
    val version: Int,
    val url: String? = null,
    val cost: PublicationCostBody? = null,
    val end: Boolean = false,
)

@Serializable
internal class VacancyPublicationResponse(
    val id: String,
    val vacancyId: String,
    val source: String,
    val url: String,
    val cost: PublicationCostBody?,
    val publishedAt: String,
    val endedAt: String?,
    val version: Int,
)

@Serializable
internal class ReassignRecruiterBody(val version: Int, val recruiterMembershipId: String)

@Serializable
internal class TemplateReferenceBody(val id: String, val version: Int)

@Serializable
internal class TemplateSummaryBody(val id: String, val name: String, val version: Int)

@Serializable
internal class TemplateDraftBody(
    val name: String,
    val title: String,
    val location: String,
    val employmentType: String,
    val content: VacancyContentRequest,
)

@Serializable
internal class TemplateDetailBody(val id: String, val version: Int, val draft: TemplateDraftBody)

@Serializable
internal class UpdateTemplateBody(val version: Int, val draft: TemplateDraftBody)

@Serializable
internal class CreateFromTemplateBody(
    val template: TemplateReferenceBody,
    val hiringManagerMembershipId: String,
    val departmentId: String?,
)

internal interface StaffVacancyApi {
    @GET("api/v1/vacancies/{id}/pipeline")
    suspend fun vacancyPipeline(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): Response<VacancyPipelineBody>

    @PATCH("api/v1/vacancies/{id}/pipeline")
    suspend fun assignVacancyPipeline(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: AssignVacancyPipelineBody,
    ): Response<VacancyPipelineBody>

    @GET("api/v1/templates/pipeline")
    suspend fun pipelineTemplates(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<PipelineTemplateSummaryBody>>

    @GET("api/v1/templates/pipeline/{id}")
    suspend fun pipelineTemplate(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("version") version: Int?,
    ): Response<PipelineTemplateBody>

    @POST("api/v1/templates/pipeline")
    suspend fun createPipelineTemplate(
        @Header("Authorization") authorization: String,
        @Body body: PipelineDraftBody,
    ): Response<PipelineTemplateBody>

    @PATCH("api/v1/templates/pipeline/{id}")
    suspend fun updatePipelineTemplate(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: UpdatePipelineTemplateBody,
    ): Response<PipelineTemplateBody>

    @DELETE("api/v1/templates/pipeline/{id}")
    suspend fun archivePipelineTemplate(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("version") version: Int,
    ): Response<Unit>

    @GET("api/v1/templates/vacancy")
    suspend fun templates(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("search") search: String?,
        @Query("sort") sort: String,
    ): Response<AccountPageResponse<TemplateSummaryBody>>

    @GET("api/v1/templates/vacancy/{id}")
    suspend fun template(@Header("Authorization") authorization: String, @Path("id") id: String, @Query("version") version: Int?): Response<TemplateDetailBody>

    @POST("api/v1/templates/vacancy")
    suspend fun createTemplate(@Header("Authorization") authorization: String, @Body body: TemplateDraftBody): Response<TemplateDetailBody>

    @PATCH("api/v1/templates/vacancy/{id}")
    suspend fun updateTemplate(@Header("Authorization") authorization: String, @Path("id") id: String, @Body body: UpdateTemplateBody): Response<TemplateDetailBody>

    @DELETE("api/v1/templates/vacancy/{id}")
    suspend fun archiveTemplate(@Header("Authorization") authorization: String, @Path("id") id: String, @Query("version") version: Int): Response<Unit>

    @POST("api/v1/vacancies")
    suspend fun createFromTemplate(@Header("Authorization") authorization: String, @Body body: CreateFromTemplateBody): Response<StaffVacancyResponse>

    @PATCH("api/v1/vacancies/{id}")
    suspend fun reassignRecruiter(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body request: ReassignRecruiterBody,
    ): Response<Unit>

    @GET("api/v1/vacancies/{id}/publications")
    suspend fun publications(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<VacancyPublicationResponse>>

    @POST("api/v1/vacancies/{id}/publications")
    suspend fun registerPublication(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body request: CreatePublicationBody,
    ): Response<VacancyPublicationResponse>

    @PATCH("api/v1/vacancies/{id}/publications/{publicationId}")
    suspend fun revisePublication(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Path("publicationId") publicationId: String,
        @Body request: RevisePublicationBody,
    ): Response<VacancyPublicationResponse>

    @GET("api/v1/vacancies")
    suspend fun list(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("search") search: String?,
        @Query("status") status: String?,
        @Query("sort") sort: String?,
    ): Response<AccountPageResponse<StaffVacancyResponse>>

    @GET("api/v1/vacancies/{id}")
    suspend fun detail(@Header("Authorization") authorization: String, @Path("id") id: String): Response<StaffVacancyResponse>

    @POST("api/v1/vacancies")
    suspend fun create(@Header("Authorization") authorization: String, @Body request: CreateStaffVacancyRequest): Response<StaffVacancyResponse>

    @PATCH("api/v1/vacancies/{id}")
    suspend fun revise(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body request: ReviseStaffVacancyRequest,
    ): Response<StaffVacancyResponse>

    @POST("api/v1/vacancies/{id}/{action}")
    suspend fun act(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Path("action") action: String,
        @Body request: StaffVacancyActionRequest,
    ): Response<StaffVacancyResponse>
}
