package com.example.mobileapp.data

import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.AccountNotification
import com.example.mobileapp.domain.AccountTask
import com.example.mobileapp.domain.AccountTaskKind
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewAction
import com.example.mobileapp.domain.InterviewChange
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.isEvaluationReason
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.canReadInterviewPlan
import com.example.mobileapp.domain.InterviewWindow
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.domain.canReadInterviews
import com.example.mobileapp.domain.AccountPreferences
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.domain.Department
import com.example.mobileapp.domain.Consent
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.Membership
import com.example.mobileapp.domain.Organization
import com.example.mobileapp.domain.OrganizationMember
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.validFor
import com.example.mobileapp.domain.CandidateComparison
import com.example.mobileapp.domain.CandidateComparisonQuery
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.OfferResponseReceipt
import com.example.mobileapp.domain.CandidateOfferQuery
import com.example.mobileapp.domain.canReadCandidateOffers
import com.example.mobileapp.domain.DocumentScanStatus
import com.example.mobileapp.domain.MAX_RESUME_BYTES
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.canManageResumes
import com.example.mobileapp.domain.canReadOnboardingDocuments
import com.example.mobileapp.domain.resumeFormat
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.validOfferReturnReason
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferRevision
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.domain.canReadStaffOffers
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.MessageTemplate
import com.example.mobileapp.domain.MessageTemplateSummary
import com.example.mobileapp.domain.ApplicationComment
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.canReadApplicationComments
import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.domain.CommunicationEvent
import com.example.mobileapp.domain.CommunicationOrder
import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.HiringOverview
import com.example.mobileapp.domain.HiringFunnel
import com.example.mobileapp.domain.canReadHiringAnalytics
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.canEditChecklist
import com.example.mobileapp.domain.validOnboardingNoShowReason
import com.example.mobileapp.domain.OnboardingTemplate
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTemplateOrder
import com.example.mobileapp.domain.OnboardingTemplateSummary
import com.example.mobileapp.domain.canReadOnboardingTemplates
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.OnboardingTask
import com.example.mobileapp.domain.OnboardingTaskQuery
import com.example.mobileapp.domain.NewOnboardingTask
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.canReadCandidateOnboarding
import com.example.mobileapp.domain.canReadStaffOnboarding
import com.example.mobileapp.domain.canReadCommunicationTimeline
import com.example.mobileapp.domain.MessageDelivery
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.FollowUpChange
import com.example.mobileapp.domain.MessageFollowUp
import com.example.mobileapp.domain.MessageDirection
import com.example.mobileapp.domain.canReadCandidateMessages
import com.example.mobileapp.domain.canReadRecruiterMessages
import com.example.mobileapp.domain.validMessageBody
import com.example.mobileapp.domain.validMessageSubject
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateOrder
import com.example.mobileapp.domain.canReadMessageTemplates
import com.example.mobileapp.domain.OfferTemplateOrder
import com.example.mobileapp.domain.OfferTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.canReadOfferTemplates
import com.example.mobileapp.domain.AssessmentAssignment
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentSummary
import com.example.mobileapp.domain.canReadAssessments
import com.example.mobileapp.domain.validAssessmentCancellation
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateQuery
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateSummary
import com.example.mobileapp.domain.canReadAssessmentTemplates
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthRepository
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.AuthUser
import com.example.mobileapp.domain.IssuedSession
import com.example.mobileapp.domain.SessionPage
import com.example.mobileapp.domain.SessionSummary
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

