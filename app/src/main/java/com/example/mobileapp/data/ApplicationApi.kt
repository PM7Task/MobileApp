package com.example.mobileapp.data

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
internal class ApplyBody(val vacancyId: String)

@Serializable
internal class RegisterCandidateBody(val vacancyId: String, val displayName: String, val email: String)

@Serializable
internal class RegisteredCandidateBody(val id: String, val vacancyId: String, val displayName: String)

@Serializable
internal class StaffApplyBody(val vacancyId: String, val candidateId: String, val publicationId: String? = null)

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
    val allowedActions: List<String> = emptyList(),
    val stageDueAt: String? = null,
    val stageAssigneeRole: String? = null,
    val rejectionReason: String? = null,
    val transitionTargets: List<PipelineStageBody>? = null,
    val stageId: String? = null,
    val shortlisted: Boolean = false,
    val shortlistReason: String? = null,
    val decisionTargets: List<PipelineStageBody>? = null,
    val stageAssigneeMembershipId: String? = null,
)

@Serializable
internal class AssignStageBody(val version: Int, val membershipId: String?, val reason: String)

@Serializable
internal class StageAssignmentReceiptBody(
    val applicationId: String,
    val stageId: String,
    val version: Int,
    val role: String,
    val membershipId: String?,
    val updatedAt: String,
)

@Serializable
internal class StageAssignmentEventBody(
    val version: Int,
    val stageId: String,
    val changedByMembershipId: String,
    val previousMembershipId: String?,
    val membershipId: String?,
    val reason: String,
    val occurredAt: String,
)

@Serializable
internal class ApplicationDecisionBody(val decision: String, val version: Int, val reason: String, val stageId: String? = null)

@Serializable
internal class ApplicationDecisionReceiptBody(
    val applicationId: String,
    val decision: String,
    val version: Int,
    val stageId: String,
    val canonicalStage: String,
    val occurredAt: String,
)

@Serializable
internal class BulkTransitionBody(val items: List<BulkTransitionItemBody>)

@Serializable
internal class BulkTransitionItemBody(val applicationId: String, val stageId: String, val version: Int, val reason: String? = null)

@Serializable
internal class BulkTransitionReceiptBody(val items: List<BulkTransitionOutcomeBody>)

@Serializable
internal class BulkTransitionOutcomeBody(val applicationId: String, val code: String?, val transition: ApplicationTransitionReceiptBody?)

@Serializable
internal class TransitionApplicationBody(val stageId: String, val version: Int, val reason: String? = null)

@Serializable
internal class ApplicationTransitionReceiptBody(
    val id: String,
    val stageId: String,
    val canonicalStage: String,
    val statusReason: String?,
    val version: Int,
    val updatedAt: String,
    val stageDueAt: String?,
    val stageAssigneeRole: String?,
)

@Serializable
internal class CandidateImportBody(val vacancyId: String, val rows: List<CandidateImportRowBody>)

@Serializable
internal class CandidateImportRowBody(val displayName: String, val email: String, val idempotencyKey: String, val publicationId: String? = null)

@Serializable
internal class CandidateImportReportBody(val succeeded: Int, val failed: Int, val rows: List<CandidateImportOutcomeBody>)

@Serializable
internal class CandidateImportOutcomeBody(val row: Int, val candidateId: String?, val applicationId: String?, val errorCode: String?)

@Serializable
internal class RecruitingCandidateCardBody(
    val id: String,
    val displayName: String,
    val origin: String,
    val createdAt: String,
    val applicationCount: Long,
    val lastApplicationAt: String?,
    val inReserve: Boolean? = null,
    val tags: List<CandidateTagBody> = emptyList(),
    val version: Int? = null,
)

@Serializable
internal class CandidateTagBody(val id: String, val name: String)

@Serializable
internal class AddCandidateTagBody(val name: String)

@Serializable
internal class RecruitingCandidateEventBody(
    val applicationId: String,
    val vacancyId: String,
    val vacancyTitle: String,
    val version: Int,
    val canonicalStage: String,
    val statusReason: String?,
    val occurredAt: String,
)

@Serializable
internal class SegmentFiltersBody(
    val search: String? = null,
    val vacancyId: String? = null,
    val stage: String? = null,
    val origin: String? = null,
    val tag: String? = null,
    val inReserve: Boolean? = null,
)

@Serializable
internal class CandidateSegmentBody(val id: String, val name: String, val filters: SegmentFiltersBody, val version: Int)

@Serializable
internal class CreateSegmentBody(val name: String, val filters: SegmentFiltersBody)

@Serializable
internal class UpdateSegmentBody(val version: Int, val name: String, val filters: SegmentFiltersBody)

@Serializable
internal class CandidateDuplicateHintBody(val candidateId: String, val displayName: String, val reasons: List<String>)

@Serializable
internal class CandidateMergeBody(
    val sourceId: String, val targetId: String, val sourceVersion: Int, val targetVersion: Int, val reason: String,
)

@Serializable
internal class CandidateMergeReceiptBody(
    val mergeId: String, val sourceId: String, val targetId: String,
    val targetVersion: Int, val applicationsMoved: Int, val occurredAt: String,
)

@Serializable
internal class TransferApplicationBody(val targetVacancyId: String, val version: Int, val reason: String)

