package com.example.mobileapp.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Streaming
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

@Serializable
internal class LoginRequest(val email: String, val password: String, val membershipId: String? = null)

@Serializable
internal class RegisterRequest(val email: String, val password: String, val displayName: String)

@Serializable
internal class AcceptInvitationRequest(val token: String, val password: String, val displayName: String)

@Serializable
internal class ForgotPasswordRequest(val email: String)

@Serializable
internal class ResetPasswordRequest(val token: String, val newPassword: String)

@Serializable
internal class RefreshRequest(val refreshToken: String)

@Serializable
internal class SwitchContextRequest(val membershipId: String?)

@Serializable
internal class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int,
    val user: AuthUserResponse,
    val context: AuthContextResponse,
)

@Serializable
internal class AuthUserResponse(val id: String, val displayName: String)

@Serializable
internal class AuthContextResponse(
    val organizationId: String?,
    val membershipId: String?,
    val role: String,
    val permissions: List<String>,
    val departmentId: String? = null,
)

@Serializable
internal class SessionSummaryResponse(
    val id: String,
    val membershipId: String?,
    val createdAt: String,
    val expiresAt: String,
    val current: Boolean,
)

@Serializable
internal class SessionPageResponse(
    val items: List<SessionSummaryResponse>,
    val page: Int,
    val pageSize: Int,
    val total: Long,
)

@Serializable
internal class ProblemResponse(val code: String? = null, val errors: Map<String, JsonElement>? = null)

@Serializable
internal class AccountTaskBody(
    val id: String,
    val kind: String,
    val entityType: String,
    val entityId: String?,
    val dueAt: String?,
    val updatedAt: String,
    val overdue: Boolean,
    val messageId: String? = null,
)

internal interface AuthApi {
    @GET("api/v1/interviews/{id}/slots")
    suspend fun interviewSlots(
        @Header("Authorization") bearer: String, @Path("id") id: String, @Query("page") page: Int,
    ): Response<AccountPageResponse<InterviewSlotBody>>

    @POST("api/v1/interviews/{id}/slots")
    suspend fun publishInterviewSlot(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: PublishInterviewSlotBody): Response<InterviewSlotBody>

    @GET("api/v1/vacancies/{id}/candidate-comparison")
    suspend fun candidateComparison(@Header("Authorization") bearer: String, @Path("id") vacancyId: String,
        @Query("templateId") templateId: String, @Query("templateVersion") templateVersion: Int,
        @Query("page") page: Int, @Query("search") search: String?, @Query("sort") sort: String): Response<CandidateComparisonBody>

    @GET("api/v1/me/assessments")
    suspend fun candidateAssessments(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("applicationId") applicationId: String?, @Query("status") status: String?): Response<AccountPageResponse<AssessmentSummaryBody>>

    @GET("api/v1/assessments")
    suspend fun staffAssessments(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("applicationId") applicationId: String?, @Query("status") status: String?): Response<AccountPageResponse<AssessmentSummaryBody>>

    @GET("api/v1/assessments/{id}")
    suspend fun candidateAssessment(@Header("Authorization") bearer: String, @Path("id") id: String): Response<CandidateAssessmentBody>

    @GET("api/v1/assessments/{id}")
    suspend fun staffAssessment(@Header("Authorization") bearer: String, @Path("id") id: String): Response<StaffAssessmentBody>

    @POST("api/v1/assessments")
    suspend fun assignAssessment(@Header("Authorization") bearer: String, @Body body: AssignAssessmentBody): Response<StaffAssessmentBody>

    @POST("api/v1/assessments/{id}/submit")
    suspend fun submitAssessment(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: SubmitAssessmentBody): Response<AssessmentSummaryBody>

    @POST("api/v1/assessments/{id}/review")
    suspend fun reviewAssessment(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: ReviewAssessmentBody): Response<StaffAssessmentBody>

    @POST("api/v1/assessments/{id}/cancel")
    suspend fun cancelAssessment(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: CancelAssessmentBody): Response<AssessmentSummaryBody>

