package com.example.mobileapp.core.security

import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewChange
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.CandidateComparisonQuery
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.CandidateOfferQuery
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.domain.CommunicationOrder
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.OnboardingTemplateOrder
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTaskQuery
import com.example.mobileapp.domain.OnboardingTask
import com.example.mobileapp.domain.NewOnboardingTask
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.FollowUpChange
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateOrder
import com.example.mobileapp.domain.OfferTemplateOrder
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.AssessmentAssignment
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentSummary
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateQuery
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.InterviewWindow
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthRepository
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.IssuedSession
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.delegatableRoles
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal interface SessionTokenStore {
    suspend fun read(): String?
    suspend fun save(token: String)
    suspend fun clear()
}

internal sealed interface SessionState {
    data object Restoring : SessionState
    data class SignedOut(val reason: AuthIssue? = null) : SessionState
    data class Locked(val failure: AuthResult.Failure) : SessionState
    data class Active(val account: Account, val refreshAt: Long) : SessionState
}

internal class SessionManager(
    private val repository: AuthRepository,
    private val storage: SessionTokenStore,
    private val elapsedMillis: () -> Long,
) {
    private class Current(val issued: IssuedSession, val refreshAt: Long, val expiry: Long)

    private val gate = Mutex()
    private var current: Current? = null
    private var pendingLocalClear = false
    private var refreshFailure: AuthResult.Failure? = null
    private var nextRefreshAttempt = 0L
    private val mutableState = MutableStateFlow<SessionState>(SessionState.Restoring)
    val state = mutableState.asStateFlow()

    fun millisUntilRefresh(refreshAt: Long) = (refreshAt - elapsedMillis()).coerceAtLeast(0)

    suspend fun restore() = serialized {
        if (current != null || state.value is SessionState.SignedOut) return@serialized
        restoreFromStorage()
    }

    private suspend fun restoreFromStorage() {
        if (pendingLocalClear) {
            clearLocal(AuthIssue.Storage)
            return
        }
        val pending = refreshFailure
        if (pending != null && elapsedMillis() < nextRefreshAttempt) return
        mutableState.value = SessionState.Restoring
        val token = try {
            storage.read()
        } catch (_: Exception) {
            clearLocal(AuthIssue.Storage)
            return
        }
        if (token == null) {
            mutableState.value = SessionState.SignedOut()
        } else {
            applyRefresh(repository.refresh(token))
        }
    }

    suspend fun retrySession(): AuthResult<Unit> = serialized {
        val active = current
        if (active != null) return@serialized refreshCurrent(active)
        if (state.value is SessionState.SignedOut) return@serialized AuthResult.Failure(AuthIssue.Unauthorized)
        restoreFromStorage()
        when (val state = mutableState.value) {
            is SessionState.Locked -> state.failure
            is SessionState.SignedOut -> state.reason?.let { AuthResult.Failure(it) } ?: AuthResult.Success(Unit)
            else -> AuthResult.Success(Unit)
        }
    }

    suspend fun login(email: String, password: String, membershipId: UUID?) = serialized {
        begin { repository.login(email, password, membershipId) }
    }

    suspend fun register(email: String, password: String, displayName: String) = serialized {
        begin { repository.register(email, password, displayName) }
    }

    suspend fun acceptInvitation(token: String, password: String, displayName: String) = serialized {
        begin { repository.acceptInvitation(token, password, displayName) }
    }

    suspend fun requestPasswordReset(email: String) = whileSignedOut { repository.requestPasswordReset(email) }

    suspend fun resetPassword(token: String, password: String) = whileSignedOut { repository.resetPassword(token, password) }

    private suspend fun whileSignedOut(call: suspend () -> AuthResult<Unit>) = serialized {
        if (state.value is SessionState.SignedOut) call() else AuthResult.Failure(AuthIssue.Forbidden)
    }

    suspend fun refreshIfDue() = serialized {
        val active = current ?: return@serialized AuthResult.Failure(AuthIssue.Unauthorized)
        if (elapsedMillis() < active.refreshAt) return@serialized AuthResult.Success(Unit)
        refreshCurrent(active)
    }

    suspend fun switchContext(membershipId: UUID?) = serialized {
        when (val result = authorized { repository.switchContext(it, membershipId) }) {
            is AuthResult.Success -> install(result.value)
            is AuthResult.Failure -> result
        }
    }

    suspend fun profile() = accountProfile { repository.profile(it) }

    suspend fun updateProfile(displayName: String) = accountProfile { repository.updateProfile(it, displayName) }

    suspend fun updateCandidateDetails(details: CandidateDetails) = accountProfile { token ->
        if (current?.issued?.account?.context?.role == UserRole.Candidate) repository.updateCandidateDetails(token, details)
        else AuthResult.Failure(AuthIssue.Forbidden)
    }

    suspend fun preferences() = serialized { authorized { repository.preferences(it) } }

    suspend fun updatePreferences(change: PreferencesUpdate) = serialized {
        if (change.isEmpty) AuthResult.Failure(AuthIssue.InvalidInput)
        else authorized { repository.updatePreferences(it, change) }
    }

    private suspend fun accountProfile(request: suspend (String) -> AuthResult<AccountProfile>) = serialized {
        authorized { token ->
            when (val result = request(token)) {
                is AuthResult.Failure -> result
                is AuthResult.Success -> {
                    val expected = checkNotNull(current).issued.account
                    val actual = result.value.account
                    val context = expected.context
                    if (actual.user.id == expected.user.id &&
                        actual.context.copy(permissions = context.permissions) == context
                    ) result else AuthResult.Failure(AuthIssue.Unexpected)
                }
            }
        }
    }

    suspend fun consents(page: Int) = serialized { authorized { repository.consents(it, page) } }

    suspend fun revokeConsent(id: UUID) = serialized { authorized { repository.revokeConsent(it, id) } }

    suspend fun interviews(expected: Account, page: Int, window: InterviewWindow) =
        accountContextRequest(expected) { token -> repository.interviews(token, expected.context.role, page, window) }

    suspend fun interviewSlots(expected: Account, id: UUID, page: Int) =
        accountContextRequest(expected) { token -> repository.interviewSlots(token, expected.context.role, id, page) }

    suspend fun bookInterview(expected: Account, id: UUID, slot: InterviewSlot, key: UUID) =
        accountContextRequest(expected) { token -> repository.bookInterview(token, expected.context.role, id, slot, key) }

    suspend fun candidateComparison(expected: Account, vacancyId: UUID, template: AssessmentTemplateRef, page: Int, query: CandidateComparisonQuery) =
        accountContextRequest(expected) { repository.candidateComparison(it, expected.context, vacancyId, template, page, query) }

    suspend fun assessments(expected: Account, page: Int, applicationId: UUID?, status: AssessmentStatus?) =
        accountContextRequest(expected) { repository.assessments(it, expected.context, page, applicationId, status) }

    suspend fun assessment(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.assessment(it, expected.context, id) }

    suspend fun assignAssessment(expected: Account, assignment: AssessmentAssignment) =
        accountContextRequest(expected) { repository.assignAssessment(it, expected.context, assignment) }

    suspend fun submitAssessment(expected: Account, detail: AssessmentDetails, answers: List<AssessmentAnswer>) =
        accountContextRequest(expected) { repository.submitAssessment(it, expected.context, detail, answers) }

    suspend fun reviewAssessment(expected: Account, detail: AssessmentDetails, review: AssessmentReviewDraft) =
        accountContextRequest(expected) { repository.reviewAssessment(it, expected.context, detail, review) }

    suspend fun cancelAssessment(expected: Account, assessment: AssessmentSummary, reason: String) =
        accountContextRequest(expected) { repository.cancelAssessment(it, expected.context, assessment, reason) }

    suspend fun changeOfferApproval(expected: Account, source: StaffOffer, action: OfferApprovalAction, reason: String?) =
        accountContextRequest(expected) { repository.changeOfferApproval(it, expected.context, source, action, reason) }

    suspend fun resumeDocuments(expected: Account, page: Int) =
        accountContextRequest(expected) { repository.resumeDocuments(it, expected.context, page) }

    suspend fun onboardingDocuments(expected: Account, onboarding: UUID, page: Int) =
        accountContextRequest(expected) { repository.onboardingDocuments(it, expected.context, onboarding, page) }

    suspend fun resumeDocument(expected: Account, id: UUID, onboarding: UUID? = null) =
        accountContextRequest(expected) { repository.resumeDocument(it, expected.context, id, onboarding) }

    suspend fun deleteResume(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.deleteResume(it, expected.context, id) }

    suspend fun downloadResume(expected: Account, document: ResumeDocument) =
        accountContextRequest(expected) { repository.downloadResume(it, expected.context, document) }

    suspend fun uploadResume(expected: Account, file: ResumeUpload, onboarding: UUID? = null, onProgress: (Int) -> Unit) =
        accountContextRequest(expected) { repository.uploadResume(it, expected.context, expected.user.id, file, onProgress, onboarding) }

    suspend fun sendOffer(expected: Account, source: StaffOffer) =
        accountContextRequest(expected) { repository.sendOffer(it, expected.context, source) }

    suspend fun respondToOffer(expected: Account, source: CandidateOffer, input: OfferResponseInput, key: UUID) =
        accountContextRequest(expected) { repository.respondToOffer(it, expected.context, source, input, key) }

    suspend fun candidateOffers(expected: Account, page: Int, application: UUID?, query: CandidateOfferQuery = CandidateOfferQuery()) =
        accountContextRequest(expected) { repository.candidateOffers(it, expected.context, page, application, query) }

    suspend fun candidateOffer(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.candidateOffer(it, expected.context, id) }

    suspend fun staffOffers(expected: Account, application: UUID, page: Int) =
        accountContextRequest(expected) { repository.staffOffers(it, expected.context, application, page) }

    suspend fun staffOffer(expected: Account, application: UUID, id: UUID) =
        accountContextRequest(expected) { repository.staffOffer(it, expected.context, application, id) }

    suspend fun offerRevisions(expected: Account, id: UUID, page: Int) =
        accountContextRequest(expected) { repository.offerRevisions(it, expected.context, id, page) }

    suspend fun createStaffOffer(expected: Account, command: CreateStaffOffer, key: UUID) =
        accountContextRequest(expected) { repository.createStaffOffer(it, expected.context, command, key) }

    suspend fun updateStaffOffer(expected: Account, source: StaffOffer, changes: OfferChanges) =
        accountContextRequest(expected) { repository.updateStaffOffer(it, expected.context, source, changes) }

    suspend fun applicationComments(expected: Account, application: UUID, page: Int, query: MessageQuery) =
        accountContextRequest(expected) { repository.applicationComments(it, expected.context, application, page, query) }

    suspend fun createApplicationComment(expected: Account, application: UUID, draft: CommentDraft) =
        accountContextRequest(expected) { repository.createApplicationComment(it, expected.context, application, draft) }

    suspend fun applicationMessages(expected: Account, application: UUID?, page: Int, query: MessageQuery) =
        accountContextRequest(expected) { repository.applicationMessages(it, expected.context, application, page, query) }

    suspend fun sendApplicationMessage(expected: Account, application: UUID, draft: MessageDraft) =
        accountContextRequest(expected) { repository.sendApplicationMessage(it, expected.context, application, draft) }

    suspend fun replyToMessage(expected: Account, source: ApplicationMessage, body: String) =
        accountContextRequest(expected) { repository.replyToMessage(it, expected.context, source, body) }

    suspend fun hiringOverview(expected: Account, filter: HiringAnalyticsFilter) =
        accountContextRequest(expected) { repository.hiringOverview(it, expected.context, filter) }

    suspend fun hiringFunnel(expected: Account, filter: HiringAnalyticsFilter) =
        accountContextRequest(expected) { repository.hiringFunnel(it, expected.context, filter) }

    suspend fun candidateOnboardings(expected: Account, page: Int, query: OnboardingQuery) =
        accountContextRequest(expected) { repository.candidateOnboardings(it, expected.context, page, query) }

    suspend fun staffOnboardings(expected: Account, page: Int, query: OnboardingQuery) =
        accountContextRequest(expected) { repository.staffOnboardings(it, expected.context, page, query) }

    suspend fun onboardingTasks(expected: Account, id: UUID, page: Int, query: OnboardingTaskQuery) =
        accountContextRequest(expected) { repository.onboardingTasks(it, expected.context, id, page, query) }

    suspend fun createOnboardingTask(expected: Account, id: UUID, task: NewOnboardingTask) =
        accountContextRequest(expected) { repository.createOnboardingTask(it, expected.context, id, task) }

    suspend fun setOnboardingTaskCompletion(expected: Account, id: UUID, task: OnboardingTask, completed: Boolean) =
        accountContextRequest(expected) { repository.setOnboardingTaskCompletion(it, expected.context, id, task, completed) }

    suspend fun onboardingTemplates(expected: Account, page: Int, search: String, order: OnboardingTemplateOrder) =
        accountContextRequest(expected) { repository.onboardingTemplates(it, expected.context, page, search, order) }

    suspend fun onboardingTemplate(expected: Account, id: UUID, version: Int?) =
        accountContextRequest(expected) { repository.onboardingTemplate(it, expected.context, id, version) }

    suspend fun saveOnboardingTemplate(expected: Account, ref: VersionedTemplateRef?, draft: OnboardingTemplateDraft) =
        accountContextRequest(expected) { repository.saveOnboardingTemplate(it, expected.context, ref, draft) }

    suspend fun archiveOnboardingTemplate(expected: Account, ref: VersionedTemplateRef) =
        accountContextRequest(expected) { repository.archiveOnboardingTemplate(it, expected.context, ref) }

    suspend fun applyOnboardingTemplate(expected: Account, id: UUID, version: Int, ref: VersionedTemplateRef) =
        accountContextRequest(expected) { repository.applyOnboardingTemplate(it, expected.context, id, version, ref) }

    suspend fun confirmOnboardingStart(expected: Account, source: StaffOnboarding) =
        accountContextRequest(expected) { repository.confirmOnboardingStart(it, expected.context, source) }

    suspend fun recordOnboardingNoShow(expected: Account, source: StaffOnboarding, reason: String) =
        accountContextRequest(expected) { repository.recordOnboardingNoShow(it, expected.context, source, reason) }

    suspend fun updateOnboarding(expected: Account, source: StaffOnboarding, changes: OnboardingDetailsChanges) =
        accountContextRequest(expected) { repository.updateOnboarding(it, expected.context, source, changes) }

    suspend fun staffOnboarding(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.staffOnboarding(it, expected.context, id) }

    suspend fun communicationTimeline(expected: Account, application: UUID, page: Int, order: CommunicationOrder) =
        accountContextRequest(expected) { repository.communicationTimeline(it, expected.context, application, page, order) }

    suspend fun messageFollowUp(expected: Account, message: MessageRef) =
        accountContextRequest(expected) { repository.messageFollowUp(it, expected.context, message) }

    suspend fun saveMessageFollowUp(expected: Account, message: MessageRef, change: FollowUpChange) =
        accountContextRequest(expected) { repository.saveMessageFollowUp(it, expected.context, message, change) }

    suspend fun messageDelivery(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.messageDelivery(it, expected.context, id) }

    suspend fun messageTemplates(expected: Account, page: Int, search: String, order: MessageTemplateOrder) =
        accountContextRequest(expected) { repository.messageTemplates(it, expected.context, page, search, order) }

    suspend fun messageTemplate(expected: Account, id: UUID, version: Int?) =
        accountContextRequest(expected) { repository.messageTemplate(it, expected.context, id, version) }

    suspend fun saveMessageTemplate(expected: Account, ref: VersionedTemplateRef?, draft: MessageTemplateDraft) =
        accountContextRequest(expected) { repository.saveMessageTemplate(it, expected.context, ref, draft) }

    suspend fun archiveMessageTemplate(expected: Account, ref: VersionedTemplateRef) =
        accountContextRequest(expected) { repository.archiveMessageTemplate(it, expected.context, ref) }

    suspend fun offerTemplates(expected: Account, page: Int, search: String, order: OfferTemplateOrder) =
        accountContextRequest(expected) { repository.offerTemplates(it, expected.context, page, search, order) }

    suspend fun offerTemplate(expected: Account, id: UUID, version: Int?) =
        accountContextRequest(expected) { repository.offerTemplate(it, expected.context, id, version) }

    suspend fun saveOfferTemplate(expected: Account, ref: VersionedTemplateRef?, draft: OfferTemplateDraft) =
        accountContextRequest(expected) { repository.saveOfferTemplate(it, expected.context, ref, draft) }

    suspend fun archiveOfferTemplate(expected: Account, ref: VersionedTemplateRef) =
        accountContextRequest(expected) { repository.archiveOfferTemplate(it, expected.context, ref) }

    suspend fun assessmentTemplates(expected: Account, page: Int, query: AssessmentTemplateQuery) =
        accountContextRequest(expected) { repository.assessmentTemplates(it, expected.context, page, query) }

    suspend fun assessmentTemplate(expected: Account, id: UUID, version: Int?) =
        accountContextRequest(expected) { repository.assessmentTemplate(it, expected.context, id, version) }

    suspend fun saveAssessmentTemplate(expected: Account, ref: AssessmentTemplateRef?, draft: AssessmentTemplateDraft) =
        accountContextRequest(expected) { repository.saveAssessmentTemplate(it, expected.context, ref, draft) }

    suspend fun archiveAssessmentTemplate(expected: Account, ref: AssessmentTemplateRef) =
        accountContextRequest(expected) { repository.archiveAssessmentTemplate(it, expected.context, ref) }

    suspend fun closeEvaluationRound(expected: Account, round: EvaluationRound, closure: EvaluationClosure) =
        accountContextRequest(expected) { repository.closeEvaluationRound(it, expected.context, round, closure) }

    suspend fun evaluationRound(expected: Account, id: UUID) =
        accountContextRequest(expected) { repository.evaluationRound(it, expected.context, id) }

    suspend fun saveEvaluation(expected: Account, id: UUID, previous: InterviewEvaluation?, draft: EvaluationDraft, revisionReason: String? = null) =
        accountContextRequest(expected) { repository.saveEvaluation(it, expected.context, id, previous, draft, revisionReason) }

    suspend fun submitEvaluation(expected: Account, evaluation: InterviewEvaluation) =
        accountContextRequest(expected) { repository.submitEvaluation(it, expected.context, evaluation) }

    suspend fun interviewPlan(expected: Account, id: UUID) =
        accountContextRequest(expected) { token -> repository.interviewPlan(token, expected.context.role, id) }

    suspend fun updateInterviewPlan(expected: Account, interview: Interview, draft: InterviewPlanDraft) =
        accountContextRequest(expected) { token -> repository.updateInterviewPlan(token, expected.context.role, interview, draft) }

    suspend fun changeInterview(expected: Account, interview: Interview, change: InterviewChange) =
        accountContextRequest(expected) { token -> repository.changeInterview(token, expected.context.role, interview, change) }

    suspend fun publishInterviewSlot(expected: Account, id: UUID, start: Instant, end: Instant) =
        accountContextRequest(expected) { token -> repository.publishInterviewSlot(token, expected.context.role, id, start, end) }

    suspend fun scheduleInterview(expected: Account, draft: InterviewSchedule) =
        accountContextRequest(expected) { token -> repository.scheduleInterview(token, expected.context.role, draft) }

    suspend fun interview(expected: Account, id: UUID) =
        accountContextRequest(expected) { token -> repository.interview(token, expected.context.role, id) }

    suspend fun notifications(expected: Account, page: Int) =
        accountContextRequest(expected) { token -> repository.notifications(token, page) }

    suspend fun tasks(expected: Account, page: Int, overdueOnly: Boolean) =
        accountContextRequest(expected) { token -> repository.tasks(token, expected.context.role, page, overdueOnly) }

    private suspend fun <T> accountContextRequest(expected: Account, call: suspend (String) -> AuthResult<T>) = serialized {
        fun matches() = current?.issued?.account?.let { active ->
            active.user.id == expected.user.id &&
                active.context.copy(permissions = expected.context.permissions) == expected.context
        } == true

        if (!matches()) return@serialized AuthResult.Failure(AuthIssue.Forbidden)
        authorized { token ->
            if (matches()) call(token)
            else AuthResult.Failure(AuthIssue.Forbidden)
        }
    }

    suspend fun memberships(page: Int) = serialized { authorized { repository.memberships(it, page) } }

    suspend fun organization(id: UUID) = organizationRequest(id) { repository.organization(it, id) }

    suspend fun departments(id: UUID, page: Int) = organizationRequest(id) { repository.departments(it, id, page) }

    suspend fun createDepartment(id: UUID, name: String, parentId: UUID?) =
        adminOrganizationRequest(id) { repository.createDepartment(it, id, name, parentId) }

    suspend fun updateDepartment(id: UUID, departmentId: UUID, name: String, parentId: UUID?, version: Int) =
        adminOrganizationRequest(id) { token ->
            if (parentId == departmentId || version <= 0) AuthResult.Failure(AuthIssue.DepartmentHierarchy)
            else repository.updateDepartment(token, id, departmentId, name, parentId, version)
        }

    suspend fun organizationMembers(id: UUID, page: Int) = organizationRequest(id) { repository.organizationMembers(it, id, page) }

    suspend fun createMembership(id: UUID, userId: UUID, role: UserRole, departmentId: UUID?) =
        adminOrganizationRequest(id) { token ->
            if (role in delegatableRoles) repository.createMembership(token, id, userId, role, departmentId)
            else AuthResult.Failure(AuthIssue.Forbidden)
        }

    suspend fun updateMembership(id: UUID, memberId: UUID, role: UserRole, departmentId: UUID?, version: Int) =
        adminOrganizationRequest(id) { token ->
            if (role in delegatableRoles && version > 0) repository.updateMembership(token, id, memberId, role, departmentId, version)
            else AuthResult.Failure(AuthIssue.Forbidden)
        }

    suspend fun revokeMembership(id: UUID, memberId: UUID) =
        adminOrganizationRequest(id) { repository.revokeMembership(it, id, memberId) }

    private suspend fun adminOrganizationRequest(id: UUID, request: suspend (String) -> AuthResult<Unit>) =
        organizationRequest(id) { token ->
            if (current?.issued?.account?.context?.role == UserRole.Admin) request(token)
            else AuthResult.Failure(AuthIssue.Forbidden)
        }

    suspend fun renameOrganization(id: UUID, name: String, version: Int) =
        organizationRequest(id) { repository.renameOrganization(it, id, name, version) }

    suspend fun inviteStaff(id: UUID, email: String, role: UserRole) =
        organizationRequest(id) { repository.inviteStaff(it, id, email, role) }

    private suspend fun <T> organizationRequest(id: UUID, request: suspend (String) -> AuthResult<T>) = serialized {
        authorized { token ->
            if (current?.issued?.account?.context?.organizationId == id) request(token)
            else AuthResult.Failure(AuthIssue.Forbidden)
        }
    }

    suspend fun <T> staffVacancyRequest(
        expected: StaffVacancyScope,
        role: UserRole,
        call: suspend (String) -> AuthResult<T>,
    ): AuthResult<T> = serialized {
        if (expected.role != role || current?.issued?.account?.let(StaffVacancyScope::from) != expected) {
            return@serialized AuthResult.Failure(AuthIssue.Forbidden)
        }
        authorized { token ->
            val scope = current?.issued?.account?.let(StaffVacancyScope::from)
            if (scope == expected) call(token) else AuthResult.Failure(AuthIssue.Forbidden)
        }
    }

    suspend fun <T> candidateRequest(userId: UUID, call: suspend (String) -> AuthResult<T>): AuthResult<T> = serialized {
        fun matches() = current?.issued?.account?.let {
            it.user.id == userId && it.context.role == UserRole.Candidate &&
                it.context.membershipId == null && it.context.organizationId == null
        } == true

        if (!matches()) return@serialized AuthResult.Failure(AuthIssue.Forbidden)
        authorized { token -> if (matches()) call(token) else AuthResult.Failure(AuthIssue.Forbidden) }
    }

    suspend fun sessions(page: Int) = serialized {
        authorized { repository.sessions(it, page) }
    }

    suspend fun revoke(id: UUID) = serialized {
        authorized { repository.revoke(it, id) }
    }

    suspend fun logout(all: Boolean = false): AuthResult<Unit> = serialized {
        val response = if (current == null) null else authorized { repository.logout(it, all) }
        clearLocal() ?: response ?: AuthResult.Success(Unit)
    }

    private suspend fun begin(call: suspend () -> AuthResult<IssuedSession>): AuthResult<Unit> =
        if (state.value !is SessionState.SignedOut) AuthResult.Failure(AuthIssue.Forbidden)
        else when (val result = call()) {
            is AuthResult.Success -> install(result.value)
            is AuthResult.Failure -> result
        }

    private suspend fun <T> authorized(call: suspend (String) -> AuthResult<T>): AuthResult<T> {
        val active = current ?: return AuthResult.Failure(AuthIssue.Unauthorized)
        if (elapsedMillis() >= active.refreshAt) {
            val result = refreshCurrent(active)
            if (result is AuthResult.Failure && (current == null || elapsedMillis() >= active.expiry)) return result
        }
        val first = checkNotNull(current)
        val result = call(first.issued.accessToken)
        if (result !is AuthResult.Failure || result.issue != AuthIssue.Unauthorized) return result
        mutableState.value = SessionState.Restoring
        val refreshed = refreshCurrent(first)
        if (refreshed is AuthResult.Failure) {
            if (current != null) mutableState.value = SessionState.Locked(refreshed)
            return refreshed
        }
        val retried = call(checkNotNull(current).issued.accessToken)
        if (retried is AuthResult.Failure && retried.issue == AuthIssue.Unauthorized) {
            return clearLocal(AuthIssue.Unauthorized) ?: retried
        }
        return retried
    }

    private suspend fun refreshCurrent(active: Current): AuthResult<Unit> {
        val previousFailure = refreshFailure
        if (previousFailure != null && elapsedMillis() < nextRefreshAttempt) {
            if (elapsedMillis() >= active.expiry) mutableState.value = SessionState.Locked(previousFailure)
            return previousFailure
        }
        if (elapsedMillis() >= active.expiry) mutableState.value = SessionState.Restoring
        return applyRefresh(repository.refresh(active.issued.refreshToken))
    }

    private suspend fun applyRefresh(result: AuthResult<IssuedSession>): AuthResult<Unit> = when (result) {
        is AuthResult.Success -> install(result.value)
        is AuthResult.Failure -> {
            if (result.issue == AuthIssue.Unauthorized) {
                clearLocal(result.issue) ?: result
            } else {
                val now = elapsedMillis()
                refreshFailure = result
                nextRefreshAttempt = now + (result.retryAfterSeconds ?: 2).coerceIn(2, 86_400) * 1_000
                val active = current
                mutableState.value = if (active != null && now < active.expiry && state.value is SessionState.Active) {
                    SessionState.Active(active.issued.account, minOf(active.expiry, nextRefreshAttempt))
                } else {
                    SessionState.Locked(result)
                }
                result
            }
        }
    }

    private suspend fun install(issued: IssuedSession): AuthResult<Unit> {
        val now = elapsedMillis()
        val lifetime = issued.expiresIn * 1_000L
        try {
            storage.save(issued.refreshToken)
        } catch (_: Exception) {
            clearLocal(AuthIssue.Storage)
            repository.logout(issued.accessToken, all = false)
            return AuthResult.Failure(AuthIssue.Storage)
        }
        refreshFailure = null
        val active = Current(issued, now + lifetime - minOf(30_000, lifetime / 10), now + lifetime)
        current = active
        mutableState.value = SessionState.Active(issued.account, active.refreshAt)
        return AuthResult.Success(Unit)
    }

    private suspend fun clearLocal(reason: AuthIssue? = null): AuthResult.Failure? {
        current = null
        refreshFailure = null
        return try {
            storage.clear()
            pendingLocalClear = false
            mutableState.value = SessionState.SignedOut(reason)
            null
        } catch (_: Exception) {
            pendingLocalClear = true
            AuthResult.Failure(AuthIssue.Storage).also { mutableState.value = SessionState.Locked(it) }
        }
    }

    // Keep server-side rotation and the durable local update together, even across ViewModel cancellation.
    private suspend fun <T> serialized(block: suspend () -> T): T =
        gate.withLock { withContext(NonCancellable) { block() } }
}