@Serializable
internal class ApplicationTransferReceiptBody(
    val transferId: String,
    val sourceApplicationId: String,
    val sourceVersion: Int,
    val targetApplicationId: String,
    val targetVacancyId: String,
    val targetVersion: Int,
    val occurredAt: String,
)

internal interface ApplicationApi {
    @POST("api/v1/applications/bulk-transition")
    suspend fun bulkTransition(
        @Header("Authorization") authorization: String,
        @Header("Idempotency-Key") key: String,
        @Body body: BulkTransitionBody,
    ): Response<BulkTransitionReceiptBody>

    @PATCH("api/v1/applications/{id}/stage-assignee")
    suspend fun assignStage(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: AssignStageBody,
    ): Response<StageAssignmentReceiptBody>

    @GET("api/v1/applications/{id}/stage-assignee")
    suspend fun stageAssignments(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<StageAssignmentEventBody>>

    @POST("api/v1/applications/{id}/decision")
    suspend fun decide(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ApplicationDecisionBody,
    ): Response<ApplicationDecisionReceiptBody>

    @POST("api/v1/applications/{id}/transition")
    suspend fun transition(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: TransitionApplicationBody,
    ): Response<ApplicationTransitionReceiptBody>

    @POST("api/v1/applications/{id}/transfer")
    suspend fun transfer(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Body body: TransferApplicationBody,
    ): Response<ApplicationTransferReceiptBody>

    @POST("api/v1/candidates/merge")
    suspend fun mergeCandidates(
        @Header("Authorization") authorization: String,
        @Body body: CandidateMergeBody,
    ): Response<CandidateMergeReceiptBody>

    @GET("api/v1/candidates/duplicates")
    suspend fun candidateDuplicates(
        @Header("Authorization") authorization: String,
        @Query("candidateId") candidateId: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<CandidateDuplicateHintBody>>

    @GET("api/v1/candidate-segments")
    suspend fun segments(@Header("Authorization") authorization: String, @Query("page") page: Int,
        @Query("search") search: String?): Response<AccountPageResponse<CandidateSegmentBody>>

    @POST("api/v1/candidate-segments")
    suspend fun createSegment(@Header("Authorization") authorization: String, @Body body: CreateSegmentBody): Response<CandidateSegmentBody>

    @PATCH("api/v1/candidate-segments/{id}")
    suspend fun updateSegment(@Header("Authorization") authorization: String, @Path("id") id: String,
        @Body body: UpdateSegmentBody): Response<CandidateSegmentBody>

    @DELETE("api/v1/candidate-segments/{id}")
    suspend fun deleteSegment(@Header("Authorization") authorization: String, @Path("id") id: String,
        @Query("version") version: Int): Response<Unit>

    @GET("api/v1/candidate-segments/{id}/candidates")
    suspend fun segmentCandidates(@Header("Authorization") authorization: String, @Path("id") id: String,
        @Query("page") page: Int, @Query("sort") sort: String): Response<AccountPageResponse<RecruitingCandidateCardBody>>

    @GET("api/v1/candidates")
    suspend fun directory(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("search") search: String?,
        @Query("vacancyId") vacancyId: String?,
        @Query("stage") stage: String?,
        @Query("origin") origin: String?,
        @Query("sort") sort: String,
        @Query("tag") tag: String?,
        @Query("inReserve") inReserve: Boolean?,
    ): Response<AccountPageResponse<RecruitingCandidateCardBody>>

    @GET("api/v1/candidates/{id}")
    suspend fun candidateCard(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): Response<RecruitingCandidateCardBody>

    @POST("api/v1/candidates/{id}/tags")
    suspend fun addCandidateTag(@Header("Authorization") authorization: String, @Path("id") id: String,
        @Body body: AddCandidateTagBody): Response<CandidateTagBody>

    @DELETE("api/v1/candidates/{id}/tags/{tagId}")
    suspend fun removeCandidateTag(@Header("Authorization") authorization: String, @Path("id") id: String,
        @Path("tagId") tagId: String): Response<Unit>

    @POST("api/v1/candidates/{id}/reserve")
    suspend fun enterCandidateReserve(@Header("Authorization") authorization: String, @Path("id") id: String): Response<Unit>

    @DELETE("api/v1/candidates/{id}/reserve")
    suspend fun exitCandidateReserve(@Header("Authorization") authorization: String, @Path("id") id: String): Response<Unit>

    @GET("api/v1/candidates/{id}/timeline")
    suspend fun candidateTimeline(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<RecruitingCandidateEventBody>>

    @POST("api/v1/candidates/import")
    suspend fun importCandidates(
        @Header("Authorization") authorization: String,
        @Body body: CandidateImportBody,
    ): Response<CandidateImportReportBody>

    @POST("api/v1/candidates")
    suspend fun registerCandidate(
        @Header("Authorization") authorization: String,
        @Body body: RegisterCandidateBody,
    ): Response<RegisteredCandidateBody>

    @POST("api/v1/applications")
    suspend fun createStaffApplication(
        @Header("Authorization") authorization: String,
        @Header("Idempotency-Key") key: String,
        @Body body: StaffApplyBody,
    ): Response<StaffApplicationBody>

    @GET("api/v1/applications")
    suspend fun staffList(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
        @Query("vacancyId") vacancyId: String?,
        @Query("search") search: String?,
        @Query("stage") stage: String?,
        @Query("sort") sort: String,
        @Query("shortlisted") shortlisted: Boolean?,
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
