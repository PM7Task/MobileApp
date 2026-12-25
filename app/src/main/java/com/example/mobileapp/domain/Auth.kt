package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class UserRole(val wireName: String) {
    Candidate("candidate"),
    Hr("hr"),
    HiringManager("hiringManager"),
    Interviewer("interviewer"),
    Admin("admin"),
}

internal data class AuthUser(val id: UUID, val displayName: String)

internal data class AuthContext(
    val organizationId: UUID?,
    val membershipId: UUID?,
    val role: UserRole,
    val permissions: Set<String>,
    val departmentId: UUID? = null,
)

internal data class Account(val user: AuthUser, val context: AuthContext)

internal class IssuedSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Int,
    val account: Account,
)

internal data class SessionSummary(
    val id: UUID,
    val membershipId: UUID?,
    val createdAt: Instant,
    val expiresAt: Instant,
    val current: Boolean,
)

internal data class SessionPage(val items: List<SessionSummary>, val page: Int, val pageSize: Int, val total: Long)

internal enum class AuthIssue {
    InvalidInput, OnboardingTemplateAlreadyApplied, FollowUpChanged, InvalidCommentMention, MessageCandidateAccountRequired, MessageCandidateEmailUnavailable, MessageEmailUnavailable, MessageDirectionUnavailable, ResumeTooLarge, ResumeUnsupported, ResumeUnreadable, ResumeNotClean, ResumeSaveFailed, RegistrationFailed, Unauthorized, ContextRequired, Forbidden, NotFound,
    RateLimited, Unavailable, Network, Unexpected, NotConfigured, LocalPermission, Storage, Conflict, DepartmentHierarchy, InvalidVacancyTransition, InvalidHiringManager,
    InvalidPublicationUrl, PublicationExists, InvalidRecruiter, ApplicationExists, IdempotencyConflict,
    RecruitingCandidateExists, InvalidPublication, MergeIdentityConflict, MergeApplicationConflict, VacancyNotOpen, InvalidPipeline, RejectionReasonRequired, AlreadyShortlisted, OfferExists, InvalidStageAssignee, InterviewScheduleConflict, InvalidInterviewParticipant, InterviewSlotTaken, InterviewSlotExists, InterviewVersionConflict, InterviewActionUnavailable, InvalidInterviewPlan, InvalidEvaluation, EvaluationExists, EvaluationIncomplete, EvaluationsMissing, InvalidAssessmentTemplate, AssessmentExists, AssessmentVersionConflict, AssessmentActionUnavailable, InvalidAssessmentAnswers, InvalidAssessmentScores,
}

internal enum class AuthField { Email, Password, DisplayName, MembershipId, Token }

internal sealed interface AuthResult<out T> {
    data class Success<T>(val value: T) : AuthResult<T>
    data class Failure(
        val issue: AuthIssue,
        val fields: Set<AuthField> = emptySet(),
        val retryAfterSeconds: Long? = null,
    ) : AuthResult<Nothing>
}