internal class ApiAuthRepository(
    private val api: AuthApi?,
    private val json: Json,
    private val io: CoroutineDispatcher,
    private val canReachServer: () -> Boolean,
) : AuthRepository {
    override suspend fun login(email: String, password: String, membershipId: UUID?) =
        request(200, { response: AuthResponse? -> response.toSession() }) { login(LoginRequest(email, password, membershipId?.toString())) }

    override suspend fun register(email: String, password: String, displayName: String) =
        request(201, { response: AuthResponse? -> response.toSession() }) { register(RegisterRequest(email, password, displayName)) }

    override suspend fun acceptInvitation(token: String, password: String, displayName: String) =
        request(200, { response: AuthResponse? -> response.toSession() }) {
            acceptInvitation(AcceptInvitationRequest(token, password, displayName))
        }

    override suspend fun requestPasswordReset(email: String) =
        request(204, { _: Unit? -> Unit }) { requestPasswordReset(ForgotPasswordRequest(email)) }

    override suspend fun resetPassword(token: String, password: String) =
        request(204, { _: Unit? -> Unit }) { resetPassword(ResetPasswordRequest(token, password)) }

    override suspend fun profile(accessToken: String) =
        request(200, { response: AccountProfileResponse? -> response.toProfile() }) { profile(accessToken.bearer()) }

    override suspend fun updateProfile(accessToken: String, displayName: String) =
        request(200, { response: AccountProfileResponse? -> response.toProfile() }) {
            updateProfile(accessToken.bearer(), UpdateProfileRequest(displayName))
        }

    override suspend fun updateCandidateDetails(accessToken: String, details: CandidateDetails) =
        request(200, { response: AccountProfileResponse? -> response.toProfile() }) {
            updateProfile(accessToken.bearer(), UpdateProfileRequest(null, CandidateDetailsUpdateRequest(details.phone, details.resumeTitle)))
        }

    override suspend fun preferences(accessToken: String) =
        request(200, { response: PreferencesResponse? -> response.toPreferences() }) { preferences(accessToken.bearer()) }

    override suspend fun updatePreferences(accessToken: String, change: PreferencesUpdate) =
        request(200, { response: PreferencesResponse? -> response.toPreferences() }) {
            updatePreferences(accessToken.bearer(), UpdatePreferencesRequest(change.locale, change.timeZone, change.pushEnabled, change.emailEnabled))
        }

    override suspend fun consents(accessToken: String, page: Int) =
        request(200, { response: AccountPageResponse<ConsentResponse>? ->
            response.toAccountPage {
                Consent(parseUuid(it.id), it.purpose, it.policyVersion, Instant.parse(it.grantedAt), it.revokedAt?.let(Instant::parse))
            }
        }) { consents(accessToken.bearer(), page) }

    override suspend fun revokeConsent(accessToken: String, id: UUID) =
        request(204, { _: Unit? -> Unit }) { revokeConsent(accessToken.bearer(), id.toString()) }

    override suspend fun interviews(
        accessToken: String, role: UserRole, page: Int, window: InterviewWindow,
    ): AuthResult<AccountPage<Interview>> {
        if (!role.canReadInterviews) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || (window.from != null && window.to != null && window.from >= window.to)) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(200, { response: AccountPageResponse<InterviewBody>? ->
            response.toAccountPage { it.toInterview(role) }.also { result ->
                require(result.page == page && result.items.size <= result.pageSize && result.total >= result.items.size)
                require(result.items.distinctBy(Interview::id).size == result.items.size && result.items.all {
                    val start = it.startAt
                    (window.from == null || (start != null && start >= window.from)) &&
                        (window.to == null || (start != null && start < window.to))
                })
            }
        }) {
            val from = window.from?.toString()
            val to = window.to?.toString()
            if (role == UserRole.Candidate) candidateInterviews(accessToken.bearer(), page, from, to)
            else staffInterviews(accessToken.bearer(), page, from, to)
        }
    }

    override suspend fun interviewSlots(accessToken: String, role: UserRole, id: UUID, page: Int): AuthResult<AccountPage<InterviewSlot>> {
        if (!role.canReadInterviews) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { response: AccountPageResponse<InterviewSlotBody>? ->
            response.toAccountPage(InterviewSlotBody::toSlot).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(InterviewSlot::id).size == it.items.size)
            }
        }) { interviewSlots(accessToken.bearer(), id.toString(), page) }
    }

    override suspend fun bookInterview(accessToken: String, role: UserRole, id: UUID, slot: InterviewSlot, key: UUID): AuthResult<Unit> {
        if (role != UserRole.Candidate) return AuthResult.Failure(AuthIssue.Forbidden)
        if (listOf(id, slot.id, key).any { it == UUID(0, 0) } || !slot.available) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(200, { response: InterviewBookingBody? ->
            val receipt = requireNotNull(response)
            require(parseUuid(receipt.interviewId) == id && parseUuid(receipt.slotId) == slot.id &&
                Instant.parse(receipt.startAt) == slot.startAt && Instant.parse(receipt.endAt) == slot.endAt && receipt.version > 0)
        }) { bookInterview(accessToken.bearer(), id.toString(), key.toString(), BookInterviewBody(slot.id.toString())) }
    }

    override suspend fun candidateComparison(
        accessToken: String, context: AuthContext, vacancyId: UUID, template: AssessmentTemplateRef, page: Int, query: CandidateComparisonQuery,
    ): AuthResult<CandidateComparison> {
        if (context.role !in setOf(UserRole.Hr, UserRole.HiringManager) || !context.canReadAssessments()) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (vacancyId == UUID(0, 0) || template.id == UUID(0, 0) || template.version <= 0 ||
            page < 1 || query.search.length > 128 || '\u0000' in query.search) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: CandidateComparisonBody? ->
            requireNotNull(body).toComparison(vacancyId, template, page)
        }) {
            candidateComparison(accessToken.bearer(), vacancyId.toString(), template.id.toString(), template.version, page,
                query.search.trim().takeIf(String::isNotEmpty), if (query.descending) "-name" else "name")
        }
    }

    override suspend fun assessments(
        accessToken: String, context: AuthContext, page: Int, applicationId: UUID?, status: AssessmentStatus?,
    ): AuthResult<AccountPage<AssessmentSummary>> {
        if (!context.canReadAssessments()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || applicationId == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<AssessmentSummaryBody>? ->
            body.toAccountPage(AssessmentSummaryBody::toSummary).also {
                require(it.page == page && it.items.size <= it.pageSize && it.items.distinctBy(AssessmentSummary::id).size == it.items.size &&
                    (applicationId == null || it.items.all { row -> row.applicationId == applicationId }) &&
                    (status == null || it.items.all { row -> row.status == status }))
            }
        }) {
            val bearer = accessToken.bearer()
            if (context.role == UserRole.Candidate) candidateAssessments(bearer, page, applicationId?.toString(), status?.wireName)
            else staffAssessments(bearer, page, applicationId?.toString(), status?.wireName)
        }
    }

    override suspend fun assessment(accessToken: String, context: AuthContext, id: UUID): AuthResult<AssessmentDetails> {
        if (!context.canReadAssessments()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        val bearer = accessToken.bearer()
        return if (context.role == UserRole.Candidate) {
            request(200, { body: CandidateAssessmentBody? ->
                requireNotNull(body).toDetails().also { require(it.summary.id == id) }
            }) { candidateAssessment(bearer, id.toString()) }
        } else {
            request(200, { body: StaffAssessmentBody? ->
                requireNotNull(body).toDetails().also { require(it.summary.id == id) }
            }) { staffAssessment(bearer, id.toString()) }
        }
    }

    override suspend fun assignAssessment(accessToken: String, context: AuthContext, assignment: AssessmentAssignment): AuthResult<AssessmentSummary> {
        if (context.role != UserRole.Hr || !context.canReadAssessments()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!assignment.valid(Instant.now())) return AuthResult.Failure(AuthIssue.InvalidInput)
        val body = AssignAssessmentBody(assignment.applicationId.toString(), assignment.template.id.toString(),
            assignment.template.version, assignment.dueAt.toString())
        return request(201, { response: StaffAssessmentBody? ->
            val created = requireNotNull(response).toDetails()
            require(created.staff?.template == assignment.template && created.summary.applicationId == assignment.applicationId &&
                created.summary.dueAt == assignment.dueAt && created.summary.version == 1 && created.summary.status == AssessmentStatus.Assigned)
            created.summary
        }) { assignAssessment(accessToken.bearer(), body) }.withAssessmentConflict()
    }

    override suspend fun submitAssessment(
        accessToken: String, context: AuthContext, detail: AssessmentDetails, answers: List<AssessmentAnswer>,
    ): AuthResult<AssessmentSummary> {
        if (context.role != UserRole.Candidate || !context.canReadAssessments()) return AuthResult.Failure(AuthIssue.Forbidden)
        val current = detail.summary
        if (!current.canSubmit(Instant.now()) || current.id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.AssessmentActionUnavailable)
        if (!answers.validFor(detail.questions)) return AuthResult.Failure(AuthIssue.InvalidAssessmentAnswers)
        val body = SubmitAssessmentBody(current.version, answers.map {
            AssessmentAnswerBody(it.questionId.toString(), it.text?.trim(), it.optionIds.takeIf { ids -> ids.isNotEmpty() }?.map(UUID::toString))
        })
        return request(200, { response: AssessmentSummaryBody? ->
            requireNotNull(response).toSummary().also {
                require(it.id == current.id && it.applicationId == current.applicationId && it.version == current.version + 1 &&
                    it.status == AssessmentStatus.Submitted && it.submittedAt != null)
            }
        }) { submitAssessment(accessToken.bearer(), current.id.toString(), body) }.withAssessmentConflict()
    }

    override suspend fun reviewAssessment(
        accessToken: String, context: AuthContext, detail: AssessmentDetails, review: AssessmentReviewDraft,
    ): AuthResult<AssessmentSummary> {
        if (context.role !in setOf(UserRole.Hr, UserRole.HiringManager) || !context.canReadAssessments()) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        val current = detail.summary
        if (current.status != AssessmentStatus.Submitted || current.id == UUID(0, 0) || current.version !in 1 until Int.MAX_VALUE) {
            return AuthResult.Failure(AuthIssue.AssessmentActionUnavailable)
        }
        val staff = detail.staff ?: return AuthResult.Failure(AuthIssue.InvalidAssessmentScores)
        if (!review.validFor(staff.criteria)) return AuthResult.Failure(AuthIssue.InvalidAssessmentScores)
        val body = ReviewAssessmentBody(current.version,
            staff.criteria.map { AssessmentScoreInputBody(it.id.toString(), checkNotNull(review.scores[it.id])) }, review.comment.trim())
        return request(200, { response: StaffAssessmentBody? ->
            val saved = requireNotNull(response).toDetails()
            val savedStaff = requireNotNull(saved.staff)
            require(saved.summary.id == current.id && saved.summary.applicationId == current.applicationId &&
                saved.summary.version == current.version + 1 && saved.summary.status == AssessmentStatus.Reviewed &&
                savedStaff.template == staff.template && savedStaff.review?.comment == body.comment)
            saved.summary
        }) { reviewAssessment(accessToken.bearer(), current.id.toString(), body) }.withAssessmentConflict()
    }

    override suspend fun cancelAssessment(
        accessToken: String, context: AuthContext, assessment: AssessmentSummary, reason: String,
    ): AuthResult<AssessmentSummary> {
        if (context.role != UserRole.Hr || !context.canReadAssessments()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!assessment.canCancel(Instant.now()) || assessment.id == UUID(0, 0) || !reason.validAssessmentCancellation()) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(200, { body: AssessmentSummaryBody? ->
            requireNotNull(body).toSummary().also {
                require(it.id == assessment.id && it.applicationId == assessment.applicationId &&
                    it.version == assessment.version + 1 && it.status == AssessmentStatus.Cancelled)
            }
        }) { cancelAssessment(accessToken.bearer(), assessment.id.toString(), CancelAssessmentBody(assessment.version, reason.trim())) }
            .withAssessmentConflict()
    }

    private fun AuthContext.canReadAssessments(): Boolean = role.canReadAssessments &&
        if (role == UserRole.Candidate) organizationId == null && membershipId == null else organizationId != null && membershipId != null

    override suspend fun changeOfferApproval(
        accessToken: String, context: AuthContext, source: StaffOffer, action: OfferApprovalAction, reason: String?,
    ): AuthResult<StaffOffer> {
        if (!context.canReadStaffOffers || context.role != action.role || action !in source.approvalActions || source.status != action.from) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (source.id == UUID(0, 0) || source.version !in 1 until Int.MAX_VALUE || source.revision !in 1..source.version ||
            if (action == OfferApprovalAction.Return) reason == null || !validOfferReturnReason(reason) else reason != null
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        val normalizedReason = reason?.trim()
        return request(200, { body: StaffOfferBody? ->
            requireNotNull(body).toOffer().also {
                val decision = requireNotNull(it.lastApproval)
                require(it.id == source.id && it.applicationId == source.applicationId && it.version == source.version + 1 &&
                    it.revision == source.revision && it.status == action.to && it.template == source.template &&
                    it.matches(OfferChanges(source.startDate, source.expiresAt, source.terms)) &&
                    decision.action == action && decision.authorMembershipId == context.membershipId && decision.reason == normalizedReason)
            }
        }) {
            val bearer = accessToken.bearer()
            val id = source.id.toString()
            val version = OfferApprovalRequestBody(source.version)
            when (action) {
                OfferApprovalAction.Submit -> submitOffer(bearer, id, version)
                OfferApprovalAction.Approve -> approveOffer(bearer, id, version)
                OfferApprovalAction.Return -> returnOffer(bearer, id, OfferReturnRequestBody(source.version, requireNotNull(normalizedReason)))
            }
        }
    }

    override suspend fun resumeDocuments(accessToken: String, context: AuthContext, page: Int): AuthResult<AccountPage<ResumeDocument>> {
        if (!context.canManageResumes) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<ResumeDocumentBody>? ->
            requireNotNull(body)
            require(body.items.size <= body.pageSize && body.total >= body.items.size)
            AccountPageResponse(body.items.filter { it.purpose == "resume" }, body.page, body.pageSize, body.total)
                .toAccountPage { it.toDocument() }.also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(ResumeDocument::id).size == it.items.size)
            }
        }) { resumeDocuments(accessToken.bearer(), page) }
    }

    override suspend fun onboardingDocuments(
        accessToken: String, context: AuthContext, onboarding: UUID, page: Int,
    ): AuthResult<AccountPage<ResumeDocument>> {
        if (!context.canReadOnboardingDocuments) return AuthResult.Failure(AuthIssue.Forbidden)
        if (onboarding == UUID(0, 0) || page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<ResumeDocumentBody>? ->
            body.toAccountPage { it.toDocument(onboarding) }.also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(ResumeDocument::id).size == it.items.size)
            }
        }) { onboardingDocuments(accessToken.bearer(), onboarding.toString(), page) }
    }

    override suspend fun resumeDocument(
        accessToken: String, context: AuthContext, id: UUID, onboarding: UUID?,
    ): AuthResult<ResumeDocument> {
        val allowed = if (onboarding == null) context.canManageResumes else context.canReadOnboardingDocuments
        if (!allowed) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || onboarding == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: ResumeDocumentBody? ->
            requireNotNull(body).toDocument(onboarding).also { require(it.id == id) }
        }) { resumeDocument(accessToken.bearer(), id.toString()) }
    }

    override suspend fun deleteResume(accessToken: String, context: AuthContext, id: UUID): AuthResult<Unit> {
        if (!context.canManageResumes) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(204, { _: Unit? -> Unit }) { deleteResume(accessToken.bearer(), id.toString()) }
    }

    override suspend fun downloadResume(accessToken: String, context: AuthContext, document: ResumeDocument): AuthResult<ByteArray> {
        val allowed = if (document.onboardingId == null) context.canManageResumes else context.canReadOnboardingDocuments
        if (!allowed) return AuthResult.Failure(AuthIssue.Forbidden)
        if (document.scanStatus != DocumentScanStatus.Clean) return AuthResult.Failure(AuthIssue.ResumeNotClean)
        if (document.id == UUID(0, 0) || document.size !in 1..MAX_RESUME_BYTES.toLong()) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(200, { payload: ResponseBody? ->
            requireNotNull(payload).use { body ->
                val type = requireNotNull(body.contentType())
                require("${type.type}/${type.subtype}" == document.format.mediaType)
                require(body.contentLength() == -1L || body.contentLength() == document.size)
                val source = body.source()
                require(source.request(document.size) && !source.request(document.size + 1))
                source.readByteArray(document.size)
            }
        }, failureOverride = { status -> if (status == 409) AuthIssue.ResumeNotClean else null }) {
            downloadResume(accessToken.bearer(), document.id.toString())
        }
    }

    override suspend fun uploadResume(
        accessToken: String, context: AuthContext, owner: UUID, file: ResumeUpload, onProgress: (Int) -> Unit, onboarding: UUID?,
    ): AuthResult<ResumeDocument> {
        if (!context.canManageResumes) return AuthResult.Failure(AuthIssue.Forbidden)
        if (file.bytes.isEmpty() || owner == UUID(0, 0) || onboarding == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        if (file.bytes.size > MAX_RESUME_BYTES) return AuthResult.Failure(AuthIssue.ResumeTooLarge)
        val format = resumeFormat(file.fileName) ?: return AuthResult.Failure(AuthIssue.ResumeUnsupported)
        val job = currentCoroutineContext()[Job]
        val body = ResumeRequestBody(file.bytes, format.mediaType.toMediaType(), job, onProgress)
        val part = MultipartBody.Part.createFormData("file", file.fileName, body)
        return request(201, { response: ResumeDocumentBody? ->
            requireNotNull(response).toDocument(onboarding).also { require(it.format == format && it.size == file.bytes.size.toLong() && it.scanStatus == DocumentScanStatus.Pending) }
        }, failureOverride = { status ->
            when (status) {
                413 -> AuthIssue.ResumeTooLarge
                415 -> AuthIssue.ResumeUnsupported
                else -> null
            }
        }) {
            val purpose = if (onboarding == null) "resume" else "onboarding"
            uploadResume(accessToken.bearer(), part, purpose.toRequestBody(), owner.toString().toRequestBody(),
                onboarding?.toString()?.toRequestBody())
        }
    }

    override suspend fun sendOffer(accessToken: String, context: AuthContext, source: StaffOffer): AuthResult<StaffOffer> {
        if (!context.canReadStaffOffers || context.role != UserRole.Hr || !source.canSend || source.status != OfferStatus.Approved) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (source.id == UUID(0, 0) || source.version !in 1 until Int.MAX_VALUE || source.revision !in 1..source.version) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        return request(200, { body: StaffOfferBody? ->
            requireNotNull(body).toOffer().also {
                require(it.id == source.id && it.applicationId == source.applicationId && it.version == source.version + 1 &&
                    it.revision == source.revision && it.status == OfferStatus.Sent && it.template == source.template &&
                    it.sentAt != null && it.lastApproval == source.lastApproval &&
                    it.matches(OfferChanges(source.startDate, source.expiresAt, source.terms)))
            }
        }) { sendOffer(accessToken.bearer(), source.id.toString(), OfferApprovalRequestBody(source.version)) }
    }

    override suspend fun respondToOffer(
        accessToken: String, context: AuthContext, source: CandidateOffer, input: OfferResponseInput, key: UUID,
    ): AuthResult<OfferResponseReceipt> {
        if (!context.canReadCandidateOffers || !source.canRespond || source.status != OfferStatus.Sent) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (key == UUID(0, 0) || source.id == UUID(0, 0) || source.version !in 1 until Int.MAX_VALUE ||
            source.revision !in 1..source.version || !input.valid
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        val reason = input.normalizedReason
        return request(200, { body: OfferResponseReceiptBody? ->
            requireNotNull(body).toReceipt().also {
                require(it.offerId == source.id && it.version == source.version + 1 && it.revision == source.revision &&
                    it.status == input.decision.status && it.reason == reason)
            }
        }) { respondToOffer(accessToken.bearer(), source.id.toString(), key.toString(),
            OfferResponseRequestBody(source.version, input.decision.wireName, reason)) }
    }

    override suspend fun candidateOffers(accessToken: String, context: AuthContext, page: Int, application: UUID?, query: CandidateOfferQuery): AuthResult<AccountPage<CandidateOffer>> {
        if (!context.canReadCandidateOffers) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || application == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<CandidateOfferBody>? ->
            body.toAccountPage(CandidateOfferBody::toOffer).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.all { offer ->
                        (application == null || offer.applicationId == application) &&
                            (query.status == null || offer.status == query.status)
                    } &&
                    it.items.distinctBy(CandidateOffer::id).size == it.items.size)
            }
        }) { candidateOffers(accessToken.bearer(), page, application?.toString(), query.status?.wireName, query.order.wireName) }
    }

    override suspend fun candidateOffer(accessToken: String, context: AuthContext, id: UUID): AuthResult<CandidateOffer> {
        if (!context.canReadCandidateOffers) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: CandidateOfferBody? ->
            requireNotNull(body).toOffer().also { require(it.id == id) }
        }) { candidateOffer(accessToken.bearer(), id.toString()) }
    }

    override suspend fun staffOffers(accessToken: String, context: AuthContext, application: UUID, page: Int): AuthResult<AccountPage<StaffOffer>> {
        if (!context.canReadStaffOffers) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<StaffOfferBody>? ->
            body.toAccountPage(StaffOfferBody::toOffer).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.all { offer -> offer.applicationId == application } &&
                    it.items.distinctBy(StaffOffer::id).size == it.items.size)
            }
        }) { staffOffers(accessToken.bearer(), application.toString(), page, "-updatedAt") }
    }

    override suspend fun staffOffer(accessToken: String, context: AuthContext, application: UUID, id: UUID): AuthResult<StaffOffer> {
        if (!context.canReadStaffOffers) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: StaffOfferBody? ->
            requireNotNull(body).toOffer().also { require(it.id == id && it.applicationId == application) }
        }) { staffOffer(accessToken.bearer(), id.toString()) }
    }

    override suspend fun offerRevisions(accessToken: String, context: AuthContext, id: UUID, page: Int): AuthResult<AccountPage<OfferRevision>> {
        if (!context.canReadStaffOffers) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<OfferRevisionBody>? ->
            body.toAccountPage(OfferRevisionBody::toRevision).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.zipWithNext().all { (newer, older) -> newer.revision > older.revision })
            }
        }) { offerRevisions(accessToken.bearer(), id.toString(), page) }
    }

    override suspend fun createStaffOffer(accessToken: String, context: AuthContext, command: CreateStaffOffer, key: UUID): AuthResult<StaffOffer> {
        if (!context.canReadStaffOffers || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (key == UUID(0, 0) || !command.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val normalized = command.copy(changes = command.changes.normalized())
        return request(201, { body: StaffOfferBody? ->
            requireNotNull(body).toOffer().also {
                require(it.applicationId == command.applicationId && it.version == 1 && it.revision == 1 &&
                    it.template == command.template && it.status == OfferStatus.Draft && it.canEditDraft &&
                    it.matches(normalized.changes))
            }
        }) { createStaffOffer(accessToken.bearer(), key.toString(), normalized.toOfferBody()) }
    }

    override suspend fun updateStaffOffer(accessToken: String, context: AuthContext, source: StaffOffer, changes: OfferChanges): AuthResult<StaffOffer> {
        if (!context.canReadStaffOffers || context.role != UserRole.Hr || !source.canEditDraft || source.status != OfferStatus.Draft) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (!changes.valid || source.id == UUID(0, 0) || source.revision !in 1..source.version || source.version == Int.MAX_VALUE) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        val normalized = changes.normalized()
        return request(200, { body: StaffOfferBody? ->
            requireNotNull(body).toOffer().also {
                require(it.id == source.id && it.applicationId == source.applicationId && it.version == source.version + 1 &&
                    it.revision == source.revision + 1 && it.template == source.template && it.status == OfferStatus.Draft &&
                    it.terms == (normalized.terms ?: source.terms) && it.matches(normalized))
            }
        }) { updateStaffOffer(accessToken.bearer(), source.id.toString(), normalized.toOfferBody(source.version)) }
    }

    private fun StaffOffer.matches(changes: OfferChanges) =
        startDate == changes.startDate && expiresAt == changes.expiresAt && (changes.terms == null || terms == changes.terms)

    override suspend fun applicationComments(
        accessToken: String, context: AuthContext, application: UUID, page: Int, query: MessageQuery,
    ): AuthResult<AccountPage<ApplicationComment>> {
        if (!context.canReadApplicationComments) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || page < 1 || !query.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val search = query.search.trim().takeIf(String::isNotEmpty)
        return request(200, { body: AccountPageResponse<ApplicationCommentBody>? ->
            body.toAccountPage(ApplicationCommentBody::toComment).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(ApplicationComment::id).size == it.items.size &&
                    it.items.all { comment -> comment.applicationId == application })
            }
        }) { applicationComments(accessToken.bearer(), application.toString(), page, search, query.order.wireName) }
    }

    override suspend fun createApplicationComment(
        accessToken: String, context: AuthContext, application: UUID, draft: CommentDraft,
    ): AuthResult<ApplicationComment> {
        if (!context.canReadApplicationComments) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || !draft.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val body = CreateApplicationCommentBody(draft.body.trim(), draft.mentions.sorted().map(UUID::toString))
        return request(201, { response: ApplicationCommentBody? ->
            requireNotNull(response).toComment().also {
                require(it.applicationId == application && it.authorMembershipId == context.membershipId &&
                    it.body == body.body && it.mentionMembershipIds == draft.mentions)
            }
        }) { createApplicationComment(accessToken.bearer(), application.toString(), body) }
    }

    override suspend fun applicationMessages(
        accessToken: String, context: AuthContext, application: UUID?, page: Int, query: MessageQuery,
    ): AuthResult<AccountPage<ApplicationMessage>> {
        if (application == null && !context.canReadCandidateMessages ||
            application != null && !context.canReadRecruiterMessages
        ) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || page < 1 || !query.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val search = query.search.trim().takeIf(String::isNotEmpty)
        return request(200, { body: AccountPageResponse<ApplicationMessageBody>? ->
            body.toAccountPage(ApplicationMessageBody::toMessage).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(ApplicationMessage::id).size == it.items.size &&
                    (application == null || it.items.all { message -> message.applicationId == application }))
            }
        }) {
            if (application == null) candidateMessages(accessToken.bearer(), page, search, query.order.wireName)
            else recruiterMessages(accessToken.bearer(), application.toString(), page, search, query.order.wireName)
        }
    }

    override suspend fun sendApplicationMessage(
        accessToken: String, context: AuthContext, application: UUID, draft: MessageDraft,
    ): AuthResult<ApplicationMessage> {
        if (!context.canReadRecruiterMessages) return AuthResult.Failure(AuthIssue.Forbidden)
        val valid = when (draft) {
            is MessageDraft.Text -> validMessageSubject(draft.subject) && validMessageBody(draft.body)
            is MessageDraft.Template -> draft.reference.id != UUID(0, 0) && draft.reference.version > 0
        }
        if (application == UUID(0, 0) || !valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(201, { body: ApplicationMessageBody? ->
            requireNotNull(body).toMessage().also {
                require(it.applicationId == application && it.replyToId == null && it.direction == MessageDirection.ToCandidate)
                if (draft is MessageDraft.Text) require(it.subject == draft.subject.trim() && it.body == draft.body.trim())
            }
        }) { sendApplicationMessage(accessToken.bearer(), application.toString(), draft.toRequest()) }
    }

    override suspend fun replyToMessage(
        accessToken: String, context: AuthContext, source: ApplicationMessage, body: String,
    ): AuthResult<ApplicationMessage> {
        if (!source.canReply(context)) return AuthResult.Failure(AuthIssue.Forbidden)
        if (source.id == UUID(0, 0) || !validMessageBody(body)) return AuthResult.Failure(AuthIssue.InvalidInput)
        val direction = if (source.direction == MessageDirection.ToCandidate) MessageDirection.ToRecruiter else MessageDirection.ToCandidate
        return request(201, { response: ApplicationMessageBody? ->
            requireNotNull(response).toMessage().also {
                require(it.replyToId == source.id && it.applicationId == source.applicationId && it.direction == direction &&
                    it.subject == source.subject && it.body == body.trim())
            }
        }) { replyToMessage(accessToken.bearer(), source.id.toString(), ReplyMessageBody(body.trim())) }
    }

    override suspend fun hiringOverview(
        accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter,
    ): AuthResult<HiringOverview> {
        if (!context.canReadHiringAnalytics) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!filter.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: HiringOverviewBody? -> requireNotNull(body).toOverview(filter) }) {
            hiringOverview(accessToken.bearer(), filter.toQuery())
        }
    }

    override suspend fun hiringFunnel(
        accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter,
    ): AuthResult<HiringFunnel> {
        if (!context.canReadHiringAnalytics) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!filter.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: HiringFunnelBody? -> requireNotNull(body).toFunnel(filter) }) {
            hiringFunnel(accessToken.bearer(), filter.toQuery())
        }
    }

    override suspend fun candidateOnboardings(
        accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery,
    ): AuthResult<AccountPage<Onboarding>> {
        if (!context.canReadCandidateOnboarding) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || !query.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val search = query.search.trim().takeIf(String::isNotEmpty)
        return request(200, { body: AccountPageResponse<CandidateOnboardingBody>? ->
            body.toAccountPage(CandidateOnboardingBody::toOnboarding).also {
                it.validateOnboardings(page, query, Onboarding::id, Onboarding::status)
            }
        }) { candidateOnboardings(accessToken.bearer(), page, search, query.status?.wireName, query.order.wireName) }
    }

    override suspend fun staffOnboardings(
        accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery,
    ): AuthResult<AccountPage<StaffOnboarding>> {
        if (!context.canReadStaffOnboarding) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || !query.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val search = query.search.trim().takeIf(String::isNotEmpty)
        return request(200, { body: AccountPageResponse<StaffOnboardingBody>? ->
            body.toAccountPage(StaffOnboardingBody::toStaffOnboarding).also {
                it.validateOnboardings(page, query, { row -> row.summary.id }, { row -> row.summary.status })
            }
        }) { staffOnboardings(accessToken.bearer(), page, search, query.status?.wireName, query.order.wireName) }
    }

    override suspend fun onboardingTasks(
        accessToken: String, context: AuthContext, id: UUID, page: Int, query: OnboardingTaskQuery,
    ): AuthResult<AccountPage<OnboardingTask>> {
        if (!context.canReadStaffOnboarding) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || page < 1 || !query.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val search = query.search.trim().takeIf(String::isNotEmpty)
        return request(200, { body: AccountPageResponse<OnboardingTaskBody>? ->
            body.toAccountPage(OnboardingTaskBody::toTask).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(OnboardingTask::id).size == it.items.size)
            }
        }) { onboardingTasks(accessToken.bearer(), id.toString(), page, search, query.order.wireName) }
    }

    override suspend fun createOnboardingTask(
        accessToken: String, context: AuthContext, id: UUID, task: NewOnboardingTask,
    ): AuthResult<OnboardingTask> {
        if (!context.canReadStaffOnboarding || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || !task.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val body = CreateOnboardingTaskBody(task.title.trim(), task.assignee.toString(), task.required, task.dueDate?.toString())
        return request(201, { response: OnboardingTaskBody? ->
            requireNotNull(response).toTask().also {
                require(it.version == 1 && it.completedAt == null && it.title == body.title &&
                    it.assigneeMembershipId == task.assignee && it.required == task.required && it.dueDate == task.dueDate)
            }
        }) { createOnboardingTask(accessToken.bearer(), id.toString(), body) }
    }

    override suspend fun setOnboardingTaskCompletion(
        accessToken: String, context: AuthContext, id: UUID, task: OnboardingTask, completed: Boolean,
    ): AuthResult<OnboardingTask> {
        if (!task.canChangeCompletion(context)) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || task.id == UUID(0, 0) || task.version < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        val expectedVersion = task.version.toLong() + if (completed != (task.completedAt != null)) 1 else 0
        val body = CompleteOnboardingTaskBody(task.version, completed)
        return request(200, { response: OnboardingTaskBody? ->
            requireNotNull(response).toTask().also {
                require(it.version.toLong() == expectedVersion && (it.completedAt != null) == completed &&
                    it.copy(version = task.version, completedAt = task.completedAt) == task)
            }
        }) { setOnboardingTaskCompletion(accessToken.bearer(), id.toString(), task.id.toString(), body) }
    }

    override suspend fun onboardingTemplates(
        accessToken: String, context: AuthContext, page: Int, search: String, order: OnboardingTemplateOrder,
    ): AuthResult<AccountPage<OnboardingTemplateSummary>> {
        if (!context.canReadOnboardingTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || search.length > 128 || '\u0000' in search) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<OnboardingTemplateSummaryBody>? ->
            body.toAccountPage(OnboardingTemplateSummaryBody::toSummary).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy { item -> item.ref.id }.size == it.items.size)
            }
        }) { onboardingTemplates(accessToken.bearer(), page, search.trim().takeIf(String::isNotEmpty), order.wireName) }
    }

    override suspend fun onboardingTemplate(
        accessToken: String, context: AuthContext, id: UUID, version: Int?,
    ): AuthResult<OnboardingTemplate> {
        if (!context.canReadOnboardingTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || version != null && version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: OnboardingTemplateBody? ->
            requireNotNull(body).toTemplate().also { require(it.ref.id == id && (version == null || it.ref.version == version)) }
        }) { onboardingTemplate(accessToken.bearer(), id.toString(), version) }
    }

    override suspend fun saveOnboardingTemplate(
        accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OnboardingTemplateDraft,
    ): AuthResult<OnboardingTemplate> {
        if (!context.canReadOnboardingTemplates || context.role != UserRole.Admin) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.valid || ref != null && (ref.id == UUID(0, 0) || ref.version <= 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        val normalized = draft.normalized()
        val body = normalized.toBody()
        return request(if (ref == null) 201 else 200, { response: OnboardingTemplateBody? ->
            requireNotNull(response).toTemplate().also {
                require(it.draft == normalized && (ref == null && it.ref.version == 1 ||
                    ref != null && it.ref.id == ref.id && it.ref.version.toLong() == ref.version.toLong() + 1))
            }
        }) {
            if (ref == null) createOnboardingTemplate(accessToken.bearer(), body)
            else updateOnboardingTemplate(accessToken.bearer(), ref.id.toString(), UpdateOnboardingTemplateBody(ref.version, body))
        }
    }

    override suspend fun archiveOnboardingTemplate(
        accessToken: String, context: AuthContext, ref: VersionedTemplateRef,
    ): AuthResult<Unit> {
        if (!context.canReadOnboardingTemplates || context.role != UserRole.Admin) return AuthResult.Failure(AuthIssue.Forbidden)
        if (ref.id == UUID(0, 0) || ref.version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(204, { _: Unit? -> Unit }) { archiveOnboardingTemplate(accessToken.bearer(), ref.id.toString(), ref.version) }
    }

    override suspend fun applyOnboardingTemplate(
        accessToken: String, context: AuthContext, id: UUID, version: Int, ref: VersionedTemplateRef,
    ): AuthResult<Unit> {
        if (!context.canReadStaffOnboarding || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || version <= 0 || ref.id == UUID(0, 0) || ref.version <= 0)
            return AuthResult.Failure(AuthIssue.InvalidInput)
        val body = ApplyOnboardingTemplateBody(ref.id.toString(), ref.version, version)
        return request(201, { response: AppliedOnboardingTemplateBody? ->
            requireNotNull(response).validate(ref, version)
        }) { applyOnboardingTemplate(accessToken.bearer(), id.toString(), body) }
    }

    override suspend fun confirmOnboardingStart(
        accessToken: String, context: AuthContext, source: StaffOnboarding,
    ): AuthResult<StaffOnboarding> {
        if (!context.canReadStaffOnboarding || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (source.summary.id == UUID(0, 0) || source.version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        if (source.summary.status !in setOf(OnboardingStatus.Planned, OnboardingStatus.Ready))
            return AuthResult.Failure(AuthIssue.InvalidVacancyTransition)
        return request(200, { response: StaffOnboardingBody? ->
            requireNotNull(response).toStaffOnboarding().also {
                val started = requireNotNull(it.summary.startedAt)
                require(started >= source.summary.createdAt && it.offerId == source.offerId &&
                    it.summary == source.summary.copy(status = OnboardingStatus.Started, startedAt = started) &&
                    it.version.toLong() == source.version.toLong() + 1 && it.noShow == null)
            }
        }) { confirmOnboardingStart(accessToken.bearer(), source.summary.id.toString(), ConfirmOnboardingStartBody(source.version)) }
    }

    override suspend fun recordOnboardingNoShow(
        accessToken: String, context: AuthContext, source: StaffOnboarding, reason: String,
    ): AuthResult<StaffOnboarding> {
        if (!context.canReadStaffOnboarding || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (source.summary.id == UUID(0, 0) || source.version <= 0 || !validOnboardingNoShowReason(reason))
            return AuthResult.Failure(AuthIssue.InvalidInput)
        if (!source.summary.status.canEditChecklist) return AuthResult.Failure(AuthIssue.InvalidVacancyTransition)
        val body = OnboardingNoShowBody(source.version, reason.trim())
        return request(200, { response: StaffOnboardingBody? ->
            requireNotNull(response).toStaffOnboarding().also {
                require(it.summary == source.summary.copy(status = OnboardingStatus.NoShow) &&
                    it.offerId == source.offerId && it.version.toLong() == source.version.toLong() + 1 &&
                    it.noShow?.reason == body.reason)
            }
        }) { recordOnboardingNoShow(accessToken.bearer(), source.summary.id.toString(), body) }
    }

    override suspend fun updateOnboarding(
        accessToken: String, context: AuthContext, source: StaffOnboarding, changes: OnboardingDetailsChanges,
    ): AuthResult<StaffOnboarding> {
        if (!context.canReadStaffOnboarding || context.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!source.summary.status.canEditChecklist) return AuthResult.Failure(AuthIssue.InvalidVacancyTransition)
        if (source.summary.id == UUID(0, 0) || source.version <= 0 || !changes.valid)
            return AuthResult.Failure(AuthIssue.InvalidInput)
        val contacts = changes.contacts?.map { it.normalized() }
        val expected = source.summary.copy(startDate = changes.startDate ?: source.summary.startDate,
            contacts = contacts ?: source.summary.contacts)
        val expectedVersion = source.version.toLong() + if (expected == source.summary) 0 else 1
        val body = UpdateOnboardingBody(source.version, changes.startDate?.toString(),
            contacts?.map { OnboardingContactBody(it.name, it.email, it.phone) })
        return request(200, { response: StaffOnboardingBody? ->
            requireNotNull(response).toStaffOnboarding().also {
                require(it.summary == expected && it.offerId == source.offerId && it.version.toLong() == expectedVersion)
            }
        }) { updateOnboarding(accessToken.bearer(), source.summary.id.toString(), body) }
    }

    override suspend fun staffOnboarding(accessToken: String, context: AuthContext, id: UUID): AuthResult<StaffOnboarding> {
        if (!context.canReadStaffOnboarding) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: StaffOnboardingBody? ->
            requireNotNull(body).toStaffOnboarding().also { require(it.summary.id == id) }
        }) { staffOnboarding(accessToken.bearer(), id.toString()) }
    }

    override suspend fun communicationTimeline(
        accessToken: String, context: AuthContext, application: UUID, page: Int, order: CommunicationOrder,
    ): AuthResult<AccountPage<CommunicationEvent>> {
        if (!context.canReadCommunicationTimeline) return AuthResult.Failure(AuthIssue.Forbidden)
        if (application == UUID(0, 0) || page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<CommunicationEventBody>? ->
            body.toAccountPage { it.toEvent(context.role) }.also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy { event -> Triple(event.kind, event.resourceId, event.version) }.size == it.items.size)
            }
        }) { communicationTimeline(accessToken.bearer(), application.toString(), page, order.wireName) }
    }

    override suspend fun messageFollowUp(
        accessToken: String, context: AuthContext, message: MessageRef,
    ): AuthResult<MessageFollowUp?> {
        if (!context.canReadRecruiterMessages) return AuthResult.Failure(AuthIssue.Forbidden)
        if (message.messageId == UUID(0, 0) || message.applicationId == UUID(0, 0))
            return AuthResult.Failure(AuthIssue.InvalidInput)
        val result = request(200, { body: MessageFollowUpBody? -> requireNotNull(body).toFollowUp(message) }) {
            messageFollowUp(accessToken.bearer(), message.messageId.toString())
        }
        return if (result is AuthResult.Failure && result.issue == AuthIssue.NotFound) AuthResult.Success(null) else result
    }

    override suspend fun saveMessageFollowUp(
        accessToken: String, context: AuthContext, message: MessageRef, change: FollowUpChange,
    ): AuthResult<MessageFollowUp> {
        if (!context.canReadRecruiterMessages) return AuthResult.Failure(AuthIssue.Forbidden)
        val current = change.current
        if (message.messageId == UUID(0, 0) || message.applicationId == UUID(0, 0) ||
            (current == null && change.complete) || (current != null && (current.messageId != message.messageId ||
                current.applicationId != message.applicationId || current.completedAt != null || current.version <= 0))
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        val dueAt = change.dueAt?.truncatedTo(java.time.temporal.ChronoUnit.MICROS)
        val body = SaveMessageFollowUpBody(dueAt?.toString(), current?.version, change.complete)
        return request(if (current == null) 201 else 200, { response: MessageFollowUpBody? ->
            requireNotNull(response).toFollowUp(message).also {
                require(it.version.toLong() == (current?.version ?: 0).toLong() + 1 &&
                    it.dueAt == (dueAt ?: current?.dueAt) && (it.completedAt != null) == change.complete)
            }
        }, failureOverride = { if (it == 409) AuthIssue.FollowUpChanged else null }) {
            saveMessageFollowUp(accessToken.bearer(), message.messageId.toString(), body)
        }
    }

    override suspend fun messageDelivery(accessToken: String, context: AuthContext, id: UUID): AuthResult<MessageDelivery> {
        if (!context.canReadCandidateMessages && !context.canReadRecruiterMessages) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: ApplicationMessageDeliveryBody? ->
            requireNotNull(body).toDelivery(context.canReadRecruiterMessages).also { require(it.messageId == id) }
        }) { messageDelivery(accessToken.bearer(), id.toString()) }
    }

    override suspend fun messageTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: MessageTemplateOrder): AuthResult<AccountPage<MessageTemplateSummary>> {
        if (!context.canReadMessageTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || search.length > 128 || '\u0000' in search) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<MessageTemplateSummaryBody>? ->
            body.toAccountPage(MessageTemplateSummaryBody::toSummary).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy { item -> item.ref.id }.size == it.items.size)
            }
        }) { messageTemplates(accessToken.bearer(), page, search.trim().takeIf(String::isNotEmpty), order.wireName) }
    }

    override suspend fun messageTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<MessageTemplate> {
        if (!context.canReadMessageTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || version != null && version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: MessageTemplateBody? ->
            requireNotNull(body).toTemplate().also { require(it.ref.id == id && (version == null || it.ref.version == version)) }
        }) { messageTemplate(accessToken.bearer(), id.toString(), version) }
    }

    override suspend fun saveMessageTemplate(
        accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: MessageTemplateDraft,
    ): AuthResult<MessageTemplate> {
        if (context.role != UserRole.Admin || !context.canReadMessageTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.valid || ref != null && (ref.id == UUID(0, 0) || ref.version !in 1 until Int.MAX_VALUE)) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        val normalized = draft.normalized()
        val body = normalized.toMessageBody()
        return request(if (ref == null) 201 else 200, { response: MessageTemplateBody? ->
            requireNotNull(response).toTemplate().also {
                require((ref == null || it.ref.id == ref.id) && it.ref.version == (ref?.version ?: 0) + 1 && it.draft == normalized)
            }
        }) {
            if (ref == null) createMessageTemplate(accessToken.bearer(), body)
            else updateMessageTemplate(accessToken.bearer(), ref.id.toString(), UpdateMessageTemplateBody(ref.version, body))
        }
    }

    override suspend fun archiveMessageTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit> {
        if (context.role != UserRole.Admin || !context.canReadMessageTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (ref.id == UUID(0, 0) || ref.version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(204, { _: Unit? -> Unit }) { archiveMessageTemplate(accessToken.bearer(), ref.id.toString(), ref.version) }
    }

    override suspend fun offerTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: OfferTemplateOrder): AuthResult<AccountPage<OfferTemplateSummary>> {
        if (!context.canReadOfferTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || search.length > 128 || '\u0000' in search) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<OfferTemplateSummaryBody>? ->
            body.toAccountPage(OfferTemplateSummaryBody::toSummary).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy { item -> item.ref.id }.size == it.items.size)
            }
        }) { offerTemplates(accessToken.bearer(), page, search.trim().takeIf(String::isNotEmpty), order.wireName) }
    }

    override suspend fun offerTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<OfferTemplate> {
        if (!context.canReadOfferTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || version != null && version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: OfferTemplateBody? ->
            requireNotNull(body).toTemplate().also { require(it.ref.id == id && (version == null || it.ref.version == version)) }
        }) { offerTemplate(accessToken.bearer(), id.toString(), version) }
    }

    override suspend fun saveOfferTemplate(
        accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OfferTemplateDraft,
    ): AuthResult<OfferTemplate> {
        if (context.role != UserRole.Admin || !context.canReadOfferTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.valid || ref != null && (ref.id == UUID(0, 0) || ref.version !in 1 until Int.MAX_VALUE)) {
            return AuthResult.Failure(AuthIssue.InvalidInput)
        }
        val normalized = draft.normalized()
        val body = normalized.toOfferBody()
        return request(if (ref == null) 201 else 200, { response: OfferTemplateBody? ->
            requireNotNull(response).toTemplate().also {
                require((ref == null || it.ref.id == ref.id) && it.ref.version == (ref?.version ?: 0) + 1 && it.draft == normalized)
            }
        }) {
            if (ref == null) createOfferTemplate(accessToken.bearer(), body)
            else updateOfferTemplate(accessToken.bearer(), ref.id.toString(), UpdateOfferTemplateBody(ref.version, body))
        }
    }

    override suspend fun archiveOfferTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit> {
        if (context.role != UserRole.Admin || !context.canReadOfferTemplates) return AuthResult.Failure(AuthIssue.Forbidden)
        if (ref.id == UUID(0, 0) || ref.version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(204, { _: Unit? -> Unit }) { archiveOfferTemplate(accessToken.bearer(), ref.id.toString(), ref.version) }
    }

    override suspend fun assessmentTemplates(accessToken: String, context: AuthContext, page: Int, query: AssessmentTemplateQuery): AuthResult<AccountPage<AssessmentTemplateSummary>> {
        if (!context.canReadAssessmentTemplates()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (page < 1 || query.search.length > 128 || '\u0000' in query.search) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AccountPageResponse<AssessmentTemplateSummaryBody>? ->
            body.toAccountPage(AssessmentTemplateSummaryBody::toSummary).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy { item -> item.ref.id }.size == it.items.size &&
                    (query.type == null || it.items.all { item -> item.type == query.type }))
            }
        }) {
            assessmentTemplates(accessToken.bearer(), page, query.search.trim().takeIf(String::isNotEmpty), query.order.wireName, query.type?.wireName)
        }
    }

    override suspend fun assessmentTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<AssessmentTemplate> {
        if (!context.canReadAssessmentTemplates()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || version != null && version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: AssessmentTemplateBody? ->
            requireNotNull(body).toTemplate().also { require(it.ref.id == id && (version == null || it.ref.version == version)) }
        }) { assessmentTemplate(accessToken.bearer(), id.toString(), version) }
    }

    override suspend fun saveAssessmentTemplate(
        accessToken: String, context: AuthContext, ref: AssessmentTemplateRef?, draft: AssessmentTemplateDraft,
    ): AuthResult<AssessmentTemplate> {
        if (context.role != UserRole.Admin || !context.canReadAssessmentTemplates()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.valid || ref != null && (ref.id == UUID(0, 0) || ref.version !in 1 until Int.MAX_VALUE)) {
            return AuthResult.Failure(AuthIssue.InvalidAssessmentTemplate)
        }
        val normalized = draft.normalized()
        val body = normalized.toAssessmentBody()
        return request(if (ref == null) 201 else 200, { response: AssessmentTemplateBody? ->
            requireNotNull(response).toTemplate().also {
                require((ref == null || it.ref.id == ref.id) && it.ref.version == (ref?.version ?: 0) + 1 &&
                    it.draft == normalized)
            }
        }) {
            if (ref == null) createAssessmentTemplate(accessToken.bearer(), body)
            else updateAssessmentTemplate(accessToken.bearer(), ref.id.toString(), UpdateAssessmentTemplateBody(ref.version, body))
        }
    }

    override suspend fun archiveAssessmentTemplate(accessToken: String, context: AuthContext, ref: AssessmentTemplateRef): AuthResult<Unit> {
        if (context.role != UserRole.Admin || !context.canReadAssessmentTemplates()) return AuthResult.Failure(AuthIssue.Forbidden)
        if (ref.id == UUID(0, 0) || ref.version <= 0) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(204, { _: Unit? -> Unit }) { archiveAssessmentTemplate(accessToken.bearer(), ref.id.toString(), ref.version) }
    }

    private fun AuthContext.canReadAssessmentTemplates() = organizationId != null && membershipId != null && role.canReadAssessmentTemplates

    override suspend fun closeEvaluationRound(
        accessToken: String, context: AuthContext, round: EvaluationRound, closure: EvaluationClosure,
    ): AuthResult<EvaluationRound> {
        if (context.role != UserRole.HiringManager || context.membershipId == null) return AuthResult.Failure(AuthIssue.Forbidden)
        if (round.outcome != null || round.interviewId == UUID(0, 0) || round.planVersion == null ||
            round.version !in 1 until Int.MAX_VALUE || !closure.valid) return AuthResult.Failure(AuthIssue.InvalidInput)
        val body = CloseEvaluationRoundBody(round.version, closure.decision.wireName, closure.reason.trim(), closure.overrideReason?.trim())
        return request(200, { response: EvaluationRoundBody? ->
            requireNotNull(response).toRound(round.interviewId, context).also {
                require(it.version == round.version + 1 && it.planVersion == round.planVersion && it.outcome?.decision == closure.decision)
            }
        }) { closeEvaluationRound(accessToken.bearer(), round.interviewId.toString(), body) }.withInterviewConflict()
    }

    override suspend fun evaluationRound(accessToken: String, context: AuthContext, id: UUID): AuthResult<EvaluationRound> {
        if (!context.role.canReadInterviewPlan || context.membershipId == null) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { body: EvaluationRoundBody? -> requireNotNull(body).toRound(id, context) }) {
            evaluationRound(accessToken.bearer(), id.toString())
        }
    }

    override suspend fun saveEvaluation(
        accessToken: String, context: AuthContext, id: UUID, previous: InterviewEvaluation?, draft: EvaluationDraft, revisionReason: String?,
    ): AuthResult<InterviewEvaluation> {
        val membership = context.membershipId
        if (context.role != UserRole.Interviewer || membership == null ||
            previous != null && previous.membershipId != membership) return AuthResult.Failure(AuthIssue.Forbidden)
        val correction = previous?.status == EvaluationStatus.Locked
        val reason = revisionReason?.trim()?.takeIf(String::isNotEmpty)
        if (!draft.valid || id == UUID(0, 0) || previous != null && (previous.interviewId != id ||
                previous.version !in 1 until Int.MAX_VALUE || previous.status == EvaluationStatus.Submitted) ||
            correction != (reason != null) || revisionReason?.isEvaluationReason() == false ||
            correction && (draft.scores.isEmpty() || draft.comment.isNullOrBlank())) {
            return AuthResult.Failure(AuthIssue.InvalidEvaluation)
        }
        val body = draft.toBody()
        return request(if (previous == null) 201 else 200, { response: EvaluationBody? ->
            requireNotNull(response).toEvaluation(id).also {
                val expectedStatus = if (correction) EvaluationStatus.Locked else EvaluationStatus.Draft
                require(it.membershipId == membership && it.status == expectedStatus &&
                    it.version == (previous?.version ?: 0) + 1 && (previous == null || it.id == previous.id))
            }
        }) {
            if (previous == null) createEvaluation(accessToken.bearer(), id.toString(), body)
            else updateEvaluation(accessToken.bearer(), id.toString(), previous.id.toString(), UpdateEvaluationBody(previous.version, body, reason))
        }.withInterviewConflict()
    }

    override suspend fun submitEvaluation(accessToken: String, context: AuthContext, evaluation: InterviewEvaluation): AuthResult<InterviewEvaluation> {
        if (context.role != UserRole.Interviewer || context.membershipId != evaluation.membershipId) {
            return AuthResult.Failure(AuthIssue.Forbidden)
        }
        if (!evaluation.canSubmitOrEdit() || evaluation.draft.comment.isNullOrBlank()) return AuthResult.Failure(AuthIssue.EvaluationIncomplete)
        return request(200, { body: EvaluationBody? ->
            requireNotNull(body).toEvaluation(evaluation.interviewId).also {
                require(it.id == evaluation.id && it.membershipId == evaluation.membershipId &&
                    it.status == EvaluationStatus.Submitted && it.version == evaluation.version + 1)
            }
        }) {
            submitEvaluation(accessToken.bearer(), evaluation.interviewId.toString(), evaluation.id.toString(), InterviewVersionBody(evaluation.version))
        }.withInterviewConflict()
    }

    private fun InterviewEvaluation.canSubmitOrEdit() = status == EvaluationStatus.Draft && version in 1 until Int.MAX_VALUE

    override suspend fun interviewPlan(accessToken: String, role: UserRole, id: UUID): AuthResult<InterviewPlan> {
        if (!role.canReadInterviewPlan) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0)) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { response: InterviewPlanBody? -> requireNotNull(response).toPlan(id, role) }) {
            interviewPlan(accessToken.bearer(), id.toString())
        }
    }

    override suspend fun updateInterviewPlan(accessToken: String, role: UserRole, interview: Interview, draft: InterviewPlanDraft): AuthResult<InterviewPlan> {
        if (role != UserRole.Hr || "editPlan" !in interview.allowedActions) return AuthResult.Failure(AuthIssue.Forbidden)
        if (interview.id == UUID(0, 0) || interview.version !in 1 until Int.MAX_VALUE ||
            !draft.isValid(interview.interviewerMembershipIds)) return AuthResult.Failure(AuthIssue.InvalidInterviewPlan)
        val normalized = draft.normalized()
        val body = UpdateInterviewPlanBody(interview.version, normalized.toBody())
        val result = request(200, { response: InterviewPlanBody? ->
            requireNotNull(response).toPlan(interview.id, role).also {
                require(it.interviewVersion == interview.version + 1 && it.planVersion == it.interviewVersion &&
                    it.draft == normalized)
            }
        }) { updateInterviewPlan(accessToken.bearer(), interview.id.toString(), body) }
        return result.withInterviewConflict()
    }

    override suspend fun changeInterview(accessToken: String, role: UserRole, interview: Interview, change: InterviewChange): AuthResult<Unit> {
        if (!change.action.isAllowed(role, interview)) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!change.isValid(interview, Instant.now())) return AuthResult.Failure(AuthIssue.InvalidInput)
        val id = interview.id.toString()
        val version = interview.version
        val reason = change.reason.trim()
        val bearer = accessToken.bearer()
        val result = request(200, { body: InterviewLifecycleBody? ->
            val receipt = requireNotNull(body)
            require(parseUuid(receipt.id) == interview.id && receipt.status == change.action.outcome.wireName &&
                receipt.version == version + 1 && receipt.startAt?.let(Instant::parse) == (change.startAt ?: interview.startAt) &&
                receipt.endAt?.let(Instant::parse) == (change.endAt ?: interview.endAt))
        }) {
            when (change.action) {
                InterviewAction.Confirm -> confirmInterview(bearer, id, InterviewVersionBody(version))
                InterviewAction.Cancel -> cancelInterview(bearer, id, InterviewReasonBody(version, reason))
                InterviewAction.Reschedule -> rescheduleInterview(bearer, id, RescheduleInterviewBody(
                    version, checkNotNull(change.startAt).toString(), checkNotNull(change.endAt).toString(), reason,
                ))
                InterviewAction.Complete -> completeInterview(bearer, id, InterviewVersionBody(version))
                InterviewAction.NoShow -> markInterviewNoShow(bearer, id, InterviewReasonBody(version, reason))
            }
        }
        return result.withInterviewConflict()
    }

    override suspend fun publishInterviewSlot(accessToken: String, role: UserRole, id: UUID, start: Instant, end: Instant): AuthResult<InterviewSlot> {
        if (role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (id == UUID(0, 0) || start <= Instant.now() || end <= start) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(201, { body: InterviewSlotBody? ->
            requireNotNull(body).toSlot().also { require(it.startAt == start && it.endAt == end) }
        }) { publishInterviewSlot(accessToken.bearer(), id.toString(), PublishInterviewSlotBody(start.toString(), end.toString())) }
    }

    override suspend fun scheduleInterview(accessToken: String, role: UserRole, draft: InterviewSchedule): AuthResult<Interview> {
        if (role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (!draft.isValid(Instant.now())) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(201, { body: InterviewBody? ->
            requireNotNull(body).toInterview(role).also {
                require(it.applicationId == draft.applicationId && it.startAt == draft.startAt && it.endAt == draft.endAt &&
                    it.status == InterviewStatus.Scheduled && it.mode == draft.mode &&
                    it.interviewerMembershipIds.toSet() == draft.interviewerMembershipIds.toSet())
            }
        }) {
            scheduleInterview(accessToken.bearer(), ScheduleInterviewBody(
                draft.applicationId.toString(), draft.startAt?.toString(), draft.endAt?.toString(), draft.mode.wireName,
                draft.location.trim(), draft.interviewerMembershipIds.map(UUID::toString),
            ))
        }
    }

    override suspend fun interview(accessToken: String, role: UserRole, id: UUID): AuthResult<Interview> {
        if (!role.canReadInterviews) return AuthResult.Failure(AuthIssue.Forbidden)
        return request(200, { body: InterviewBody? -> requireNotNull(body).toInterview(role).also { require(it.id == id) } }) {
            interview(accessToken.bearer(), id.toString())
        }
    }

    override suspend fun notifications(accessToken: String, page: Int): AuthResult<AccountPage<AccountNotification>> {
        if (page < 1) return AuthResult.Failure(AuthIssue.InvalidInput)
        return request(200, { response: AccountPageResponse<AccountNotificationBody>? ->
            response.toAccountPage(AccountNotificationBody::toNotification).also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(AccountNotification::id).size == it.items.size)
            }
        }) { notifications(accessToken.bearer(), page) }
    }

    override suspend fun tasks(accessToken: String, role: UserRole, page: Int, overdueOnly: Boolean) =
        request(200, { response: AccountPageResponse<AccountTaskBody>? ->
            response.toAccountPage { it.toTask(role) }.also {
                require(it.page == page && it.items.size <= it.pageSize && it.total >= it.items.size &&
                    it.items.distinctBy(AccountTask::id).size == it.items.size &&
                    (!overdueOnly || it.items.all(AccountTask::overdue)))
            }
        }) { tasks(accessToken.bearer(), page, overdueOnly) }

    override suspend fun memberships(accessToken: String, page: Int) =
        request(200, { response: AccountPageResponse<MembershipResponse>? ->
            response.toAccountPage {
                Membership(parseUuid(it.id), parseUuid(it.organizationId), it.organizationName, parseRole(it.role))
            }
        }) { memberships(accessToken.bearer(), page) }

    override suspend fun organization(accessToken: String, id: UUID) =
        request(200, { response: OrganizationResponse? -> response.toOrganization(id) }) {
            organization(accessToken.bearer(), id.toString())
        }

    override suspend fun departments(accessToken: String, id: UUID, page: Int) =
        request(200, { response: AccountPageResponse<DepartmentResponse>? ->
            response.toAccountPage { it.toDepartment(id) }
        }) { departments(accessToken.bearer(), id.toString(), page) }

    override suspend fun createDepartment(accessToken: String, id: UUID, name: String, parentId: UUID?) =
        request(201, { response: DepartmentResponse? ->
            require(requireNotNull(response).toDepartment(id).parentId == parentId)
        }) { createDepartment(accessToken.bearer(), id.toString(), CreateDepartmentRequest(name, parentId?.toString())) }

    override suspend fun updateDepartment(accessToken: String, id: UUID, departmentId: UUID, name: String, parentId: UUID?, version: Int) =
        request(200, { response: DepartmentResponse? ->
            val department = requireNotNull(response).toDepartment(id)
            require(department.id == departmentId && department.parentId == parentId && department.version >= version)
        }) {
            updateDepartment(accessToken.bearer(), id.toString(), departmentId.toString(), UpdateDepartmentRequest(name, parentId?.toString(), version))
        }

    override suspend fun organizationMembers(accessToken: String, id: UUID, page: Int) =
        request(200, { response: AccountPageResponse<OrganizationMemberResponse>? ->
            response.toAccountPage {
                it.toMember()
            }
        }) { organizationMembers(accessToken.bearer(), id.toString(), page) }

    override suspend fun createMembership(accessToken: String, id: UUID, userId: UUID, role: UserRole, departmentId: UUID?) =
        request(201, { response: OrganizationMemberResponse? ->
            val member = requireNotNull(response).toMember()
            require(member.userId == userId && member.role == role && member.departmentId == departmentId && member.version != null)
        }) { createMembership(accessToken.bearer(), id.toString(), CreateMembershipRequest(userId.toString(), role.wireName, departmentId?.toString())) }

    override suspend fun updateMembership(accessToken: String, id: UUID, memberId: UUID, role: UserRole, departmentId: UUID?, version: Int) =
        request(200, { response: OrganizationMemberResponse? ->
            val member = requireNotNull(response).toMember()
            require(member.id == memberId && member.role == role && member.departmentId == departmentId && member.version != null)
        }) {
            updateMembership(accessToken.bearer(), id.toString(), memberId.toString(), UpdateMembershipRequest(role.wireName, departmentId?.toString(), version))
        }

    override suspend fun revokeMembership(accessToken: String, id: UUID, memberId: UUID) =
        request(204, { _: Unit? -> Unit }) { revokeMembership(accessToken.bearer(), id.toString(), memberId.toString()) }

    override suspend fun renameOrganization(accessToken: String, id: UUID, name: String, version: Int) =
        request(200, { response: OrganizationResponse? -> response.toOrganization(id) }) {
            renameOrganization(accessToken.bearer(), id.toString(), UpdateOrganizationRequest(name, version))
        }

    override suspend fun inviteStaff(accessToken: String, id: UUID, email: String, role: UserRole) =
        request(201, { response: InvitationReceiptResponse? ->
            requireNotNull(response)
            require(parseRole(response.role) == role)
        }) { inviteStaff(accessToken.bearer(), id.toString(), InviteStaffRequest(email, role.wireName)) }

    override suspend fun refresh(refreshToken: String) =
        request(200, { response: AuthResponse? -> response.toSession() }) { refresh(RefreshRequest(refreshToken)) }

    override suspend fun switchContext(accessToken: String, membershipId: UUID?) =
        request(200, { response: AuthResponse? -> response.toSession() }) { switchContext(accessToken.bearer(), SwitchContextRequest(membershipId?.toString())) }

    override suspend fun logout(accessToken: String, all: Boolean) =
        request(204, { _: Unit? -> Unit }) {
            if (all) logoutAll(accessToken.bearer()) else logout(accessToken.bearer())
        }

    override suspend fun sessions(accessToken: String, page: Int) =
        request(200, { response: SessionPageResponse? -> response.toPage() }) { sessions(accessToken.bearer(), page) }

    override suspend fun revoke(accessToken: String, id: UUID) =
        request(204, { _: Unit? -> Unit }) { revoke(accessToken.bearer(), id.toString()) }

    private suspend fun <T, R> request(
        expectedStatus: Int,
        map: (T?) -> R,
        failureOverride: (Int) -> AuthIssue? = { null },
        call: suspend AuthApi.() -> Response<T>,
    ): AuthResult<R> = withContext(io) {
        if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
        if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
        try {
            val response = api.call()
            if (response.code() == expectedStatus) {
                AuthResult.Success(map(response.body()))
            } else {
                val problem = response.errorBody()?.use { body ->
                    try {
                        json.decodeFromString<ProblemResponse>(body.string())
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
                failureOverride(response.code())?.let { AuthResult.Failure(it) } ?: response.toFailure(problem)
            }
        } catch (_: IOException) {
            AuthResult.Failure(AuthIssue.Network)
        } catch (_: IllegalArgumentException) {
            AuthResult.Failure(AuthIssue.Unexpected)
        } catch (_: DateTimeParseException) {
            AuthResult.Failure(AuthIssue.Unexpected)
        }
    }
}

internal fun Response<*>.toFailure(problem: ProblemResponse?): AuthResult.Failure {
    val issue = when (code()) {
        400 -> when (problem?.code) {
            "invalid_mention" -> AuthIssue.InvalidCommentMention
            "registration_failed" -> AuthIssue.RegistrationFailed
            "invalid_participant" -> AuthIssue.InvalidInterviewParticipant
            "invalid_assessment_answers" -> AuthIssue.InvalidAssessmentAnswers
            "invalid_assessment_scores" -> AuthIssue.InvalidAssessmentScores
            "invalid_assessment_template" -> AuthIssue.InvalidAssessmentTemplate
            "invalid_evaluation" -> AuthIssue.InvalidEvaluation
            "invalid_plan" -> AuthIssue.InvalidInterviewPlan
            "invalid_assignee" -> AuthIssue.InvalidStageAssignee
            "rejection_reason_required" -> AuthIssue.RejectionReasonRequired
            "invalid_pipeline" -> AuthIssue.InvalidPipeline
            "invalid_parent_department", "department_cycle" -> AuthIssue.DepartmentHierarchy
            "invalid_hiring_manager" -> AuthIssue.InvalidHiringManager
            "invalid_url" -> AuthIssue.InvalidPublicationUrl
            "invalid_publication" -> AuthIssue.InvalidPublication
            "invalid_recruiter" -> AuthIssue.InvalidRecruiter
            else -> AuthIssue.InvalidInput
        }
        401 -> AuthIssue.Unauthorized
        403 -> if (problem?.code == "context_required") AuthIssue.ContextRequired else AuthIssue.Forbidden
        404 -> AuthIssue.NotFound
        409 -> when (problem?.code) {
            "template_already_applied" -> AuthIssue.OnboardingTemplateAlreadyApplied
            "assessment_exists" -> AuthIssue.AssessmentExists
            "evaluations_missing" -> AuthIssue.EvaluationsMissing
            "evaluation_exists" -> AuthIssue.EvaluationExists
            "evaluation_incomplete" -> AuthIssue.EvaluationIncomplete
            "slot_taken" -> AuthIssue.InterviewSlotTaken
            "slot_exists" -> AuthIssue.InterviewSlotExists
            "schedule_conflict" -> AuthIssue.InterviewScheduleConflict
            "already_shortlisted" -> AuthIssue.AlreadyShortlisted
            "candidate_account_required" -> AuthIssue.MessageCandidateAccountRequired
            "candidate_email_unavailable" -> AuthIssue.MessageCandidateEmailUnavailable
            "invalid_message_direction" -> AuthIssue.MessageDirectionUnavailable
            "offer_exists" -> AuthIssue.OfferExists
            "invalid_transition" -> AuthIssue.InvalidVacancyTransition
            "publication_exists" -> AuthIssue.PublicationExists
            "application_exists" -> AuthIssue.ApplicationExists
            "candidate_exists" -> AuthIssue.RecruitingCandidateExists
            "vacancy_not_open" -> AuthIssue.VacancyNotOpen
            "merge_identity_conflict" -> AuthIssue.MergeIdentityConflict
            "merge_application_conflict" -> AuthIssue.MergeApplicationConflict
            "idempotency_conflict" -> AuthIssue.IdempotencyConflict
            else -> AuthIssue.Conflict
        }
        413 -> AuthIssue.InvalidInput
        429 -> AuthIssue.RateLimited
        503 -> if (problem?.code == "email_unavailable") AuthIssue.MessageEmailUnavailable else AuthIssue.Unavailable
        in 500..599 -> AuthIssue.Unavailable
        else -> AuthIssue.Unexpected
    }
    val fields = problem?.errors.orEmpty().keys.mapNotNull { key ->
        AuthField.entries.firstOrNull { it.name.equals(key.substringAfterLast('.'), ignoreCase = true) ||
            (it == AuthField.Password && key.substringAfterLast('.').equals("newPassword", ignoreCase = true)) }
    }.toSet()
    val retryAfter = headers()["Retry-After"]?.let { value ->
        value.toLongOrNull() ?: try {
            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond() - Instant.now().epochSecond
        } catch (_: DateTimeParseException) {
            null
        }
    }?.coerceAtLeast(0)
    return AuthResult.Failure(issue, fields, retryAfter)
}

private fun AuthResponse?.toSession(): IssuedSession {
    requireNotNull(this)
    require(accessToken.isNotBlank() && refreshToken.isNotBlank() && expiresIn > 0)
    return IssuedSession(accessToken, refreshToken, expiresIn, toAccount(user, context))
}

private fun toAccount(user: AuthUserResponse, context: AuthContextResponse): Account {
    val role = parseRole(context.role)
    val membership = context.membershipId?.let(::parseUuid)
    val organization = context.organizationId?.let(::parseUuid)
    val department = context.departmentId?.let(::parseUuid)
    require(
        if (role == UserRole.Candidate) membership == null && organization == null && department == null
        else membership != null && organization != null,
    )
    return Account(
        AuthUser(parseUuid(user.id), user.displayName),
        AuthContext(organization, membership, role, context.permissions.toSet(), department),
    )
}

private fun DepartmentResponse.toDepartment(expectedOrganization: UUID): Department {
    require(parseUuid(organizationId) == expectedOrganization && version > 0)
    return Department(parseUuid(id), parentId?.let(::parseUuid), name, version)
}

private fun OrganizationMemberResponse.toMember(): OrganizationMember {
    require(version == null || version > 0)
    return OrganizationMember(parseUuid(id), parseUuid(userId), displayName, parseRole(role), departmentId?.let(::parseUuid), version)
}

private fun AccountProfileResponse?.toProfile(): AccountProfile {
    requireNotNull(this)
    val account = toAccount(user, context)
    require(candidateProfile == null || account.context.role == UserRole.Candidate)
    return AccountProfile(account, allowedActions.toSet(), candidateProfile?.let { CandidateDetails(it.phone, it.resumeTitle) })
}

private fun PreferencesResponse?.toPreferences(): AccountPreferences {
    requireNotNull(this)
    require(locale in setOf("ru", "kk", "en") && timeZone.isNotBlank())
    return AccountPreferences(locale, timeZone, pushEnabled, emailEnabled)
}

private fun parseRole(value: String) = requireNotNull(UserRole.entries.firstOrNull { it.wireName == value })

private fun AccountTaskBody.toTask(role: UserRole): AccountTask {
    val taskKind = AccountTaskKind.entries.firstOrNull { it.wireName == kind }
    require(id.isNotBlank() && kind.isNotBlank() && entityType.isNotBlank() &&
        (taskKind == null || (taskKind.role == role && taskKind.entityType == entityType)))
    val entity = entityId?.let(::parseUuid)
    val deadline = dueAt?.let(Instant::parse)
    require(entity != UUID(0, 0) && (!overdue || deadline != null))
    val message = messageId?.let(::parseUuid)
    require(message != UUID(0, 0))
    if (taskKind == AccountTaskKind.FollowUpMessage) require(entity != null && message != null && deadline != null)
    return AccountTask(id, taskKind, entity, deadline, Instant.parse(updatedAt), overdue, message)
}

private fun <T> AccountPage<T>.validateOnboardings(
    requestedPage: Int, query: OnboardingQuery, id: (T) -> UUID,
    status: (T) -> OnboardingStatus,
) {
    require(page == requestedPage && items.size <= pageSize && total >= items.size &&
        items.distinctBy(id).size == items.size && (query.status == null || items.all { status(it) == query.status }))
}

private fun <T, R> AccountPageResponse<T>?.toAccountPage(map: (T) -> R): AccountPage<R> {
    requireNotNull(this)
    require(page >= 1 && pageSize in 1..100 && total >= 0)
    return AccountPage(items.map(map), page, pageSize, total)
}

private fun OrganizationResponse?.toOrganization(expectedId: UUID): Organization {
    requireNotNull(this)
    require(parseUuid(id) == expectedId)
    return Organization(expectedId, name, version)
}

private fun SessionPageResponse?.toPage(): SessionPage {
    requireNotNull(this)
    require(page >= 1 && pageSize in 1..100 && total >= 0)
    return SessionPage(
        items.map {
            SessionSummary(parseUuid(it.id), it.membershipId?.let(::parseUuid), Instant.parse(it.createdAt), Instant.parse(it.expiresAt), it.current)
        },
        page, pageSize, total,
    )
}

private fun <T> AuthResult<T>.withInterviewConflict(): AuthResult<T> {
    val failure = this as? AuthResult.Failure ?: return this
    return when (failure.issue) {
        AuthIssue.Conflict -> failure.copy(issue = AuthIssue.InterviewVersionConflict)
        AuthIssue.InvalidVacancyTransition -> failure.copy(issue = AuthIssue.InterviewActionUnavailable)
        else -> failure
    }
}

private fun <T> AuthResult<T>.withAssessmentConflict(): AuthResult<T> {
    val failure = this as? AuthResult.Failure ?: return this
    return when (failure.issue) {
        AuthIssue.Conflict -> failure.copy(issue = AuthIssue.AssessmentVersionConflict)
        AuthIssue.InvalidVacancyTransition -> failure.copy(issue = AuthIssue.AssessmentActionUnavailable)
        else -> failure
    }
}

private fun String.bearer() = "Bearer $this"
