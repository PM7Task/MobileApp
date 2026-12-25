package com.example.mobileapp.feature.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mobileapp.feature.applications.ApplicationAttempts
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.core.security.SessionState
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
import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.domain.SessionPage
import com.example.mobileapp.domain.SessionSummary
import com.example.mobileapp.domain.UserRole
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AuthUiState(
    val values: Map<AuthField, String> = emptyMap(),
    val errors: Map<AuthField, FieldError> = emptyMap(),
    val failure: AuthResult.Failure? = null,
    val busy: Boolean = false,
    val completed: Boolean = false,
    val contextRequired: Boolean = false,
    val logoutUnconfirmed: Boolean = false,
    val sessions: SessionPage? = null,
) {
    fun value(field: AuthField) = values[field].orEmpty()

    override fun toString() = "AuthUiState(busy=$busy)"
}

internal suspend fun ApplicationAttempts.bookInterview(
    manager: SessionManager,
    expected: Account,
    id: UUID,
    slot: InterviewSlot,
) = submit("interview.${expected.user.id}.$id.${slot.id}") { key ->
    manager.bookInterview(expected, id, slot, key)
}

@HiltViewModel
internal class AuthViewModel @Inject constructor(
    private val manager: SessionManager,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val bookingAttempts = ApplicationAttempts(savedState)
    val session = manager.state
    private val mutableUi = MutableStateFlow(AuthUiState())
    val ui = mutableUi.asStateFlow()

    init {
        viewModelScope.launch { manager.restore() }
        viewModelScope.launch {
            session.collectLatest { state ->
                if (state is SessionState.Active) {
                    delay(manager.millisUntilRefresh(state.refreshAt))
                    manager.refreshIfDue()
                } else {
                    mutableUi.update { it.copy(sessions = null) }
                }
            }
        }
    }

    fun edit(field: AuthField, value: String) {
        mutableUi.update {
            it.copy(
                values = it.values + (field to value),
                errors = it.errors - field,
                failure = null,
                logoutUnconfirmed = false,
            )
        }
    }

    fun resetForm() {
        mutableUi.update { it.copy(values = emptyMap(), errors = emptyMap(), failure = null, contextRequired = false, completed = false) }
    }

    fun submit(register: Boolean) {
        val form = ui.value
        val email = form.value(AuthField.Email)
        val password = form.value(AuthField.Password)
        val name = form.value(AuthField.DisplayName).takeIf { register }
        val membership = form.value(AuthField.MembershipId).takeUnless { register }
        val errors = validateAuth(email, password, name, membership)
        if (errors.isNotEmpty()) {
            mutableUi.update { it.copy(errors = errors, failure = null) }
            return
        }
        action {
            val result = if (name != null) manager.register(email.trim(), password, name.trim())
            else manager.login(email.trim(), password, membership?.let(::membershipUuid))
            if (result is AuthResult.Success) resetForm()
            result
        }
    }

    fun submitRecovery(flow: AccountFlow) {
        val form = ui.value
        val errors = validateRecovery(flow, form)
        if (errors.isNotEmpty()) {
            mutableUi.update { it.copy(errors = errors, failure = null) }
            return
        }
        action {
            val token = form.value(AuthField.Token).trim()
            val password = form.value(AuthField.Password)
            val result = when (flow) {
                AccountFlow.Invitation -> manager.acceptInvitation(token, password, form.value(AuthField.DisplayName).trim())
                AccountFlow.RequestReset -> manager.requestPasswordReset(form.value(AuthField.Email).trim())
                AccountFlow.Reset -> manager.resetPassword(token, password)
            }
            if (result is AuthResult.Success) {
                resetForm()
                mutableUi.update { it.copy(completed = flow != AccountFlow.Invitation) }
            }
            result
        }
    }

    fun retrySession() = action {
        val result = manager.retrySession()
        if (manager.state.value is SessionState.SignedOut) AuthResult.Success(Unit) else result
    }

    fun switchContext(membership: UUID?) = action {
        val result = manager.switchContext(membership)
        if (result is AuthResult.Success) mutableUi.update { it.copy(sessions = null) }
        result
    }

    suspend fun profile() = manager.profile()

    suspend fun updateProfile(displayName: String) = manager.updateProfile(displayName)

    suspend fun updateCandidateDetails(details: CandidateDetails) = manager.updateCandidateDetails(details)

    suspend fun preferences() = manager.preferences()

    suspend fun updatePreferences(change: PreferencesUpdate) = manager.updatePreferences(change)

    suspend fun consents(page: Int) = manager.consents(page)

    suspend fun revokeConsent(id: UUID) = manager.revokeConsent(id)

    suspend fun interviews(expected: Account, page: Int, window: InterviewWindow) = manager.interviews(expected, page, window)

    suspend fun interviewSlots(expected: Account, id: UUID, page: Int) = manager.interviewSlots(expected, id, page)

    suspend fun bookInterview(expected: Account, id: UUID, slot: InterviewSlot) =
        bookingAttempts.bookInterview(manager, expected, id, slot)

    suspend fun candidateComparison(expected: Account, vacancyId: UUID, template: AssessmentTemplateRef, page: Int, query: CandidateComparisonQuery) =
        manager.candidateComparison(expected, vacancyId, template, page, query)

    suspend fun assessments(expected: Account, page: Int, applicationId: UUID?, status: AssessmentStatus?) =
        manager.assessments(expected, page, applicationId, status)

    suspend fun assessment(expected: Account, id: UUID) =
        manager.assessment(expected, id)

    suspend fun assignAssessment(expected: Account, assignment: AssessmentAssignment) =
        manager.assignAssessment(expected, assignment)

    suspend fun submitAssessment(expected: Account, detail: AssessmentDetails, answers: List<AssessmentAnswer>) =
        manager.submitAssessment(expected, detail, answers)

    suspend fun reviewAssessment(expected: Account, detail: AssessmentDetails, review: AssessmentReviewDraft) =
        manager.reviewAssessment(expected, detail, review)

    suspend fun cancelAssessment(expected: Account, assessment: AssessmentSummary, reason: String) =
        manager.cancelAssessment(expected, assessment, reason)

    suspend fun changeOfferApproval(expected: Account, source: StaffOffer, action: OfferApprovalAction, reason: String?) =
        manager.changeOfferApproval(expected, source, action, reason)

    suspend fun resumeDocuments(expected: Account, page: Int) =
        manager.resumeDocuments(expected, page)

    suspend fun onboardingDocuments(expected: Account, onboarding: UUID, page: Int) =
        manager.onboardingDocuments(expected, onboarding, page)

    suspend fun resumeDocument(expected: Account, id: UUID, onboarding: UUID? = null) =
        manager.resumeDocument(expected, id, onboarding)

    suspend fun deleteResume(expected: Account, id: UUID) =
        manager.deleteResume(expected, id)

    suspend fun downloadResume(expected: Account, document: ResumeDocument) =
        manager.downloadResume(expected, document)

    suspend fun uploadResume(expected: Account, file: ResumeUpload, onProgress: (Int) -> Unit, onboarding: UUID? = null) =
        manager.uploadResume(expected, file, onboarding, onProgress)

    suspend fun sendOffer(expected: Account, source: StaffOffer) =
        manager.sendOffer(expected, source)

    suspend fun respondToOffer(expected: Account, source: CandidateOffer, input: OfferResponseInput, key: UUID) =
        manager.respondToOffer(expected, source, input, key)

    suspend fun candidateOffers(expected: Account, page: Int, application: UUID?, query: CandidateOfferQuery = CandidateOfferQuery()) =
        manager.candidateOffers(expected, page, application, query)

    suspend fun candidateOffer(expected: Account, id: UUID) =
        manager.candidateOffer(expected, id)

    suspend fun staffOffers(expected: Account, application: UUID, page: Int) =
        manager.staffOffers(expected, application, page)

    suspend fun staffOffer(expected: Account, application: UUID, id: UUID) =
        manager.staffOffer(expected, application, id)

    suspend fun offerRevisions(expected: Account, id: UUID, page: Int) =
        manager.offerRevisions(expected, id, page)

    suspend fun createStaffOffer(expected: Account, command: CreateStaffOffer, key: UUID) =
        manager.createStaffOffer(expected, command, key)

    suspend fun updateStaffOffer(expected: Account, source: StaffOffer, changes: OfferChanges) =
        manager.updateStaffOffer(expected, source, changes)

    suspend fun applicationComments(expected: Account, application: UUID, page: Int, query: MessageQuery) =
        manager.applicationComments(expected, application, page, query)

    suspend fun createApplicationComment(expected: Account, application: UUID, draft: CommentDraft) =
        manager.createApplicationComment(expected, application, draft)

    suspend fun applicationMessages(expected: Account, application: UUID?, page: Int, query: MessageQuery) =
        manager.applicationMessages(expected, application, page, query)

    suspend fun sendApplicationMessage(expected: Account, application: UUID, draft: MessageDraft) =
        manager.sendApplicationMessage(expected, application, draft)

    suspend fun replyToMessage(expected: Account, source: ApplicationMessage, body: String) =
        manager.replyToMessage(expected, source, body)

    suspend fun hiringOverview(expected: Account, filter: HiringAnalyticsFilter) =
        manager.hiringOverview(expected, filter)

    suspend fun hiringFunnel(expected: Account, filter: HiringAnalyticsFilter) =
        manager.hiringFunnel(expected, filter)

    suspend fun candidateOnboardings(expected: Account, page: Int, query: OnboardingQuery) =
        manager.candidateOnboardings(expected, page, query)

    suspend fun staffOnboardings(expected: Account, page: Int, query: OnboardingQuery) =
        manager.staffOnboardings(expected, page, query)

    suspend fun onboardingTasks(expected: Account, id: UUID, page: Int, query: OnboardingTaskQuery) =
        manager.onboardingTasks(expected, id, page, query)

    suspend fun createOnboardingTask(expected: Account, id: UUID, task: NewOnboardingTask) =
        manager.createOnboardingTask(expected, id, task)

    suspend fun setOnboardingTaskCompletion(expected: Account, id: UUID, task: OnboardingTask, completed: Boolean) =
        manager.setOnboardingTaskCompletion(expected, id, task, completed)

    suspend fun onboardingTemplates(expected: Account, page: Int, search: String, order: OnboardingTemplateOrder) =
        manager.onboardingTemplates(expected, page, search, order)

    suspend fun onboardingTemplate(expected: Account, id: UUID, version: Int?) =
        manager.onboardingTemplate(expected, id, version)

    suspend fun saveOnboardingTemplate(expected: Account, ref: VersionedTemplateRef?, draft: OnboardingTemplateDraft) =
        manager.saveOnboardingTemplate(expected, ref, draft)

    suspend fun archiveOnboardingTemplate(expected: Account, ref: VersionedTemplateRef) =
        manager.archiveOnboardingTemplate(expected, ref)

    suspend fun applyOnboardingTemplate(expected: Account, id: UUID, version: Int, ref: VersionedTemplateRef) =
        manager.applyOnboardingTemplate(expected, id, version, ref)

    suspend fun confirmOnboardingStart(expected: Account, source: StaffOnboarding) =
        manager.confirmOnboardingStart(expected, source)

    suspend fun recordOnboardingNoShow(expected: Account, source: StaffOnboarding, reason: String) =
        manager.recordOnboardingNoShow(expected, source, reason)

    suspend fun updateOnboarding(expected: Account, source: StaffOnboarding, changes: OnboardingDetailsChanges) =
        manager.updateOnboarding(expected, source, changes)

    suspend fun staffOnboarding(expected: Account, id: UUID) =
        manager.staffOnboarding(expected, id)

    suspend fun communicationTimeline(expected: Account, application: UUID, page: Int, order: CommunicationOrder) =
        manager.communicationTimeline(expected, application, page, order)

    suspend fun messageFollowUp(expected: Account, message: MessageRef) =
        manager.messageFollowUp(expected, message)

    suspend fun saveMessageFollowUp(expected: Account, message: MessageRef, change: FollowUpChange) =
        manager.saveMessageFollowUp(expected, message, change)

    suspend fun messageDelivery(expected: Account, id: UUID) =
        manager.messageDelivery(expected, id)

    suspend fun messageTemplates(expected: Account, page: Int, search: String, order: MessageTemplateOrder) =
        manager.messageTemplates(expected, page, search, order)

    suspend fun messageTemplate(expected: Account, id: UUID, version: Int?) =
        manager.messageTemplate(expected, id, version)

    suspend fun saveMessageTemplate(expected: Account, ref: VersionedTemplateRef?, draft: MessageTemplateDraft) =
        manager.saveMessageTemplate(expected, ref, draft)

    suspend fun archiveMessageTemplate(expected: Account, ref: VersionedTemplateRef) =
        manager.archiveMessageTemplate(expected, ref)

    suspend fun offerTemplates(expected: Account, page: Int, search: String, order: OfferTemplateOrder) =
        manager.offerTemplates(expected, page, search, order)

    suspend fun offerTemplate(expected: Account, id: UUID, version: Int?) =
        manager.offerTemplate(expected, id, version)

    suspend fun saveOfferTemplate(expected: Account, ref: VersionedTemplateRef?, draft: OfferTemplateDraft) =
        manager.saveOfferTemplate(expected, ref, draft)

    suspend fun archiveOfferTemplate(expected: Account, ref: VersionedTemplateRef) =
        manager.archiveOfferTemplate(expected, ref)

    suspend fun assessmentTemplates(expected: Account, page: Int, query: AssessmentTemplateQuery) =
        manager.assessmentTemplates(expected, page, query)

    suspend fun assessmentTemplate(expected: Account, id: UUID, version: Int?) =
        manager.assessmentTemplate(expected, id, version)

    suspend fun saveAssessmentTemplate(expected: Account, ref: AssessmentTemplateRef?, draft: AssessmentTemplateDraft) =
        manager.saveAssessmentTemplate(expected, ref, draft)

    suspend fun archiveAssessmentTemplate(expected: Account, ref: AssessmentTemplateRef) =
        manager.archiveAssessmentTemplate(expected, ref)

    suspend fun closeEvaluationRound(expected: Account, round: EvaluationRound, closure: EvaluationClosure) =
        manager.closeEvaluationRound(expected, round, closure)

    suspend fun evaluationRound(expected: Account, id: UUID) =
        manager.evaluationRound(expected, id)

    suspend fun saveEvaluation(expected: Account, id: UUID, previous: InterviewEvaluation?, draft: EvaluationDraft, revisionReason: String? = null) =
        manager.saveEvaluation(expected, id, previous, draft, revisionReason)

    suspend fun submitEvaluation(expected: Account, evaluation: InterviewEvaluation) =
        manager.submitEvaluation(expected, evaluation)

    suspend fun interviewPlan(expected: Account, id: UUID) =
        manager.interviewPlan(expected, id)

    suspend fun updateInterviewPlan(expected: Account, interview: Interview, draft: InterviewPlanDraft) =
        manager.updateInterviewPlan(expected, interview, draft)

    suspend fun changeInterview(expected: Account, interview: Interview, change: InterviewChange) =
        manager.changeInterview(expected, interview, change)

    suspend fun publishInterviewSlot(expected: Account, id: UUID, start: Instant, end: Instant) =
        manager.publishInterviewSlot(expected, id, start, end)

    suspend fun scheduleInterview(expected: Account, draft: InterviewSchedule) = manager.scheduleInterview(expected, draft)

    suspend fun interview(expected: Account, id: UUID) = manager.interview(expected, id)

    suspend fun notifications(expected: Account, page: Int) = manager.notifications(expected, page)

    suspend fun tasks(expected: Account, page: Int, overdueOnly: Boolean) = manager.tasks(expected, page, overdueOnly)

    suspend fun memberships(page: Int) = manager.memberships(page)

    suspend fun organization(id: UUID) = manager.organization(id)

    suspend fun departments(id: UUID, page: Int) = manager.departments(id, page)

    suspend fun createDepartment(id: UUID, name: String, parentId: UUID?) =
        manager.createDepartment(id, name, parentId)

    suspend fun updateDepartment(id: UUID, departmentId: UUID, name: String, parentId: UUID?, version: Int) =
        manager.updateDepartment(id, departmentId, name, parentId, version)

    suspend fun organizationMembers(id: UUID, page: Int) = manager.organizationMembers(id, page)

    suspend fun createMembership(id: UUID, userId: UUID, role: UserRole, departmentId: UUID?) =
        manager.createMembership(id, userId, role, departmentId)

    suspend fun updateMembership(id: UUID, memberId: UUID, role: UserRole, departmentId: UUID?, version: Int) =
        manager.updateMembership(id, memberId, role, departmentId, version)

    suspend fun revokeMembership(id: UUID, memberId: UUID) = manager.revokeMembership(id, memberId)

    suspend fun renameOrganization(id: UUID, name: String, version: Int) = manager.renameOrganization(id, name, version)

    suspend fun inviteStaff(id: UUID, email: String, role: UserRole) = manager.inviteStaff(id, email, role)

    fun loadSessions(page: Int = 1) = action {
        when (val result = manager.sessions(page)) {
            is AuthResult.Success -> {
                mutableUi.update { it.copy(sessions = result.value) }
                AuthResult.Success(Unit)
            }
            is AuthResult.Failure -> result
        }
    }

    fun revoke(item: SessionSummary) {
        if (item.current) {
            logout()
            return
        }
        action {
            val page = ui.value.sessions?.page ?: 1
            val revoked = manager.revoke(item.id)
            if (revoked is AuthResult.Failure) return@action revoked
            mutableUi.update { it.copy(sessions = null) }
            when (val result = manager.sessions(page)) {
                is AuthResult.Success -> {
                    mutableUi.update { it.copy(sessions = result.value) }
                    AuthResult.Success(Unit)
                }
                is AuthResult.Failure -> result
            }
        }
    }

    fun logout(all: Boolean = false) = action {
        val hadSession = session.value is SessionState.Active || session.value is SessionState.Locked
        val result = manager.logout(all)
        resetForm()
        mutableUi.update {
            it.copy(
                sessions = null,
                logoutUnconfirmed = hadSession && result is AuthResult.Failure,
            )
        }
        result
    }

    private fun action(block: suspend () -> AuthResult<Unit>) {
        if (ui.value.busy) return
        mutableUi.update { it.copy(busy = true, errors = emptyMap(), failure = null, logoutUnconfirmed = false) }
        viewModelScope.launch {
            try {
                val result = block()
                if (result is AuthResult.Failure) {
                    mutableUi.update {
                        it.copy(
                            failure = result,
                            errors = result.fields.associateWith { FieldError.Server },
                            contextRequired = it.contextRequired || result.issue == AuthIssue.ContextRequired,
                        )
                    }
                }
            } finally {
                mutableUi.update { it.copy(busy = false) }
            }
        }
    }
}
