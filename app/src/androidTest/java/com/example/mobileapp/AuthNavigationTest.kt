package com.example.mobileapp

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.CandidateDuplicateHint
import com.example.mobileapp.domain.CandidateMergeRequest
import com.example.mobileapp.domain.CandidateMergeReceipt
import com.example.mobileapp.feature.candidates.CandidateMergeScreen
import com.example.mobileapp.domain.DuplicateMatchReason
import com.example.mobileapp.domain.CandidateTag
import com.example.mobileapp.domain.CandidateSegment
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.feature.candidates.CandidateSegmentsScreen
import com.example.mobileapp.feature.candidates.RecruitingCandidateCardScreen
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.domain.RecruitingCandidateEvent
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.domain.RecruitingDirectoryRepository
import com.example.mobileapp.feature.candidates.RECRUITING_DIRECTORY
import com.example.mobileapp.feature.candidates.RecruitingDirectoryViewModel
import com.example.mobileapp.feature.candidates.recruitingDirectoryRoutes
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.ActivityOptionsCompat
import com.example.mobileapp.domain.CandidateImportOutcome
import java.io.File
import com.example.mobileapp.domain.ApplicationEvent
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.CandidateApplication
import com.example.mobileapp.domain.CandidateApplicationRepository
import com.example.mobileapp.feature.applications.CandidateApplicationsViewModel
import com.example.mobileapp.feature.applications.StaffApplicationsViewModel
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.ApplicationTransferRequest
import com.example.mobileapp.domain.BulkTransitionItem
import com.example.mobileapp.domain.BulkTransitionOutcome
import com.example.mobileapp.feature.applications.BulkTransitionScreen
import com.example.mobileapp.feature.applications.PipelineBoardScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToNode
import com.example.mobileapp.domain.ApplicationDecisionRequest
import com.example.mobileapp.domain.StaffApplicationDecision
import com.example.mobileapp.domain.VacancyPipeline
import com.example.mobileapp.feature.pipeline.VacancyPipelineScreen
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PipelineTransition
import com.example.mobileapp.feature.pipeline.PipelineTemplateDetails
import com.example.mobileapp.feature.pipeline.PipelineTemplateEditor
import com.example.mobileapp.domain.StaffApplicationRepository
import com.example.mobileapp.domain.RecruitingCandidate
import com.example.mobileapp.domain.CandidateImportRow
import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.feature.applications.CandidateImportAttempts
import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.core.security.SessionTokenStore
import com.example.mobileapp.data.AppearancePreferences
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.AccountPreferences
import com.example.mobileapp.domain.AccountNotification
import com.example.mobileapp.domain.AccountTask
import com.example.mobileapp.domain.AccountTaskKind
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewAction
import com.example.mobileapp.domain.InterviewChange
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.CandidateComparison
import com.example.mobileapp.domain.CandidateComparisonQuery
import com.example.mobileapp.domain.CandidateComparisonRow
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentOption
import com.example.mobileapp.domain.AssessmentQuestionType
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.AssessmentAssignment
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentSummary
import com.example.mobileapp.domain.AssessmentType
import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentQuestion
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.DocumentScanStatus
import com.example.mobileapp.domain.ResumeFormat
import com.example.mobileapp.feature.documents.ResumeDocumentScreen
import com.example.mobileapp.domain.ResumeDocument
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.CandidateOffer
import com.example.mobileapp.domain.CandidateOfferQuery
import com.example.mobileapp.domain.OfferDecision
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.OfferResponseReceipt
import com.example.mobileapp.domain.CandidateOfferOrder
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferRevision
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.ApplicationComment
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.MessageDelivery
import com.example.mobileapp.domain.MessageFollowUp
import com.example.mobileapp.domain.FollowUpChange
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.CommunicationEvent
import com.example.mobileapp.domain.CommunicationEventKind
import com.example.mobileapp.domain.CommunicationOrder
import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.HiringOverview
import com.example.mobileapp.domain.HiringFunnel
import com.example.mobileapp.feature.analytics.HiringAnalyticsScreen
import com.example.mobileapp.domain.OnboardingContact
import com.example.mobileapp.domain.OnboardingNoShow
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.OnboardingTemplateOrder
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTemplateItem
import com.example.mobileapp.domain.OnboardingTemplate
import com.example.mobileapp.domain.OnboardingTemplateSummary
import com.example.mobileapp.domain.OnboardingTaskQuery
import com.example.mobileapp.domain.OnboardingTask
import com.example.mobileapp.domain.NewOnboardingTask
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.feature.onboarding.StaffOnboardingDetailScreen
import com.example.mobileapp.feature.onboarding.OnboardingTemplateScreen
import com.example.mobileapp.feature.onboarding.OnboardingChecklistScreen
import com.example.mobileapp.domain.MessageDirection
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.feature.messages.ApplicationMessagesScreen
import com.example.mobileapp.feature.messages.MessageFollowUpScreen
import com.example.mobileapp.feature.messages.CommunicationTimelineScreen
import com.example.mobileapp.feature.messages.ApplicationCommentsScreen
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.domain.MessageTemplate
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateOrder
import com.example.mobileapp.domain.MessageTemplateSummary
import com.example.mobileapp.feature.messages.MessageTemplateScreen
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.OfferTemplateOrder
import com.example.mobileapp.domain.OfferTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateQuery
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateSummary
import com.example.mobileapp.domain.EvaluationRound
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.EvaluationDecision
import com.example.mobileapp.domain.EvaluationOutcome
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.InterviewEvaluation
import com.example.mobileapp.domain.InterviewCriterion
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.InterviewWindow
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.domain.PublicVacancyRepository
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyDetails
import com.example.mobileapp.domain.VacancyQuery
import com.example.mobileapp.domain.VacancySummary
import com.example.mobileapp.domain.PublicationChanges
import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.domain.VacancyPublication
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.VacancyDraftFields
import com.example.mobileapp.domain.VacancyTemplate
import com.example.mobileapp.domain.VacancyTemplateDraft
import com.example.mobileapp.domain.VacancyTemplateRef
import com.example.mobileapp.domain.VacancyTemplateOrder
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyRepository
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.StaffVacancySummary
import com.example.mobileapp.domain.VacancyAction
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel
import com.example.mobileapp.feature.vacancies.VacanciesViewModel
import com.example.mobileapp.domain.Department
import com.example.mobileapp.domain.Consent
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.Membership
import com.example.mobileapp.domain.READ_ORGANIZATION
import com.example.mobileapp.domain.READ_PREFERENCES
import com.example.mobileapp.domain.UPDATE_PREFERENCES
import com.example.mobileapp.domain.UPDATE_PROFILE
import com.example.mobileapp.domain.UPDATE_CANDIDATE_DETAILS
import com.example.mobileapp.domain.MANAGE_ORGANIZATION
import com.example.mobileapp.domain.LIST_CONSENTS
import com.example.mobileapp.domain.REVOKE_CONSENT
import com.example.mobileapp.domain.Organization
import com.example.mobileapp.domain.OrganizationMember
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthRepository
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.AuthUser
import com.example.mobileapp.domain.IssuedSession
import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.domain.ServiceStatusRepository
import com.example.mobileapp.domain.SessionPage
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.settings.AppearanceViewModel
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import java.time.Instant
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.feature.offers.OfferDraftScreen
import com.example.mobileapp.feature.offers.StaffOfferDetailScreen
import com.example.mobileapp.feature.offers.CandidateOfferDetailScreen
import com.example.mobileapp.feature.offers.CandidateOffersScreen
import java.time.LocalDate
import com.example.mobileapp.domain.OfferTerms
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthNavigationTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun candidateRegistrationValidatesAndLogoutRemovesTheWorkspace() {
        val backend = FixtureAuth()
        mount(backend)
        text(R.string.workspace_candidate).assertDoesNotExist()
        click(R.string.auth_register)
        text(R.string.auth_register_details).assertIsDisplayed()
        click(R.string.auth_create_account)
        text(R.string.auth_error_email).performScrollTo().assertIsDisplayed()
        assertEquals(0, backend.registrations)
        enter(R.string.auth_name, "Candidate")
        enter(R.string.auth_email, "candidate@example.test")
        enter(R.string.auth_new_password, "Example-password3!")
        click(R.string.auth_create_account)
        text(R.string.workspace_candidate).assertIsDisplayed()
        assertEquals(1, backend.registrations)

        click(R.string.auth_logout)
        text(R.string.auth_confirm_logout).assertIsDisplayed()
        compose.onNode(hasAnyAncestor(isDialog()) and hasClickAction() and hasText(context.getString(R.string.auth_logout))).performClick()
        text(R.string.auth_login).assertIsDisplayed()
        text(R.string.workspace_candidate).assertDoesNotExist()
        text(R.string.auth_switch_context).assertDoesNotExist()
    }

    @Test
    fun contextSwitchRebuildsTheWorkspaceUsingTheServerRole() {
        val backend = FixtureAuth().apply { contextRole = UserRole.HiringManager }
        mount(backend, savedToken = "refresh-synthetic")
        text(R.string.workspace_manager).assertIsDisplayed()
        text(R.string.workspace_candidate).assertDoesNotExist()
        click(R.string.auth_switch_context)
        compose.onNodeWithText("Synthetic organization").assertIsDisplayed()
        backend.nextRole = UserRole.Interviewer
        click(R.string.auth_apply_context)
        text(R.string.workspace_interviewer).assertIsDisplayed()
        text(R.string.workspace_manager).assertDoesNotExist()
        assertEquals(MEMBERSHIP, backend.switchedTo)
    }

    @Test
    fun failedRestoreHidesAllProtectedScreensUntilRetry() {
        val backend = FixtureAuth().apply {
            contextRole = UserRole.Admin
            refreshFailure = AuthResult.Failure(AuthIssue.Network)
        }
        var elapsed = 0L
        mount(backend, savedToken = "refresh-synthetic", clock = { elapsed })
        text(R.string.auth_session_locked).assertIsDisplayed()
        text(R.string.workspace_admin).assertDoesNotExist()
        text(R.string.auth_sessions).assertDoesNotExist()
        compose.runOnIdle {
            backend.refreshFailure = null
            elapsed = 3_000
        }
        click(R.string.auth_retry)
        text(R.string.workspace_admin).assertIsDisplayed()
    }

    @Test
    fun recoveryProvidesRequestAndTokenForms() {
        mount(FixtureAuth())
        click(R.string.auth_invite)
        text(R.string.auth_token).assertIsDisplayed()
        click(R.string.auth_back_login)
        click(R.string.auth_reset)
        text(R.string.auth_email).assertIsDisplayed()
        click(R.string.auth_enter_reset_token)
        text(R.string.auth_token).assertIsDisplayed()
    }

    @Test
    fun staffProfileAndOrganizationRespectServerAllowedActions() {
        val backend = FixtureAuth().apply {
            contextRole = UserRole.Hr
            allowedActions = setOf(READ_ORGANIZATION)
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_profile)
        text(R.string.account_profile).assertIsDisplayed()
        text(R.string.workspace_hr).assertIsDisplayed()
        click(R.string.auth_back_workspace)
        click(R.string.account_organization)
        compose.onNodeWithText("Synthetic organization").assertIsDisplayed()
        text(R.string.organization_departments).assertIsDisplayed()
        text(R.string.organization_rename).assertDoesNotExist()
        text(R.string.organization_send_invite).assertDoesNotExist()
        text(R.string.organization_members).assertDoesNotExist()
    }

    @Test
    fun administratorMustConfirmMembershipRevocation() {
        val backend = FixtureAuth().apply {
            contextRole = UserRole.Admin
            allowedActions = setOf(READ_ORGANIZATION, MANAGE_ORGANIZATION)
            staff = listOf(OrganizationMember(MEMBERSHIP, UUID(0, 44), "Synthetic employee", UserRole.Hr, null, 1))
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_organization)
        click(R.string.organization_members)
        click(R.string.membership_revoke)
        text(R.string.membership_revoke_confirm).assertIsDisplayed()
        assertEquals(null, backend.revokedMembership)
        compose.onNode(
            hasAnyAncestor(isDialog()) and hasClickAction() and hasText(context.getString(R.string.membership_revoke)),
        ).performClick()
        text(R.string.membership_saved).assertIsDisplayed()
        assertEquals(MEMBERSHIP, backend.revokedMembership)
    }

    @Test
    fun accountCanEditNameAndSaveAnIndividualPreference() {
        val backend = FixtureAuth().apply {
            allowedActions = setOf(UPDATE_PROFILE, READ_PREFERENCES, UPDATE_PREFERENCES)
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_profile)
        click(R.string.profile_edit_name)
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.auth_name)))
            .performScrollTo().performTextReplacement("Updated name")
        click(R.string.profile_save)
        text(R.string.profile_saved).assertIsDisplayed()
        compose.onNodeWithText("Updated name").assertIsDisplayed()
        click(R.string.profile_preferences)
        click(R.string.preferences_email)
        click(R.string.profile_save)
        text(R.string.profile_saved).assertIsDisplayed()
        assertEquals(PreferencesUpdate(emailEnabled = true), backend.lastPreferencesUpdate)
    }

    @Test
    fun consentHistoryShowsServerVersionAndConfirmsRevocation() {
        val backend = FixtureAuth().apply {
            allowedActions = setOf(LIST_CONSENTS, REVOKE_CONSENT)
            consentItems = listOf(Consent(MEMBERSHIP, "recruitment", "v1", Instant.EPOCH, null))
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_profile)
        click(R.string.consent_history)
        compose.onNodeWithText(context.getString(R.string.consent_version, "v1")).assertIsDisplayed()
        click(R.string.consent_revoke)
        assertEquals(null, backend.revokedConsent)
        compose.onNode(
            hasAnyAncestor(isDialog()) and hasClickAction() and hasText(context.getString(R.string.consent_revoke)),
        ).performClick()
        compose.waitUntil(10_000) { backend.revokedConsent == MEMBERSHIP }
        text(R.string.consent_revoke).assertDoesNotExist()
    }

    @Test
    fun candidateCanEditAndClearContactDetails() {
        val backend = FixtureAuth().apply {
            allowedActions = setOf(UPDATE_CANDIDATE_DETAILS)
            candidateDetails = CandidateDetails("+77010000000", "Old heading")
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_profile)
        click(R.string.candidate_edit_details)
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.candidate_phone)))
            .performScrollTo().performTextReplacement("")
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.candidate_resume)))
            .performScrollTo().performTextReplacement("New heading")
        click(R.string.profile_save)
        compose.waitUntil(10_000) { backend.candidateDetails == CandidateDetails(null, "New heading") }
        compose.onNodeWithText("New heading").assertIsDisplayed()
        text(R.string.candidate_missing).assertIsDisplayed()
    }

    @Test
    fun administratorCanAddADepartment() {
        val backend = FixtureAuth().apply {
            contextRole = UserRole.Admin
            allowedActions = setOf(READ_ORGANIZATION, MANAGE_ORGANIZATION)
        }
        mount(backend, savedToken = "refresh-synthetic")
        click(R.string.account_organization)
        click(R.string.organization_departments)
        click(R.string.department_create)
        enter(R.string.department_name, "New department")
        text(R.string.profile_save).performClick()
        compose.onNodeWithText("New department").assertIsDisplayed()
        assertEquals(Department(MEMBERSHIP, null, "New department", 1), backend.departmentItems.single())
    }

    @Test
    fun publicCatalogAndVacancyDetailsAreReachableWithoutSession() {
        val listing = VacancySummary(MEMBERSHIP, "Synthetic Android role", "Example company", "Almaty", EmploymentType.FullTime, null, null, null)
        val vacancies = VacanciesViewModel(object : PublicVacancyRepository {
            override suspend fun catalog(query: VacancyQuery, page: Int) =
                AuthResult.Success(VacancyCatalog.Live(AccountPage(listOf(listing), page, 20, 1)))

            override suspend fun vacancy(id: UUID) =
                AuthResult.Success(VacancyDetails(listing, "Synthetic description", listOf("Kotlin"), emptyList(), emptyList()))
        })
        mount(FixtureAuth(), vacancies = vacancies)
        click(R.string.vacancies_title)
        compose.onNodeWithText(listing.title).assertIsDisplayed().performClick()
        compose.onNodeWithText("Synthetic description").assertIsDisplayed()
        compose.onNodeWithText("Kotlin").assertIsDisplayed()
        text(R.string.workspace_candidate).assertDoesNotExist()
    }

    @Test
    fun assignedManagerCanApproveButCannotPublishFromStaffVacancy() {
        val memberId = UUID(0, 2)
        val vacancy = VacancySummary(MEMBERSHIP, "Synthetic vacancy", "Example company", "Almaty", EmploymentType.FullTime, null, null, null)
        val original = StaffVacancyDetails(
            StaffVacancySummary(vacancy, VacancyStatus.PendingApproval, 2, null),
            VacancyDetails(vacancy, "Synthetic description", emptyList(), emptyList(), emptyList()),
            setOf(memberId), memberId, null,
        )
        var acted: Pair<VacancyAction, Int>? = null
        val staff = StaffVacanciesViewModel(object : StaffVacancyRepository {
            override suspend fun list(scope: StaffVacancyScope, query: StaffVacancyQuery, page: Int) =
                AuthResult.Success(AccountPage(listOf(original.summary), page, 20, 1))

            override suspend fun detail(scope: StaffVacancyScope, id: UUID) = AuthResult.Success(original)

            override suspend fun create(scope: StaffVacancyScope, draft: StaffVacancyDraft) = AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun revise(scope: StaffVacancyScope, id: UUID, version: Int, draft: StaffVacancyDraft) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun vacancyPipeline(scope: StaffVacancyScope, id: UUID) =
                AuthResult.Success(VacancyPipeline(id, 0, null, null))
            override suspend fun assignVacancyPipeline(
                scope: StaffVacancyScope, binding: VacancyPipeline, template: PipelineTemplate,
            ) = AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun pipelineTemplates(scope: StaffVacancyScope, page: Int) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun pipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int?) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun savePipelineTemplate(scope: StaffVacancyScope, original: PipelineTemplate?, draft: PipelineDraft) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun archivePipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun templates(scope: StaffVacancyScope, page: Int, search: String, order: VacancyTemplateOrder) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun template(scope: StaffVacancyScope, id: UUID, version: Int?) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun createTemplate(scope: StaffVacancyScope, draft: VacancyTemplateDraft) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun updateTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, draft: VacancyTemplateDraft) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun archiveTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun createFromTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, manager: UUID, department: UUID?) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun reassignRecruiter(scope: StaffVacancyScope, id: UUID, version: Int, recruiterId: UUID) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun publications(scope: StaffVacancyScope, vacancyId: UUID, page: Int) =
                AuthResult.Success(AccountPage(listOf(VacancyPublication(
                    UUID(0, 91), "job-board", "https://example.test/job", null, java.time.Instant.EPOCH, null, 4,
                )), page, 20, 1))

            override suspend fun registerPublication(scope: StaffVacancyScope, vacancyId: UUID, source: String, url: String, cost: PublicationCost?) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun revisePublication(scope: StaffVacancyScope, vacancyId: UUID, publicationId: UUID, version: Int, changes: PublicationChanges) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun act(scope: StaffVacancyScope, id: UUID, version: Int, action: VacancyAction, reason: String?): AuthResult<StaffVacancyDetails> {
                acted = action to version
                return AuthResult.Success(original.copy(summary = original.summary.copy(status = VacancyStatus.Approved, version = 3)))
            }
        })
        var filteredVacancy: UUID? = null
        var shortlistFilter = false
        val record = StaffApplication(UUID(0, 150), vacancy.id, vacancy.title, UUID(0, 151), "Synthetic Candidate",
            UUID(0, 152), ApplicationStage.New, null, Instant.EPOCH, version = 1)
        val staffApplications = StaffApplicationsViewModel(object : StaffApplicationRepository {
            override suspend fun importCandidates(scope: StaffVacancyScope, vacancyId: UUID, rows: List<CandidateImportRow>) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun assignStage(scope: StaffVacancyScope, source: StaffApplication, membershipId: UUID?, reason: String) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun stageAssignments(scope: StaffVacancyScope, id: UUID, page: Int) =
                AuthResult.Success(AccountPage(emptyList<com.example.mobileapp.domain.StageAssignmentEvent>(), page, 20, 0))

            override suspend fun decide(scope: StaffVacancyScope, source: StaffApplication, request: ApplicationDecisionRequest) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun bulkTransition(
                scope: StaffVacancyScope, items: List<BulkTransitionItem>, key: UUID,
            ) = AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun transition(scope: StaffVacancyScope, source: StaffApplication, stageId: UUID, reason: String?) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun transfer(scope: StaffVacancyScope, request: ApplicationTransferRequest) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun createStaffApplication(scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?, key: UUID) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery): AuthResult<AccountPage<StaffApplication>> {
                filteredVacancy = vacancyId
                shortlistFilter = query.shortlistedOnly
                return AuthResult.Success(AccountPage(listOf(record), page, 20, 1))
            }

            override suspend fun detail(scope: StaffVacancyScope, id: UUID) = AuthResult.Success(record)

            override suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) =
                AuthResult.Success(AccountPage(listOf(ApplicationEvent(1, ApplicationStage.New, null, Instant.EPOCH)), page, 20, 1))
        }, SavedStateHandle())
        mount(FixtureAuth().apply { contextRole = UserRole.HiringManager }, savedToken = "refresh-synthetic",
            staffVacancies = staff, staffApplications = staffApplications)
        text(R.string.pipeline_templates_title).assertDoesNotExist()
        click(R.string.staff_applications_title)
        text(R.string.bulk_transition_title).assertDoesNotExist()
        text(R.string.staff_applications_title).assertIsDisplayed()
        assertEquals(null, filteredVacancy)
        click(R.string.appearance_back)
        click(R.string.staff_vacancies)
        compose.onNodeWithText(vacancy.title).assertIsDisplayed().performClick()
        text(R.string.staff_publish).assertDoesNotExist()
        click(R.string.staff_approve)
        assertEquals(null, acted)
        text(R.string.staff_confirm).performClick()
        compose.waitUntil(10_000) { acted == (VacancyAction.Approve to 2) }
        text(R.string.staff_approved).assertIsDisplayed()
        text(R.string.staff_publish).assertDoesNotExist()
        text(R.string.staff_transfer).assertDoesNotExist()
        click(R.string.vacancy_pipeline_title)
        text(R.string.vacancy_pipeline_default).assertIsDisplayed()
        text(R.string.vacancy_pipeline_choose).assertDoesNotExist()
        click(R.string.appearance_back)
        click(R.string.publication_title)
        compose.onNodeWithText("job-board").assertIsDisplayed()
        compose.onNodeWithText("https://example.test/job").assertIsDisplayed()
        text(R.string.publication_register).assertDoesNotExist()
        text(R.string.publication_edit).assertDoesNotExist()
        click(R.string.appearance_back)
        click(R.string.staff_applications_title)
        text(R.string.staff_applications_vacancy).assertIsDisplayed()
        click(R.string.application_shortlist_filter)
        click(R.string.vacancies_find)
        compose.runOnIdle { assertEquals(true, shortlistFilter) }
        compose.onNodeWithText(record.candidateName).performScrollTo().performClick()
        assertEquals(vacancy.id, filteredVacancy)
        text(R.string.applications_withdraw).assertDoesNotExist()
        text(R.string.application_transfer_title).assertDoesNotExist()
        text(R.string.stage_assignment_title).assertDoesNotExist()
        click(R.string.stage_assignment_history)
        text(R.string.stage_assignment_empty).assertIsDisplayed()
        click(R.string.appearance_back)
        compose.onNodeWithText(context.getString(R.string.staff_applications_source, record.publicationId.toString())).assertIsDisplayed()
        click(R.string.applications_history)
        text(R.string.applications_new).assertIsDisplayed()
    }

    @Test
    fun administratorConfirmsTransferWithExplicitVacancyVersion() {
        val recruiter = UUID(0, 32)
        val vacancy = UUID(0, 33)
        var request: Triple<UUID, Int, UUID>? = null
        compose.setContent {
            com.example.mobileapp.feature.vacancies.RecruiterTransferScreen(
                vacancy = null, recruiter = recruiter,
                submit = { id, version, target ->
                    request = Triple(id, version, target)
                    AuthResult.Success(Unit)
                },
                onBack = {}, onDone = {}, onLocalPermission = {},
            )
        }
        compose.onNode(hasText(context.getString(R.string.staff_transfer)) and hasClickAction()).assertIsNotEnabled()
        enter(R.string.staff_transfer_vacancy_id, vacancy.toString())
        enter(R.string.staff_transfer_version, "5")
        compose.onNode(hasText(context.getString(R.string.staff_transfer)) and hasClickAction()).performScrollTo().performClick()
        assertEquals(null, request)
        text(R.string.staff_confirm).performClick()
        compose.waitUntil(10_000) { request != null }
        assertEquals(Triple(vacancy, 5, recruiter), request)
        text(R.string.staff_transfer_saved).assertIsDisplayed()
    }

    @Test
    fun recruiterCanUseAnEarlierTemplateRevisionWithoutAdminActions() {
        val templateId = UUID(0, 35)
        var selected: VacancyTemplateRef? = null
        val fields = VacancyDraftFields("Android", "Almaty", EmploymentType.FullTime, "Description",
            emptyList(), emptyList(), emptyList(), null, null, null)
        compose.setContent {
            com.example.mobileapp.feature.vacancies.VacancyTemplateDetail(
                load = { version -> AuthResult.Success(VacancyTemplate(VacancyTemplateRef(templateId, version ?: 2),
                    VacancyTemplateDraft("Engineering", fields))) },
                archive = null, onEdit = null, onUse = { selected = it }, onArchived = {}, onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.templates_previous)
        compose.onNodeWithText(context.getString(R.string.templates_version, 1)).performScrollTo().assertIsDisplayed()
        click(R.string.templates_use)
        assertEquals(VacancyTemplateRef(templateId, 1), selected)
        text(R.string.templates_edit).assertDoesNotExist()
        text(R.string.templates_archive).assertDoesNotExist()
    }

    @Test
    fun guestCanSignInRetryTheSameApplicationAndWithdrawAfterConfirmation() {
        val vacancy = VacancySummary(UUID(0, 141), "Synthetic Android job", "Example", "Almaty", EmploymentType.FullTime, null, null, null)
        val catalog = VacanciesViewModel(object : PublicVacancyRepository {
            override suspend fun catalog(query: VacancyQuery, page: Int) =
                AuthResult.Success(VacancyCatalog.Live(AccountPage(listOf(vacancy), page, 20, 1)))
            override suspend fun vacancy(id: UUID) =
                AuthResult.Success(VacancyDetails(vacancy, "Description", emptyList(), emptyList(), emptyList()))
        })
        var record = CandidateApplication(UUID(0, 142), vacancy.id, vacancy.title, ApplicationStage.New, null, 1, Instant.EPOCH, setOf("withdraw"))
        val keys = mutableListOf<UUID>()
        var withdrawnVersion: Int? = null
        val applications = CandidateApplicationsViewModel(object : CandidateApplicationRepository {
            override suspend fun apply(userId: UUID, vacancyId: UUID, key: UUID): AuthResult<CandidateApplication> {
                keys.add(key)
                return if (keys.size == 1) AuthResult.Failure(AuthIssue.Network) else AuthResult.Success(record)
            }
            override suspend fun list(userId: UUID, page: Int, query: ApplicationQuery) =
                AuthResult.Success(AccountPage(listOf(record), page, 20, 1))
            override suspend fun detail(userId: UUID, id: UUID) = AuthResult.Success(record)
            override suspend fun timeline(userId: UUID, id: UUID, page: Int) =
                AuthResult.Success(AccountPage(listOf(ApplicationEvent(2, ApplicationStage.Withdrawn, "candidate_withdrew", Instant.EPOCH)), page, 20, 1))
            override suspend fun withdraw(userId: UUID, id: UUID, version: Int): AuthResult<CandidateApplication> {
                withdrawnVersion = version
                record = record.copy(stage = ApplicationStage.Withdrawn, statusReason = "candidate_withdrew", version = 2, allowedActions = emptySet())
                return AuthResult.Success(record)
            }
        }, SavedStateHandle())
        mount(FixtureAuth(), vacancies = catalog, applications = applications)
        click(R.string.vacancies_title)
        compose.onNodeWithText(vacancy.title).performClick()
        click(R.string.applications_sign_in)
        enter(R.string.auth_email, "candidate@example.test")
        enter(R.string.auth_password, "ValidPass123!")
        click(R.string.auth_sign_in)
        click(R.string.applications_apply)
        assertEquals(0, keys.size)
        text(R.string.staff_confirm).performClick()
        text(R.string.auth_network).assertIsDisplayed()
        click(R.string.applications_apply)
        text(R.string.staff_confirm).performClick()
        assertEquals(2, keys.size)
        assertEquals(keys.first(), keys.last())
        click(R.string.applications_withdraw)
        assertEquals(null, withdrawnVersion)
        text(R.string.staff_confirm).performClick()
        text(R.string.applications_withdrawn).assertIsDisplayed()
        assertEquals(1, withdrawnVersion)
        click(R.string.applications_history)
        text(R.string.applications_candidate_withdrew).assertIsDisplayed()
    }

    @Test
    fun recruiterRegistersCandidateThenRetriesApplicationWithSameKey() {
        val organization = UUID(0, 160)
        val vacancy = UUID(0, 161)
        val recruiter = UUID(0, 162)
        val candidate = RecruitingCandidate(UUID(0, 163), vacancy, "Synthetic Candidate")
        val record = StaffApplication(UUID(0, 164), vacancy, "Android", candidate.id, candidate.displayName,
            null, ApplicationStage.New, null, Instant.EPOCH)
        val scope = StaffVacancyScope(recruiter, organization, recruiter, null, UserRole.Hr)
        val keys = mutableListOf<UUID>()
        var input: Pair<String, String>? = null
        var opened: UUID? = null
        val model = StaffApplicationsViewModel(object : StaffApplicationRepository {
            override suspend fun importCandidates(scope: StaffVacancyScope, vacancyId: UUID, rows: List<CandidateImportRow>) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun assignStage(scope: StaffVacancyScope, source: StaffApplication, membershipId: UUID?, reason: String) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun stageAssignments(scope: StaffVacancyScope, id: UUID, page: Int) =
                AuthResult.Success(AccountPage(emptyList<com.example.mobileapp.domain.StageAssignmentEvent>(), page, 20, 0))

            override suspend fun decide(scope: StaffVacancyScope, source: StaffApplication, request: ApplicationDecisionRequest) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun bulkTransition(
                scope: StaffVacancyScope, items: List<BulkTransitionItem>, key: UUID,
            ) = AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun transition(scope: StaffVacancyScope, source: StaffApplication, stageId: UUID, reason: String?) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun transfer(scope: StaffVacancyScope, request: ApplicationTransferRequest) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String): AuthResult<RecruitingCandidate> {
                input = name to email
                return AuthResult.Success(candidate)
            }
            override suspend fun createStaffApplication(scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?, key: UUID): AuthResult<StaffApplication> {
                keys.add(key)
                return if (keys.size == 1) AuthResult.Failure(AuthIssue.Network) else AuthResult.Success(record)
            }
            override suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun detail(scope: StaffVacancyScope, id: UUID) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) = AuthResult.Failure(AuthIssue.Forbidden)
        }, SavedStateHandle())
        compose.setContent {
            com.example.mobileapp.feature.applications.RecruitingCandidateScreen(
                "Android", { AuthResult.Success(AccountPage(emptyList(), it, 20, 0)) },
                { name, email -> model.registerCandidate(scope, vacancy, name, email) },
                { selected, publication -> model.createApplication(scope, selected, publication) },
                { opened = it }, {}, {}, {},
            )
        }
        text(R.string.intake_save_candidate).assertIsNotEnabled()
        enter(R.string.auth_name, candidate.displayName)
        enter(R.string.auth_email, "synthetic@example.test")
        click(R.string.intake_save_candidate)
        compose.onNodeWithText(context.getString(R.string.intake_saved, candidate.displayName)).performScrollTo().assertIsDisplayed()
        assertEquals(candidate.displayName to "synthetic@example.test", input)
        assertEquals(emptyList<UUID>(), keys)
        click(R.string.intake_create_application)
        text(R.string.auth_network).assertIsDisplayed()
        click(R.string.intake_create_application)
        compose.waitUntil(10_000) { opened == record.id }
        assertEquals(2, keys.size)
        assertEquals(keys.first(), keys.last())
    }

    @Test
    fun identicalImportReusesDistinctRowKeysWithRestoredAttemptState() {
        compose.setContent {}
        compose.runOnIdle {
            val state = SavedStateHandle()
            val vacancy = UUID(0, 170)
            val org = UUID(0, 171)
            val scope = StaffVacancyScope(UUID(0, 172), org, UUID(0, 173), null, UserRole.Hr)
            val entry = CandidateImportEntry("Synthetic", "synthetic@example.test", null)
            val rows = listOf(entry, entry)
            val initial = CandidateImportAttempts(state).prepare(scope, vacancy, rows)
            val resumed = CandidateImportAttempts(state).prepare(scope, vacancy, rows)
            assertEquals(initial, resumed)
            assertEquals(2, initial.map { it.key }.toSet().size)
            val changed = CandidateImportAttempts(state).prepare(scope, vacancy, listOf(entry.copy(displayName = "Changed"), entry))
            assertEquals(emptySet<UUID>(), changed.map { it.key }.toSet().intersect(initial.map { it.key }.toSet()))
        }
    }

    @Test
    fun csvPreviewSendsOnlyValidRowsAndShowsThePartialResult() {
        val csv = File.createTempFile("candidate-import-", ".csv", context.cacheDir)
        try {
            csv.writeText("displayName,email\nFirst,first@example.test\nInvalid,wrong\nLast,last@example.test\n")
            val owner = object : ActivityResultRegistryOwner {
                override val activityResultRegistry = object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?,
                    ) {
                        dispatchResult(requestCode, Uri.fromFile(csv))
                    }
                }
            }
            var submitted = emptyList<CandidateImportEntry>()
            compose.setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    com.example.mobileapp.feature.applications.CandidateImportScreen(
                        "Synthetic vacancy",
                        submit = {
                            submitted = it
                            AuthResult.Success(listOf(
                                CandidateImportOutcome(1, UUID(0, 1), UUID(0, 2), null),
                                CandidateImportOutcome(2, null, null, "candidate_exists"),
                            ))
                        },
                        onApplications = {}, onBack = {}, onLocalPermission = {},
                    )
                }
            }
            click(R.string.candidate_import_choose)
            val preview = context.getString(R.string.candidate_import_preview, 2, 1)
            compose.waitUntil(10_000) { runCatching { compose.onNodeWithText(preview).fetchSemanticsNode() }.isSuccess }
            assertEquals(emptyList<CandidateImportEntry>(), submitted)
            click(R.string.candidate_import_send)
            assertEquals(listOf("First", "Last"), submitted.map { it.displayName })
            compose.onNodeWithText(context.getString(R.string.candidate_import_result, 1, 2)).assertIsDisplayed()
            text(R.string.candidate_import_created).performScrollTo().assertIsDisplayed()
            text(R.string.auth_error_email).performScrollTo().assertIsDisplayed()
            text(R.string.intake_candidate_exists).performScrollTo().assertIsDisplayed()
        } finally {
            csv.delete()
        }
    }

    @Test
    fun recruiterOpensDirectoryCardAndTheApplicationFromHistory() {
        val user = UUID(0, 181)
        val scope = StaffVacancyScope(user, UUID(0, 182), UUID(0, 183), null, UserRole.Hr)
        val card = RecruitingCandidateCard(UUID(0, 184), "Synthetic Person", CandidateOrigin.StaffIntake,
            Instant.EPOCH, 1, Instant.EPOCH)
        val event = RecruitingCandidateEvent(UUID(0, 185), UUID(0, 186), "Synthetic vacancy",
            1, ApplicationStage.New, null, Instant.EPOCH)
        var link: UUID? = null
        var searched: String? = null
        val duplicate = card.copy(id = UUID(0, 189), name = "Possible duplicate")
        val model = RecruitingDirectoryViewModel(object : RecruitingDirectoryRepository {
            override suspend fun mergeCandidates(scope: StaffVacancyScope, merge: CandidateMergeRequest) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun candidateDuplicates(scope: StaffVacancyScope, candidateId: UUID, page: Int) =
                AuthResult.Success(AccountPage(listOf(CandidateDuplicateHint(duplicate.id, duplicate.name,
                    listOf(DuplicateMatchReason.SameEmail, DuplicateMatchReason.SameDisplayName))), page, 20, 1))

            override suspend fun segments(scope: StaffVacancyScope, page: Int, search: String) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun createSegment(scope: StaffVacancyScope, name: String, filters: CandidateSegmentFilters) =
                AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun updateSegment(scope: StaffVacancyScope, segment: CandidateSegment) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun deleteSegment(scope: StaffVacancyScope, segment: CandidateSegment) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun segmentCandidates(scope: StaffVacancyScope, id: UUID, page: Int, sort: CandidateSort) =
                AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun candidates(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: RecruitingDirectoryQuery): AuthResult<AccountPage<RecruitingCandidateCard>> {
                searched = query.search
                return AuthResult.Success(AccountPage(listOf(card), page, 20, 1))
            }

            override suspend fun candidate(scope: StaffVacancyScope, id: UUID) =
                AuthResult.Success(if (id == duplicate.id) duplicate else card)

            override suspend fun addTag(scope: StaffVacancyScope, id: UUID, name: String) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun removeTag(scope: StaffVacancyScope, id: UUID, tagId: UUID) = AuthResult.Failure(AuthIssue.Forbidden)
            override suspend fun setReserve(scope: StaffVacancyScope, id: UUID, inReserve: Boolean) = AuthResult.Failure(AuthIssue.Forbidden)

            override suspend fun candidateTimeline(scope: StaffVacancyScope, id: UUID, page: Int) =
                AuthResult.Success(AccountPage(listOf(event), page, 20, 1))
        })
        compose.setContent {
            val nav = rememberNavController()
            NavHost(nav, startDestination = RECRUITING_DIRECTORY) {
                recruitingDirectoryRoutes(nav, scope, model, {}, { link = it })
            }
        }
        enter(R.string.recruiting_candidates_search, "Synthetic")
        text(R.string.vacancies_find).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { searched == "Synthetic" }
        compose.onNodeWithText(card.name).performScrollTo().performClick()
        text(R.string.recruiting_candidate_card).assertIsDisplayed()
        text(R.string.recruiting_candidates_staff_intake).assertIsDisplayed()
        assertEquals("Synthetic", searched)
        click(R.string.candidate_duplicates_title)
        text(R.string.candidate_duplicates_same_email).performScrollTo().assertIsDisplayed()
        text(R.string.candidate_duplicates_same_name).assertIsDisplayed()
        compose.onNodeWithText(duplicate.name).performScrollTo().performClick()
        compose.onNodeWithText(duplicate.name).assertIsDisplayed()
        text(R.string.recruiting_candidate_card).assertIsDisplayed()
        click(R.string.appearance_back)
        click(R.string.appearance_back)
        click(R.string.recruiting_candidate_history)
        compose.onNodeWithText(event.vacancyTitle).performScrollTo().performClick()
        assertEquals(event.applicationId, link)
    }

    @Test
    fun candidateCardReloadsAfterTagAndReserveChanges() {
        val tag = CandidateTag(UUID(0, 191), "Available")
        var record = RecruitingCandidateCard(UUID(0, 192), "Synthetic Candidate", CandidateOrigin.StaffIntake,
            Instant.EPOCH, 1, Instant.EPOCH, false)
        var enteredReserve = false
        var removed: UUID? = null
        compose.setContent {
            RecruitingCandidateCardScreen(
                load = { AuthResult.Success(record) },
                addTag = { name ->
                    val added = tag.copy(name = name)
                    record = record.copy(tags = listOf(added))
                    AuthResult.Success(added)
                },
                removeTag = { id ->
                    removed = id
                    record = record.copy(tags = emptyList())
                    AuthResult.Success(Unit)
                },
                setReserve = { value ->
                    enteredReserve = value
                    record = record.copy(inReserve = value)
                    AuthResult.Success(Unit)
                },
                onTimeline = {}, onBack = {}, onLocalPermission = {},
            )
        }
        enter(R.string.recruiting_tag_name, tag.name)
        click(R.string.recruiting_tag_add)
        val remove = compose.onNodeWithText(context.getString(R.string.recruiting_tag_remove_named, tag.name))
        remove.performScrollTo().assertIsDisplayed().performClick()
        assertEquals(null, removed)
        text(R.string.staff_confirm).performClick()
        remove.assertDoesNotExist()
        assertEquals(tag.id, removed)
        click(R.string.recruiting_reserve_enter)
        assertEquals(false, enteredReserve)
        text(R.string.staff_confirm).performClick()
        text(R.string.recruiting_reserve_active).performScrollTo().assertIsDisplayed()
        assertEquals(true, enteredReserve)
    }

    @Test
    fun segmentEditorClearsSavedVacancyAndConfirmsDeleteWithFreshVersion() {
        val id = UUID(0, 194)
        var row: CandidateSegment? = CandidateSegment(id, 2, "Synthetic segment", CandidateSegmentFilters(vacancyId = UUID(0, 195)))
        var savedVersion: Int? = null
        var deletedVersion: Int? = null
        var opened: UUID? = null
        compose.setContent {
            CandidateSegmentsScreen(
                initialVacancy = null,
                load = { page, _ -> AuthResult.Success(AccountPage(listOfNotNull(row), page, 20, if (row == null) 0 else 1)) },
                loadVacancies = null,
                save = { original, name, filters ->
                    savedVersion = original?.version
                    val updated = CandidateSegment(id, 3, name, filters)
                    row = updated
                    AuthResult.Success(updated)
                },
                delete = { original ->
                    deletedVersion = original.version
                    row = null
                    AuthResult.Success(Unit)
                },
                openResults = { opened = it }, onBack = {}, onLocalPermission = {},
            )
        }
        compose.onNodeWithText("Synthetic segment").performScrollTo().performClick()
        assertEquals(id, opened)
        click(R.string.segments_edit)
        click(R.string.segments_clear_vacancy)
        click(R.string.profile_save)
        compose.onNodeWithText("Synthetic segment").performScrollTo().assertIsDisplayed()
        assertEquals(2, savedVersion)
        assertEquals(null, row?.filters?.vacancyId)

        click(R.string.segments_edit)
        click(R.string.segments_delete)
        assertEquals(null, deletedVersion)
        text(R.string.staff_confirm).performClick()
        text(R.string.segments_empty).performScrollTo().assertIsDisplayed()
        assertEquals(3, deletedVersion)
    }

    @Test
    fun candidateMergeRequiresReasonAndConfirmationAndReloadsStaleVersions() {
        val keep = RecruitingCandidateCard(UUID(0, 211), "Kept candidate", CandidateOrigin.SelfApplied,
            Instant.EPOCH, 1, null, version = 7)
        val archive = RecruitingCandidateCard(UUID(0, 212), "Archived candidate", CandidateOrigin.StaffIntake,
            Instant.EPOCH, 2, null, version = 3)
        val requests = mutableListOf<CandidateMergeRequest>()
        var opened: UUID? = null
        compose.setContent {
            CandidateMergeScreen(
                keep.id, archive.id,
                load = { id -> AuthResult.Success(if (id == keep.id) keep else archive.copy(version = 3 + requests.size)) },
                merge = { request ->
                    requests.add(request)
                    if (requests.size == 1) AuthResult.Failure(AuthIssue.Conflict)
                    else AuthResult.Success(CandidateMergeReceipt(keep.id, 2))
                },
                onBack = {}, onMerged = { opened = it }, onLocalPermission = {},
            )
        }
        text(R.string.candidate_merge_action).assertIsNotEnabled()
        enter(R.string.candidate_merge_reason, "Verified duplicate")
        click(R.string.candidate_merge_action)
        assertEquals(0, requests.size)
        text(R.string.staff_confirm).performClick()
        text(R.string.candidate_merge_stale).performScrollTo().assertIsDisplayed()
        text(R.string.candidate_merge_action).assertIsNotEnabled()
        click(R.string.staff_reload)
        click(R.string.candidate_merge_action)
        text(R.string.staff_confirm).performClick()
        compose.onNodeWithText(context.getString(R.string.candidate_merge_success, 2)).assertIsDisplayed()
        assertEquals(listOf(3, 4), requests.map { it.sourceVersion })
        assertEquals(archive.id, requests.last().sourceId)
        assertEquals(keep.id, requests.last().targetId)
        assertEquals(7, requests.last().targetVersion)
        click(R.string.candidate_merge_open_target)
        assertEquals(keep.id, opened)
    }

    @Test
    fun applicationTransferReloadsSourceAfterLostResponseBeforeAllowingAnotherAttempt() {
        val vacancy = VacancySummary(UUID(0, 233), "Published destination", "Example", "Astana", EmploymentType.FullTime,
            null, null, null)
        val source = StaffApplication(UUID(0, 234), UUID(0, 235), "Original vacancy", UUID(0, 236),
            "Synthetic candidate", null, ApplicationStage.Screening, null, Instant.EPOCH, version = 3)
        val target = StaffVacancySummary(vacancy, VacancyStatus.Published, 1, null)
        val newId = UUID(0, 237)
        val attempts = mutableListOf<ApplicationTransferRequest>()
        var opened: UUID? = null
        compose.setContent {
            com.example.mobileapp.feature.applications.ApplicationTransferScreen(
                loadSource = { AuthResult.Success(source.copy(version = 3 + attempts.size)) },
                loadVacancies = { page, _ -> AuthResult.Success(AccountPage(
                    listOf(target.copy(vacancy = vacancy.copy(id = source.vacancyId, title = source.vacancyTitle)),
                        target.copy(vacancy = vacancy.copy(title = "Draft vacancy"), status = VacancyStatus.Draft), target),
                    page, 20, 3,
                )) },
                transfer = {
                    attempts.add(it)
                    if (attempts.size == 1) AuthResult.Failure(AuthIssue.Network) else AuthResult.Success(newId)
                },
                onBack = {},
                onTransferred = { opened = it },
                onLocalPermission = {},
            )
        }
        compose.onNodeWithText("Draft vacancy").assertDoesNotExist()
        compose.onNodeWithText(vacancy.title).performScrollTo().performClick()
        text(R.string.application_transfer_review).assertIsNotEnabled()
        enter(R.string.application_transfer_reason, "Relevant experience")
        click(R.string.application_transfer_review)
        assertEquals(0, attempts.size)
        text(R.string.staff_confirm).performClick()
        text(R.string.application_transfer_reload_required).performScrollTo().assertIsDisplayed()
        text(R.string.application_transfer_review).assertIsNotEnabled()
        click(R.string.staff_reload)
        compose.onNodeWithText(vacancy.title).performScrollTo().performClick()
        click(R.string.application_transfer_review)
        text(R.string.staff_confirm).performClick()
        text(R.string.application_transfer_success).performScrollTo().assertIsDisplayed()
        click(R.string.application_transfer_open)
        assertEquals(newId, opened)
        assertEquals(listOf(3, 4), attempts.map { it.source.version })
        assertEquals(listOf(vacancy.id, vacancy.id), attempts.map { it.targetVacancyId })
        assertEquals("Relevant experience", attempts.last().reason)
    }

    @Test
    fun pipelineTemplateKeepsOldRevisionsReadOnlyAndArchivesFreshVersionAfterConfirmation() {
        val id = UUID(0, 284)
        val first = PipelineStage(UUID(0, 285), "Inbox", ApplicationStage.New, 24, UserRole.Hr)
        val interview = PipelineStage(UUID(0, 286), "Technical discussion", ApplicationStage.Interview, null, null)
        val template = PipelineTemplate(id, "Engineering", 4, Instant.EPOCH, listOf(first, interview),
            listOf(PipelineTransition(first.id, interview.id)))
        val requested = mutableListOf<Int?>()
        val archiveAttempts = mutableListOf<Int>()
        var archived = false
        compose.setContent {
            PipelineTemplateDetails(
                load = { version ->
                    requested.add(version)
                    AuthResult.Success(template.copy(version = version ?: (4 + archiveAttempts.size)))
                },
                archive = { version ->
                    archiveAttempts.add(version)
                    if (archiveAttempts.size == 1) AuthResult.Failure(AuthIssue.Conflict) else AuthResult.Success(Unit)
                },
                onBack = {},
                onArchived = { archived = true },
                onLocalPermission = {},
            )
        }
        compose.onNodeWithText(context.getString(R.string.pipeline_sla_hours, 24)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.pipeline_transitions_to, interview.name)).performScrollTo().assertIsDisplayed()
        click(R.string.templates_previous)
        compose.onNodeWithText(context.getString(R.string.templates_version, 3)).assertExists()
        text(R.string.templates_archive).assertDoesNotExist()
        click(R.string.templates_latest)
        click(R.string.templates_archive)
        assertEquals(emptyList<Int>(), archiveAttempts)
        text(R.string.staff_confirm).performClick()
        text(R.string.templates_archive).assertIsNotEnabled()
        click(R.string.templates_latest)
        click(R.string.templates_archive)
        text(R.string.staff_confirm).performClick()
        compose.runOnIdle { assertEquals(true, archived) }
        assertEquals(listOf(null, 3, null, null), requested)
        assertEquals(listOf(4, 5), archiveAttempts)
    }

    @Test
    fun pipelineEditorBlocksDisconnectedStagesAndStaleWrites() {
        val id = UUID(0, 294)
        val first = PipelineStage(UUID(0, 295), "Inbox", ApplicationStage.New, 24, UserRole.Hr)
        val template = PipelineTemplate(id, "Engineering", 2, Instant.EPOCH, listOf(first), emptyList())
        var draft: PipelineDraft? = null
        var reloaded = false
        compose.setContent {
            PipelineTemplateEditor(template, { submitted ->
                draft = submitted
                AuthResult.Failure(AuthIssue.Conflict)
            }, {}, { reloaded = true }, {}, {})
        }
        click(R.string.pipeline_edit_add_stage)
        text(R.string.pipeline_edit_save).assertIsNotEnabled()
        click(R.string.pipeline_edit_remove_stage)
        enter(R.string.pipeline_edit_name, " updated")
        click(R.string.pipeline_edit_save)
        text(R.string.pipeline_edit_save).assertIsNotEnabled()
        text(R.string.pipeline_edit_reload_notice).performScrollTo().assertIsDisplayed()
        click(R.string.templates_latest)
        compose.runOnIdle {
            assertEquals(true, reloaded)
            assertEquals(listOf(first), draft?.stages)
        }
    }

    @Test
    fun vacancyPipelineConfirmsExactRevisionAndReloadsBindingAfterConflict() {
        val vacancy = UUID(0, 298)
        val templateId = UUID(0, 299)
        val stage = PipelineStage(UUID(0, 300), "Inbox", ApplicationStage.New, null, null)
        val template = PipelineTemplate(templateId, "Engineering pipeline", 3, Instant.EPOCH, listOf(stage), emptyList())
        val summary = com.example.mobileapp.domain.PipelineTemplateSummary(templateId, template.name, 3, Instant.EPOCH)
        val writes = mutableListOf<Pair<Int, Int>>()
        compose.setContent {
            VacancyPipelineScreen(
                load = {
                    AuthResult.Success(if (writes.isEmpty()) VacancyPipeline(vacancy, 0, null, null)
                        else VacancyPipeline(vacancy, 1, Instant.EPOCH, template))
                },
                listTemplates = { page -> AuthResult.Success(AccountPage(listOf(summary), page, 20, 1)) },
                loadTemplate = { _, version -> AuthResult.Success(template.copy(version = version)) },
                assign = { binding, target ->
                    writes += binding.version to target.version
                    if (writes.size == 1) AuthResult.Failure(AuthIssue.Conflict)
                    else AuthResult.Success(binding.copy(version = 2, template = target))
                },
                onBack = {},
                onLocalPermission = {},
            )
        }
        text(R.string.vacancy_pipeline_default).assertIsDisplayed()
        repeat(2) { attempt ->
            click(R.string.vacancy_pipeline_choose)
            compose.onNodeWithText(template.name).performScrollTo().performClick()
            click(R.string.templates_previous)
            click(R.string.vacancy_pipeline_assign)
            assertEquals(attempt, writes.size)
            text(R.string.staff_confirm).performClick()
            if (attempt == 0) {
                text(R.string.vacancy_pipeline_choose).assertIsNotEnabled()
                click(R.string.staff_reload)
            }
        }
        text(R.string.vacancy_pipeline_saved).assertIsDisplayed()
        assertEquals(listOf(0 to 2, 1 to 2), writes)
    }

    @Test
    fun applicationTransitionRequiresRejectionReasonAndReloadsAfterConflict() {
        val rejected = PipelineStage(UUID(0, 320), "Declined by recruiter", ApplicationStage.Rejected, null, null)
        val item = StaffApplication(UUID(0, 321), UUID(0, 322), "Engineering", UUID(0, 323), "Sample candidate",
            null, ApplicationStage.Screening, null, Instant.EPOCH, 5, transitionTargets = listOf(rejected))
        val attempts = mutableListOf<Pair<Int, String?>>()
        compose.setContent {
            com.example.mobileapp.feature.applications.StaffApplicationDetailScreen(
                load = {
                    AuthResult.Success(when (attempts.size) {
                        0 -> item
                        1 -> item.copy(version = 6)
                        else -> item.copy(stage = ApplicationStage.Rejected, version = 7,
                            rejectionReason = "Requirements changed", transitionTargets = emptyList())
                    })
                },
                onHistory = {}, onCandidate = null, onTransfer = null, onBack = {}, onLocalPermission = {},
                transition = { source, stage, reason ->
                    assertEquals(rejected.id, stage)
                    attempts += source.version to reason
                    if (attempts.size == 1) AuthResult.Failure(AuthIssue.Conflict) else AuthResult.Success(Unit)
                },
            )
        }
        repeat(2) { attempt ->
            click(R.string.application_transition_title)
            compose.onNodeWithText(rejected.name).performScrollTo().performClick()
            text(R.string.staff_confirm).assertIsNotEnabled()
            compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.application_transition_reason_required)))
                .performTextInput("Requirements changed")
            text(R.string.staff_confirm).performClick()
            if (attempt == 0) text(R.string.application_update_reload).performScrollTo().assertIsDisplayed()
            if (attempt == 0) click(R.string.staff_reload)
        }
        compose.onNodeWithText("Requirements changed").performScrollTo().assertIsDisplayed()
        text(R.string.application_transition_title).assertDoesNotExist()
        assertEquals(listOf(5 to "Requirements changed", 6 to "Requirements changed"), attempts)
    }

    @Test
    fun managerShortlistsAndRejectsUsingTheRefreshedVersion() {
        val target = PipelineStage(UUID(0, 335), "Manager declined", ApplicationStage.Rejected, null, null)
        val item = StaffApplication(UUID(0, 336), UUID(0, 337), "Engineering", UUID(0, 338), "Synthetic candidate",
            null, ApplicationStage.Screening, null, Instant.EPOCH, 4, canShortlist = true, rejectionTargets = listOf(target))
        val requests = mutableListOf<Pair<Int, ApplicationDecisionRequest>>()
        compose.setContent {
            com.example.mobileapp.feature.applications.StaffApplicationDetailScreen(
                load = {
                    AuthResult.Success(when (requests.size) {
                        0 -> item
                        1 -> item.copy(version = 5, shortlisted = true, canShortlist = false, shortlistReason = "Strong portfolio")
                        else -> item.copy(version = 6, stage = ApplicationStage.Rejected, canShortlist = false,
                            rejectionTargets = emptyList(), rejectionReason = "Role closed")
                    })
                },
                onHistory = {}, onCandidate = null, onTransfer = null, onBack = {}, onLocalPermission = {},
                decide = { source, request -> requests += source.version to request; AuthResult.Success(Unit) },
            )
        }
        click(R.string.application_shortlist_add)
        text(R.string.staff_confirm).assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.application_shortlist_reason)))
            .performTextInput("Strong portfolio")
        text(R.string.staff_confirm).performClick()
        compose.onNodeWithText("Strong portfolio").performScrollTo().assertIsDisplayed()
        text(R.string.application_shortlist_add).assertDoesNotExist()
        click(R.string.application_manager_reject)
        compose.onNodeWithText(target.name).performScrollTo().performClick()
        text(R.string.staff_confirm).assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.application_transition_reason_required)))
            .performTextInput("Role closed")
        text(R.string.staff_confirm).performClick()
        compose.onNodeWithText("Role closed").performScrollTo().assertIsDisplayed()
        assertEquals(listOf(
            4 to ApplicationDecisionRequest(StaffApplicationDecision.Shortlist, "Strong portfolio"),
            5 to ApplicationDecisionRequest(StaffApplicationDecision.Reject, "Role closed", target.id),
        ), requests)
    }

    @Test
    fun stageAssignmentRequiresReasonAndReloadsBeforeSubmittingFreshVersion() {
        val member = UUID(0, 361)
        val item = StaffApplication(UUID(0, 362), UUID(0, 363), "Engineering", UUID(0, 364), "Synthetic candidate",
            null, ApplicationStage.Interview, null, Instant.EPOCH, 4, stageAssigneeRole = UserRole.Interviewer,
            stageId = UUID(0, 365), canAssignStage = true)
        val requests = mutableListOf<Triple<Int, UUID?, String>>()
        var saved = false
        compose.setContent {
            com.example.mobileapp.feature.applications.StageAssignmentScreen(
                load = { AuthResult.Success(item.copy(version = 4 + requests.size)) },
                assign = { source, membership, reason ->
                    requests += Triple(source.version, membership, reason)
                    if (requests.size == 1) AuthResult.Failure(AuthIssue.Conflict) else AuthResult.Success(Unit)
                },
                onBack = {}, onSaved = { saved = true }, onLocalPermission = {},
            )
        }
        enter(R.string.stage_assignment_membership_id, member.toString())
        text(R.string.stage_assignment_review).assertIsNotEnabled()
        enter(R.string.stage_assignment_reason, "Interview owner")
        repeat(2) { index ->
            click(R.string.stage_assignment_review)
            assertEquals(index, requests.size)
            text(R.string.staff_confirm).performClick()
            if (index == 0) {
                text(R.string.application_update_reload).performScrollTo().assertIsDisplayed()
                text(R.string.stage_assignment_review).assertIsNotEnabled()
                click(R.string.staff_reload)
            }
        }
        compose.runOnIdle {
            assertEquals(true, saved)
            assertEquals(listOf(Triple(4, member, "Interview owner"), Triple(5, member, "Interview owner")), requests)
        }
    }

    @Test
    fun bulkTransitionRetriesUnchangedBatchAndShowsMixedResults() {
        val target = PipelineStage(UUID(0, 372), "Technical interview", ApplicationStage.Interview, 24, UserRole.Interviewer)
        val first = StaffApplication(UUID(0, 373), UUID(0, 374), "Engineering", UUID(0, 375), "Alex candidate",
            null, ApplicationStage.Screening, null, Instant.EPOCH, 5, transitionTargets = listOf(target))
        val second = first.copy(id = UUID(0, 376), candidateName = "River candidate", version = 8)
        val requests = mutableListOf<List<BulkTransitionItem>>()
        compose.setContent {
            BulkTransitionScreen(
                list = { page, _ -> AuthResult.Success(AccountPage(listOf(first, second), page, 20, 2)) },
                detail = { id -> AuthResult.Success(if (id == first.id) first else second) },
                submit = { items ->
                    requests += items
                    if (requests.size == 1) AuthResult.Failure(AuthIssue.Network)
                    else AuthResult.Success(listOf(BulkTransitionOutcome(first.id, null), BulkTransitionOutcome(second.id, AuthIssue.Conflict)))
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        for (item in listOf(first, second)) {
            compose.onNodeWithText(item.candidateName).performScrollTo().performClick()
            compose.onNodeWithText(target.name).performScrollTo().performClick()
            click(R.string.bulk_transition_save_item)
        }
        click(R.string.bulk_transition_review)
        assertEquals(0, requests.size)
        text(R.string.staff_confirm).performClick()
        click(R.string.bulk_transition_retry)
        text(R.string.bulk_transition_applied).performScrollTo().assertIsDisplayed()
        text(R.string.bulk_transition_stale).performScrollTo().assertIsDisplayed()
        assertEquals(requests.first(), requests.last())
        assertEquals(listOf(5, 8), requests.first().map { it.source.version })
    }

    @Test
    fun compactPipelineBoardLoadsOneStageAndPaginatesWithAppliedSearch() {
        val id = UUID(0, 390)
        val queries = mutableListOf<Pair<Int, ApplicationQuery>>()
        var opened: UUID? = null
        compose.setContent {
            Box(Modifier.requiredWidth(375.dp)) {
                PipelineBoardScreen(
                    load = { page, query ->
                        queries += page to query
                        val application = StaffApplication(id, UUID(0, 391), "Engineering", UUID(0, 392),
                            if (page == 1) "First candidate" else "Second candidate", null, query.stage, null, Instant.EPOCH)
                        AuthResult.Success(AccountPage(listOf(application), page, 1, 2))
                    },
                    onOpen = { opened = it }, onBack = {}, onLocalPermission = {},
                )
            }
        }
        compose.runOnIdle { assertEquals(setOf(ApplicationStage.New), queries.map { it.second.stage }.toSet()) }
        val screening = context.getString(R.string.applications_screening)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(screening))
        compose.onNodeWithText(screening).performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(context.getString(R.string.auth_next_page)))
        text(R.string.auth_next_page).performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Second candidate"))
        compose.onNodeWithText("Second candidate").performClick()
        compose.runOnIdle { assertEquals(id, opened) }
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.staff_applications_search)))
            .performTextInput("Mobile")
        text(R.string.vacancies_find).performClick()
        compose.runOnIdle { assertEquals(1 to ApplicationQuery("Mobile", ApplicationStage.Screening), queries.last()) }
    }

    @Test
    fun widePipelineBoardLoadsMultipleColumnsWithDedicatedStageQueries() {
        val requests = mutableListOf<ApplicationStage?>()
        compose.setContent {
            Box(Modifier.requiredWidth(920.dp)) {
                PipelineBoardScreen(
                    load = { page, query ->
                        requests += query.stage
                        AuthResult.Success(AccountPage(emptyList(), page, 20, 0))
                    },
                    onOpen = {}, onBack = {}, onLocalPermission = {},
                )
            }
        }
        compose.runOnIdle {
            assertEquals(true, ApplicationStage.New in requests)
            assertEquals(true, ApplicationStage.Screening in requests)
            assertEquals(false, null in requests)
        }
    }

    @Test
    fun interviewerOpensReminderAndRefreshesNotificationInbox() {
        val id = UUID(0, 467)
        val item = AccountNotification(UUID(0, 468), "interviewReminder", "Synthetic reminder", "Check the interview",
            "interview", id, Instant.EPOCH, null)
        val fixture = FixtureAuth().apply {
            contextRole = UserRole.Interviewer
            interviewItems = listOf(Interview(id, UUID(0, 469), null, null, InterviewStatus.Scheduled,
                InterviewMode.InPerson, "Synthetic interview room", 1, emptySet()))
            notificationPages = mapOf(1 to listOf(item), 2 to listOf(item.copy(
                id = UUID(0, 470), type = "futureEvent", title = "Other event", readAt = Instant.EPOCH,
            )))
            notificationTotal = 21
        }
        mount(fixture, savedToken = "refresh-synthetic")
        click(R.string.notifications_title)
        text(R.string.notification_unread).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(item.title).performScrollTo().performClick()
        compose.onNodeWithText("Synthetic interview room").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { fixture.notificationPages = fixture.notificationPages + (1 to listOf(item.copy(readAt = Instant.EPOCH))) }
        click(R.string.appearance_back)
        compose.onNodeWithText(item.title).performScrollTo().assertIsDisplayed()
        text(R.string.notification_unread).assertDoesNotExist()
        click(R.string.auth_next_page)
        compose.onNodeWithText("Other event").performScrollTo().assertIsDisplayed()
        compose.onNode(hasText("Other event") and hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun candidateTaskOpensProfileAndFeedRefreshesWhenReturning() {
        val fixture = FixtureAuth().apply {
            taskItems = listOf(AccountTask("resume", AccountTaskKind.CompleteResume, null, null, Instant.EPOCH, false))
        }
        mount(fixture, savedToken = "refresh-synthetic")
        click(R.string.tasks_title)
        click(R.string.tasks_complete_resume)
        text(R.string.account_profile).assertIsDisplayed()
        compose.runOnIdle { fixture.taskItems = emptyList() }
        click(R.string.auth_back_workspace)
        text(R.string.tasks_empty).performScrollTo().assertIsDisplayed()
        text(R.string.tasks_complete_resume).assertDoesNotExist()
    }

    @Test
    fun interviewerTaskShowsDeadlineAndOverdueFilterWithoutResourceAction() {
        val fixture = FixtureAuth().apply {
            contextRole = UserRole.Interviewer
            taskItems = listOf(AccountTask("interview", AccountTaskKind.PrepareInterview, null, Instant.EPOCH, Instant.EPOCH, true))
        }
        mount(fixture, savedToken = "refresh-synthetic")
        click(R.string.tasks_title)
        text(R.string.tasks_prepare_interview).performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(context.getString(R.string.tasks_prepare_interview)) and hasClickAction())
            .assertDoesNotExist()
        click(R.string.tasks_overdue_filter)
        compose.runOnIdle { assertEquals(1 to true, fixture.taskQueries.last()) }
        text(R.string.tasks_prepare_interview).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun interviewerCalendarOpensLimitedDetailsAndChangesWeek() {
        val zone = java.time.ZoneId.systemDefault()
        val start = java.time.LocalDate.now(zone).atTime(12, 0).atZone(zone).toInstant()
        val fixture = FixtureAuth().apply {
            contextRole = UserRole.Interviewer
            interviewItems = listOf(Interview(UUID(0, 421), UUID(0, 422), start, start.plusSeconds(1800),
                InterviewStatus.Scheduled, InterviewMode.InPerson, "Meeting room 3", 1, emptySet()))
        }
        mount(fixture, savedToken = "refresh-synthetic")
        click(R.string.interviews_title)
        click(R.string.interviews_in_person)
        compose.onNodeWithText("Meeting room 3").performScrollTo().assertIsDisplayed()
        text(R.string.interviews_application).assertDoesNotExist()
        click(R.string.appearance_back)
        val week = checkNotNull(fixture.lastInterviewWindow)
        click(R.string.interviews_next_week)
        text(R.string.interviews_empty).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(week.to, fixture.lastInterviewWindow?.from) }
    }

    @Test
    fun scheduleInterviewValidatesParticipantsAndKeepsDraftAfterConflict() {
        val source = StaffApplication(UUID(0, 427), UUID(0, 428), "Engineering", UUID(0, 429), "Candidate",
            null, ApplicationStage.Interview, null, Instant.EPOCH, version = 1)
        val member = UUID(0, 430)
        val scheduled = UUID(0, 431)
        val writes = mutableListOf<InterviewSchedule>()
        var opened: UUID? = null
        compose.setContent {
            com.example.mobileapp.feature.account.ScheduleInterviewScreen(
                load = { AuthResult.Success(source) },
                submit = { draft ->
                    writes += draft
                    if (writes.size == 1) AuthResult.Failure(AuthIssue.InterviewScheduleConflict)
                    else AuthResult.Success(Interview(scheduled, source.id, draft.startAt, draft.endAt,
                        InterviewStatus.Scheduled, draft.mode, draft.location, 1, emptySet()))
                },
                onScheduled = { opened = it }, onBack = {}, onLocalPermission = {},
            )
        }
        enter(R.string.interviews_join, "https://example.test/meet")
        text(R.string.interviews_schedule_save).assertIsNotEnabled()
        enter(R.string.interviews_participants, member.toString())
        click(R.string.interviews_schedule_save)
        text(R.string.interviews_schedule_conflict).performScrollTo().assertIsDisplayed()
        click(R.string.interviews_schedule_save)
        compose.runOnIdle {
            assertEquals(scheduled, opened)
            assertEquals(writes.first(), writes.last())
            assertEquals(listOf(member), writes.last().interviewerMembershipIds)
        }
    }

    @Test
    fun comparisonShowsZeroAndMissingScoresAndOpensAssessment() {
        val criterion = AssessmentCriterion(UUID(0, 539), "Clarity", 5)
        val id = UUID(0, 540)
        val original = CandidateComparisonRow(UUID(0, 541), UUID(0, 542), "First candidate", id,
            AssessmentStatus.Reviewed, mapOf(criterion.id to 0))
        val missing = CandidateComparisonRow(UUID(0, 543), UUID(0, 544), "Second candidate", null, null,
            mapOf(criterion.id to null))
        var opened: UUID? = null
        compose.setContent {
            com.example.mobileapp.feature.assessments.CandidateComparisonScreen(
                load = { page, _ -> AuthResult.Success(CandidateComparison(AssessmentTemplateRef(UUID(0, 545), 2),
                    "Case", listOf(criterion), AccountPage(listOf(original, missing), page, 20, 2))) },
                onOpenApplication = {}, onOpenAssessment = { opened = it }, onBack = {}, onLocalPermission = {},
            )
        }
        val zero = context.getString(R.string.comparison_score, 0, 5)
        compose.onNodeWithText(zero).assertExists()
        text(R.string.comparison_no_score).assertExists()
        text(R.string.comparison_no_assessment).assertExists()
        compose.onNode(hasText(context.getString(R.string.assessment_reviewed)) and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(id, opened) }
    }

    @Test
    fun candidateAnswersRequiredQuestionAndConfirmsAssessmentSubmission() {
        val id = UUID(0, 525)
        val question = UUID(0, 526)
        val first = UUID(0, 527)
        val second = UUID(0, 528)
        val item = AssessmentSummary(id, UUID(0, 529), "Candidate task", AssessmentType.Test,
            Instant.EPOCH, Instant.parse("2099-12-08T05:00:00Z"), AssessmentStatus.Assigned, 1, null)
        var current = AssessmentDetails(item, "Choose one", listOf(
            AssessmentQuestion(question, "Options", AssessmentQuestionType.SingleChoice, true,
                listOf(AssessmentOption(first, "First answer"), AssessmentOption(second, "Second answer"))),
        ))
        var sent: List<AssessmentAnswer>? = null
        compose.setContent {
            com.example.mobileapp.feature.assessments.AssessmentDetailScreen(
                load = { AuthResult.Success(current) }, cancel = null,
                submit = { detail, answers ->
                    assertEquals(1, detail.summary.version)
                    sent = answers
                    val updated = item.copy(status = AssessmentStatus.Submitted, version = 2, submittedAt = Instant.EPOCH)
                    current = current.copy(summary = updated, answers = answers)
                    AuthResult.Success(updated)
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.assessment_submit).assertIsNotEnabled()
        compose.onNodeWithText("First answer").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Second answer").performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.assessment_submit).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(null, sent) }
        text(R.string.staff_confirm).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.assessment_submitted).performScrollTo().assertIsDisplayed()
        text(R.string.assessment_submit).assertDoesNotExist()
        compose.onNodeWithText("Second answer").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("First answer").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(AssessmentAnswer(question, optionIds = setOf(second))), sent) }
    }

    @Test
    fun assignAssessmentUsesSelectedOlderVersionAndOpensCreatedAssessment() {
        val source = StaffApplication(UUID(0, 514), UUID(0, 515), "Vacancy", UUID(0, 516), "Candidate", null,
            ApplicationStage.Screening, null, Instant.EPOCH, version = 1)
        val id = UUID(0, 517)
        val assignedId = UUID(0, 518)
        var requested: AssessmentAssignment? = null
        var opened: UUID? = null
        compose.setContent {
            com.example.mobileapp.feature.assessments.AssignAssessmentScreen(
                loadSource = { AuthResult.Success(source) },
                loadTemplate = { version ->
                    AuthResult.Success(AssessmentTemplate(AssessmentTemplateRef(id, version ?: 2), Instant.EPOCH,
                        AssessmentTemplateDraft(instructions = if (version == 1) "Earlier instructions" else "Current instructions")))
                },
                assign = { assignment ->
                    requested = assignment
                    AuthResult.Success(AssessmentSummary(assignedId, source.id, "Task", AssessmentType.Test, Instant.EPOCH,
                        assignment.dueAt, AssessmentStatus.Assigned, 1, null))
                },
                onAssigned = { opened = it }, onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.templates_previous)
        compose.onNodeWithText("Earlier instructions").performScrollTo().assertIsDisplayed()
        compose.onNode(hasText(context.getString(R.string.assessment_assign)) and hasClickAction())
            .assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { opened != null }
        compose.runOnIdle {
            assertEquals(AssessmentTemplateRef(id, 1), requested?.template)
            assertEquals(source.id, requested?.applicationId)
            assertEquals(assignedId, opened)
        }
    }

    @Test
    fun onboardingTemplateAppliesTheRevisionShownInConfirmation() {
        val ref = VersionedTemplateRef(UUID(0, 839), 2)
        val template = OnboardingTemplate(ref, Instant.EPOCH,
            OnboardingTemplateDraft("Starter", listOf(OnboardingTemplateItem("Prepare laptop"))))
        val sent = mutableListOf<VersionedTemplateRef>()
        var returned = false
        compose.setContent {
            OnboardingTemplateScreen(
                load = { AuthResult.Success(template) }, save = null, archive = null,
                onCreated = {}, onBack = {}, onLocalPermission = {},
                apply = { selected -> sent += selected; AuthResult.Success(Unit) },
                onApplied = { returned = true },
            )
        }
        click(R.string.onboarding_template_apply)
        compose.onNodeWithText(context.getString(R.string.onboarding_template_confirm, "Starter", 2)).assertIsDisplayed()
        compose.onNode(hasText(context.getString(R.string.onboarding_template_apply)) and hasClickAction() and hasAnyAncestor(isDialog()))
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertEquals(listOf(ref), sent)
            assertTrue(returned)
        }
    }

    @Test
    fun onboardingChecklistRefreshesReadinessAfterCompletion() {
        val member = UUID(0, 827)
        val onboarding = Onboarding(UUID(0, 828), UUID(0, 829), "Android Engineer",
            java.time.LocalDate.of(2027, 1, 15), OnboardingStatus.InProgress, Instant.EPOCH)
        var task = OnboardingTask(UUID(0, 830), member, "Prepare laptop", true, null, Instant.EPOCH, null, 1)
        val changes = mutableListOf<Boolean>()
        compose.setContent {
            OnboardingChecklistScreen(
                context = AuthContext(UUID(0, 831), member, UserRole.HiringManager, emptySet()),
                loadOnboarding = {
                    val status = if (task.completedAt == null) OnboardingStatus.InProgress else OnboardingStatus.Ready
                    AuthResult.Success(StaffOnboarding(onboarding.copy(status = status), UUID(0, 832), task.version + 1))
                },
                loadTasks = { page, _ -> AuthResult.Success(AccountPage(listOf(task), page, 20, 1)) },
                loadParticipants = null,
                createTask = { AuthResult.Failure(AuthIssue.Forbidden) },
                setCompletion = { item, completed ->
                    changes += completed
                    task = item.copy(version = item.version + 1, completedAt = Instant.EPOCH)
                    AuthResult.Success(task)
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.onboarding_task_add).assertDoesNotExist()
        click(R.string.onboarding_task_complete)
        text(R.string.onboarding_ready).performScrollTo().assertIsDisplayed()
        text(R.string.onboarding_task_reopen).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(true), changes) }
    }

    @Test
    fun analyticsShowsUndefinedHireRateForEmptyCohort() {
        compose.setContent {
            HiringAnalyticsScreen(
                loadOverview = { AuthResult.Success(HiringOverview(0, 0, 0, 0, null)) },
                loadFunnel = { AuthResult.Success(HiringFunnel(0, emptyList(), 0, 0)) },
                onBack = {}, onLocalPermission = {},
            )
        }
        val rate = context.getString(R.string.analytics_hire_rate, context.getString(R.string.analytics_no_rate))
        compose.onNodeWithText(rate).performScrollTo().assertIsDisplayed()
        text(R.string.analytics_empty).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun staffOnboardingDocumentOffersDownloadAfterScanWithoutDelete() {
        val document = ResumeDocument(UUID(0, 876), "id.pdf", ResumeFormat.Pdf, 4,
            DocumentScanStatus.Clean, Instant.EPOCH, UUID(0, 877))
        compose.setContent {
            ResumeDocumentScreen(
                load = { AuthResult.Success(document) },
                onBack = {}, onLocalPermission = {},
                download = { AuthResult.Success("%PDF".encodeToByteArray()) },
                onboarding = true,
            )
        }
        text(R.string.onboarding_document_download).performScrollTo().assertIsDisplayed()
        text(R.string.onboarding_document_delete).assertDoesNotExist()
    }

    @Test
    fun onboardingStartRequiresConfirmationAndClosesEditing() {
        val item = StaffOnboarding(
            Onboarding(UUID(0, 865), UUID(0, 866), "Engineer", java.time.LocalDate.of(2020, 1, 15),
                OnboardingStatus.Ready, Instant.EPOCH),
            UUID(0, 867), 2,
        )
        val calls = mutableListOf<StaffOnboarding>()
        compose.setContent {
            StaffOnboardingDetailScreen(
                load = { AuthResult.Success(item) }, onBack = {}, onLocalPermission = {},
                update = { source, _ -> AuthResult.Success(source) },
                confirmStart = { source ->
                    calls += source
                    AuthResult.Success(source.copy(summary = source.summary.copy(
                        status = OnboardingStatus.Started, startedAt = Instant.EPOCH), version = 3))
                },
            )
        }
        click(R.string.onboarding_confirm_start)
        text(R.string.onboarding_confirm_start_message).assertIsDisplayed()
        compose.runOnIdle { assertTrue(calls.isEmpty()) }
        compose.onNode(hasText(context.getString(R.string.onboarding_confirm_start)) and
            hasClickAction() and hasAnyAncestor(isDialog())).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.onboarding_started).assertIsDisplayed()
        text(R.string.onboarding_edit_details).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(item), calls) }
    }

    @Test
    fun onboardingNoShowRequiresReasonAndClosesEditing() {
        val item = StaffOnboarding(
            Onboarding(UUID(0, 855), UUID(0, 856), "Engineer", java.time.LocalDate.of(2020, 1, 15),
                OnboardingStatus.Ready, Instant.EPOCH),
            UUID(0, 857), 2,
        )
        val reasons = mutableListOf<String>()
        compose.setContent {
            StaffOnboardingDetailScreen(
                load = { AuthResult.Success(item) }, onBack = {}, onLocalPermission = {},
                update = { source, _ -> AuthResult.Success(source) },
                recordNoShow = { source, reason ->
                    reasons += reason
                    AuthResult.Success(source.copy(summary = source.summary.copy(status = OnboardingStatus.NoShow),
                        version = 3, noShow = OnboardingNoShow(Instant.EPOCH, reason)))
                },
            )
        }
        click(R.string.onboarding_record_no_show)
        val confirm = compose.onNode(hasText(context.getString(R.string.onboarding_record_no_show)) and
            hasClickAction() and hasAnyAncestor(isDialog()))
        confirm.assertIsNotEnabled()
        enter(R.string.onboarding_no_show_reason, "Absent")
        confirm.performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Absent").assertIsDisplayed()
        text(R.string.onboarding_edit_details).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("Absent"), reasons) }
    }

    @Test
    fun onboardingDetailsEditorClearsContactsWithoutChangingTheDate() {
        val item = StaffOnboarding(
            Onboarding(UUID(0, 840), UUID(0, 841), "Android Engineer", java.time.LocalDate.of(2027, 1, 15),
                OnboardingStatus.Ready, Instant.EPOCH, listOf(OnboardingContact("HR", "hr@example.invalid"))),
            UUID(0, 842), 2,
        )
        val writes = mutableListOf<OnboardingDetailsChanges>()
        compose.setContent {
            StaffOnboardingDetailScreen(
                load = { AuthResult.Success(item) }, onBack = {}, onLocalPermission = {},
                update = { source, changes ->
                    writes += changes
                    AuthResult.Success(source.copy(summary = source.summary.copy(contacts = changes.contacts.orEmpty()), version = 3))
                },
            )
        }
        compose.onNodeWithText("hr@example.invalid").assertIsDisplayed()
        click(R.string.onboarding_edit_details)
        text(R.string.profile_save).assertIsNotEnabled()
        click(R.string.onboarding_remove_contact)
        click(R.string.profile_save)
        compose.onNodeWithText("hr@example.invalid").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(OnboardingDetailsChanges(contacts = emptyList())), writes) }
    }

    @Test
    fun staffOnboardingCardShowsReadinessAndOpensApplication() {
        val application = UUID(0, 802)
        val item = StaffOnboarding(
            Onboarding(UUID(0, 803), application, "Android Engineer", java.time.LocalDate.of(2027, 1, 15),
                OnboardingStatus.Ready, Instant.EPOCH),
            UUID(0, 804), 2,
        )
        var opened: UUID? = null
        compose.setContent {
            StaffOnboardingDetailScreen(
                load = { AuthResult.Success(item) },
                onBack = {}, onLocalPermission = {}, onApplication = { opened = it },
            )
        }
        compose.onNodeWithText(item.summary.vacancyTitle).assertIsDisplayed()
        text(R.string.onboarding_ready).assertIsDisplayed()
        click(R.string.offer_open_application)
        compose.runOnIdle { assertEquals(application, opened) }
    }

    @Test
    fun recruiterCanRemoveEmailOptInAfterTransportRejection() {
        val application = UUID(0, 797)
        val message = ApplicationMessage(UUID(0, 798), application, null, MessageDirection.ToCandidate,
            "Next step", "Hello", Instant.EPOCH)
        val drafts = mutableListOf<MessageDraft>()
        compose.setContent {
            ApplicationMessagesScreen(
                AuthContext(UUID(0, 799), UUID(0, 800), UserRole.Hr, emptySet()),
                load = { page, _ -> AuthResult.Success(AccountPage(emptyList(), page, 20, 0)) },
                reply = { _, _ -> AuthResult.Failure(AuthIssue.Unexpected) },
                delivery = { AuthResult.Success(MessageDelivery(it, Instant.EPOCH)) },
                send = { draft ->
                    drafts += draft
                    if (draft.sendEmail) AuthResult.Failure(AuthIssue.MessageEmailUnavailable)
                    else AuthResult.Success(message)
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.message_compose)
        enter(R.string.message_template_subject, "Next step")
        enter(R.string.message_template_body, "Hello")
        text(R.string.message_send_email).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_send).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_email_unavailable).performScrollTo().assertIsDisplayed()
        text(R.string.message_send_email).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_send).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(MessageDraft.Text("Next step", "Hello", true), MessageDraft.Text("Next step", "Hello")), drafts) }
    }

    @Test
    fun communicationTimelineOpensFollowUpForTheEventMessage() {
        val message = UUID(0, 789)
        var opened: UUID? = null
        compose.setContent {
            CommunicationTimelineScreen(
                load = { page, _ -> AuthResult.Success(AccountPage(
                    listOf(CommunicationEvent(CommunicationEventKind.FollowUpScheduled, message, Instant.EPOCH, 1)),
                    page, 20, 1,
                )) },
                onBack = {}, onLocalPermission = {}, onFollowUp = { opened = it },
            )
        }
        text(R.string.communication_follow_up_scheduled).performScrollTo().assertIsDisplayed()
        click(R.string.tasks_follow_up_message)
        compose.runOnIdle { assertEquals(message, opened) }
    }

    @Test
    fun followUpConflictReloadsBeforeAnotherAction() {
        val task = MessageFollowUp(UUID(0, 770), UUID(0, 771), 1, Instant.now().plusSeconds(86_400), Instant.EPOCH, null)
        var reads = 0
        val changes = mutableListOf<FollowUpChange>()
        compose.setContent {
            MessageFollowUpScreen(
                load = {
                    reads++
                    AuthResult.Success(if (reads == 1) task else task.copy(version = 2, completedAt = Instant.EPOCH))
                },
                save = { change -> changes += change; AuthResult.Failure(AuthIssue.FollowUpChanged) },
                onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.follow_up_complete)
        text(R.string.follow_up_confirm).performClick()
        text(R.string.follow_up_changed).performScrollTo().assertIsDisplayed()
        text(R.string.follow_up_complete).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(2, reads)
            assertEquals(listOf(FollowUpChange(task, null)), changes)
        }
    }

    @Test
    fun invalidMentionKeepsCommentAndReloadsVacancyParticipants() {
        val recruiter = UUID(0, 756)
        val drafts = mutableListOf<CommentDraft>()
        compose.setContent {
            ApplicationCommentsScreen(
                load = { page, _ -> AuthResult.Success(AccountPage(emptyList(), page, 20, 0)) },
                loadParticipants = { AuthResult.Success(listOf(VacancyParticipant(recruiter, UserRole.Hr))) },
                create = { draft -> drafts += draft; AuthResult.Failure(AuthIssue.InvalidCommentMention) },
                onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.comment_add)
        text(R.string.comment_submit).assertIsNotEnabled()
        enter(R.string.comment_body, "Review tomorrow")
        text(R.string.comment_recruiter).performClick()
        text(R.string.comment_submit).performClick()
        text(R.string.comment_invalid_mention).assertIsDisplayed()
        compose.onNodeWithText("Review tomorrow").assertIsDisplayed()
        text(R.string.comment_submit).performClick()
        compose.runOnIdle {
            assertEquals(listOf(CommentDraft("Review tomorrow", setOf(recruiter)), CommentDraft("Review tomorrow")), drafts)
        }
    }

    @Test
    fun candidateCanReplyAndUnknownSendOutcomeReturnsToInbox() {
        val incoming = ApplicationMessage(UUID(0, 749), UUID(0, 750), null, MessageDirection.ToCandidate,
            "Interview follow-up", "Would this time work?", Instant.EPOCH)
        val replies = mutableListOf<String>()
        compose.setContent {
            ApplicationMessagesScreen(
                AuthContext(null, null, UserRole.Candidate, emptySet()),
                load = { page, _ -> AuthResult.Success(AccountPage(listOf(incoming), page, 20, 1)) },
                reply = { _, body -> replies += body; AuthResult.Failure(AuthIssue.Network) },
                delivery = { AuthResult.Success(MessageDelivery(it, Instant.EPOCH)) },
                onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.message_compose).assertDoesNotExist()
        compose.onNodeWithText(incoming.subject).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_reply).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_send).assertIsNotEnabled()
        enter(R.string.message_template_body, "Yes")
        text(R.string.message_send).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.message_unconfirmed).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf("Yes"), replies) }
    }

    @Test
    fun messageTemplateEditorBlocksUnknownVariables() {
        compose.setContent {
            MessageTemplateScreen(load = null, save = { _, _ -> AuthResult.Failure(AuthIssue.Unexpected) }, archive = null,
                onCreated = {}, onBack = {}, onLocalPermission = {})
        }
        enter(R.string.message_template_name, "Follow up")
        enter(R.string.message_template_subject, "Hello {{unknown}}")
        enter(R.string.message_template_body, "Thanks for applying.")
        text(R.string.message_template_invalid_variables).performScrollTo().assertIsDisplayed()
        text(R.string.message_template_save).performScrollTo().assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.message_template_subject)))
            .performScrollTo().performTextReplacement("Hello {{candidateName}}")
        text(R.string.message_template_save).performScrollTo().assertIsEnabled()
    }

    @Test
    fun deletingResumeRequiresConfirmationAndReturnsToTheList() {
        val document = ResumeDocument(UUID(0, 722), "synthetic.pdf", ResumeFormat.Pdf, 20,
            DocumentScanStatus.Pending, Instant.EPOCH)
        val deleted = mutableListOf<UUID>()
        var left = false
        compose.setContent {
            ResumeDocumentScreen(load = { AuthResult.Success(document) }, onBack = { left = true }, onLocalPermission = {},
                remove = { deleted += it.id; AuthResult.Success(Unit) })
        }
        text(R.string.resume_delete).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.auth_cancel).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(emptyList<UUID>(), deleted) }
        text(R.string.resume_delete).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertEquals(listOf(document.id), deleted)
            assertEquals(true, left)
        }
    }

    @Test
    fun cleanResumeEnablesDownloadAndRequiresExplicitSave() {
        val document = ResumeDocument(UUID(0, 714), "synthetic.pdf", ResumeFormat.Pdf, 1,
            DocumentScanStatus.Pending, Instant.EPOCH)
        var latest = document
        var downloads = 0
        compose.setContent {
            ResumeDocumentScreen(load = { AuthResult.Success(latest) }, onBack = {}, onLocalPermission = {},
                download = {
                    downloads++
                    AuthResult.Success(byteArrayOf(1))
                })
        }
        text(R.string.resume_scan_pending).performScrollTo().assertIsDisplayed()
        text(R.string.resume_download).assertDoesNotExist()
        compose.runOnIdle { latest = document.copy(scanStatus = DocumentScanStatus.Infected) }
        text(R.string.staff_reload).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.resume_scan_infected).performScrollTo().assertIsDisplayed()
        text(R.string.resume_download).assertDoesNotExist()
        compose.runOnIdle { latest = document.copy(scanStatus = DocumentScanStatus.Clean) }
        text(R.string.staff_reload).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.resume_download).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.resume_save_file).performScrollTo().assertIsDisplayed()
        text(R.string.resume_saved).assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, downloads) }
    }

    @Test
    fun resumeDetailsShowPendingScanAndRefreshMetadata() {
        val document = ResumeDocument(UUID(0, 712), "synthetic.pdf", ResumeFormat.Pdf, 123,
            DocumentScanStatus.Pending, Instant.EPOCH)
        var reads = 0
        compose.setContent {
            ResumeDocumentScreen(load = { reads++; AuthResult.Success(document) }, onBack = {}, onLocalPermission = {})
        }
        compose.onNodeWithText("synthetic.pdf", substring = true).performScrollTo().assertIsDisplayed()
        text(R.string.resume_scan_pending).performScrollTo().assertIsDisplayed()
        var baseline = 0
        compose.runOnIdle { baseline = reads }
        text(R.string.staff_reload).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.resume_scan_pending).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(baseline + 1, reads) }
    }

    @Test
    fun candidateOfferDeclineRequiresReasonAndRetriesWithSameKey() {
        val offer = CandidateOffer(UUID(0, 633), UUID(0, 634), 4, 1, OfferStatus.Sent,
            OfferTerms(5000, "KZT", "Hybrid"), LocalDate.parse("2099-10-21"), null, Instant.EPOCH, canRespond = true)
        val calls = mutableListOf<Pair<OfferResponseInput, UUID>>()
        compose.setContent {
            CandidateOfferDetailScreen(load = { AuthResult.Success(offer) }, onApplication = null, onBack = {},
                onLocalPermission = {}, send = { _, input, key ->
                    calls += input to key
                    if (calls.size == 1) AuthResult.Failure(AuthIssue.Network)
                    else AuthResult.Success(OfferResponseReceipt(offer.id, 5, 1, OfferStatus.Declined, Instant.EPOCH, input.reason, null))
                })
        }
        text(R.string.offer_decline).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.offer_decline_reason)))
            .performTextReplacement(" Other plans ")
        text(R.string.staff_confirm).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_accept).assertDoesNotExist()
        text(R.string.offer_response_retry_action).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_status_declined).performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(2, calls.size)
            assertEquals(calls.first(), calls.last())
            assertEquals(OfferResponseInput(OfferDecision.Decline, "Other plans"), calls.first().first)
        }
    }

    @Test
    fun candidateOfferFiltersResetPageAndOpenTheSelectedCard() {
        val sent = CandidateOffer(UUID(0, 630), UUID(0, 631), 4, 1, OfferStatus.Sent,
            OfferTerms(700000, "KZT", "Hybrid"), LocalDate.parse("2099-10-21"), null, Instant.EPOCH)
        val expired = sent.copy(id = UUID(0, 632), status = OfferStatus.Expired, terms = OfferTerms(800000, "KZT", "Remote"))
        val queries = mutableListOf<Pair<Int, CandidateOfferQuery>>()
        var opened: UUID? = null
        compose.setContent {
            CandidateOffersScreen(
                load = { page, query ->
                    queries += page to query
                    if (query.status == OfferStatus.Expired) AuthResult.Success(AccountPage(listOf(expired), page, 1, 1))
                    else AuthResult.Success(AccountPage(listOf(sent), page, 1, 2))
                },
                onOffer = { opened = it }, onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.auth_next_page).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.auth_previous_page).performScrollTo().assertIsDisplayed()
        text(R.string.candidate_offer_all_status).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_status_expired).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.auth_previous_page).assertDoesNotExist()
        text(R.string.vacancies_recent).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.vacancies_oldest).performSemanticsAction(SemanticsActions.OnClick)
        val compensation = context.getString(R.string.offer_template_compensation_value, 800000L, "KZT")
        compose.onNodeWithText(compensation).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertEquals(1 to CandidateOfferQuery(OfferStatus.Expired, CandidateOfferOrder.Oldest), queries.last())
            assertEquals(expired.id, opened)
        }
    }

    @Test
    fun deliveredCandidateOfferRefreshesStatusAndOpensItsOwnApplication() {
        val application = UUID(0, 627)
        val offer = CandidateOffer(UUID(0, 626), application, 4, 1, OfferStatus.Sent,
            OfferTerms(700000, "KZT", "Hybrid"), LocalDate.parse("2099-10-21"), null, Instant.EPOCH)
        var latest = offer
        var opened: UUID? = null
        compose.setContent {
            CandidateOfferDetailScreen(load = { AuthResult.Success(latest) }, onApplication = { opened = it },
                onBack = {}, onLocalPermission = {})
        }
        text(R.string.offer_status_sent).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { latest = offer.copy(status = OfferStatus.Expired) }
        text(R.string.staff_reload).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_status_expired).performScrollTo().assertIsDisplayed()
        text(R.string.offer_history).assertDoesNotExist()
        text(R.string.offer_open_application).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(application, opened) }
    }

    @Test
    fun offerReturnRequiresReasonAndConflictReloadsBeforeAnotherDecision() {
        val id = UUID(0, 605)
        val actions = setOf(OfferApprovalAction.Approve, OfferApprovalAction.Return)
        val input = StaffOffer(id, UUID(0, 606), 2, 1, OfferStatus.PendingApproval,
            OfferTerms(100000, "KZT", "Hybrid"), LocalDate.parse("2099-10-11"),
            null, null, false, actions)
        var current = input
        val writes = mutableListOf<Triple<Int, OfferApprovalAction, String?>>()
        compose.setContent {
            StaffOfferDetailScreen(
                load = { AuthResult.Success(current) }, onEdit = null,
                onHistory = {}, onBack = {}, onLocalPermission = {}, allowed = actions,
                change = { offer, action, reason ->
                    writes += Triple(offer.version, action, reason)
                    current = input.copy(version = 3, status = OfferStatus.Approved, approvalActions = emptySet())
                    AuthResult.Failure(AuthIssue.Conflict)
                },
            )
        }
        text(R.string.offer_approval_return).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.offer_return_reason)))
            .performTextReplacement(" Clarify dates ")
        text(R.string.staff_confirm).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_approval_conflict).performScrollTo().assertIsDisplayed()
        text(R.string.offer_status_approved).performScrollTo().assertIsDisplayed()
        text(R.string.offer_approval_return).assertDoesNotExist()
        text(R.string.offer_approval_approve).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(Triple(2, OfferApprovalAction.Return, "Clarify dates")), writes) }
    }

    @Test
    fun offerDraftRetryKeepsSelectedRevisionAndTheOriginalCreateKey() {
        val application = UUID(0, 579)
        val offer = UUID(0, 580)
        val template = OfferTemplate(VersionedTemplateRef(UUID(0, 581), 3), Instant.EPOCH,
            OfferTemplateDraft("Engineer offer", 100000, "KZT", "Hybrid work"))
        val attempts = mutableListOf<Pair<CreateStaffOffer, UUID>>()
        var saved: UUID? = null
        compose.setContent {
            OfferDraftScreen(
                application, template, existing = null,
                create = { command, key ->
                    attempts += command to key
                    if (attempts.size == 1) AuthResult.Failure(AuthIssue.Network)
                    else AuthResult.Success(StaffOffer(offer, application, 1, 1, OfferStatus.Draft, template.draft.terms,
                        command.changes.startDate, command.changes.expiresAt, template.ref, canEditDraft = true))
                },
                update = null, onSaved = { saved = it }, onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.offer_save).performScrollTo().assertIsNotEnabled()
        val start = compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.offer_start_input)))
        start.performScrollTo().performTextReplacement("2099-05-31")
        text(R.string.offer_save).performScrollTo().assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.offer_retry_same).performScrollTo().assertIsDisplayed()
        text(R.string.offer_start_input).assertIsNotEnabled()
        text(R.string.auth_retry).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {
            assertEquals(offer, saved)
            assertEquals(2, attempts.size)
            assertEquals(attempts[0], attempts[1])
            assertEquals(template.ref, attempts[0].first.template)
            assertEquals(null, attempts[0].first.changes.terms)
        }
    }

    @Test
    fun offerTemplateHistoryAndEditorGuardArchiveAndInvalidCompensation() {
        val id = UUID(0, 543)
        val draft = OfferTemplateDraft("Current offer", 250000, "KZT", "Hybrid work")
        val archived = mutableListOf<VersionedTemplateRef>()
        compose.setContent {
            com.example.mobileapp.feature.offers.OfferTemplateScreen(
                load = { version -> AuthResult.Success(OfferTemplate(
                    VersionedTemplateRef(id, version ?: 2), Instant.EPOCH,
                    if (version == null) draft else draft.copy(name = "Previous offer"),
                )) },
                save = { _, _ -> AuthResult.Failure(AuthIssue.Unexpected) },
                archive = { ref ->
                    archived += ref
                    AuthResult.Success(Unit)
                },
                onCreated = {}, onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.templates_previous).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Previous offer").performScrollTo().assertIsDisplayed()
        text(R.string.templates_edit).assertDoesNotExist()
        text(R.string.templates_archive).assertDoesNotExist()
        text(R.string.templates_latest).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Current offer").performScrollTo().assertIsDisplayed()
        text(R.string.templates_edit).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.offer_template_compensation)))
            .performScrollTo().performTextReplacement("9223372036854775808")
        text(R.string.offer_template_save).performScrollTo().assertIsNotEnabled()
        text(R.string.offer_template_compensation_invalid).performScrollTo().assertIsDisplayed()
        text(R.string.auth_cancel).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.templates_archive).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(listOf(VersionedTemplateRef(id, 2)), archived) }
    }

    @Test
    fun assessmentTemplateHistoryIsReadOnlyAndConflictReloadsLatest() {
        val id = UUID(0, 506)
        val base = AssessmentTemplateDraft(name = "Current template", instructions = "Write an answer",
            questions = listOf(AssessmentQuestion(UUID(0, 507), "Question")),
            criteria = listOf(AssessmentCriterion(UUID(0, 508), "Clarity", 5)))
        var current = AssessmentTemplate(AssessmentTemplateRef(id, 2), Instant.EPOCH, base)
        val requested = mutableListOf<Int?>()
        val writes = mutableListOf<AssessmentTemplateRef?>()
        compose.setContent {
            com.example.mobileapp.feature.assessments.AssessmentTemplateScreen(
                load = { version ->
                    requested += version
                    AuthResult.Success(if (version == null) current else current.copy(
                        ref = AssessmentTemplateRef(id, version), draft = base.copy(name = "Old template")))
                },
                save = { ref, _ ->
                    writes += ref
                    current = current.copy(ref = AssessmentTemplateRef(id, 3), draft = base.copy(name = "Updated remotely"))
                    AuthResult.Failure(AuthIssue.Conflict)
                },
                archive = { AuthResult.Success(Unit) },
                onCreated = {}, onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.templates_previous)
        compose.onNodeWithText("Old template").performScrollTo().assertIsDisplayed()
        text(R.string.templates_edit).assertDoesNotExist()
        text(R.string.templates_archive).assertDoesNotExist()
        click(R.string.templates_latest)
        click(R.string.templates_edit)
        text(R.string.assessment_template_save).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.assessment_template_conflict).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Updated remotely").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(listOf(null, 1, null, null), requested)
            assertEquals(listOf(AssessmentTemplateRef(id, 2)), writes)
        }
    }

    @Test
    fun interviewerNeedsReasonToCorrectLockedEvaluation() {
        val id = UUID(0, 501)
        val member = UUID(0, 502)
        val criterion = UUID(0, 503)
        val interview = Interview(id, UUID(0, 504), Instant.EPOCH, Instant.EPOCH.plusSeconds(1800),
            InterviewStatus.Completed, InterviewMode.InPerson, "Room", 4, emptySet())
        val plan = InterviewPlan(id, 4, 2, InterviewPlanDraft(emptyList(), listOf(InterviewCriterion(criterion, "Reasoning", emptySet()))))
        val outcome = EvaluationOutcome(EvaluationDecision.Hold, "Review later", null, emptyList(), Instant.EPOCH)
        var evaluation = InterviewEvaluation(UUID(0, 505), id, member, EvaluationDraft(mapOf(criterion to 4), "Notes"), EvaluationStatus.Locked, 3)
        var sentReason: String? = null
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewEvaluationScreen(
                membership = member, loadInterview = { AuthResult.Success(interview) }, loadPlan = { AuthResult.Success(plan) },
                loadRound = { AuthResult.Success(EvaluationRound(id, 2, 2, outcome, listOf(evaluation))) },
                save = { previous, draft, reason ->
                    assertEquals(3, previous?.version)
                    sentReason = reason
                    evaluation = evaluation.copy(draft = draft, version = 4)
                    AuthResult.Success(evaluation)
                },
                submit = null, onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.evaluation_revision_title)
        compose.onNodeWithText("5").performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_revision_save).assertIsNotEnabled()
        enter(R.string.evaluation_revision_reason, "Reviewed recording")
        text(R.string.evaluation_revision_save).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_locked).performScrollTo().assertIsDisplayed()
        text(R.string.evaluation_revision_reason).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals("Reviewed recording", sentReason)
            assertEquals(mapOf(criterion to 5), evaluation.draft.scores)
        }
    }

    @Test
    fun managerClosesRoundWithOverrideOnlyAfterMissingEvaluationsResponse() {
        val id = UUID(0, 491)
        val criterion = InterviewCriterion(UUID(0, 492), "Reasoning", setOf(UUID(0, 493)))
        val interview = Interview(id, UUID(0, 494), Instant.EPOCH, Instant.EPOCH.plusSeconds(1800),
            InterviewStatus.Completed, InterviewMode.InPerson, "Room", 4, emptySet())
        val plan = InterviewPlan(id, 4, 2, InterviewPlanDraft(emptyList(), listOf(criterion)))
        var round = EvaluationRound(id, 2, 1, null, emptyList())
        val requests = mutableListOf<EvaluationClosure>()
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewEvaluationScreen(
                membership = null, loadInterview = { AuthResult.Success(interview) }, loadPlan = { AuthResult.Success(plan) },
                loadRound = { AuthResult.Success(round) }, save = null, submit = null,
                close = { source, closure ->
                    assertEquals(1, source.version)
                    requests += closure
                    if (closure.overrideReason == null) AuthResult.Failure(AuthIssue.EvaluationsMissing)
                    else {
                        round = round.copy(version = 2, outcome = EvaluationOutcome(closure.decision, closure.reason,
                            closure.overrideReason, criterion.membershipIds.toList(), Instant.EPOCH))
                        AuthResult.Success(round)
                    }
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.evaluation_close)
        click(R.string.evaluation_choose_decision)
        text(R.string.evaluation_advance).performSemanticsAction(SemanticsActions.OnClick)
        enter(R.string.evaluation_decision_reason, "Criteria met")
        text(R.string.evaluation_override_reason).assertDoesNotExist()
        text(R.string.evaluation_close_review).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_missing).performScrollTo().assertIsDisplayed()
        enter(R.string.evaluation_override_reason, "Panel member is unavailable")
        text(R.string.evaluation_close_review).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_round_closed).performScrollTo().assertIsDisplayed()
        text(R.string.evaluation_close_review).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(
                EvaluationClosure(EvaluationDecision.Advance, "Criteria met"),
                EvaluationClosure(EvaluationDecision.Advance, "Criteria met", "Panel member is unavailable"),
            ), requests)
        }
    }

    @Test
    fun evaluationNeedsSavedScoresAndCommentBeforeSubmit() {
        val id = UUID(0, 480)
        val member = UUID(0, 481)
        val criterion = UUID(0, 482)
        val interview = Interview(id, UUID(0, 483), Instant.EPOCH, Instant.EPOCH.plusSeconds(1800),
            InterviewStatus.Completed, InterviewMode.InPerson, "Room", 4, emptySet())
        val plan = InterviewPlan(id, 4, 2, InterviewPlanDraft(emptyList(), listOf(InterviewCriterion(criterion, "Reasoning", emptySet()))))
        var own: InterviewEvaluation? = null
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewEvaluationScreen(
                membership = member,
                loadInterview = { AuthResult.Success(interview) },
                loadPlan = { AuthResult.Success(plan) },
                loadRound = { AuthResult.Success(EvaluationRound(id, 2, 1, null, listOfNotNull(own))) },
                save = { _, draft, _ ->
                    val saved = InterviewEvaluation(UUID(0, 484), id, member, draft, EvaluationStatus.Draft, 1)
                    own = saved
                    AuthResult.Success(saved)
                },
                submit = { evaluation ->
                    val submitted = evaluation.copy(status = EvaluationStatus.Submitted, version = 2)
                    own = submitted
                    AuthResult.Success(submitted)
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.evaluation_submit).assertIsNotEnabled()
        compose.onNodeWithText("4").performSemanticsAction(SemanticsActions.OnClick)
        enter(R.string.evaluation_comment, "Clear reasoning")
        text(R.string.evaluation_submit).assertIsNotEnabled()
        text(R.string.evaluation_save).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_submit).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.staff_confirm).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.evaluation_submitted).performScrollTo().assertIsDisplayed()
        text(R.string.evaluation_save).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(mapOf(criterion to 4), own?.draft?.scores)
            assertEquals("Clear reasoning", own?.draft?.comment)
        }
    }

    @Test
    fun interviewPlanAssignsPanelMemberBeforeSavingCriterion() {
        val id = UUID(0, 462)
        val panelist = UUID(0, 463)
        var source = Interview(id, UUID(0, 464), null, null, InterviewStatus.Scheduled, InterviewMode.InPerson,
            "Room 1", 4, setOf("editPlan"), listOf(panelist))
        var plan = InterviewPlan(id, 4, null, InterviewPlanDraft(emptyList(), emptyList()))
        var saved: InterviewPlanDraft? = null
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewPlanScreen(
                loadPlan = { AuthResult.Success(plan) },
                loadInterview = { AuthResult.Success(source) },
                save = { interview, draft ->
                    assertEquals(4, interview.version)
                    saved = draft
                    source = source.copy(version = 5)
                    plan = InterviewPlan(id, 5, 5, draft)
                    AuthResult.Success(plan)
                },
                onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.interview_plan_empty).assertIsDisplayed()
        click(R.string.interview_plan_edit)
        click(R.string.interview_plan_add_question)
        enter(R.string.interview_plan_question, "Describe a trade-off")
        click(R.string.interview_plan_add_criterion)
        enter(R.string.interview_plan_criterion, "Reasoning")
        text(R.string.interview_plan_save).assertIsNotEnabled()
        compose.onNodeWithText(panelist.toString()).performSemanticsAction(SemanticsActions.OnClick)
        text(R.string.interview_plan_save).assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitUntil(10_000) { saved != null }
        text(R.string.interview_plan_edit).assertExists()
        compose.onNodeWithText("Reasoning").performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(setOf(panelist), checkNotNull(saved).criteria.single().membershipIds)
            assertEquals(listOf("Describe a trade-off"), checkNotNull(saved).questions)
        }
    }

    @Test
    fun interviewVersionConflictReloadsAndRequiresExplicitReview() {
        val start = Instant.parse("2099-12-07T04:00:00Z")
        val previous = Interview(UUID(0, 455), UUID(0, 456), start, start.plusSeconds(1800),
            InterviewStatus.Scheduled, InterviewMode.InPerson, "Room 1", 3, setOf("confirm", "cancel", "complete"))
        var current = previous
        val confirmedVersions = mutableListOf<Int>()
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewDetails(
                load = { AuthResult.Success(current) },
                role = UserRole.Candidate,
                applyChange = { source, change ->
                    assertEquals(InterviewAction.Confirm, change.action)
                    confirmedVersions += source.version
                    if (source.version == 3) {
                        current = current.copy(version = 4, startAt = start.plusSeconds(3600), endAt = start.plusSeconds(5400))
                        AuthResult.Failure(AuthIssue.InterviewVersionConflict)
                    } else {
                        current = current.copy(version = 5, status = InterviewStatus.Confirmed, allowedActions = setOf("cancel"))
                        AuthResult.Success(Unit)
                    }
                },
                onApplication = null, onBack = {}, onLocalPermission = {},
            )
        }
        text(R.string.interview_action_complete).assertDoesNotExist()
        click(R.string.interview_action_confirm)
        click(R.string.staff_confirm)
        text(R.string.interview_version_conflict).performScrollTo().assertIsDisplayed()
        text(R.string.staff_confirm).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(3), confirmedVersions) }
        click(R.string.interview_action_confirm)
        click(R.string.staff_confirm)
        text(R.string.interviews_confirmed).performScrollTo().assertIsDisplayed()
        text(R.string.interview_action_confirm).assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(3, 4), confirmedVersions) }
    }

    @Test
    fun hrOffersSlotsAndPublishesFromUnscheduledInterview() {
        val source = StaffApplication(UUID(0, 446), UUID(0, 447), "Engineering", UUID(0, 448), "Candidate",
            null, ApplicationStage.Interview, null, Instant.EPOCH, version = 1)
        val id = UUID(0, 449)
        val member = UUID(0, 450)
        var draft: InterviewSchedule? = null
        val interview = mutableStateOf<Interview?>(null)
        var slot: InterviewSlot? = null
        compose.setContent {
            if (interview.value == null) com.example.mobileapp.feature.account.ScheduleInterviewScreen(
                load = { AuthResult.Success(source) },
                submit = {
                    draft = it
                    AuthResult.Success(Interview(id, source.id, it.startAt, it.endAt, InterviewStatus.Scheduled,
                        it.mode, it.location, 1, emptySet()))
                },
                onScheduled = {
                    val saved = checkNotNull(draft)
                    interview.value = Interview(it, source.id, saved.startAt, saved.endAt, InterviewStatus.Scheduled,
                        saved.mode, saved.location, 1, emptySet())
                },
                onBack = {}, onLocalPermission = {},
            )
            else com.example.mobileapp.feature.account.InterviewSlotsRoute(
                loadInterview = { AuthResult.Success(checkNotNull(interview.value)) },
                loadSlots = { page -> AuthResult.Success(AccountPage(listOfNotNull(slot), page, 20, if (slot == null) 0 else 1)) },
                book = null, onBack = {}, onLocalPermission = {},
                publish = { start, end ->
                    val published = InterviewSlot(UUID(0, 451), start, end, false, 1)
                    slot = published
                    AuthResult.Success(published)
                },
            )
        }
        click(R.string.interviews_schedule_offer_slots)
        text(R.string.interviews_schedule_start).assertDoesNotExist()
        enter(R.string.interviews_join, "https://example.test/meet")
        enter(R.string.interviews_participants, member.toString())
        click(R.string.interviews_schedule_save)
        click(R.string.interview_slot_publish)
        text(R.string.interview_slot_published_unavailable).performScrollTo().assertIsDisplayed()
        text(R.string.interview_slot_unavailable).performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(null, checkNotNull(draft).startAt)
            assertEquals(null, checkNotNull(draft).endAt)
            assertTrue(checkNotNull(slot).endAt > checkNotNull(slot).startAt)
        }
    }

    @Test
    fun bookingConflictReloadsSlotsAndRemovesUnavailableAction() {
        val slot = InterviewSlot(UUID(0, 438), Instant.EPOCH, Instant.EPOCH.plusSeconds(1800), true, 1)
        var attempts = 0
        compose.setContent {
            com.example.mobileapp.feature.account.InterviewSlotsScreen(
                load = { page -> AuthResult.Success(AccountPage(listOf(slot.copy(available = attempts == 0)), page, 20, 1)) },
                book = { attempts++; AuthResult.Failure(AuthIssue.InterviewSlotTaken) },
                onBooked = {}, onBack = {}, onLocalPermission = {},
            )
        }
        click(R.string.interview_slot_book)
        assertEquals(0, attempts)
        text(R.string.staff_confirm).performClick()
        text(R.string.interview_slot_taken).assertIsDisplayed()
        text(R.string.interview_slot_unavailable).assertIsDisplayed()
        text(R.string.interview_slot_book).assertDoesNotExist()
        assertEquals(1, attempts)
    }

    private fun mount(
        backend: FixtureAuth,
        savedToken: String? = null,
        vacancies: VacanciesViewModel? = null,
        staffVacancies: StaffVacanciesViewModel? = null,
        applications: CandidateApplicationsViewModel? = null,
        staffApplications: StaffApplicationsViewModel? = null,
        clock: () -> Long = android.os.SystemClock::elapsedRealtime,
    ) {
        val storage = object : SessionTokenStore {
            private var token = savedToken
            override suspend fun read() = token
            override suspend fun save(token: String) { this.token = token }
            override suspend fun clear() { token = null }
        }
        val serviceRepository = object : ServiceStatusRepository {
            override suspend fun check() = ServiceStatus.Available
        }
        val service = ServiceStatusViewModel(serviceRepository) { true }
        val appearance = AppearanceViewModel(AppearancePreferences(context))
        val model = AuthViewModel(SessionManager(backend, storage, clock), SavedStateHandle())
        compose.setContent { SmartHireApp(service, appearance, model, {}, {}, {}, vacancies, staffVacancies, applications, staffApplications) }
    }

    private fun text(id: Int) = compose.onNodeWithText(context.getString(id))

    private fun click(id: Int) {
        text(id).performScrollTo().performClick()
    }

    private fun enter(id: Int, value: String) {
        compose.onNode(hasSetTextAction() and hasText(context.getString(id))).performScrollTo().performTextInput(value)
    }

    private class FixtureAuth : AuthRepository {
        var contextRole = UserRole.Candidate
        var allowedActions: Set<String> = emptySet()
        var staff: List<OrganizationMember> = emptyList()
        var revokedMembership: UUID? = null
        var candidateDetails: CandidateDetails? = null
        var departmentItems: List<Department> = emptyList()
        var profileName = "Synthetic"
        var consentItems: List<Consent> = emptyList()
        var revokedConsent: UUID? = null
        var lastPreferencesUpdate: PreferencesUpdate? = null
        var nextRole = UserRole.Hr
        var interviewItems: List<Interview> = emptyList()
        var lastInterviewWindow: InterviewWindow? = null
        var notificationPages = emptyMap<Int, List<AccountNotification>>()
        var notificationTotal = 0L
        var taskItems: List<AccountTask> = emptyList()
        val taskQueries = mutableListOf<Pair<Int, Boolean>>()
        var registrations = 0
        var switchedTo: UUID? = null
        var refreshFailure: AuthResult.Failure? = null

        override suspend fun login(email: String, password: String, membershipId: UUID?) = issued(contextRole)

        override suspend fun register(email: String, password: String, displayName: String): AuthResult<IssuedSession> {
            registrations++
            return issued(UserRole.Candidate)
        }

        override suspend fun acceptInvitation(token: String, password: String, displayName: String) = issued(UserRole.Hr)

        override suspend fun requestPasswordReset(email: String) = AuthResult.Success(Unit)

        override suspend fun resetPassword(token: String, password: String) = AuthResult.Success(Unit)

        override suspend fun profile(accessToken: String): AuthResult<AccountProfile> {
            val session = (issued(contextRole) as AuthResult.Success).value
            val account = session.account.copy(user = session.account.user.copy(displayName = profileName))
            return AuthResult.Success(AccountProfile(account, allowedActions, candidateDetails))
        }

        override suspend fun updateCandidateDetails(accessToken: String, details: CandidateDetails): AuthResult<AccountProfile> {
            candidateDetails = details
            return profile(accessToken)
        }

        override suspend fun updateProfile(accessToken: String, displayName: String): AuthResult<AccountProfile> {
            profileName = displayName
            return profile(accessToken)
        }

        override suspend fun preferences(accessToken: String) =
            AuthResult.Success(AccountPreferences("ru", "UTC", false, false))

        override suspend fun updatePreferences(accessToken: String, change: PreferencesUpdate): AuthResult<AccountPreferences> {
            lastPreferencesUpdate = change
            return AuthResult.Success(AccountPreferences("ru", "UTC", false, change.emailEnabled ?: false))
        }

        override suspend fun consents(accessToken: String, page: Int) =
            AuthResult.Success(AccountPage(consentItems, page, 20, consentItems.size.toLong()))

        override suspend fun revokeConsent(accessToken: String, id: UUID): AuthResult<Unit> {
            revokedConsent = id
            consentItems = consentItems.map { if (it.id == id) it.copy(revokedAt = Instant.EPOCH.plusSeconds(1)) else it }
            return AuthResult.Success(Unit)
        }

        override suspend fun interviews(accessToken: String, role: UserRole, page: Int, window: InterviewWindow): AuthResult<AccountPage<Interview>> {
            lastInterviewWindow = window
            val items = interviewItems.filter {
                val start = it.startAt
                (window.from == null || (start != null && start >= window.from)) &&
                    (window.to == null || (start != null && start < window.to))
            }
            return AuthResult.Success(AccountPage(items, page, 20, items.size.toLong()))
        }

        override suspend fun interviewSlots(accessToken: String, role: UserRole, id: UUID, page: Int) =
            AuthResult.Success(AccountPage(emptyList<InterviewSlot>(), page, 20, 0))
        override suspend fun bookInterview(accessToken: String, role: UserRole, id: UUID, slot: InterviewSlot, key: UUID) =
            AuthResult.Failure(AuthIssue.Forbidden)

        override suspend fun candidateComparison(accessToken: String, context: AuthContext, vacancyId: UUID, template: AssessmentTemplateRef,
            page: Int, query: CandidateComparisonQuery): AuthResult<CandidateComparison> = AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun assessments(accessToken: String, context: AuthContext, page: Int, applicationId: UUID?, status: AssessmentStatus?) =
            AuthResult.Success(AccountPage(emptyList<AssessmentSummary>(), page, 20, 0))

        override suspend fun assessment(accessToken: String, context: AuthContext, id: UUID): AuthResult<AssessmentDetails> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun assignAssessment(accessToken: String, context: AuthContext, assignment: AssessmentAssignment): AuthResult<AssessmentSummary> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun submitAssessment(accessToken: String, context: AuthContext, detail: AssessmentDetails, answers: List<AssessmentAnswer>): AuthResult<AssessmentSummary> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun reviewAssessment(accessToken: String, context: AuthContext, detail: AssessmentDetails, review: AssessmentReviewDraft): AuthResult<AssessmentSummary> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun cancelAssessment(accessToken: String, context: AuthContext, assessment: AssessmentSummary, reason: String): AuthResult<AssessmentSummary> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun changeOfferApproval(accessToken: String, context: AuthContext, source: StaffOffer, action: OfferApprovalAction, reason: String?): AuthResult<StaffOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun resumeDocuments(accessToken: String, context: AuthContext, page: Int): AuthResult<AccountPage<ResumeDocument>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun onboardingDocuments(accessToken: String, context: AuthContext, onboarding: UUID, page: Int): AuthResult<AccountPage<ResumeDocument>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun resumeDocument(accessToken: String, context: AuthContext, id: UUID, onboarding: UUID?): AuthResult<ResumeDocument> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun deleteResume(accessToken: String, context: AuthContext, id: UUID): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun downloadResume(accessToken: String, context: AuthContext, document: ResumeDocument): AuthResult<ByteArray> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun uploadResume(accessToken: String, context: AuthContext, owner: UUID, file: ResumeUpload, onProgress: (Int) -> Unit, onboarding: UUID?): AuthResult<ResumeDocument> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun sendOffer(accessToken: String, context: AuthContext, source: StaffOffer): AuthResult<StaffOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun respondToOffer(accessToken: String, context: AuthContext, source: CandidateOffer, input: OfferResponseInput, key: UUID): AuthResult<OfferResponseReceipt> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun candidateOffers(accessToken: String, context: AuthContext, page: Int, application: UUID?, query: CandidateOfferQuery): AuthResult<AccountPage<CandidateOffer>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun candidateOffer(accessToken: String, context: AuthContext, id: UUID): AuthResult<CandidateOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun staffOffers(accessToken: String, context: AuthContext, application: UUID, page: Int): AuthResult<AccountPage<StaffOffer>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun staffOffer(accessToken: String, context: AuthContext, application: UUID, id: UUID): AuthResult<StaffOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun offerRevisions(accessToken: String, context: AuthContext, id: UUID, page: Int): AuthResult<AccountPage<OfferRevision>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun createStaffOffer(accessToken: String, context: AuthContext, command: CreateStaffOffer, key: UUID): AuthResult<StaffOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun updateStaffOffer(accessToken: String, context: AuthContext, source: StaffOffer, changes: OfferChanges): AuthResult<StaffOffer> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun applicationComments(accessToken: String, context: AuthContext, application: UUID, page: Int, query: MessageQuery): AuthResult<AccountPage<ApplicationComment>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun createApplicationComment(accessToken: String, context: AuthContext, application: UUID, draft: CommentDraft): AuthResult<ApplicationComment> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun applicationMessages(accessToken: String, context: AuthContext, application: UUID?, page: Int, query: MessageQuery): AuthResult<AccountPage<ApplicationMessage>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun sendApplicationMessage(accessToken: String, context: AuthContext, application: UUID, draft: MessageDraft): AuthResult<ApplicationMessage> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun replyToMessage(accessToken: String, context: AuthContext, source: ApplicationMessage, body: String): AuthResult<ApplicationMessage> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun hiringOverview(accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter): AuthResult<HiringOverview> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun hiringFunnel(accessToken: String, context: AuthContext, filter: HiringAnalyticsFilter): AuthResult<HiringFunnel> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun candidateOnboardings(accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery): AuthResult<AccountPage<Onboarding>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun staffOnboardings(accessToken: String, context: AuthContext, page: Int, query: OnboardingQuery): AuthResult<AccountPage<StaffOnboarding>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun onboardingTasks(accessToken: String, context: AuthContext, id: UUID, page: Int, query: OnboardingTaskQuery): AuthResult<AccountPage<OnboardingTask>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun createOnboardingTask(accessToken: String, context: AuthContext, id: UUID, task: NewOnboardingTask): AuthResult<OnboardingTask> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun setOnboardingTaskCompletion(accessToken: String, context: AuthContext, id: UUID, task: OnboardingTask, completed: Boolean): AuthResult<OnboardingTask> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun onboardingTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: OnboardingTemplateOrder): AuthResult<AccountPage<OnboardingTemplateSummary>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun onboardingTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<OnboardingTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveOnboardingTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OnboardingTemplateDraft): AuthResult<OnboardingTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun archiveOnboardingTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun applyOnboardingTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int, ref: VersionedTemplateRef): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun confirmOnboardingStart(accessToken: String, context: AuthContext, source: StaffOnboarding): AuthResult<StaffOnboarding> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun recordOnboardingNoShow(accessToken: String, context: AuthContext, source: StaffOnboarding, reason: String): AuthResult<StaffOnboarding> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun updateOnboarding(accessToken: String, context: AuthContext, source: StaffOnboarding,
            changes: OnboardingDetailsChanges): AuthResult<StaffOnboarding> = AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun staffOnboarding(accessToken: String, context: AuthContext, id: UUID): AuthResult<StaffOnboarding> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun communicationTimeline(accessToken: String, context: AuthContext, application: UUID, page: Int,
            order: CommunicationOrder): AuthResult<AccountPage<CommunicationEvent>> = AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun messageFollowUp(accessToken: String, context: AuthContext, message: MessageRef): AuthResult<MessageFollowUp?> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveMessageFollowUp(accessToken: String, context: AuthContext, message: MessageRef, change: FollowUpChange): AuthResult<MessageFollowUp> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun messageDelivery(accessToken: String, context: AuthContext, id: UUID): AuthResult<MessageDelivery> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun messageTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: MessageTemplateOrder): AuthResult<AccountPage<MessageTemplateSummary>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun messageTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<MessageTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveMessageTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: MessageTemplateDraft): AuthResult<MessageTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun archiveMessageTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun offerTemplates(accessToken: String, context: AuthContext, page: Int, search: String, order: OfferTemplateOrder): AuthResult<AccountPage<OfferTemplateSummary>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun offerTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<OfferTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveOfferTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef?, draft: OfferTemplateDraft): AuthResult<OfferTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun archiveOfferTemplate(accessToken: String, context: AuthContext, ref: VersionedTemplateRef): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun assessmentTemplates(accessToken: String, context: AuthContext, page: Int, query: AssessmentTemplateQuery): AuthResult<AccountPage<AssessmentTemplateSummary>> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun assessmentTemplate(accessToken: String, context: AuthContext, id: UUID, version: Int?): AuthResult<AssessmentTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveAssessmentTemplate(accessToken: String, context: AuthContext, ref: AssessmentTemplateRef?, draft: AssessmentTemplateDraft): AuthResult<AssessmentTemplate> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun archiveAssessmentTemplate(accessToken: String, context: AuthContext, ref: AssessmentTemplateRef): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun closeEvaluationRound(accessToken: String, context: AuthContext, round: EvaluationRound, closure: EvaluationClosure): AuthResult<EvaluationRound> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun evaluationRound(accessToken: String, context: AuthContext, id: UUID): AuthResult<EvaluationRound> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun saveEvaluation(accessToken: String, context: AuthContext, id: UUID, previous: InterviewEvaluation?, draft: EvaluationDraft, revisionReason: String?): AuthResult<InterviewEvaluation> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun submitEvaluation(accessToken: String, context: AuthContext, evaluation: InterviewEvaluation): AuthResult<InterviewEvaluation> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun interviewPlan(accessToken: String, role: UserRole, id: UUID): AuthResult<InterviewPlan> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun updateInterviewPlan(accessToken: String, role: UserRole, interview: Interview, draft: InterviewPlanDraft): AuthResult<InterviewPlan> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun changeInterview(accessToken: String, role: UserRole, interview: Interview, change: InterviewChange): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun publishInterviewSlot(accessToken: String, role: UserRole, id: UUID, start: Instant, end: Instant): AuthResult<InterviewSlot> =
            AuthResult.Failure(AuthIssue.Unexpected)

        override suspend fun scheduleInterview(accessToken: String, role: UserRole, draft: InterviewSchedule): AuthResult<Interview> =
            AuthResult.Failure(AuthIssue.Forbidden)

        override suspend fun interview(accessToken: String, role: UserRole, id: UUID): AuthResult<Interview> =
            interviewItems.firstOrNull { it.id == id }?.let { AuthResult.Success(it) } ?: AuthResult.Failure(AuthIssue.NotFound)

        override suspend fun notifications(accessToken: String, page: Int) =
            AuthResult.Success(AccountPage(notificationPages[page].orEmpty(), page, 20, notificationTotal))

        override suspend fun tasks(accessToken: String, role: UserRole, page: Int, overdueOnly: Boolean): AuthResult<AccountPage<AccountTask>> {
            taskQueries += page to overdueOnly
            val visible = taskItems.filter { !overdueOnly || it.overdue }
            return AuthResult.Success(AccountPage(visible, page, 20, visible.size.toLong()))
        }

        override suspend fun memberships(accessToken: String, page: Int) = AuthResult.Success(
            AccountPage(listOf(Membership(MEMBERSHIP, UUID(0, 3), "Synthetic organization", UserRole.Interviewer)), page, 20, 1),
        )

        override suspend fun organization(accessToken: String, id: UUID): AuthResult<Organization> =
            AuthResult.Success(Organization(id, "Synthetic organization", 1))

        override suspend fun departments(accessToken: String, id: UUID, page: Int) =
            AuthResult.Success(AccountPage(departmentItems, page, 20, departmentItems.size.toLong()))

        override suspend fun createDepartment(accessToken: String, id: UUID, name: String, parentId: UUID?): AuthResult<Unit> {
            departmentItems = departmentItems + Department(MEMBERSHIP, parentId, name, 1)
            return AuthResult.Success(Unit)
        }

        override suspend fun updateDepartment(accessToken: String, id: UUID, departmentId: UUID, name: String, parentId: UUID?, version: Int) =
            AuthResult.Success(Unit)

        override suspend fun organizationMembers(accessToken: String, id: UUID, page: Int) =
            AuthResult.Success(AccountPage(staff, page, 20, staff.size.toLong()))

        override suspend fun createMembership(accessToken: String, id: UUID, userId: UUID, role: UserRole, departmentId: UUID?) =
            AuthResult.Success(Unit)

        override suspend fun updateMembership(accessToken: String, id: UUID, memberId: UUID, role: UserRole, departmentId: UUID?, version: Int) =
            AuthResult.Success(Unit)

        override suspend fun revokeMembership(accessToken: String, id: UUID, memberId: UUID): AuthResult<Unit> {
            revokedMembership = memberId
            staff = staff.filterNot { it.id == memberId }
            return AuthResult.Success(Unit)
        }

        override suspend fun renameOrganization(accessToken: String, id: UUID, name: String, version: Int): AuthResult<Organization> =
            AuthResult.Failure(AuthIssue.Forbidden)

        override suspend fun inviteStaff(accessToken: String, id: UUID, email: String, role: UserRole): AuthResult<Unit> =
            AuthResult.Failure(AuthIssue.Forbidden)

        override suspend fun refresh(refreshToken: String) = refreshFailure ?: issued(contextRole)

        override suspend fun switchContext(accessToken: String, membershipId: UUID?): AuthResult<IssuedSession> {
            switchedTo = membershipId
            return issued(nextRole, membershipId)
        }

        override suspend fun logout(accessToken: String, all: Boolean) = AuthResult.Success(Unit)

        override suspend fun sessions(accessToken: String, page: Int) = AuthResult.Success(SessionPage(emptyList(), page, 20, 0))

        override suspend fun revoke(accessToken: String, id: UUID) = AuthResult.Success(Unit)

        private fun issued(role: UserRole, membership: UUID? = UUID(0, 2)): AuthResult<IssuedSession> {
            val account = Account(
                AuthUser(UUID(0, 1), "Synthetic"),
                if (role == UserRole.Candidate) AuthContext(null, null, role, emptySet())
                else AuthContext(UUID(0, 3), membership, role, emptySet()),
            )
            return AuthResult.Success(IssuedSession("access-synthetic", "refresh-synthetic", 900, account))
        }
    }

    private companion object {
        val MEMBERSHIP: UUID = UUID.fromString("b8a0e94b-119f-4931-891e-82a93346ba9b")
    }
}