    @POST("api/v1/offers/{id}/submit")
    suspend fun submitOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: OfferApprovalRequestBody): Response<StaffOfferBody>

    @POST("api/v1/offers/{id}/approve")
    suspend fun approveOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: OfferApprovalRequestBody): Response<StaffOfferBody>

    @POST("api/v1/offers/{id}/reject-approval")
    suspend fun returnOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: OfferReturnRequestBody): Response<StaffOfferBody>

    @GET("api/v1/me/documents")
    suspend fun resumeDocuments(@Header("Authorization") bearer: String, @Query("page") page: Int): Response<AccountPageResponse<ResumeDocumentBody>>

    @GET("api/v1/onboardings/{onboardingId}/documents")
    suspend fun onboardingDocuments(@Header("Authorization") bearer: String, @Path("onboardingId") onboarding: String,
        @Query("page") page: Int): Response<AccountPageResponse<ResumeDocumentBody>>

    @GET("api/v1/documents/{id}")
    suspend fun resumeDocument(@Header("Authorization") bearer: String, @Path("id") id: String): Response<ResumeDocumentBody>

    @DELETE("api/v1/documents/{id}")
    suspend fun deleteResume(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>

    @Streaming
    @GET("api/v1/documents/{id}/download")
    suspend fun downloadResume(@Header("Authorization") bearer: String, @Path("id") id: String): Response<ResponseBody>

    @Multipart
    @POST("api/v1/documents")
    suspend fun uploadResume(@Header("Authorization") bearer: String, @Part file: MultipartBody.Part,
        @Part("purpose") purpose: RequestBody, @Part("ownerId") owner: RequestBody,
        @Part("onboardingId") onboarding: RequestBody?): Response<ResumeDocumentBody>

    @POST("api/v1/offers/{id}/send")
    suspend fun sendOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: OfferApprovalRequestBody): Response<StaffOfferBody>

    @POST("api/v1/offers/{id}/respond")
    suspend fun respondToOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Header("Idempotency-Key") key: String, @Body body: OfferResponseRequestBody): Response<OfferResponseReceiptBody>

    @GET("api/v1/me/offers")
    suspend fun candidateOffers(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("applicationId") application: String?, @Query("status") status: String?,
        @Query("sort") sort: String): Response<AccountPageResponse<CandidateOfferBody>>

    @GET("api/v1/offers/{id}")
    suspend fun candidateOffer(@Header("Authorization") bearer: String, @Path("id") id: String): Response<CandidateOfferBody>

    @GET("api/v1/offers")
    suspend fun staffOffers(@Header("Authorization") bearer: String, @Query("applicationId") applicationId: String,
        @Query("page") page: Int, @Query("sort") sort: String): Response<AccountPageResponse<StaffOfferBody>>

    @GET("api/v1/offers/{id}")
    suspend fun staffOffer(@Header("Authorization") bearer: String, @Path("id") id: String): Response<StaffOfferBody>

    @GET("api/v1/offers/{id}/versions")
    suspend fun offerRevisions(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("page") page: Int): Response<AccountPageResponse<OfferRevisionBody>>

    @POST("api/v1/offers")
    suspend fun createStaffOffer(@Header("Authorization") bearer: String, @Header("Idempotency-Key") key: String,
        @Body body: CreateStaffOfferBody): Response<StaffOfferBody>

    @PATCH("api/v1/offers/{id}")
    suspend fun updateStaffOffer(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: UpdateStaffOfferBody): Response<StaffOfferBody>

    @GET("api/v1/applications/{id}/comments")
    suspend fun applicationComments(@Header("Authorization") bearer: String, @Path("id") application: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<ApplicationCommentBody>>

    @POST("api/v1/applications/{id}/comments")
    suspend fun createApplicationComment(@Header("Authorization") bearer: String, @Path("id") application: String,
        @Body body: CreateApplicationCommentBody): Response<ApplicationCommentBody>

    @GET("api/v1/applications/{id}/messages")
    suspend fun recruiterMessages(@Header("Authorization") bearer: String, @Path("id") application: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<ApplicationMessageBody>>

    @GET("api/v1/me/messages")
    suspend fun candidateMessages(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<ApplicationMessageBody>>

    @POST("api/v1/applications/{id}/messages")
    suspend fun sendApplicationMessage(@Header("Authorization") bearer: String, @Path("id") application: String,
        @Body body: SendMessageBody): Response<ApplicationMessageBody>

    @POST("api/v1/messages/{id}/reply")
    suspend fun replyToMessage(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: ReplyMessageBody): Response<ApplicationMessageBody>

    @GET("api/v1/analytics/overview")
    suspend fun hiringOverview(@Header("Authorization") bearer: String, @QueryMap filter: Map<String, String>): Response<HiringOverviewBody>

    @GET("api/v1/analytics/funnel")
    suspend fun hiringFunnel(@Header("Authorization") bearer: String, @QueryMap filter: Map<String, String>): Response<HiringFunnelBody>

    @GET("api/v1/me/onboarding")
    suspend fun candidateOnboardings(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("status") status: String?, @Query("sort") sort: String):
        Response<AccountPageResponse<CandidateOnboardingBody>>

    @GET("api/v1/onboardings")
    suspend fun staffOnboardings(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("status") status: String?, @Query("sort") sort: String):
        Response<AccountPageResponse<StaffOnboardingBody>>

    @GET("api/v1/templates/onboarding")
    suspend fun onboardingTemplates(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<OnboardingTemplateSummaryBody>>

    @GET("api/v1/templates/onboarding/{id}")
    suspend fun onboardingTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int?): Response<OnboardingTemplateBody>

    @POST("api/v1/templates/onboarding")
    suspend fun createOnboardingTemplate(@Header("Authorization") bearer: String,
        @Body draft: OnboardingTemplateDraftBody): Response<OnboardingTemplateBody>

    @PATCH("api/v1/templates/onboarding/{id}")
    suspend fun updateOnboardingTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body draft: UpdateOnboardingTemplateBody): Response<OnboardingTemplateBody>

    @DELETE("api/v1/templates/onboarding/{id}")
    suspend fun archiveOnboardingTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int): Response<Unit>

    @POST("api/v1/onboardings/{id}/tasks/apply-template")
    suspend fun applyOnboardingTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body template: ApplyOnboardingTemplateBody): Response<AppliedOnboardingTemplateBody>

    @GET("api/v1/onboardings/{id}/tasks")
    suspend fun onboardingTasks(@Header("Authorization") bearer: String, @Path("id") id: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<OnboardingTaskBody>>

    @POST("api/v1/onboardings/{id}/tasks")
    suspend fun createOnboardingTask(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body task: CreateOnboardingTaskBody): Response<OnboardingTaskBody>

    @PATCH("api/v1/onboardings/{id}/tasks/{taskId}")
    suspend fun setOnboardingTaskCompletion(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Path("taskId") task: String, @Body completion: CompleteOnboardingTaskBody): Response<OnboardingTaskBody>

    @POST("api/v1/onboardings/{id}/start")
    suspend fun confirmOnboardingStart(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: ConfirmOnboardingStartBody): Response<StaffOnboardingBody>

    @POST("api/v1/onboardings/{id}/no-show")
    suspend fun recordOnboardingNoShow(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: OnboardingNoShowBody): Response<StaffOnboardingBody>

    @PATCH("api/v1/onboardings/{id}")
    suspend fun updateOnboarding(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body changes: UpdateOnboardingBody): Response<StaffOnboardingBody>

    @GET("api/v1/onboardings/{id}")
    suspend fun staffOnboarding(@Header("Authorization") bearer: String, @Path("id") id: String): Response<StaffOnboardingBody>

    @GET("api/v1/applications/{id}/communications/timeline")
    suspend fun communicationTimeline(@Header("Authorization") bearer: String, @Path("id") application: String,
        @Query("page") page: Int, @Query("sort") sort: String): Response<AccountPageResponse<CommunicationEventBody>>

    @GET("api/v1/messages/{id}/follow-up")
    suspend fun messageFollowUp(@Header("Authorization") bearer: String, @Path("id") id: String): Response<MessageFollowUpBody>

    @POST("api/v1/messages/{id}/follow-up")
    suspend fun saveMessageFollowUp(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: SaveMessageFollowUpBody): Response<MessageFollowUpBody>

    @GET("api/v1/messages/{id}/delivery")
    suspend fun messageDelivery(@Header("Authorization") bearer: String, @Path("id") id: String): Response<ApplicationMessageDeliveryBody>

    @GET("api/v1/templates/message")
    suspend fun messageTemplates(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<MessageTemplateSummaryBody>>

    @GET("api/v1/templates/message/{id}")
    suspend fun messageTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int?): Response<MessageTemplateBody>

    @POST("api/v1/templates/message")
    suspend fun createMessageTemplate(@Header("Authorization") bearer: String, @Body body: MessageTemplateDraftBody): Response<MessageTemplateBody>

    @PATCH("api/v1/templates/message/{id}")
    suspend fun updateMessageTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: UpdateMessageTemplateBody): Response<MessageTemplateBody>

    @DELETE("api/v1/templates/message/{id}")
    suspend fun archiveMessageTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int): Response<Unit>

    @GET("api/v1/templates/offer")
    suspend fun offerTemplates(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String): Response<AccountPageResponse<OfferTemplateSummaryBody>>

    @GET("api/v1/templates/offer/{id}")
    suspend fun offerTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int?): Response<OfferTemplateBody>

    @POST("api/v1/templates/offer")
    suspend fun createOfferTemplate(@Header("Authorization") bearer: String, @Body body: OfferTemplateDraftBody): Response<OfferTemplateBody>

    @PATCH("api/v1/templates/offer/{id}")
    suspend fun updateOfferTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: UpdateOfferTemplateBody): Response<OfferTemplateBody>

    @DELETE("api/v1/templates/offer/{id}")
    suspend fun archiveOfferTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int): Response<Unit>

    @GET("api/v1/templates/assessment")
    suspend fun assessmentTemplates(@Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("search") search: String?, @Query("sort") sort: String, @Query("type") type: String?): Response<AccountPageResponse<AssessmentTemplateSummaryBody>>

    @GET("api/v1/templates/assessment/{id}")
    suspend fun assessmentTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int?): Response<AssessmentTemplateBody>

    @POST("api/v1/templates/assessment")
    suspend fun createAssessmentTemplate(@Header("Authorization") bearer: String, @Body body: AssessmentTemplateDraftBody): Response<AssessmentTemplateBody>

    @PATCH("api/v1/templates/assessment/{id}")
    suspend fun updateAssessmentTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: UpdateAssessmentTemplateBody): Response<AssessmentTemplateBody>

    @DELETE("api/v1/templates/assessment/{id}")
    suspend fun archiveAssessmentTemplate(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Query("version") version: Int): Response<Unit>

    @POST("api/v1/interviews/{id}/close-evaluation-round")
    suspend fun closeEvaluationRound(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: CloseEvaluationRoundBody): Response<EvaluationRoundBody>

    @GET("api/v1/interviews/{id}/evaluations")
    suspend fun evaluationRound(@Header("Authorization") bearer: String, @Path("id") id: String): Response<EvaluationRoundBody>

    @POST("api/v1/interviews/{id}/evaluations")
    suspend fun createEvaluation(@Header("Authorization") bearer: String, @Path("id") id: String, @Body draft: EvaluationDraftBody): Response<EvaluationBody>

    @PATCH("api/v1/interviews/{id}/evaluations/{evaluationId}")
    suspend fun updateEvaluation(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Path("evaluationId") evaluationId: String, @Body body: UpdateEvaluationBody): Response<EvaluationBody>

    @POST("api/v1/interviews/{id}/evaluations/{evaluationId}/submit")
    suspend fun submitEvaluation(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Path("evaluationId") evaluationId: String, @Body body: InterviewVersionBody): Response<EvaluationBody>

    @GET("api/v1/interviews/{id}/plan")
    suspend fun interviewPlan(@Header("Authorization") bearer: String, @Path("id") id: String): Response<InterviewPlanBody>

    @PATCH("api/v1/interviews/{id}")
    suspend fun updateInterviewPlan(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: UpdateInterviewPlanBody): Response<InterviewPlanBody>

    @POST("api/v1/interviews/{id}/confirm")
    suspend fun confirmInterview(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: InterviewVersionBody): Response<InterviewLifecycleBody>

    @POST("api/v1/interviews/{id}/cancel")
    suspend fun cancelInterview(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: InterviewReasonBody): Response<InterviewLifecycleBody>

    @POST("api/v1/interviews/{id}/reschedule")
    suspend fun rescheduleInterview(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: RescheduleInterviewBody): Response<InterviewLifecycleBody>

    @POST("api/v1/interviews/{id}/complete")
    suspend fun completeInterview(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: InterviewVersionBody): Response<InterviewLifecycleBody>

    @POST("api/v1/interviews/{id}/no-show")
    suspend fun markInterviewNoShow(@Header("Authorization") bearer: String, @Path("id") id: String,
        @Body body: InterviewReasonBody): Response<InterviewLifecycleBody>

    @POST("api/v1/interviews/{id}/book")
    suspend fun bookInterview(
        @Header("Authorization") bearer: String, @Path("id") id: String,
        @Header("Idempotency-Key") key: String, @Body body: BookInterviewBody,
    ): Response<InterviewBookingBody>

    @POST("api/v1/interviews")
    suspend fun scheduleInterview(@Header("Authorization") bearer: String, @Body body: ScheduleInterviewBody): Response<InterviewBody>

    @GET("api/v1/interviews")
    suspend fun staffInterviews(
        @Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("from") from: String?, @Query("to") to: String?,
    ): Response<AccountPageResponse<InterviewBody>>

    @GET("api/v1/me/interviews")
    suspend fun candidateInterviews(
        @Header("Authorization") bearer: String, @Query("page") page: Int,
        @Query("from") from: String?, @Query("to") to: String?,
    ): Response<AccountPageResponse<InterviewBody>>

    @GET("api/v1/interviews/{id}")
    suspend fun interview(@Header("Authorization") bearer: String, @Path("id") id: String): Response<InterviewBody>

    @GET("api/v1/notifications")
    suspend fun notifications(@Header("Authorization") bearer: String, @Query("page") page: Int): Response<AccountPageResponse<AccountNotificationBody>>

    @GET("api/v1/me/tasks")
    suspend fun tasks(
        @Header("Authorization") bearer: String,
        @Query("page") page: Int,
        @Query("overdueOnly") overdueOnly: Boolean,
    ): Response<AccountPageResponse<AccountTaskBody>>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/v1/auth/accept-invitation")
    suspend fun acceptInvitation(@Body request: AcceptInvitationRequest): Response<AuthResponse>

    @POST("api/v1/auth/forgot-password")
    suspend fun requestPasswordReset(@Body request: ForgotPasswordRequest): Response<Unit>

    @POST("api/v1/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<Unit>

    @GET("api/v1/me")
    suspend fun profile(@Header("Authorization") bearer: String): Response<AccountProfileResponse>

    @PATCH("api/v1/me")
    suspend fun updateProfile(
        @Header("Authorization") bearer: String,
        @Body request: UpdateProfileRequest,
    ): Response<AccountProfileResponse>

    @GET("api/v1/me/preferences")
    suspend fun preferences(@Header("Authorization") bearer: String): Response<PreferencesResponse>

    @PATCH("api/v1/me/preferences")
    suspend fun updatePreferences(
        @Header("Authorization") bearer: String,
        @Body request: UpdatePreferencesRequest,
    ): Response<PreferencesResponse>

    @GET("api/v1/me/consents")
    suspend fun consents(
        @Header("Authorization") bearer: String,
        @Query("page") page: Int,
    ): Response<AccountPageResponse<ConsentResponse>>

    @POST("api/v1/me/consents/{id}/revoke")
    suspend fun revokeConsent(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>

    @GET("api/v1/me/memberships")
    suspend fun memberships(@Header("Authorization") bearer: String, @Query("page") page: Int): Response<AccountPageResponse<MembershipResponse>>

    @GET("api/v1/organizations/{id}")
    suspend fun organization(@Header("Authorization") bearer: String, @Path("id") id: String): Response<OrganizationResponse>

    @GET("api/v1/organizations/{id}/departments")
    suspend fun departments(@Header("Authorization") bearer: String, @Path("id") id: String, @Query("page") page: Int): Response<AccountPageResponse<DepartmentResponse>>

    @POST("api/v1/organizations/{id}/departments")
    suspend fun createDepartment(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Body request: CreateDepartmentRequest,
    ): Response<DepartmentResponse>

    @PATCH("api/v1/organizations/{id}/departments/{departmentId}")
    suspend fun updateDepartment(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Path("departmentId") departmentId: String,
        @Body request: UpdateDepartmentRequest,
    ): Response<DepartmentResponse>

    @GET("api/v1/organizations/{id}/memberships")
    suspend fun organizationMembers(@Header("Authorization") bearer: String, @Path("id") id: String, @Query("page") page: Int): Response<AccountPageResponse<OrganizationMemberResponse>>

    @POST("api/v1/organizations/{id}/memberships")
    suspend fun createMembership(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Body request: CreateMembershipRequest,
    ): Response<OrganizationMemberResponse>

    @PATCH("api/v1/organizations/{id}/memberships/{membershipId}")
    suspend fun updateMembership(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Path("membershipId") membershipId: String,
        @Body request: UpdateMembershipRequest,
    ): Response<OrganizationMemberResponse>

    @DELETE("api/v1/organizations/{id}/memberships/{membershipId}")
    suspend fun revokeMembership(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Path("membershipId") membershipId: String,
    ): Response<Unit>

    @PATCH("api/v1/organizations/{id}")
    suspend fun renameOrganization(@Header("Authorization") bearer: String, @Path("id") id: String, @Body request: UpdateOrganizationRequest): Response<OrganizationResponse>

    @POST("api/v1/organizations/{id}/invitations")
    suspend fun inviteStaff(@Header("Authorization") bearer: String, @Path("id") id: String, @Body request: InviteStaffRequest): Response<InvitationReceiptResponse>

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<AuthResponse>

    @POST("api/v1/auth/switch-context")
    suspend fun switchContext(@Header("Authorization") bearer: String, @Body request: SwitchContextRequest): Response<AuthResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Header("Authorization") bearer: String): Response<Unit>

    @POST("api/v1/auth/logout-all")
    suspend fun logoutAll(@Header("Authorization") bearer: String): Response<Unit>

    @GET("api/v1/auth/sessions")
    suspend fun sessions(@Header("Authorization") bearer: String, @Query("page") page: Int): Response<SessionPageResponse>

    @DELETE("api/v1/auth/sessions/{id}")
    suspend fun revoke(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>
}