internal interface AuthRepository {
    suspend fun login(email: String, password: String, membershipId: UUID?): AuthResult<IssuedSession>
    suspend fun register(email: String, password: String, displayName: String): AuthResult<IssuedSession>
    suspend fun acceptInvitation(token: String, password: String, displayName: String): AuthResult<IssuedSession>
    suspend fun requestPasswordReset(email: String): AuthResult<Unit>
    suspend fun resetPassword(token: String, password: String): AuthResult<Unit>
    suspend fun profile(accessToken: String): AuthResult<AccountProfile>
    suspend fun updateCandidateDetails(accessToken: String, details: CandidateDetails): AuthResult<AccountProfile>
    suspend fun updateProfile(accessToken: String, displayName: String): AuthResult<AccountProfile>
    suspend fun preferences(accessToken: String): AuthResult<AccountPreferences>
    suspend fun updatePreferences(accessToken: String, change: PreferencesUpdate): AuthResult<AccountPreferences>
    suspend fun consents(accessToken: String, page: Int): AuthResult<AccountPage<Consent>>
    suspend fun revokeConsent(accessToken: String, id: UUID): AuthResult<Unit>
    suspend fun interviews(accessToken: String, role: UserRole, page: Int, window: InterviewWindow): AuthResult<AccountPage<Interview>>
    suspend fun interviewSlots(accessToken: String, role: UserRole, id: UUID, page: Int): AuthResult<AccountPage<InterviewSlot>>
    suspend fun bookInterview(accessToken: String, role: UserRole, id: UUID, slot: InterviewSlot, key: UUID): AuthResult<Unit>
    suspend fun candidateComparison(accessToken: String, context: AuthContext, vacancyId: UUID, template: AssessmentTemplateRef,
        page: Int, query: CandidateComparisonQuery): AuthResult<CandidateComparison>
    suspend fun assessments(accessToken: String, context: AuthContext, page: Int, applicationId: UUID?, status: AssessmentStatus?): AuthResult<AccountPage<AssessmentSummary>>
    suspend fun assessment(accessToken: String, context: AuthContext, id: UUID): AuthResult<AssessmentDetails>
    suspend fun assignAssessment(accessToken: String, context: AuthContext, assignment: AssessmentAssignment): AuthResult<AssessmentSummary>
    suspend fun submitAssessment(accessToken: String, context: AuthContext, detail: AssessmentDetails, answers: List<AssessmentAnswer>): AuthResult<AssessmentSummary>
    suspend fun reviewAssessment(accessToken: String, context: AuthContext, detail: AssessmentDetails, review: AssessmentReviewDraft): AuthResult<AssessmentSummary>
    suspend fun cancelAssessment(accessToken: String, context: AuthContext, assessment: AssessmentSummary, reason: String): AuthResult<AssessmentSummary>
    suspend fun changeOfferApproval(accessToken: String, context: AuthContext, source: StaffOffer, action: OfferApprovalAction, reason: String?): AuthResult<StaffOffer>
    suspend fun resumeDocuments(accessToken: String, context: AuthContext, page: Int): AuthResult<AccountPage<ResumeDocument>>
    suspend fun onboardingDocuments(accessToken: String, context: AuthContext, onboarding: UUID, page: Int): AuthResult<AccountPage<ResumeDocument>>
    suspend fun resumeDocument(accessToken: String, context: AuthContext, id: UUID, onboarding: UUID? = null): AuthResult<ResumeDocument>
    suspend fun deleteResume(accessToken: String, context: AuthContext, id: UUID): AuthResult<Unit>
    suspend fun downloadResume(accessToken: String, context: AuthContext, document: ResumeDocument): AuthResult<ByteArray>
    suspend fun uploadResume(accessToken: String, context: AuthContext, owner: UUID, file: ResumeUpload, onProgress: (Int) -> Unit, onboarding: UUID? = null): AuthResult<ResumeDocument>
    suspend fun sendOffer(accessToken: String, context: AuthContext, source: StaffOffer): AuthResult<StaffOffer>
    suspend fun respondToOffer(accessToken: String, context: AuthContext, source: CandidateOffer, input: OfferResponseInput, key: UUID): AuthResult<OfferResponseReceipt>
    suspend fun candidateOffers(accessToken: String, context: AuthContext, page: Int, application: UUID?, query: CandidateOfferQuery): AuthResult<AccountPage<CandidateOffer>>
    suspend fun candidateOffer(accessToken: String, context: AuthContext, id: UUID): AuthResult<CandidateOffer>
    suspend fun staffOffers(accessToken: String, context: AuthContext, application: UUID, page: Int): AuthResult<AccountPage<StaffOffer>>
    suspend fun staffOffer(accessToken: String, context: AuthContext, application: UUID, id: UUID): AuthResult<StaffOffer>
    suspend fun offerRevisions(accessToken: String, context: AuthContext, id: UUID, page: Int): AuthResult<AccountPage<OfferRevision>>
    suspend fun createStaffOffer(accessToken: String, context: AuthContext, command: CreateStaffOffer, key: UUID): AuthResult<StaffOffer>
    suspend fun updateStaffOffer(accessToken: String, context: AuthContext, source: StaffOffer, changes: OfferChanges): AuthResult<StaffOffer>
    suspend fun applicationComments(accessToken: String, context: AuthContext, application: UUID, page: Int, query: MessageQuery): AuthResult<AccountPage<ApplicationComment>>
    suspend fun createApplicationComment(accessToken: String, context: AuthContext, application: UUID, draft: CommentDraft): AuthResult<ApplicationComment>
    suspend fun applicationMessages(accessToken: String, context: AuthContext, application: UUID?, page: Int, query: MessageQuery): AuthResult<AccountPage<ApplicationMessage>>
    suspend fun sendApplicationMessage(accessToken: String, context: AuthContext, application: UUID, draft: MessageDraft): AuthResult<ApplicationMessage>
    suspend fun replyToMessage(accessToken: String, context: AuthContext, source: ApplicationMessage, body: String): AuthResult<ApplicationMessage>
    suspend fun hiringOverview(accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter): AuthResult<HiringOverview>
    suspend fun hiringFunnel(accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter): AuthResult<HiringFunnel>
    suspend fun candidateOnboardings(accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery): AuthResult<AccountPage<Onboarding>>
    suspend fun staffOnboardings(accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery): AuthResult<AccountPage<StaffOnboarding>>
    suspend fun onboardingTasks(accessToken: String, context: AuthContext, id: UUID, page: Int, query: OnboardingTaskQuery): AuthResult<AccountPage<OnboardingTask>>
    suspend fun createOnboardingTask(accessToken: String, context: AuthContext, id: UUID, task: NewOnboardingTask): AuthResult<OnboardingTask>
    suspend fun setOnboardingTaskCompletion(accessToken: String, context: AuthContext, id: UUID, task: OnboardingTask, completed: Boolean): AuthResult<OnboardingTask>
    suspend fun onboardingTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: OnboardingTemplateOrder): AuthResult<AccountPage<OnboardingTemplateSummary>>
    suspend fun onboardingTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<OnboardingTemplate>
    suspend fun saveOnboardingTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OnboardingTemplateDraft): AuthResult<OnboardingTemplate>
    suspend fun archiveOnboardingTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit>
    suspend fun applyOnboardingTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int, ref: VersionedTemplateRef): AuthResult<Unit>
    suspend fun confirmOnboardingStart(accessToken: String, context: AuthContext, source: StaffOnboarding): AuthResult<StaffOnboarding>
    suspend fun recordOnboardingNoShow(accessToken: String, context: AuthContext, source: StaffOnboarding, reason: String): AuthResult<StaffOnboarding>
    suspend fun updateOnboarding(accessToken: String, context: AuthContext, source: StaffOnboarding,
        changes: OnboardingDetailsChanges): AuthResult<StaffOnboarding>
    suspend fun staffOnboarding(accessToken: String, context: AuthContext, id: UUID): AuthResult<StaffOnboarding>
    suspend fun communicationTimeline(accessToken: String, context: AuthContext, application: UUID, page: Int,
        order: CommunicationOrder): AuthResult<AccountPage<CommunicationEvent>>
    suspend fun messageFollowUp(accessToken: String, context: AuthContext, message: MessageRef): AuthResult<MessageFollowUp?>
    suspend fun saveMessageFollowUp(accessToken: String, context: AuthContext, message: MessageRef, change: FollowUpChange): AuthResult<MessageFollowUp>
    suspend fun messageDelivery(accessToken: String, context: AuthContext, id: UUID): AuthResult<MessageDelivery>
    suspend fun messageTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: MessageTemplateOrder): AuthResult<AccountPage<MessageTemplateSummary>>
    suspend fun messageTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<MessageTemplate>
    suspend fun saveMessageTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: MessageTemplateDraft): AuthResult<MessageTemplate>
    suspend fun archiveMessageTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit>
    suspend fun offerTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: OfferTemplateOrder): AuthResult<AccountPage<OfferTemplateSummary>>
    suspend fun offerTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<OfferTemplate>
    suspend fun saveOfferTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OfferTemplateDraft): AuthResult<OfferTemplate>
    suspend fun archiveOfferTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit>
    suspend fun assessmentTemplates(accessToken: String, context: AuthContext, page: Int, query: AssessmentTemplateQuery): AuthResult<AccountPage<AssessmentTemplateSummary>>
    suspend fun assessmentTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<AssessmentTemplate>
    suspend fun saveAssessmentTemplate(accessToken: String, context: AuthContext, ref: AssessmentTemplateRef?, draft: AssessmentTemplateDraft): AuthResult<AssessmentTemplate>
    suspend fun archiveAssessmentTemplate(accessToken: String, context: AuthContext, ref: AssessmentTemplateRef): AuthResult<Unit>
    suspend fun closeEvaluationRound(accessToken: String, context: AuthContext, round: EvaluationRound, closure: EvaluationClosure): AuthResult<EvaluationRound>
    suspend fun evaluationRound(accessToken: String, context: AuthContext, id: UUID): AuthResult<EvaluationRound>
    suspend fun saveEvaluation(accessToken: String, context: AuthContext, id: UUID, previous: InterviewEvaluation?, draft: EvaluationDraft, revisionReason: String? = null): AuthResult<InterviewEvaluation>
    suspend fun submitEvaluation(accessToken: String, context: AuthContext, evaluation: InterviewEvaluation): AuthResult<InterviewEvaluation>
    suspend fun interviewPlan(accessToken: String, role: UserRole, id: UUID): AuthResult<InterviewPlan>
    suspend fun updateInterviewPlan(accessToken: String, role: UserRole, interview: Interview, draft: InterviewPlanDraft): AuthResult<InterviewPlan>
    suspend fun changeInterview(accessToken: String, role: UserRole, interview: Interview, change: InterviewChange): AuthResult<Unit>
    suspend fun publishInterviewSlot(accessToken: String, role: UserRole, id: UUID, start: Instant, end: Instant): AuthResult<InterviewSlot>
    suspend fun scheduleInterview(accessToken: String, role: UserRole, draft: InterviewSchedule): AuthResult<Interview>
    suspend fun interview(accessToken: String, role: UserRole, id: UUID): AuthResult<Interview>
    suspend fun notifications(accessToken: String, page: Int): AuthResult<AccountPage<AccountNotification>>
    suspend fun tasks(accessToken: String, role: UserRole, page: Int, overdueOnly: Boolean): AuthResult<AccountPage<AccountTask>>
    suspend fun memberships(accessToken: String, page: Int): AuthResult<AccountPage<Membership>>
    suspend fun organization(accessToken: String, id: UUID): AuthResult<Organization>
    suspend fun departments(accessToken: String, id: UUID, page: Int): AuthResult<AccountPage<Department>>
    suspend fun createDepartment(accessToken: String, id: UUID, name: String, parentId: UUID?): AuthResult<Unit>
    suspend fun updateDepartment(accessToken: String, id: UUID, departmentId: UUID, name: String, parentId: UUID?, version: Int): AuthResult<Unit>
    suspend fun organizationMembers(accessToken: String, id: UUID, page: Int): AuthResult<AccountPage<OrganizationMember>>
    suspend fun createMembership(accessToken: String, id: UUID, userId: UUID, role: UserRole, departmentId: UUID?): AuthResult<Unit>
    suspend fun updateMembership(accessToken: String, id: UUID, memberId: UUID, role: UserRole, departmentId: UUID?, version: Int): AuthResult<Unit>
    suspend fun revokeMembership(accessToken: String, id: UUID, memberId: UUID): AuthResult<Unit>
    suspend fun renameOrganization(accessToken: String, id: UUID, name: String, version: Int): AuthResult<Organization>
    suspend fun inviteStaff(accessToken: String, id: UUID, email: String, role: UserRole): AuthResult<Unit>
    suspend fun refresh(refreshToken: String): AuthResult<IssuedSession>
    suspend fun switchContext(accessToken: String, membershipId: UUID?): AuthResult<IssuedSession>
    suspend fun logout(accessToken: String, all: Boolean): AuthResult<Unit>
    suspend fun sessions(accessToken: String, page: Int): AuthResult<SessionPage>
    suspend fun revoke(accessToken: String, id: UUID): AuthResult<Unit>
}

internal fun parseUuid(value: String): UUID =
    UUID.fromString(value).also { require(it.toString().equals(value, ignoreCase = true)) }
