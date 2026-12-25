package com.example.mobileapp

import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.core.security.SessionState
import com.example.mobileapp.core.security.SessionTokenStore
import com.example.mobileapp.data.ApiAuthRepository
import com.example.mobileapp.data.ApiApplicationRepository
import com.example.mobileapp.data.ApplicationApi
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.PipelineTransition
import com.example.mobileapp.domain.ApplicationTransferRequest
import com.example.mobileapp.domain.AccountTaskKind
import com.example.mobileapp.domain.NotificationDestination
import com.example.mobileapp.domain.InterviewWindow
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewAction
import com.example.mobileapp.domain.InterviewChange
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.CandidateComparisonQuery
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.AssessmentAssignment
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.CandidateOfferOrder
import com.example.mobileapp.domain.CandidateOfferQuery
import com.example.mobileapp.domain.OfferDecision
import com.example.mobileapp.domain.DocumentScanStatus
import com.example.mobileapp.domain.ResumeUpload
import com.example.mobileapp.domain.OfferResponseInput
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferTerms
import com.example.mobileapp.domain.StaffOffer
import java.time.Instant
import java.time.LocalDate
import com.example.mobileapp.domain.MessageDirection
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.MessageEmailStatus
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.domain.CommunicationEventKind
import com.example.mobileapp.domain.CommunicationOrder
import com.example.mobileapp.domain.OnboardingOrder
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.OnboardingContact
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.OnboardingTemplateOrder
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTemplateItem
import com.example.mobileapp.domain.OnboardingTemplateOwner
import com.example.mobileapp.domain.OnboardingTaskQuery
import com.example.mobileapp.domain.OnboardingTaskOrder
import com.example.mobileapp.domain.NewOnboardingTask
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.FollowUpChange
import com.example.mobileapp.domain.AccountNotification
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.MessageOrder
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.domain.MessageTemplateDraft
import com.example.mobileapp.domain.MessageTemplateOrder
import com.example.mobileapp.domain.OfferTemplateDraft
import com.example.mobileapp.domain.OfferTemplateOrder
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateQuery
import com.example.mobileapp.domain.AssessmentTemplateOrder
import com.example.mobileapp.domain.AssessmentType
import com.example.mobileapp.domain.EvaluationDraft
import com.example.mobileapp.domain.EvaluationClosure
import com.example.mobileapp.domain.EvaluationDecision
import com.example.mobileapp.domain.EvaluationStatus
import com.example.mobileapp.domain.InterviewCriterion
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.feature.applications.ApplicationAttempts
import com.example.mobileapp.feature.auth.bookInterview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.BulkTransitionItem
import com.example.mobileapp.domain.BulkTransitionOutcome
import com.example.mobileapp.feature.applications.StaffApplicationsViewModel
import androidx.lifecycle.SavedStateHandle
import com.example.mobileapp.domain.ApplicationDecisionRequest
import com.example.mobileapp.domain.StaffApplicationDecision
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.RecruitingCandidate
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.DuplicateMatchReason
import com.example.mobileapp.domain.CandidateMergeRequest
import com.example.mobileapp.domain.CandidateMergeReceipt
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.domain.CandidateImportRow
import com.example.mobileapp.data.AuthApi
import com.example.mobileapp.data.apiTransport
import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.data.ApiStaffVacancyRepository
import com.example.mobileapp.data.StaffVacancyApi
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.PublicationChanges
import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.domain.VacancyDraftFields
import com.example.mobileapp.domain.VacancyTemplateDraft
import com.example.mobileapp.domain.VacancyTemplateRef
import com.example.mobileapp.domain.VacancyTemplateOrder
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.VacancyAction
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.domain.CandidateDetails
import com.example.mobileapp.domain.PreferencesUpdate
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.UserRole
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthSessionTest {
    @get:Rule val server = MockWebServer()
    private val json = Json { ignoreUnknownKeys = true }
    private val storage = MemoryTokenStore()
    private var elapsed = 0L
    private val repository by lazy {
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(AuthApi::class.java)
        ApiAuthRepository(api, json, Dispatchers.IO) { true }
    }
    private fun manager() = SessionManager(repository, storage) { elapsed }

    @Test
    fun registrationUsesCandidatePayloadAndRestoresFromRotatedRefreshOnly() = runTest {
        val session = manager()
        session.restore()
        server.enqueue(tokens("first", 201))
        assertEquals(AuthResult.Success(Unit), session.register("candidate@example.test", "ExamplePassword2!", "Candidate"))
        val register = server.takeRequest()
        assertEquals("POST", register.method)
        assertEquals("/api/v1/auth/register", register.path)
        assertEquals(setOf("email", "password", "displayName"), json.parseToJsonElement(register.body.readUtf8()).jsonObject.keys)
        assertNull(register.getHeader("Authorization"))
        assertEquals("refresh-first", storage.token)

        server.enqueue(tokens("restored", quotedExpiry = true))
        val restarted = manager()
        restarted.restore()
        val refresh = server.takeRequest()
        assertEquals("/api/v1/auth/refresh", refresh.path)
        assertEquals("""{"refreshToken":"refresh-first"}""", refresh.body.readUtf8())
        assertEquals("refresh-restored", storage.token)
        assertEquals(UserRole.Candidate, (restarted.state.value as SessionState.Active).account.context.role)
    }

    @Test
    fun simultaneousRequestsShareOneRefreshAndUseItsAccessToken() = runTest {
        val session = login()
        elapsed = 95_000
        server.enqueue(tokens("next"))
        repeat(8) { server.enqueue(page()) }
        val responses = List(8) { async { session.sessions(1) } }.awaitAll()
        assertTrue(responses.all { it is AuthResult.Success })
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        repeat(8) {
            val request = server.takeRequest()
            assertEquals("/api/v1/auth/sessions?page=1", request.path)
            assertEquals("Bearer access-next", request.getHeader("Authorization"))
        }
        assertEquals("refresh-next", storage.token)
        assertEquals(10, server.requestCount)
    }

    @Test
    fun unauthorizedProtectedRequestRefreshesAndRetriesOnce() = runTest {
        val session = login()
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(tokens("next"))
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.revoke(USER_ID))
        assertEquals("Bearer access-initial", server.takeRequest().getHeader("Authorization"))
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        val retried = server.takeRequest()
        assertEquals("DELETE", retried.method)
        assertEquals("/api/v1/auth/sessions/$USER_ID", retried.path)
        assertEquals("Bearer access-next", retried.getHeader("Authorization"))
    }

    @Test
    fun contextSwitchPersistsRotationAndUsesExplicitNullToReturnToCandidate() = runTest {
        val session = login()
        server.enqueue(tokens("staff", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        val switched = server.takeRequest()
        assertEquals("/api/v1/auth/switch-context", switched.path)
        assertEquals("""{"membershipId":"$USER_ID"}""", switched.body.readUtf8())
        assertEquals(UserRole.Hr, (session.state.value as SessionState.Active).account.context.role)
        assertEquals("refresh-staff", storage.token)

        server.enqueue(tokens("candidate"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(null))
        val returned = server.takeRequest()
        assertEquals("Bearer access-staff", returned.getHeader("Authorization"))
        assertEquals(JsonNull, json.parseToJsonElement(returned.body.readUtf8()).jsonObject["membershipId"])
    }

    @Test
    fun refreshRateLimitDoesNotReplayRotatingTokenAndExpiredSessionLocks() = runTest {
        val session = login()
        elapsed = 100_000
        server.enqueue(MockResponse().setResponseCode(429).addHeader("Retry-After", "20"))
        val failures = List(4) { async { session.sessions(1) } }.awaitAll()
        assertTrue(failures.all { it == AuthResult.Failure(AuthIssue.RateLimited, retryAfterSeconds = 20) })
        assertEquals(2, server.requestCount)
        assertTrue(session.state.value is SessionState.Locked)
        assertEquals("refresh-initial", storage.token)
        elapsed += 20_000
        server.enqueue(MockResponse().setResponseCode(401))
        session.refreshIfDue()
        assertEquals(SessionState.SignedOut(AuthIssue.Unauthorized), session.state.value)
        assertNull(storage.token)
    }

    @Test
    fun logoutAllClearsLocalSessionOnServerFailure() = runTest {
        val session = login()
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), session.logout(all = true))
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/logout-all", request.path)
        assertEquals(0L, request.bodySize)
        assertEquals("Bearer access-initial", request.getHeader("Authorization"))
        assertEquals(SessionState.SignedOut(), session.state.value)
        assertNull(storage.token)
    }

    @Test
    fun loginMapsServerValidationAndContextRequirementWithoutReadingDetail() = runTest {
        val session = manager()
        session.restore()
        server.enqueue(MockResponse().setResponseCode(400).setBody(
            """{"detail":"private","errors":{"Email":["invalid"],"Body.Password":["invalid"],"unrecognized":["ignored"]}}""",
        ))
        assertEquals(
            AuthResult.Failure(AuthIssue.InvalidInput, setOf(AuthField.Email, AuthField.Password)),
            session.login("candidate@example.test", "test", null),
        )
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"code":"context_required"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.ContextRequired), session.login("candidate@example.test", "test", USER_ID))
        assertTrue(server.takeRequest().body.readUtf8().contains(""""membershipId":"$USER_ID""""))
        assertNull(storage.token)
    }

    @Test
    fun unknownRoleAndBrokenResponseCannotOpenProtectedSession() = runTest {
        val session = manager()
        session.restore()
        server.enqueue(tokens("unknown", role = "newRole"))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.login("candidate@example.test", "test", null))
        assertFalse(session.state.value is SessionState.Active)
        assertNull(storage.token)
    }

    @Test
    fun rotatedTokenStorageFailureRevokesIssuedSessionAndFailsClosed() = runTest {
        val session = login()
        elapsed = 100_000
        storage.rejectWrites = true
        server.enqueue(tokens("next"))
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Failure(AuthIssue.Storage), session.refreshIfDue())
        server.takeRequest()
        val revoke = server.takeRequest()
        assertEquals("/api/v1/auth/logout", revoke.path)
        assertEquals("Bearer access-next", revoke.getHeader("Authorization"))
        assertNull(storage.token)
        assertEquals(SessionState.SignedOut(AuthIssue.Storage), session.state.value)
    }

    @Test
    fun deniedContextSwitchKeepsTheExistingAccountAndRefreshToken() = runTest {
        val session = login()
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"code":"context_forbidden"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.switchContext(USER_ID))
        assertEquals(UserRole.Candidate, (session.state.value as SessionState.Active).account.context.role)
        assertEquals("refresh-initial", storage.token)
    }

    @Test
    fun localClearFailureCannotRestoreTheSignedOutSession() = runTest {
        val session = login()
        storage.rejectClears = true
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Failure(AuthIssue.Storage), session.logout())
        assertEquals(SessionState.Locked(AuthResult.Failure(AuthIssue.Storage)), session.state.value)
        assertEquals("refresh-initial", storage.token)
        storage.rejectClears = false
        session.retrySession()
        assertEquals(SessionState.SignedOut(AuthIssue.Storage), session.state.value)
        assertNull(storage.token)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun passwordResetUsesPublishedPayloadAndDoesNotStartASession() = runTest {
        val session = manager()
        session.restore()
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.requestPasswordReset("person@example.test"))
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/forgot-password", request.path)
        assertEquals("""{"email":"person@example.test"}""", request.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.resetPassword("code", "Synthetic-new9!"))
        val reset = server.takeRequest()
        assertEquals("/api/v1/auth/reset-password", reset.path)
        assertEquals(setOf("token", "newPassword"), json.parseToJsonElement(reset.body.readUtf8()).jsonObject.keys)
        assertEquals(SessionState.SignedOut(), session.state.value)
    }

    @Test
    fun acceptingInvitationInstallsOnlyTheServerIssuedSession() = runTest {
        val session = manager()
        session.restore()
        server.enqueue(tokens("invited", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.acceptInvitation("code", "Synthetic9!", "Synthetic"))
        val request = server.takeRequest()
        assertEquals("/api/v1/auth/accept-invitation", request.path)
        assertEquals(setOf("token", "password", "displayName"), json.parseToJsonElement(request.body.readUtf8()).jsonObject.keys)
        assertEquals("refresh-invited", storage.token)
        assertEquals(UserRole.Hr, (session.state.value as SessionState.Active).account.context.role)
    }

    @Test
    fun authenticatedProfileAndMembershipsUseThePublishedRoutes() = runTest {
        val session = login()
        server.enqueue(MockResponse().setBody(
            """{"user":{"id":"$USER_ID","displayName":"Server Name"},
            "context":{"organizationId":null,"membershipId":null,"role":"candidate","permissions":[]},
            "allowedActions":["account.switchContext"]}""",
        ))
        val profile = (session.profile() as AuthResult.Success).value
        assertEquals("Server Name", profile.account.user.displayName)
        assertEquals(setOf("account.switchContext"), profile.allowedActions)
        val currentUser = server.takeRequest()
        assertEquals("/api/v1/me", currentUser.path)
        assertEquals("Bearer access-initial", currentUser.getHeader("Authorization"))
        server.enqueue(MockResponse().setBody(
            """{"items":[{"id":"$USER_ID","organizationId":"$USER_ID","organizationName":"Synthetic","role":"hiringManager"}],
            "page":2,"pageSize":20,"total":41}""",
        ))
        val memberships = (session.memberships(2) as AuthResult.Success).value
        assertEquals("/api/v1/me/memberships?page=2", server.takeRequest().path)
        assertEquals(UserRole.HiringManager, memberships.items.single().role)
        assertTrue(memberships.hasMore)
    }

    @Test
    fun organizationRequestsAreScopedAndRenameSendsTheObservedVersion() = runTest {
        val session = login()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.organization(USER_ID))
        assertEquals(1, server.requestCount)
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.renameOrganization(USER_ID, "Synthetic", 4))
        val rename = server.takeRequest()
        assertEquals("PATCH", rename.method)
        assertEquals("/api/v1/organizations/$USER_ID", rename.path)
        assertEquals("""{"name":"Synthetic","version":4}""", rename.body.readUtf8())
        assertEquals("Bearer access-admin", rename.getHeader("Authorization"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.organization(UUID(0, 999)))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun profileForAnotherContextCannotBeRendered() = runTest {
        val session = login()
        server.enqueue(MockResponse().setBody(
            """{"user":{"id":"$USER_ID","displayName":"Synthetic"},
            "context":{"organizationId":"$USER_ID","membershipId":"$USER_ID","role":"admin","permissions":[]},
            "allowedActions":["organization.manage"]}""",
        ))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.profile())
        assertEquals(UserRole.Candidate, (session.state.value as SessionState.Active).account.context.role)
    }

    @Test
    fun staffInvitationUsesTheActiveOrganizationAndServerRoleName() = runTest {
        val session = login()
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(201).setBody(
            """{"id":"$USER_ID","role":"interviewer","expiresAt":"2030-01-01T00:00:00Z"}""",
        ))
        assertEquals(AuthResult.Success(Unit), session.inviteStaff(USER_ID, "employee@example.test", UserRole.Interviewer))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/organizations/$USER_ID/invitations", request.path)
        assertEquals("""{"email":"employee@example.test","role":"interviewer"}""", request.body.readUtf8())
        assertEquals("Bearer access-admin", request.getHeader("Authorization"))
    }

    @Test
    fun serverDepartmentBecomesPartOfTheProtectedContext() = runTest {
        val session = login()
        val firstDepartment = UUID(0, 20)
        val secondDepartment = UUID(0, 21)
        server.enqueue(tokens("staff", membership = USER_ID, role = "hr", department = firstDepartment))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val active = session.state.value as SessionState.Active
        assertEquals(firstDepartment, active.account.context.departmentId)
        server.enqueue(MockResponse().setBody(
            """{"user":{"id":"$USER_ID","displayName":"Synthetic"},
            "context":{"organizationId":"$USER_ID","membershipId":"$USER_ID","departmentId":"$secondDepartment","role":"hr","permissions":[]},
            "allowedActions":["organization.read"]}""",
        ))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.profile())
    }

    @Test
    fun memberMutationsUseServerVersionAndExplicitNullDepartment() = runTest {
        val session = login()
        val memberId = UUID(0, 65)
        val userId = UUID(0, 66)
        val departmentId = UUID(0, 67)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.revokeMembership(USER_ID, memberId))
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.createMembership(USER_ID, userId, UserRole.Admin, null))
        server.enqueue(MockResponse().setResponseCode(201).setBody(
            """{"id":"$memberId","userId":"$userId","displayName":"Employee","role":"hr","departmentId":"$departmentId","version":1}""",
        ))
        assertEquals(AuthResult.Success(Unit), session.createMembership(USER_ID, userId, UserRole.Hr, departmentId))
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/api/v1/organizations/$USER_ID/memberships", create.path)
        assertEquals("""{"userId":"$userId","role":"hr","departmentId":"$departmentId"}""", create.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.updateMembership(USER_ID, memberId, UserRole.Interviewer, null, 1))
        val update = server.takeRequest()
        assertEquals("PATCH", update.method)
        assertEquals("/api/v1/organizations/$USER_ID/memberships/$memberId", update.path)
        assertEquals("""{"role":"interviewer","departmentId":null,"version":1}""", update.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.revokeMembership(USER_ID, memberId))
        val revoke = server.takeRequest()
        assertEquals("DELETE", revoke.method)
        assertEquals(update.path, revoke.path)
        assertEquals("Bearer access-admin", revoke.getHeader("Authorization"))
    }

    @Test
    fun personalPreferencesSendOnlyChangedFieldsIncludingFalse() = runTest {
        val session = login()
        val preferences = """{"locale":"kk","timeZone":"Asia/Almaty","pushEnabled":true,"emailEnabled":false}"""
        server.enqueue(MockResponse().setBody(preferences))
        val initial = (session.preferences() as AuthResult.Success).value
        assertTrue(initial.pushEnabled)
        val get = server.takeRequest()
        assertEquals("GET", get.method)
        assertEquals("/api/v1/me/preferences", get.path)
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.updatePreferences(PreferencesUpdate()))

        server.enqueue(MockResponse().setBody(preferences.replace("true", "false")))
        val saved = (session.updatePreferences(PreferencesUpdate(pushEnabled = false)) as AuthResult.Success).value
        assertFalse(saved.pushEnabled)
        assertEquals("Asia/Almaty", saved.timeZone)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals(get.path, patch.path)
        assertEquals("""{"pushEnabled":false}""", patch.body.readUtf8())
        assertEquals("Bearer access-initial", patch.getHeader("Authorization"))
    }

    @Test
    fun profileEditValidatesTheReturnedAccountAndSendsOnlyDisplayName() = runTest {
        val session = login()
        server.enqueue(MockResponse().setBody(
            """{"user":{"id":"$USER_ID","displayName":"Updated"},
            "context":{"organizationId":null,"membershipId":null,"role":"candidate","permissions":[]},
            "allowedActions":["profile.update"]}""",
        ))
        val result = (session.updateProfile("Updated") as AuthResult.Success).value
        assertEquals("Updated", result.account.user.displayName)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/me", patch.path)
        assertEquals("""{"displayName":"Updated"}""", patch.body.readUtf8())
    }

    @Test
    fun consentHistoryAndRevocationUseOnlyTheAuthenticatedAccount() = runTest {
        val session = login()
        val consentId = UUID(0, 125)
        server.enqueue(MockResponse().setBody(
            """{"items":[{"id":"$consentId","purpose":"recruitment","policyVersion":"v1",
            "grantedAt":"2026-12-04T00:00:00Z","revokedAt":null}],"page":2,"pageSize":20,"total":21}""",
        ))
        val record = (session.consents(2) as AuthResult.Success).value.items.single()
        assertEquals(consentId, record.id)
        assertEquals("v1", record.policyVersion)
        assertNull(record.revokedAt)
        val list = server.takeRequest()
        assertEquals("GET", list.method)
        assertEquals("/api/v1/me/consents?page=2", list.path)
        assertEquals("Bearer access-initial", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.revokeConsent(consentId))
        val revoke = server.takeRequest()
        assertEquals("POST", revoke.method)
        assertEquals("/api/v1/me/consents/$consentId/revoke", revoke.path)
        assertEquals(0L, revoke.bodySize)
        assertEquals("Bearer access-initial", revoke.getHeader("Authorization"))
    }

    @Test
    fun candidateDetailsPatchCanClearOneFieldWithoutChangingDisplayName() = runTest {
        val session = login()
        server.enqueue(MockResponse().setBody(
            """{"user":{"id":"$USER_ID","displayName":"Original"},"context":{"role":"candidate",
            "organizationId":null,"membershipId":null,"permissions":[]},"allowedActions":["candidateProfile.update"],
            "candidateProfile":{"phone":null,"resumeTitle":"Engineer","resumeUpdatedAt":null}}""",
        ))
        val result = (session.updateCandidateDetails(CandidateDetails(null, "Engineer")) as AuthResult.Success).value
        assertEquals("Original", result.account.user.displayName)
        assertEquals(CandidateDetails(null, "Engineer"), result.candidateDetails)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/me", patch.path)
        assertEquals("""{"displayName":null,"candidateProfile":{"phone":null,"resumeTitle":"Engineer"}}""", patch.body.readUtf8())

        server.enqueue(tokens("staff", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.updateCandidateDetails(CandidateDetails(null, null)))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun departmentChangesAreTenantScopedAndKeepTheServerVersion() = runTest {
        val session = login()
        val child = UUID(0, 502)
        val parent = UUID(0, 503)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.createDepartment(USER_ID, "Team", null))
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(201).setBody(
            """{"id":"$child","organizationId":"$USER_ID","parentId":null,"name":"Team","version":1}""",
        ))
        assertEquals(AuthResult.Success(Unit), session.createDepartment(USER_ID, "Team", null))
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/api/v1/organizations/$USER_ID/departments", create.path)
        assertEquals("""{"name":"Team","parentId":null}""", create.body.readUtf8())

        assertEquals(AuthResult.Failure(AuthIssue.DepartmentHierarchy), session.updateDepartment(USER_ID, child, "Team", child, 1))
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"department_cycle"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.DepartmentHierarchy), session.updateDepartment(USER_ID, child, "Team", parent, 1))
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/organizations/$USER_ID/departments/$child", patch.path)
        assertEquals("""{"name":"Team","parentId":"$parent","version":1}""", patch.body.readUtf8())
        assertEquals("Bearer access-admin", patch.getHeader("Authorization"))
        assertEquals(4, server.requestCount)
    }

    @Test
    fun staffWorkflowSendsVersionAndChecksScopeBeforeNetwork() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 80)
        val manager = UUID(0, 81)
        val draft = StaffVacancyDraft("Android", "Almaty", EmploymentType.FullTime, "Synthetic", listOf("Kotlin"),
            emptyList(), emptyList(), null, null, null, manager)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.list(scope.copy(userId = manager), StaffVacancyQuery(), 1))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.act(scope, id, 1, VacancyAction.Approve, null))

        server.enqueue(MockResponse().setResponseCode(201).setBody(staffVacancy(id, manager, "draft", 1)))
        val created = (repo.create(scope, draft) as AuthResult.Success).value
        assertEquals(listOf(VacancyAction.Submit), created.actions(scope))
        val create = server.takeRequest()
        assertEquals("/api/v1/vacancies", create.path)
        assertEquals("Bearer access-hr", create.getHeader("Authorization"))
        val body = json.parseToJsonElement(create.body.readUtf8()).jsonObject
        assertEquals(setOf("title", "location", "employmentType", "content", "hiringManagerMembershipId", "departmentId"), body.keys)

        server.enqueue(MockResponse().setBody(staffVacancy(id, manager, "pendingApproval", 2)))
        val submitted = (repo.act(scope, id, 1, VacancyAction.Submit, null) as AuthResult.Success).value
        assertEquals(VacancyStatus.PendingApproval, submitted.summary.status)
        val submit = server.takeRequest()
        assertEquals("/api/v1/vacancies/$id/submit", submit.path)
        assertEquals("""{"version":1}""", submit.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.revise(scope, id, 1, draft))
        val edit = server.takeRequest()
        assertEquals("PATCH", edit.method)
        assertEquals("/api/v1/vacancies/$id", edit.path)
        assertEquals("1", json.parseToJsonElement(edit.body.readUtf8()).jsonObject["version"].toString())
    }

    @Test
    fun managerCanRejectWithReasonAndCannotPublish() = runTest {
        val session = login()
        val owner = UUID(0, 85)
        val id = UUID(0, 86)
        server.enqueue(tokens("manager", membership = USER_ID, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }

        server.enqueue(MockResponse().setBody(staffVacancy(id, USER_ID, "pendingApproval", 3, owner)))
        val detail = (repo.detail(scope, id) as AuthResult.Success).value
        assertEquals(listOf(VacancyAction.Approve, VacancyAction.RejectApproval), detail.actions(scope))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.act(scope, id, 3, VacancyAction.Publish, null))

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"invalid_transition"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidVacancyTransition), repo.act(scope, id, 3, VacancyAction.RejectApproval, "Synthetic reason"))
        val reject = server.takeRequest()
        assertEquals("/api/v1/vacancies/$id/reject-approval", reject.path)
        assertEquals("""{"version":3,"reason":"Synthetic reason"}""", reject.body.readUtf8())
    }

    @Test
    fun externalPlacementsUseIndependentVersionAndExplicitCostClearing() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val vacancyId = UUID(0, 90)
        val publicationId = UUID(0, 91)
        val path = "/api/v1/vacancies/$vacancyId/publications"
        val url = "https://example.test/job"

        server.enqueue(MockResponse().setBody("""{"items":[${publication(vacancyId, publicationId, 6)}],"page":2,"pageSize":20,"total":21}"""))
        val posted = (repo.publications(scope, vacancyId, 2) as AuthResult.Success).value.items.single()
        assertEquals(publicationId, posted.id)
        assertEquals(6, posted.version)
        val list = server.takeRequest()
        assertEquals("$path?page=2", list.path)
        assertEquals("Bearer access-hr", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setResponseCode(201).setBody(publication(vacancyId, publicationId, 1)))
        assertEquals(1, (repo.registerPublication(scope, vacancyId, "job-board", url, null) as AuthResult.Success).value.version)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals(path, post.path)
        assertEquals("""{"source":"job-board","url":"$url"}""", post.body.readUtf8())

        server.enqueue(MockResponse().setBody(publication(vacancyId, publicationId, 7)))
        val clear = PublicationChanges(cost = PublicationCost(null, null))
        assertEquals(7, (repo.revisePublication(scope, vacancyId, publicationId, 6, clear) as AuthResult.Success).value.version)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$publicationId", patch.path)
        assertEquals("""{"version":6,"cost":{"amountMinor":null,"currency":null}}""", patch.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict),
            repo.revisePublication(scope, vacancyId, publicationId, 6, PublicationChanges(end = true)))
        assertEquals("""{"version":6,"end":true}""", server.takeRequest().body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"publication_exists"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.PublicationExists), repo.registerPublication(scope, vacancyId, "job-board", url, null))
        server.takeRequest()
    }

    @Test
    fun managerReadsPlacementsButWritesAndForeignVacancyResponsesAreRejected() = runTest {
        val session = login()
        server.enqueue(tokens("manager", membership = USER_ID, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val vacancyId = UUID(0, 92)
        val publicationId = UUID(0, 93)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden),
            repo.registerPublication(scope, vacancyId, "job-board", "https://example.test/job", null))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden),
            repo.revisePublication(scope, vacancyId, publicationId, 1, PublicationChanges(end = true)))
        server.enqueue(MockResponse().setBody("""{"items":[${publication(UUID(0, 94), publicationId, 1)}],"page":1,"pageSize":20,"total":1}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.publications(scope, vacancyId, 1))
        assertEquals("Bearer access-manager", server.takeRequest().getHeader("Authorization"))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun administratorTransfersVacancyWithOnlyVersionAndRecruiterMembership() = runTest {
        val session = login()
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val vacancy = UUID(0, 97)
        val recruiter = UUID(0, 98)

        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.detail(scope, vacancy))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.publications(scope, vacancy, 1))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.reassignRecruiter(scope.copy(organizationId = vacancy), vacancy, 3, recruiter))
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), repo.reassignRecruiter(scope, vacancy, 3, recruiter))
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/vacancies/$vacancy", request.path)
        assertEquals("Bearer access-admin", request.getHeader("Authorization"))
        assertEquals("""{"version":3,"recruiterMembershipId":"$recruiter"}""", request.body.readUtf8())
        assertEquals(3, server.requestCount)
    }

    @Test
    fun onlyAdminOrHrCanTransferAndServerErrorsArePreserved() = runTest {
        val session = login()
        server.enqueue(tokens("manager", membership = USER_ID, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        fun scope() = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val vacancy = UUID(0, 97)
        val recruiter = UUID(0, 98)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.reassignRecruiter(scope(), vacancy, 4, recruiter))

        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        assertEquals("/api/v1/auth/switch-context", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"invalid_recruiter"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidRecruiter), repo.reassignRecruiter(scope(), vacancy, 4, recruiter))
        assertEquals("Bearer access-hr", server.takeRequest().getHeader("Authorization"))
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.reassignRecruiter(scope(), vacancy, 4, recruiter))
        server.takeRequest()
    }

    @Test
    fun adminListsReadsVersionsAndWritesTemplatesWithExactContract() = runTest {
        val session = login()
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 102)
        val path = "/api/v1/templates/vacancy"
        val draft = VacancyTemplateDraft("Engineering", VacancyDraftFields("Android", "Almaty", EmploymentType.FullTime, "",
            emptyList(), emptyList(), listOf("Kotlin"), 2500, null, "KZT"))

        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"Engineering","version":2}],"page":2,"pageSize":20,"total":"21"}"""))
        val listed = (repo.templates(scope, 2, "Engineering", VacancyTemplateOrder.Name) as AuthResult.Success).value.items.single()
        assertEquals(VacancyTemplateRef(id, 2), listed.ref)
        val list = server.takeRequest()
        assertEquals("$path?page=2&search=Engineering&sort=name", list.path)
        assertEquals("Bearer access-admin", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setBody(templateDetail(id, 1)))
        assertEquals(draft, (repo.template(scope, id, 1) as AuthResult.Success).value.draft)
        assertEquals("$path/$id?version=1", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(201).setBody(templateDetail(id, 1)))
        assertEquals(VacancyTemplateRef(id, 1), (repo.createTemplate(scope, draft) as AuthResult.Success).value.ref)
        val post = server.takeRequest()
        assertEquals(path, post.path)
        assertEquals(setOf("name", "title", "location", "employmentType", "content"),
            json.parseToJsonElement(post.body.readUtf8()).jsonObject.keys)

        server.enqueue(MockResponse().setBody(templateDetail(id, 2)))
        assertEquals(VacancyTemplateRef(id, 2),
            (repo.updateTemplate(scope, VacancyTemplateRef(id, 1), draft) as AuthResult.Success).value.ref)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals(setOf("version", "draft"), json.parseToJsonElement(patch.body.readUtf8()).jsonObject.keys)
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.archiveTemplate(scope, VacancyTemplateRef(id, 1)))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), repo.archiveTemplate(scope, VacancyTemplateRef(id, 2)))
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("$path/$id?version=2", delete.path)
    }

    @Test
    fun pipelineTemplateReadsPublishedRevisionsAndArchivesOnlyInAdminContext() = runTest {
        val session = login()
        val id = UUID(0, 280)
        val initial = UUID(0, 281)
        val interview = UUID(0, 282)
        val path = "/api/v1/templates/pipeline"
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repository = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val date = "2026-12-05T09:00:00Z"
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repository.pipelineTemplates(scope.copy(role = UserRole.HiringManager), 1))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repository.archivePipelineTemplate(scope.copy(role = UserRole.Hr), id, 4))
        assertEquals(before, server.requestCount)

        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"Engineering","version":4,"updatedAt":"$date"}],"page":2,"pageSize":20,"total":"21"}"""))
        val summary = (repository.pipelineTemplates(scope, 2) as AuthResult.Success).value.items.single()
        assertEquals(id, summary.id)
        assertEquals(4, summary.version)
        val list = server.takeRequest()
        assertEquals("$path?page=2", list.path)
        assertEquals("Bearer access-admin", list.getHeader("Authorization"))

        val revision = """
            {"id":"$id","version":3,"createdAt":"$date",
             "draft":{"name":"Engineering","stages":[
              {"id":"$initial","name":"Inbox","canonicalStage":"new","slaHours":null,"assigneeRole":null},
              {"id":"$interview","name":"Technical discussion","canonicalStage":"interview","slaHours":48,"assigneeRole":"hiringManager"}],
             "transitions":[{"fromStageId":"$initial","toStageId":"$interview"}]}}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(revision))
        val loaded = (repository.pipelineTemplate(scope, id, 3) as AuthResult.Success).value
        assertEquals(listOf(initial, interview), loaded.stages.map { it.id })
        assertEquals(48, loaded.stages.last().slaHours)
        assertEquals(UserRole.HiringManager, loaded.stages.last().assigneeRole)
        assertEquals(interview, loaded.transitions.single().toStageId)
        assertEquals("$path/$id?version=3", server.takeRequest().path)

        server.enqueue(MockResponse().setBody(revision.replace(date, "invalid")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repository.pipelineTemplate(scope, id, null))
        assertEquals("$path/$id", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(revision.replace(""""toStageId":"$interview"""", """"toStageId":"$id"""")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repository.pipelineTemplate(scope, id, 3))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repository.archivePipelineTemplate(scope, id, 3))
        assertEquals("$path/$id?version=3", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), repository.archivePipelineTemplate(scope, id, 4))
        val archived = server.takeRequest()
        assertEquals("DELETE", archived.method)
        assertEquals("$path/$id?version=4", archived.path)
    }

    @Test
    fun pipelineTemplateEditorWritesOnlyValidVersionedGraphsAsAdmin() = runTest {
        val session = login()
        server.enqueue(tokens("admin", membership = USER_ID, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 290)
        val start = PipelineStage(UUID(0, 291), "Inbox", ApplicationStage.New, null, null)
        val end = PipelineStage(UUID(0, 292), "Declined", ApplicationStage.Rejected, 24, UserRole.Hr)
        val transition = PipelineTransition(start.id, end.id)
        val draft = PipelineDraft("Hiring", listOf(start, end), listOf(transition))
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.savePipelineTemplate(scope.copy(role = UserRole.Hr), null, draft))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidPipeline), repo.savePipelineTemplate(scope, null, draft.copy(transitions = emptyList())))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidPipeline), repo.savePipelineTemplate(scope, null,
            draft.copy(transitions = listOf(transition, PipelineTransition(end.id, start.id)))))
        assertEquals(before, server.requestCount)

        val payload = """{"name":"Hiring","stages":[{"id":"${start.id}","name":"Inbox","canonicalStage":"new","slaHours":null,"assigneeRole":null},{"id":"${end.id}","name":"Declined","canonicalStage":"rejected","slaHours":24,"assigneeRole":"hr"}],"transitions":[{"fromStageId":"${start.id}","toStageId":"${end.id}"}]}"""
        fun receipt(version: Int) = """{"id":"$id","version":$version,"createdAt":"2026-12-06T09:00:00Z","draft":$payload}"""
        val path = "/api/v1/templates/pipeline"
        server.enqueue(MockResponse().setResponseCode(201).setBody(receipt(1)))
        val created = (repo.savePipelineTemplate(scope, null, draft) as AuthResult.Success).value
        val post = server.takeRequest()
        assertEquals(id, created.id)
        assertEquals("POST", post.method)
        assertEquals(path, post.path)
        assertEquals("Bearer access-admin", post.getHeader("Authorization"))
        assertEquals(payload, post.body.readUtf8())

        server.enqueue(MockResponse().setBody(receipt(2)))
        assertEquals(2, (repo.savePipelineTemplate(scope, created, draft) as AuthResult.Success).value.version)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$id", patch.path)
        assertEquals("""{"version":1,"draft":$payload}""", patch.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.savePipelineTemplate(scope, created, draft))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"invalid_pipeline"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidPipeline), repo.savePipelineTemplate(scope, null, draft))
        server.takeRequest()
    }

    @Test
    fun vacancyPipelinePatchesSeparateBindingVersionAndChecksReturnedRevision() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 301)
        val templateId = UUID(0, 302)
        val stage = PipelineStage(UUID(0, 303), "Inbox", ApplicationStage.New, null, null)
        val template = com.example.mobileapp.domain.PipelineTemplate(templateId, "Engineering", 2, java.time.Instant.EPOCH,
            listOf(stage), emptyList())
        val path = "/api/v1/vacancies/$id/pipeline"
        server.enqueue(MockResponse().setBody("""{"vacancyId":"$id","version":0,"updatedAt":null,"template":null}"""))
        val binding = (repo.vacancyPipeline(scope, id) as AuthResult.Success).value
        assertEquals(0, binding.version)
        assertEquals(null, binding.template)
        val get = server.takeRequest()
        assertEquals("GET", get.method)
        assertEquals(path, get.path)
        assertEquals("Bearer access-hr", get.getHeader("Authorization"))

        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.assignVacancyPipeline(scope.copy(role = UserRole.HiringManager), binding, template))
        assertEquals(before, server.requestCount)
        val receipt = """
            {"vacancyId":"$id","version":1,"updatedAt":"1970-01-01T00:00:00Z",
             "template":{"id":"$templateId","version":2,"createdAt":"1970-01-01T00:00:00Z","draft":{"name":"Engineering",
             "stages":[{"id":"${stage.id}","name":"Inbox","canonicalStage":"new","slaHours":null,"assigneeRole":null}],"transitions":[]}}}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(receipt))
        val assigned = (repo.assignVacancyPipeline(scope, binding, template) as AuthResult.Success).value
        assertEquals(template, assigned.template)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals(path, patch.path)
        assertEquals("""{"version":0,"templateId":"$templateId","templateVersion":2}""", patch.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.assignVacancyPipeline(scope, assigned, template))
        assertEquals("""{"version":1,"templateId":"$templateId","templateVersion":2}""", server.takeRequest().body.readUtf8())
        server.enqueue(MockResponse().setBody(receipt.replace(""""version":2""", """"version":3""")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.assignVacancyPipeline(scope, binding, template))
        server.takeRequest()
    }

    @Test
    fun hrCreatesDraftFromOnePinnedTemplateVersionWithoutSendingContent() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(StaffVacancyApi::class.java)
        val repo = ApiStaffVacancyRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 104)
        val vacancy = UUID(0, 105)
        val manager = UUID(0, 106)
        val template = VacancyTemplateRef(id, 3)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.archiveTemplate(scope, template))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.template(scope.copy(organizationId = id), id, 3))
        val response = staffVacancy(vacancy, manager, "draft", 1).dropLast(1) +
            ""","template":{"id":"$id","version":3}}"""
        server.enqueue(MockResponse().setResponseCode(201).setBody(response))
        assertEquals(template, (repo.createFromTemplate(scope, template, manager, null) as AuthResult.Success).value.template)
        val post = server.takeRequest()
        assertEquals("/api/v1/vacancies", post.path)
        assertEquals("""{"template":{"id":"$id","version":3},"hiringManagerMembershipId":"$manager","departmentId":null}""",
            post.body.readUtf8())
        assertEquals(3, server.requestCount)
    }

    private fun templateDetail(id: UUID, version: Int) =
        """{"id":"$id","version":$version,"draft":{"name":"Engineering","title":"Android","location":"Almaty",
        "employmentType":"fullTime","content":{"description":"","requirements":[],"responsibilities":[],"criteria":["Kotlin"],
        "salaryMinMinor":2500,"salaryMaxMinor":null,"currency":"KZT"}}}"""

    @Test
    fun candidateApplicationPathsPayloadsAndVersionsFollowOpenApi() = runTest {
        val session = login()
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 141)
        val vacancy = UUID(0, 142)
        val key = UUID(0, 143)
        val application = applicationBody(id, vacancy)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.list(id, 1, ApplicationQuery()))

        server.enqueue(MockResponse().setResponseCode(201).setBody(application))
        assertEquals(id, (repo.apply(USER_ID, vacancy, key) as AuthResult.Success).value.id)
        val apply = server.takeRequest()
        assertEquals("POST", apply.method)
        assertEquals("/api/v1/applications", apply.path)
        assertEquals(key.toString(), apply.getHeader("Idempotency-Key"))
        assertEquals("Bearer access-initial", apply.getHeader("Authorization"))
        assertEquals("""{"vacancyId":"$vacancy"}""", apply.body.readUtf8())

        server.enqueue(MockResponse().setBody("""{"items":[$application],"page":2,"pageSize":20,"total":"21"}"""))
        val list = repo.list(USER_ID, 2, ApplicationQuery("Android", ApplicationStage.New, true))
        assertEquals(true, (list as AuthResult.Success).value.items.single().canWithdraw)
        assertEquals("/api/v1/me/applications?page=2&search=Android&stage=new&sort=updatedAt", server.takeRequest().path)

        server.enqueue(MockResponse().setBody(application))
        assertEquals(vacancy, (repo.detail(USER_ID, id) as AuthResult.Success).value.vacancyId)
        assertEquals("/api/v1/applications/$id", server.takeRequest().path)

        server.enqueue(MockResponse().setBody("""{"items":[{"version":1,"canonicalStage":"new","statusReason":null,
            "occurredAt":"2026-12-05T00:01:00+00:00"}],"page":1,"pageSize":20,"total":"1"}"""))
        assertEquals(1, (repo.timeline(USER_ID, id, 1) as AuthResult.Success).value.items.single().version)
        assertEquals("/api/v1/applications/$id/timeline?page=1", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.withdraw(USER_ID, id, 1))
        assertEquals("""{"version":1}""", server.takeRequest().body.readUtf8())
        server.enqueue(MockResponse().setBody(applicationBody(id, vacancy, withdrawn = true)))
        assertEquals(ApplicationStage.Withdrawn, (repo.withdraw(USER_ID, id, 1) as AuthResult.Success).value.stage)
        val withdraw = server.takeRequest()
        assertEquals("/api/v1/applications/$id/withdraw", withdraw.path)
        assertEquals("POST", withdraw.method)
    }

    @Test
    fun candidateApplicationDuplicateAndSessionChangeAreHandled() = runTest {
        val session = login()
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 144)
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"application_exists"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.ApplicationExists), repo.apply(USER_ID, id, id))
        server.takeRequest()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.timeline(USER_ID, id, 1))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun staffApplicationsUseVacancyFilterAndStaffOnlyFields() = runTest {
        val session = login()
        val org = UUID(0, 150)
        val vacancy = UUID(0, 151)
        val id = UUID(0, 152)
        val candidate = UUID(0, 153)
        val placement = UUID(0, 154)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val body = applicationBody(id, vacancy).dropLast(1) +
            ""","candidateId":"$candidate","candidateDisplayName":"Example Candidate","publicationId":"$placement"}"""
        val query = ApplicationQuery("Example", ApplicationStage.New, true)
        val page = """{"items":[$body],"page":2,"pageSize":20,"total":"21"}"""
        server.enqueue(MockResponse().setBody(page))
        val record = (repo.list(scope, vacancy, 2, query) as AuthResult.Success).value.items.single()
        assertEquals(candidate, record.candidateId)
        assertEquals(placement, record.publicationId)
        val list = server.takeRequest()
        assertEquals("/api/v1/applications?page=2&vacancyId=$vacancy&search=Example&stage=new&sort=updatedAt", list.path)
        assertEquals("Bearer access-hr", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setBody(body))
        assertEquals(record, (repo.detail(scope, id) as AuthResult.Success).value)
        assertEquals("/api/v1/applications/$id", server.takeRequest().path)

        server.enqueue(MockResponse().setBody(page))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.list(scope, UUID(0, 155), 2, query))
        server.takeRequest()
        server.enqueue(MockResponse().setBody(page))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.list(scope, vacancy, 2, query.copy(stage = ApplicationStage.Interview)))
        assertEquals("/api/v1/applications?page=2&vacancyId=$vacancy&search=Example&stage=interview&sort=updatedAt", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"code":"not_found"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), repo.timeline(scope, id, 1))
        assertEquals("/api/v1/applications/$id/timeline?page=1", server.takeRequest().path)
    }

    @Test
    fun applicationTransferSendsSourceVersionAndValidatesReceiptAndConflicts() = runTest {
        val session = login()
        val membership = UUID(0, 226)
        server.enqueue(tokens("hr", membership = membership, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val source = StaffApplication(UUID(0, 227), UUID(0, 228), "Original", UUID(0, 229), "Candidate",
            null, ApplicationStage.Screening, null, java.time.Instant.EPOCH, 4)
        val destination = UUID(0, 230)
        val newId = UUID(0, 231)
        val request = ApplicationTransferRequest(source, destination, "  Fit for this role  ")
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.transfer(scope.copy(role = UserRole.HiringManager), request))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.transfer(scope, request.copy(targetVacancyId = source.vacancyId)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput),
            repo.transfer(scope, request.copy(source = source.copy(statusReason = "application_transferred"))))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.transfer(scope, request.copy(reason = " ")))
        assertEquals(before, server.requestCount)

        val receipt = """{"transferId":"${UUID(0, 232)}","sourceApplicationId":"${source.id}","sourceVersion":5,"targetApplicationId":"$newId","targetVacancyId":"$destination","targetVersion":1,"occurredAt":"2026-12-05T08:00:00Z"}"""
        server.enqueue(MockResponse().setBody(receipt))
        assertEquals(AuthResult.Success(newId), repo.transfer(scope, request))
        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/v1/applications/${source.id}/transfer", sent.path)
        assertEquals("Bearer access-hr", sent.getHeader("Authorization"))
        assertEquals("""{"targetVacancyId":"$destination","version":4,"reason":"Fit for this role"}""", sent.body.readUtf8())

        server.enqueue(MockResponse().setBody(receipt.replace(newId.toString(), source.id.toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.transfer(scope, request))
        server.takeRequest()
        val conflicts = mapOf(
            "version_conflict" to AuthIssue.Conflict,
            "invalid_transition" to AuthIssue.InvalidVacancyTransition,
            "vacancy_not_open" to AuthIssue.VacancyNotOpen,
            "application_exists" to AuthIssue.ApplicationExists,
        )
        for ((code, issue) in conflicts) {
            server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"$code"}"""))
            assertEquals(AuthResult.Failure(issue), repo.transfer(scope, request))
            server.takeRequest()
        }
    }

    @Test
    fun applicationTransitionUsesServerPermissionTargetVersionAndPrivateRejectionReason() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 324)
        val vacancy = UUID(0, 325)
        val targetId = UUID(0, 326)
        val date = "2026-12-06T09:00:00Z"
        val body = """
            {"id":"$id","vacancyId":"$vacancy","vacancyTitle":"Engineering","candidateId":"${UUID(0, 327)}","candidateDisplayName":"Candidate",
             "publicationId":null,"canonicalStage":"screening","statusReason":null,"version":4,"updatedAt":"$date",
             "stageDueAt":"$date","stageAssigneeRole":"hr","allowedActions":["transition"],
             "transitionTargets":[{"id":"$targetId","name":"Declined","canonicalStage":"rejected","slaHours":null,"assigneeRole":null}]}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(body))
        val source = (repo.detail(scope, id) as AuthResult.Success).value
        assertEquals(targetId, source.transitionTargets.single().id)
        assertEquals(java.time.Instant.parse(date), source.stageDueAt)
        assertEquals(UserRole.Hr, source.stageAssigneeRole)
        server.takeRequest()
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.transition(scope, source, UUID(0, 328), null))
        assertEquals(AuthResult.Failure(AuthIssue.RejectionReasonRequired), repo.transition(scope, source, targetId, " "))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.transition(scope.copy(role = UserRole.HiringManager), source, targetId, "Reason"))
        assertEquals(before, server.requestCount)

        val receipt = """
            {"id":"$id","stageId":"$targetId","canonicalStage":"rejected","statusReason":"application_rejected",
             "version":5,"updatedAt":"$date","stageDueAt":null,"stageAssigneeRole":null}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(receipt))
        assertEquals(AuthResult.Success(Unit), repo.transition(scope, source, targetId, "  Reason  "))
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/api/v1/applications/$id/transition", post.path)
        assertEquals("Bearer access-hr", post.getHeader("Authorization"))
        assertEquals("""{"stageId":"$targetId","version":4,"reason":"Reason"}""", post.body.readUtf8())

        server.enqueue(MockResponse().setBody(receipt.replace(targetId.toString(), vacancy.toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.transition(scope, source, targetId, "Reason"))
        server.takeRequest()
        for ((code, issue) in mapOf("version_conflict" to AuthIssue.Conflict, "invalid_transition" to AuthIssue.InvalidVacancyTransition)) {
            server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"$code"}"""))
            assertEquals(AuthResult.Failure(issue), repo.transition(scope, source, targetId, "Reason"))
            server.takeRequest()
        }
        server.enqueue(MockResponse().setBody(body.replace("""["transition"]""", "[]").dropLast(1) + ""","rejectionReason":"Private rationale"}"""))
        val updated = (repo.detail(scope, id) as AuthResult.Success).value
        assertEquals(emptyList<PipelineStage>(), updated.transitionTargets)
        assertEquals("Private rationale", updated.rejectionReason)
        server.takeRequest()
    }

    @Test
    fun managerDecisionsUseServerActionsAndShortlistFilter() = runTest {
        val session = login()
        server.enqueue(tokens("manager", membership = USER_ID, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 340)
        val vacancy = UUID(0, 341)
        val stage = UUID(0, 342)
        val reject = UUID(0, 343)
        val date = "2026-12-06T11:00:00Z"
        val base = """{"id":"$id","vacancyId":"$vacancy","vacancyTitle":"Engineering","candidateId":"${UUID(0, 344)}",
            "candidateDisplayName":"Synthetic","publicationId":null,"stageId":"$stage","canonicalStage":"screening",
            "statusReason":null,"version":4,"updatedAt":"$date""""
        val detail = base + ""","allowedActions":["shortlist","reject"],"decisionTargets":[
            {"id":"$reject","name":"Declined","canonicalStage":"rejected","slaHours":null,"assigneeRole":null}]}"""
        server.enqueue(MockResponse().setBody(detail))
        val source = (repo.detail(scope, id) as AuthResult.Success).value
        assertEquals(true, source.canShortlist)
        assertEquals(reject, source.rejectionTargets.single().id)
        server.takeRequest()
        val shortlist = ApplicationDecisionRequest(StaffApplicationDecision.Shortlist, "  Strong portfolio  ")
        val rejection = ApplicationDecisionRequest(StaffApplicationDecision.Reject, "Role closed", reject)
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.decide(scope.copy(role = UserRole.Hr), source, shortlist))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.decide(scope, source, rejection.copy(stageId = stage)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.decide(scope, source, shortlist.copy(reason = " ")))
        assertEquals(before, server.requestCount)

        val path = "/api/v1/applications/$id/decision"
        val receipt = """{"applicationId":"$id","decision":"shortlist","version":5,"stageId":"$stage","canonicalStage":"screening","occurredAt":"$date"}"""
        server.enqueue(MockResponse().setBody(receipt))
        assertEquals(AuthResult.Success(Unit), repo.decide(scope, source, shortlist))
        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals(path, sent.path)
        assertEquals("""{"decision":"shortlist","version":4,"reason":"Strong portfolio"}""", sent.body.readUtf8())

        server.enqueue(MockResponse().setBody("""{"applicationId":"$id","decision":"reject","version":6,"stageId":"$reject","canonicalStage":"rejected","occurredAt":"$date"}"""))
        assertEquals(AuthResult.Success(Unit), repo.decide(scope, source.copy(version = 5), rejection))
        assertEquals("""{"decision":"reject","version":5,"reason":"Role closed","stageId":"$reject"}""", server.takeRequest().body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"already_shortlisted"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.AlreadyShortlisted), repo.decide(scope, source, shortlist))
        server.takeRequest()
        val shortlisted = base + ""","shortlisted":true,"shortlistReason":"Strong portfolio"}"""
        server.enqueue(MockResponse().setBody("""{"items":[$shortlisted],"page":1,"pageSize":20,"total":1}"""))
        val list = (repo.list(scope, vacancy, 1, ApplicationQuery(shortlistedOnly = true)) as AuthResult.Success).value
        assertEquals(true, list.items.single().shortlisted)
        assertEquals("Strong portfolio", list.items.single().shortlistReason)
        assertEquals("/api/v1/applications?page=1&vacancyId=$vacancy&sort=-updatedAt&shortlisted=true", server.takeRequest().path)
    }

    @Test
    fun stageAssignmentSendsExplicitNullAndReadsPagedHistory() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val id = UUID(0, 366)
        val vacancy = UUID(0, 367)
        val stage = UUID(0, 368)
        val member = UUID(0, 369)
        val date = "2026-12-06T11:00:00Z"
        val detail = """
            {"id":"$id","vacancyId":"$vacancy","vacancyTitle":"Engineering","candidateId":"${UUID(0, 370)}",
             "candidateDisplayName":"Synthetic","publicationId":null,"stageId":"$stage","canonicalStage":"interview",
             "statusReason":null,"version":4,"updatedAt":"$date","stageAssigneeRole":"interviewer",
             "stageAssigneeMembershipId":"$member","allowedActions":["assignStage"]}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(detail))
        val source = (repo.detail(scope, id) as AuthResult.Success).value
        assertEquals(true, source.canAssignStage)
        assertEquals(member, source.stageAssigneeMembershipId)
        server.takeRequest()
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.assignStage(scope.copy(role = UserRole.HiringManager), source, null, "Removed"))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.assignStage(scope, source, null, " "))
        assertEquals(before, server.requestCount)

        val path = "/api/v1/applications/$id/stage-assignee"
        val receipt = """{"applicationId":"$id","stageId":"$stage","version":5,"role":"interviewer","membershipId":null,"updatedAt":"$date"}"""
        server.enqueue(MockResponse().setBody(receipt))
        assertEquals(AuthResult.Success(Unit), repo.assignStage(scope, source, null, "  Removed  "))
        val clear = server.takeRequest()
        assertEquals("PATCH", clear.method)
        assertEquals(path, clear.path)
        assertEquals("Bearer access-hr", clear.getHeader("Authorization"))
        assertEquals("""{"version":4,"membershipId":null,"reason":"Removed"}""", clear.body.readUtf8())

        server.enqueue(MockResponse().setBody(receipt.replace(""""version":5""", """"version":4""").replace(""""membershipId":null""", """"membershipId":"$member"""")))
        assertEquals(AuthResult.Success(Unit), repo.assignStage(scope, source, member, "Confirmed"))
        assertEquals("""{"version":4,"membershipId":"$member","reason":"Confirmed"}""", server.takeRequest().body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"invalid_assignee"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidStageAssignee), repo.assignStage(scope, source, member, "Confirmed"))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.assignStage(scope, source, null, "Removed"))
        server.takeRequest()
        server.enqueue(MockResponse().setBody("""
            {"items":[{"version":5,"stageId":"$stage","changedByMembershipId":"$USER_ID","previousMembershipId":"$member",
             "membershipId":null,"reason":"Removed","occurredAt":"$date"}],"page":2,"pageSize":20,"total":21}
        """.trimIndent()))
        val event = (repo.stageAssignments(scope, id, 2) as AuthResult.Success).value.items.single()
        assertEquals(member, event.previousMembershipId)
        assertEquals(null, event.membershipId)
        assertEquals(USER_ID, event.changedByMembershipId)
        assertEquals("$path?page=2", server.takeRequest().path)
    }

    @Test
    fun bulkTransitionsReusePendingKeyAndValidateOrderedOutcomes() = runTest {
        val session = login()
        server.enqueue(tokens("hr", membership = USER_ID, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(USER_ID))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val target = PipelineStage(UUID(0, 377), "Interview", ApplicationStage.Interview, null, null)
        val first = StaffApplication(UUID(0, 378), UUID(0, 379), "Engineering", UUID(0, 380), "First",
            null, ApplicationStage.Screening, null, java.time.Instant.EPOCH, 2, transitionTargets = listOf(target))
        val second = first.copy(id = UUID(0, 381), version = 4)
        val items = listOf(BulkTransitionItem(first, target, " Review complete "), BulkTransitionItem(second, target, null))
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.bulkTransition(scope, listOf(items.first(), items.first()), UUID(0, 382)))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.bulkTransition(scope.copy(role = UserRole.HiringManager), items, UUID(0, 382)))
        assertEquals(before, server.requestCount)

        val state = SavedStateHandle()
        val model = StaffApplicationsViewModel(repo, state)
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), model.bulkTransition(scope, items))
        val sent = server.takeRequest()
        val key = sent.getHeader("Idempotency-Key")
        UUID.fromString(checkNotNull(key))
        assertEquals("POST", sent.method)
        assertEquals("/api/v1/applications/bulk-transition", sent.path)
        assertEquals("Bearer access-hr", sent.getHeader("Authorization"))
        val body = """{"items":[{"applicationId":"${first.id}","stageId":"${target.id}","version":2,"reason":"Review complete"},{"applicationId":"${second.id}","stageId":"${target.id}","version":4}]}"""
        assertEquals(body, sent.body.readUtf8())

        val success = """{"applicationId":"${first.id}","code":null,"transition":{"id":"${first.id}","stageId":"${target.id}","canonicalStage":"interview","statusReason":null,"version":3,"updatedAt":"2026-12-06T12:00:00Z","stageDueAt":null,"stageAssigneeRole":null}}"""
        val conflict = """{"applicationId":"${second.id}","code":"version_conflict","transition":null}"""
        val restored = StaffApplicationsViewModel(repo, state)
        server.enqueue(MockResponse().setBody("""{"items":[$success,$conflict]}"""))
        assertEquals(AuthResult.Success(listOf(BulkTransitionOutcome(first.id, null), BulkTransitionOutcome(second.id, AuthIssue.Conflict))),
            restored.bulkTransition(scope, items))
        val replay = server.takeRequest()
        assertEquals(key, replay.getHeader("Idempotency-Key"))
        assertEquals(body, replay.body.readUtf8())

        server.enqueue(MockResponse().setBody("""{"items":[$conflict,$success]}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.bulkTransition(scope, items, UUID(0, 383)))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(413))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.bulkTransition(scope, items, UUID(0, 383)))
        server.takeRequest()
    }

    @Test
    fun taskFeedUsesActiveRoleAndDoesNotRetryAcrossContextChange() = runTest {
        val session = login()
        val account = (session.state.value as SessionState.Active).account
        val date = "2026-12-06T15:00:00Z"
        fun body(kind: AccountTaskKind, id: UUID?, page: Int = 1) = """
            {"items":[{"id":"opaque-task","kind":"${kind.wireName}","entityType":"${kind.entityType}",
              "entityId":${id?.let { "\"$it\"" } ?: "null"},"dueAt":"$date","updatedAt":"$date","overdue":true}],
             "page":$page,"pageSize":20,"total":21}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(body(AccountTaskKind.CompleteResume, null, page = 2)))
        val candidate = (session.tasks(account, 2, true) as AuthResult.Success).value
        assertEquals(AccountTaskKind.CompleteResume, candidate.items.single().kind)
        assertEquals("/api/v1/me/tasks?page=2&overdueOnly=true", server.takeRequest().path)
        val roles = listOf(AccountTaskKind.PublishVacancy, AccountTaskKind.DecideApplication,
            AccountTaskKind.PrepareInterview, AccountTaskKind.CreateDepartment)
        for ((index, kind) in roles.withIndex()) {
            val membership = UUID(0, 400L + index)
            server.enqueue(tokens("task-role", membership = membership, role = kind.role.wireName))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
            val staff = (session.state.value as SessionState.Active).account
            val target = UUID(0, 414).takeUnless { kind == AccountTaskKind.PrepareInterview }
            server.enqueue(MockResponse().setBody(body(kind, target)))
            val task = (session.tasks(staff, 1, false) as AuthResult.Success).value.items.single()
            assertEquals(kind, task.kind)
            assertEquals(target, task.entityId)
            assertEquals(true, task.overdue)
            assertEquals("Bearer access-task-role", server.takeRequest().getHeader("Authorization"))
        }
        val admin = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody(body(AccountTaskKind.DecideApplication, UUID(0, 415))))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.tasks(admin, 1, false))
        server.takeRequest()
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.tasks(account, 1, false))
        assertEquals(before, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(tokens("other-admin", membership = UUID(0, 416), role = "admin"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.tasks(admin, 1, false))
        assertEquals("/api/v1/me/tasks?page=1&overdueOnly=false", server.takeRequest().path)
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        assertEquals(before + 2, server.requestCount)
    }

    @Test
    fun notificationReadsUsePublishedPageAndKeepActiveMembershipOnRefresh() = runTest {
        val session = login()
        val account = (session.state.value as SessionState.Active).account
        val id = UUID(0, 471)
        val interview = UUID(0, 472)
        val created = "2026-12-07T04:00:00Z"
        server.enqueue(MockResponse().setBody("""
            {"items":[{"id":"$id","type":"interviewReminder","title":"Synthetic reminder","body":"Check the interview",
             "entityType":"interview","entityId":"$interview","createdAt":"$created","readAt":null}],
             "page":2,"pageSize":20,"total":21}
        """.trimIndent()))
        val page = (session.notifications(account, 2) as AuthResult.Success).value
        val item = page.items.single()
        assertEquals(21L, page.total)
        assertEquals(null, item.readAt)
        assertEquals(NotificationDestination.Interview, item.destination(UserRole.Candidate))
        assertEquals(NotificationDestination.Interview, item.destination(UserRole.Interviewer))
        assertEquals(null, item.destination(UserRole.Hr))
        assertEquals(null, item.copy(entityType = "application").destination(UserRole.Candidate))
        assertEquals(null, item.copy(entityId = null).destination(UserRole.Candidate))
        assertEquals(NotificationDestination.StaffApplication,
            item.copy(type = "newApplication", entityType = "application").destination(UserRole.Hr))
        assertEquals(NotificationDestination.CandidateApplication,
            item.copy(type = "applicationStatusChanged", entityType = "application").destination(UserRole.Candidate))
        val read = server.takeRequest()
        assertEquals("GET", read.method)
        assertEquals("/api/v1/notifications?page=2", read.path)
        assertEquals("Bearer access-initial", read.getHeader("Authorization"))

        val membership = UUID(0, 473)
        server.enqueue(tokens("notify", membership = membership, role = "interviewer"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
        server.takeRequest()
        val interviewer = (session.state.value as SessionState.Active).account
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.notifications(account, 1))
        assertEquals(before, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(tokens("other-panel", membership = UUID(0, 474), role = "interviewer"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.notifications(interviewer, 1))
        assertEquals("/api/v1/notifications?page=1", server.takeRequest().path)
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        assertEquals(before + 2, server.requestCount)
    }

    @Test
    fun interviewReadsUseRoleRoutesAndHideStaffParticipantsFromCandidate() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 423)
        val member = UUID(0, 424)
        val start = java.time.Instant.parse("2026-12-07T04:00:00Z")
        val end = start.plusSeconds(1800)
        val window = InterviewWindow(start, end)
        val detail = """
            {"id":"$id","applicationId":"${UUID(0, 425)}","startAt":"$start","endAt":"$end","status":"scheduled",
             "mode":"online","locationOrJoinUrl":"https://example.test/meeting","version":1,"allowedActions":[],
             "interviewerMembershipIds":["$member"]}
        """.trimIndent()
        val page = """{"items":[$detail],"page":1,"pageSize":20,"total":1}"""
        server.enqueue(MockResponse().setBody(page))
        val public = (session.interviews(candidate, 1, window) as AuthResult.Success).value.items.single()
        assertEquals(InterviewStatus.Scheduled, public.status)
        assertEquals(emptyList<UUID>(), public.interviewerMembershipIds)
        val candidateList = server.takeRequest().requestUrl!!
        assertEquals("/api/v1/me/interviews", candidateList.encodedPath)
        assertEquals(start.toString(), candidateList.queryParameter("from"))
        assertEquals(end.toString(), candidateList.queryParameter("to"))
        server.enqueue(MockResponse().setBody(page))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.interviews(candidate, 1, InterviewWindow(null, start)))
        server.takeRequest()

        server.enqueue(tokens("interview-hr", membership = member, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody(page))
        assertEquals(true, session.interviews(hr, 1, window) is AuthResult.Success)
        assertEquals("/api/v1/interviews", server.takeRequest().requestUrl!!.encodedPath)
        server.enqueue(MockResponse().setBody(detail))
        assertEquals(listOf(member), (session.interview(hr, id) as AuthResult.Success).value.interviewerMembershipIds)
        assertEquals("/api/v1/interviews/$id", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), session.interview(hr, id))
        server.takeRequest()
        val zone = java.time.ZoneId.of("Asia/Qyzylorda")
        val day = java.time.LocalDate.of(2026, 12, 7)
        assertEquals(java.time.Instant.parse("2026-12-06T19:00:00Z"), InterviewWindow.days(day, day.plusDays(1), zone).from)
    }

    @Test
    fun fixedInterviewSchedulingValidatesPanelAndPreservesScheduleConflict() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val start = java.time.Instant.parse("2099-12-07T04:00:00Z")
        val end = start.plusSeconds(1800)
        val application = UUID(0, 432)
        val member = UUID(0, 433)
        val id = UUID(0, 434)
        val draft = InterviewSchedule(application, start, end, InterviewMode.Online, "https://example.test/meet", listOf(member))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.scheduleInterview(candidate, draft))
        server.enqueue(tokens("scheduler", membership = UUID(0, 435), role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(UUID(0, 435)))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.scheduleInterview(hr, draft.copy(interviewerMembershipIds = listOf(member, member))))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.scheduleInterview(hr, draft.copy(location = "https://someone@example.test/meet")))
        assertEquals(before, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"schedule_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InterviewScheduleConflict), session.scheduleInterview(hr, draft))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/interviews", request.path)
        assertEquals("Bearer access-scheduler", request.getHeader("Authorization"))
        assertEquals("""{"applicationId":"$application","startAt":"$start","endAt":"$end","mode":"online","locationOrJoinUrl":"https://example.test/meet","interviewerMembershipIds":["$member"]}""", request.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(201).setBody("""
            {"id":"$id","applicationId":"$application","startAt":"$start","endAt":"$end","status":"scheduled","mode":"online",
             "locationOrJoinUrl":"https://example.test/meet","version":1,"allowedActions":[],"interviewerMembershipIds":["$member"]}
        """.trimIndent()))
        assertEquals(id, (session.scheduleInterview(hr, draft) as AuthResult.Success).value.id)
        server.takeRequest()
        server.enqueue(MockResponse().setBody("""
            {"id":"$id","applicationId":"$application","startAt":null,"endAt":null,"status":"scheduled","mode":"online",
             "locationOrJoinUrl":"https://example.test/meet","version":1,"allowedActions":[],"interviewerMembershipIds":["$member"]}
        """.trimIndent()))
        assertEquals(null, (session.interview(hr, id) as AuthResult.Success).value.startAt)
        server.takeRequest()
        val zone = java.time.ZoneId.of("Europe/Berlin")
        assertEquals(null, com.example.mobileapp.feature.account.interviewLocalTime("2026-03-29 02:30", zone))
        assertEquals(null, com.example.mobileapp.feature.account.interviewLocalTime("2026-10-25 02:30", zone))
    }

    @Test
    fun candidateComparisonPinsRevisionAndDistinguishesZeroFromMissing() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val vacancy = UUID(0, 546)
        val template = AssessmentTemplateRef(UUID(0, 547), 2)
        val criterion = UUID(0, 548)
        val member = UUID(0, 549)
        val query = CandidateComparisonQuery(" Synthetic ", descending = true)
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.candidateComparison(candidate, vacancy, template, 2, query))
        assertEquals(before, server.requestCount)
        server.enqueue(tokens("comparison", membership = member, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account

        fun response(version: Int = 2, score: String = "0") = """
            {"vacancyId":"$vacancy","templateId":"${template.id}","templateVersion":$version,"title":"Case","criteria":[{"id":"$criterion","name":"Clarity","maxScore":5}],
             "items":[{"applicationId":"${UUID(0,550)}","candidateId":"${UUID(0,551)}","displayName":"Synthetic one",
              "assessmentId":"${UUID(0,552)}","assessmentStatus":"reviewed","scores":[{"criterionId":"$criterion","score":$score}]},
             {"applicationId":"${UUID(0,553)}","candidateId":"${UUID(0,554)}","displayName":"Synthetic two",
              "assessmentId":null,"assessmentStatus":null,"scores":[{"criterionId":"$criterion","score":null}]}],"page":2,"pageSize":20,"total":22}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(response()))
        val comparison = (session.candidateComparison(manager, vacancy, template, 2, query) as AuthResult.Success).value
        assertEquals(listOf(0, null), comparison.candidates.items.map { it.scores.getValue(criterion) })
        val sent = server.takeRequest()
        assertEquals("/api/v1/vacancies/$vacancy/candidate-comparison?templateId=${template.id}&templateVersion=2&page=2&search=Synthetic&sort=-name", sent.path)
        assertEquals("Bearer access-comparison", sent.getHeader("Authorization"))
        for (invalid in listOf(response(version = 3), response(score = "6"))) {
            server.enqueue(MockResponse().setBody(invalid))
            assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.candidateComparison(manager, vacancy, template, 2, query))
            server.takeRequest()
        }
    }

    @Test
    fun assessmentsSubmitTypedAnswersAndReviewIncludesZeroWithoutLeakingScores() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 530)
        val template = UUID(0, 531)
        val application = UUID(0, 532)
        val text = UUID(0, 533)
        val selection = UUID(0, 534)
        val optionA = UUID(0, 535)
        val optionB = UUID(0, 536)
        val criterion = UUID(0, 537)
        val managerId = UUID(0, 538)
        val whenSubmitted = "2026-12-08T06:00:00Z"
        fun summary(status: String, version: Int, submittedAt: String = "null") =
            """{"id":"$id","applicationId":"$application","title":"Task","type":"test","assignedAt":"2026-12-08T04:00:00Z","dueAt":"2099-12-08T05:00:00Z","status":"$status","version":$version,"submittedAt":$submittedAt}"""
        val questions = """[{"id":"$text","prompt":"Explain","type":"freeText","required":true,"options":[]},{"id":"$selection","prompt":"Choose","type":"multipleChoice","required":true,"options":[{"id":"$optionA","text":"A"},{"id":"$optionB","text":"B"}]}]"""
        server.enqueue(MockResponse().setBody("""{"assessment":${summary("assigned",1)},"instructions":"Read","questions":$questions}"""))
        val detail = (session.assessment(candidate, id) as AuthResult.Success).value
        server.takeRequest()
        val answerA = AssessmentAnswer(text, " Response ")
        val answerB = AssessmentAnswer(selection, optionIds = linkedSetOf(optionA, optionB))
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidAssessmentAnswers), session.submitAssessment(candidate, detail, listOf(answerA)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidAssessmentAnswers),
            session.submitAssessment(candidate, detail, listOf(answerA, answerB.copy(optionIds = setOf(text)))))
        assertEquals(before, server.requestCount)

        val answers = """[{"questionId":"$text","text":"Response","optionIds":null},{"questionId":"$selection","text":null,"optionIds":["$optionA","$optionB"]}]"""
        val submitted = summary("submitted", 2, "\"$whenSubmitted\"")
        server.enqueue(MockResponse().setBody(submitted))
        assertEquals(AssessmentStatus.Submitted, (session.submitAssessment(candidate, detail, listOf(answerA, answerB)) as AuthResult.Success).value.status)
        val submit = server.takeRequest()
        assertEquals("/api/v1/assessments/$id/submit", submit.path)
        assertEquals("""{"version":1,"answers":$answers}""", submit.body.readUtf8())

        val staffFields = """"templateId":"$template","templateVersion":3,"instructions":"Read","questions":$questions,"criteria":[{"id":"$criterion","name":"Clarity","maxScore":5}],"cancellationReason":null,"answers":$answers"""
        val review = """{"reviewedAt":"2026-12-08T06:15:00Z","comment":"Check reasoning","scores":[{"criterionId":"$criterion","score":0,"maxScore":5}]}"""
        val reviewed = """{"assessment":${summary("reviewed",3,"\"$whenSubmitted\"")},$staffFields,"review":$review}"""
        server.enqueue(MockResponse().setBody(reviewed))
        val candidateResult = (session.assessment(candidate, id) as AuthResult.Success).value
        assertEquals(null, candidateResult.staff)
        assertEquals(listOf(answerA.copy(text = "Response"), answerB), candidateResult.answers)
        server.takeRequest()

        server.enqueue(tokens("assessment-review", membership = managerId, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(managerId))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"assessment":$submitted,$staffFields}"""))
        val source = (session.assessment(manager, id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.InvalidAssessmentScores),
            session.reviewAssessment(manager, source, AssessmentReviewDraft(mapOf(criterion to 6), "Comment")))
        server.enqueue(MockResponse().setBody(reviewed))
        val saved = (session.reviewAssessment(manager, source, AssessmentReviewDraft(mapOf(criterion to 0),
            " Check reasoning ")) as AuthResult.Success).value
        assertEquals(AssessmentStatus.Reviewed, saved.status)
        val request = server.takeRequest()
        assertEquals("/api/v1/assessments/$id/review", request.path)
        assertEquals("""{"version":2,"scores":[{"criterionId":"$criterion","score":0}],"comment":"Check reasoning"}""", request.body.readUtf8())
    }

    @Test
    fun assessmentsUseCandidateRouteAndHrPinsVersionAndCancels() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val application = UUID(0, 519)
        val template = UUID(0, 520)
        val id = UUID(0, 521)
        val question = UUID(0, 522)
        val criterion = UUID(0, 523)
        val due = java.time.Instant.parse("2099-12-09T12:30:00Z")
        val request = AssessmentAssignment(application, AssessmentTemplateRef(template, 2), due)
        fun summary(status: String = "assigned", version: Int = 1) =
            """{"id":"$id","applicationId":"$application","title":"Synthetic task","type":"test","assignedAt":"2026-12-08T04:00:00Z","dueAt":"$due","status":"$status","version":$version,"submittedAt":null}"""
        val questions = """[{"id":"$question","prompt":"Explain","type":"freeText","required":true,"options":[]}]"""
        val criteria = """[{"id":"$criterion","name":"Clarity","maxScore":5}]"""
        val staff = """{"assessment":${summary()},"templateId":"$template","templateVersion":2,"instructions":"Give an example","questions":$questions,"criteria":$criteria,"cancellationReason":null}"""
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.assignAssessment(candidate, request))
        server.enqueue(MockResponse().setBody("""{"items":[${summary()}],"page":1,"pageSize":20,"total":1}"""))
        assertEquals(id, (session.assessments(candidate, 1, null, AssessmentStatus.Assigned) as AuthResult.Success).value.items.single().id)
        assertEquals("/api/v1/me/assessments?page=1&status=assigned", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(staff))
        val visible = (session.assessment(candidate, id) as AuthResult.Success).value
        assertEquals(null, visible.staff)
        assertEquals("Explain", visible.questions.single().prompt)
        assertEquals("/api/v1/assessments/$id", server.takeRequest().path)

        val member = UUID(0, 524)
        server.enqueue(tokens("assign-hr", membership = member, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"items":[${summary()}],"page":1,"pageSize":20,"total":1}"""))
        assertEquals(id, (session.assessments(hr, 1, application, null) as AuthResult.Success).value.items.single().id)
        assertEquals("/api/v1/assessments?page=1&applicationId=$application", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(201).setBody(staff))
        val created = (session.assignAssessment(hr, request) as AuthResult.Success).value
        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/v1/assessments", sent.path)
        assertEquals("""{"applicationId":"$application","templateId":"$template","templateVersion":2,"dueAt":"$due"}""", sent.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.AssessmentVersionConflict), session.cancelAssessment(hr, created, "Obsolete"))
        server.takeRequest()
        server.enqueue(MockResponse().setBody(summary("cancelled", 2)))
        val cancelled = (session.cancelAssessment(hr, created, " Obsolete ") as AuthResult.Success).value
        assertEquals(AssessmentStatus.Cancelled, cancelled.status)
        val cancel = server.takeRequest()
        assertEquals("/api/v1/assessments/$id/cancel", cancel.path)
        assertEquals("""{"version":1,"reason":"Obsolete"}""", cancel.body.readUtf8())
    }

    @Test
    fun candidateDeletesResumeThroughOwnerRouteAndStaffCannotDelete() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 720)
        val path = "/api/v1/documents/$id"
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.deleteResume(candidate, id))
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals(path, request.path)

        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), session.resumeDocument(candidate, id))
        assertEquals(path, server.takeRequest().path)

        server.enqueue(tokens("resume-staff", membership = UUID(0, 721), role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(UUID(0, 721)))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.deleteResume(candidate, id))
        val staff = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.deleteResume(staff, id))
    }

    @Test
    fun candidateDownloadsOnlyCleanResumeWithMatchingPayload() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 713)
        val path = "/api/v1/documents/$id"
        val data = "%PDF-synthetic".encodeToByteArray()
        server.enqueue(MockResponse().setBody("""{"id":"$id","fileName":"resume.pdf","mediaType":"application/pdf","size":${data.size},"scanStatus":"clean","createdAt":"2026-12-09T12:00:00Z","purpose":"resume"}"""))
        val clean = (session.resumeDocument(candidate, id) as AuthResult.Success).value
        assertEquals(DocumentScanStatus.Clean, clean.scanStatus)
        assertEquals(path, server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.ResumeNotClean),
            session.downloadResume(candidate, clean.copy(scanStatus = DocumentScanStatus.Infected)))

        server.enqueue(MockResponse().setResponseCode(409))
        assertEquals(AuthResult.Failure(AuthIssue.ResumeNotClean), session.downloadResume(candidate, clean))
        assertEquals("$path/download", server.takeRequest().path)
        server.enqueue(MockResponse().setHeader("Content-Type", "text/plain").setBody(data.decodeToString()))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.downloadResume(candidate, clean))
        server.takeRequest()
        server.enqueue(MockResponse().setHeader("Content-Type", "application/pdf").setChunkedBody(data.decodeToString() + "extra", 4))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.downloadResume(candidate, clean))
        server.takeRequest()
        server.enqueue(MockResponse().setHeader("Content-Type", "application/pdf").setBody(data.decodeToString()))
        val downloaded = (session.downloadResume(candidate, clean) as AuthResult.Success).value
        assertEquals(data.toList(), downloaded.toList())
        assertEquals("GET", server.takeRequest().method)
    }

    @Test
    fun candidateResumeUploadUsesOwnOwnerAndDocumentRoutes() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 710)
        val bytes = "%PDF-1.7\nSynthetic resume".encodeToByteArray()
        val file = ResumeUpload("resume.pdf", bytes)
        val metadata = """{"id":"$id","fileName":"resume.pdf","mediaType":"application/pdf","size":${bytes.size},"scanStatus":"pending","createdAt":"2026-12-09T12:00:00Z","purpose":"resume"}"""
        val progress = mutableListOf<Int>()

        server.enqueue(MockResponse().setResponseCode(201).setBody(metadata))
        val uploaded = (session.uploadResume(candidate, file) { progress += it } as AuthResult.Success).value
        assertEquals(DocumentScanStatus.Pending, uploaded.scanStatus)
        assertEquals(bytes.size.toLong(), uploaded.size)
        assertEquals(100, progress.last())
        val post = server.takeRequest()
        assertEquals("/api/v1/documents", post.path)
        assertEquals("POST", post.method)
        val form = post.body.readUtf8()
        assertTrue(form.contains("""name="file"; filename="resume.pdf""""))
        assertTrue(form.contains("Content-Type: application/pdf"))
        assertTrue(form.contains("%PDF-1.7"))
        assertTrue(form.contains("""name="purpose"""") && form.contains("\r\nresume\r\n"))
        assertTrue(form.contains("""name="ownerId"""") && form.contains(candidate.user.id.toString()))

        server.enqueue(MockResponse().setBody("""{"items":[$metadata],"page":2,"pageSize":20,"total":21}"""))
        assertEquals(uploaded, (session.resumeDocuments(candidate, 2) as AuthResult.Success).value.items.single())
        assertEquals("/api/v1/me/documents?page=2", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(metadata))
        assertEquals(AuthResult.Success(uploaded), session.resumeDocument(candidate, id))
        assertEquals("/api/v1/documents/$id", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(415))
        assertEquals(AuthResult.Failure(AuthIssue.ResumeUnsupported), session.uploadResume(candidate, file) {})
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(413))
        assertEquals(AuthResult.Failure(AuthIssue.ResumeTooLarge), session.uploadResume(candidate, file) {})
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.ResumeUnsupported), session.uploadResume(candidate, ResumeUpload("../resume.pdf", bytes)) {})

        val staffId = UUID(0, 711)
        server.enqueue(tokens("resume-hr", membership = staffId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(staffId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.resumeDocuments(hr, 1))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.uploadResume(hr, file) {})
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.resumeDocument(candidate, id))
    }

    @Test
    fun candidateOfferResponseUsesVersionAndStableKeyWithValidatedReceipt() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 635)
        val application = UUID(0, 636)
        val onboarding = UUID(0, 637)
        val key = UUID(0, 638)
        val path = "/api/v1/offers/$id"
        val time = "2026-12-09T10:00:00Z"
        server.enqueue(MockResponse().setBody("""{"id":"$id","applicationId":"$application","version":4,"revision":1,"status":"sent","compensationMinor":5000,"currency":"KZT","conditions":"Hybrid","startDate":"2099-10-21","expiresAt":null,"sentAt":"$time","allowedActions":["respond"]}"""))
        val offer = (session.candidateOffer(candidate, id) as AuthResult.Success).value
        assertEquals(path, server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput),
            session.respondToOffer(candidate, offer, OfferResponseInput(OfferDecision.Decline, " "), key))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden),
            session.respondToOffer(candidate, offer.copy(canRespond = false), OfferResponseInput(OfferDecision.Accept), key))
        val receipt = """{"offerId":"$id","version":5,"revision":1,"status":"accepted","respondedAt":"$time","reason":null,"onboardingId":"$onboarding"}"""
        repeat(2) {
            server.enqueue(MockResponse().setBody(receipt))
            val result = (session.respondToOffer(candidate, offer, OfferResponseInput(OfferDecision.Accept), key) as AuthResult.Success).value
            assertEquals(onboarding, result.onboardingId)
            assertEquals(OfferStatus.Accepted, result.status)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("$path/respond", request.path)
            assertEquals(key.toString(), request.getHeader("Idempotency-Key"))
            assertEquals("""{"version":4,"decision":"accept"}""", request.body.readUtf8())
        }
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict),
            session.respondToOffer(candidate, offer, OfferResponseInput(OfferDecision.Decline, " Other plans "), key))
        assertEquals("""{"version":4,"decision":"decline","reason":"Other plans"}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun approvedOfferDeliveryRetainsApprovalAndCandidateReadsOnlyDeliveredOffers() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val application = UUID(0, 622)
        val id = UUID(0, 623)
        val hrId = UUID(0, 624)
        val managerId = UUID(0, 625)
        val path = "/api/v1/offers/$id"
        val sentAt = "2026-12-09T10:00:00Z"
        val terms = """"compensationMinor":700000,"currency":"KZT","conditions":"Hybrid","startDate":"2099-10-21","expiresAt":null"""
        val approval = """{"version":3,"revision":1,"action":"approved","authorMembershipId":"$managerId","occurredAt":"2026-12-09T09:00:00Z","reason":null}"""
        fun detail(version: Int, status: String, actions: String, delivery: String) =
            """{"id":"$id","applicationId":"$application","version":$version,"revision":1,"status":"$status",$terms,"allowedActions":$actions,"sentAt":$delivery,"template":null,"lastApproval":$approval}"""

        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), session.candidateOffer(candidate, id))
        assertEquals(path, server.takeRequest().path)

        server.enqueue(tokens("send-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.candidateOffers(hr, 1, null))
        server.enqueue(MockResponse().setBody(detail(3, "approved", """["send"]""", "null")))
        val approved = (session.staffOffer(hr, application, id) as AuthResult.Success).value
        assertEquals(true, approved.canSend)
        server.takeRequest()

        val delivered = detail(4, "sent", "[]", """"$sentAt"""")
        server.enqueue(MockResponse().setBody(delivered))
        val sent = (session.sendOffer(hr, approved) as AuthResult.Success).value
        val receipt = server.takeRequest()
        assertEquals("$path/send", receipt.path)
        assertEquals("POST", receipt.method)
        assertEquals("""{"version":3}""", receipt.body.readUtf8())
        assertEquals(approved.lastApproval, sent.lastApproval)
        assertEquals(Instant.parse(sentAt), sent.sentAt)
        assertEquals(false, sent.canSend)

        server.enqueue(tokens("send-candidate"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(null))
        server.takeRequest()
        val restored = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.sendOffer(restored, approved))
        val candidateJson = """{"id":"$id","applicationId":"$application","version":4,"revision":1,"status":"expired",$terms,"sentAt":"$sentAt","allowedActions":[]}"""
        server.enqueue(MockResponse().setBody("""{"items":[$candidateJson],"page":2,"pageSize":20,"total":21}"""))
        val query = CandidateOfferQuery(OfferStatus.Expired, CandidateOfferOrder.Oldest)
        val page = (session.candidateOffers(restored, 2, application, query) as AuthResult.Success).value
        assertEquals(OfferStatus.Expired, page.items.single().status)
        assertEquals("/api/v1/me/offers?page=2&applicationId=$application&status=expired&sort=updatedAt", server.takeRequest().path)
        server.enqueue(MockResponse().setBody("""{"items":[${candidateJson.replace("expired", "sent")}],"page":2,"pageSize":20,"total":21}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.candidateOffers(restored, 2, application, query))
        server.takeRequest()
        server.enqueue(MockResponse().setBody(candidateJson.replace("expired", "sent")))
        assertEquals(OfferStatus.Sent, (session.candidateOffer(restored, id) as AuthResult.Success).value.status)
        assertEquals(path, server.takeRequest().path)
        server.enqueue(MockResponse().setBody(candidateJson.replace("expired", "approved")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.candidateOffer(restored, id))
        server.takeRequest()
        server.enqueue(MockResponse().setBody(candidateJson.replace("expired", "withdrawn")))
        val withdrawn = (session.candidateOffer(restored, id) as AuthResult.Success).value
        assertEquals(OfferStatus.Withdrawn, withdrawn.status)
        assertEquals(false, withdrawn.canRespond)
    }

    @Test
    fun staffOfferApprovalFollowsServerActionsAndPreservesRevisionHistory() = runTest {
        val session = login()
        val application = UUID(0, 601)
        val id = UUID(0, 602)
        val hrId = UUID(0, 603)
        val managerId = UUID(0, 604)
        val path = "/api/v1/offers/$id"
        val terms = """"compensationMinor":123000,"currency":"KZT","conditions":"Hybrid","startDate":"2099-10-21","expiresAt":null,"template":null"""
        fun event(version: Int, action: String, author: UUID, reason: String = "null") =
            """{"version":$version,"revision":1,"action":"$action","authorMembershipId":"$author","occurredAt":"2026-12-09T09:00:00Z","reason":$reason}"""
        fun detail(version: Int, status: String, actions: String, approval: String = "null") =
            """{"id":"$id","applicationId":"$application","version":$version,"revision":1,"status":"$status",$terms,"allowedActions":$actions,"lastApproval":$approval}"""

        server.enqueue(tokens("approval-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody(detail(1, "draft", """["editDraft","submit"]""")))
        val draft = (session.staffOffer(hr, application, id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(setOf(OfferApprovalAction.Submit), draft.approvalActions)
        val submitted = event(2, "submitted", hrId)
        server.enqueue(MockResponse().setBody(detail(2, "pendingApproval", "[]", submitted)))
        val pending = (session.changeOfferApproval(hr, draft, OfferApprovalAction.Submit, null) as AuthResult.Success).value
        val submit = server.takeRequest()
        assertEquals("POST", submit.method)
        assertEquals("$path/submit", submit.path)
        assertEquals("""{"version":1}""", submit.body.readUtf8())
        assertEquals(1, pending.revision)

        server.enqueue(tokens("approval-manager", membership = managerId, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(managerId))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.changeOfferApproval(manager, draft, OfferApprovalAction.Submit, null))
        val decisions = """["approve","rejectApproval"]"""
        server.enqueue(MockResponse().setBody(detail(2, "pendingApproval", decisions, submitted)))
        val forReview = (session.staffOffer(manager, application, id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput),
            session.changeOfferApproval(manager, forReview, OfferApprovalAction.Return, " "))
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict),
            session.changeOfferApproval(manager, forReview, OfferApprovalAction.Approve, null))
        assertEquals("$path/approve", server.takeRequest().path)

        val returned = event(3, "rejected", managerId, """"Clarify terms"""")
        server.enqueue(MockResponse().setBody(detail(3, "draft", "[]", returned)))
        val result = (session.changeOfferApproval(manager, forReview, OfferApprovalAction.Return, " Clarify terms ") as AuthResult.Success).value
        val request = server.takeRequest()
        assertEquals("$path/reject-approval", request.path)
        assertEquals("""{"version":2,"reason":"Clarify terms"}""", request.body.readUtf8())
        assertEquals(OfferStatus.Draft, result.status)
        assertEquals("Clarify terms", result.lastApproval?.reason)
        server.enqueue(MockResponse().setBody("""{"items":[{"revision":1,$terms,"createdAt":"2026-12-09T08:00:00Z","authorMembershipId":"$hrId","approvals":[$submitted,$returned]}],"page":1,"pageSize":20,"total":1}"""))
        val history = (session.offerRevisions(manager, id, 1) as AuthResult.Success).value.items.single()
        assertEquals(listOf(OfferApprovalAction.Submit, OfferApprovalAction.Return), history.approvals.map { it.action })
        assertEquals("$path/versions?page=1", server.takeRequest().path)
    }

    @Test
    fun hiringAnalyticsUsesScopedFiltersAndPreservesSkippedStageConversions() = runTest {
        val session = login()
        val member = UUID(0, 880)
        val from = "2026-12-01T00:00:00Z"
        val to = "2027-01-01T00:00:00Z"
        val department = UUID(0, 881)
        val vacancy = UUID(0, 882)
        val source = UUID(0, 883)
        val filter = HiringAnalyticsFilter(Instant.parse(from), Instant.parse(to), department, vacancy, source)
        val echoed = """{"from":"$from","to":"$to","departmentId":"$department","vacancyId":"$vacancy","sourceId":"$source"}"""
        fun active() = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.hiringOverview(active(), filter))
        server.enqueue(tokens("analytics-hr", membership = member, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.hiringFunnel(active(), filter.copy(to = filter.from)))

        server.enqueue(MockResponse().setBody("""{"filter":$echoed,"applications":4,"hired":1,"rejected":1,"withdrawn":0,"hireRate":0.25}"""))
        val overview = (session.hiringOverview(active(), filter) as AuthResult.Success).value
        val request = requireNotNull(server.takeRequest().requestUrl)
        assertEquals("/api/v1/analytics/overview", request.encodedPath)
        assertEquals(from, request.queryParameter("from"))
        assertEquals(to, request.queryParameter("to"))
        assertEquals(department.toString(), request.queryParameter("departmentId"))
        assertEquals(vacancy.toString(), request.queryParameter("vacancyId"))
        assertEquals(source.toString(), request.queryParameter("sourceId"))
        assertEquals(0.25, overview.hireRate)

        val stages = listOf("new", "screening", "interview", "assessment", "finalDecision", "offer", "hired")
        val counts = listOf(4, 1, 2, 0, 1, 1, 1)
        val conversions = listOf("null", "0.25", "2.0", "0.0", "null", "1.0", "1.0")
        val rows = stages.mapIndexed { index, stage ->
            """{"stage":"$stage","reached":${counts[index]},"previousReached":${counts.getOrNull(index - 1)},"conversionFromPrevious":${conversions[index]}}"""
        }.joinToString(",")
        server.enqueue(MockResponse().setBody("""{"filter":$echoed,"applications":4,"stages":[$rows],"rejected":1,"withdrawn":0}"""))
        val funnel = (session.hiringFunnel(active(), filter) as AuthResult.Success).value
        assertEquals("/api/v1/analytics/funnel", server.takeRequest().requestUrl?.encodedPath)
        assertEquals(2.0, funnel.stages[2].conversion)
        assertEquals(0.0, funnel.stages[3].conversion)
        assertEquals(null, funnel.stages[4].conversion)

        server.enqueue(MockResponse().setBody("""{"filter":$echoed,"applications":0,"hired":0,"rejected":0,"withdrawn":0,"hireRate":null}"""))
        assertEquals(null, (session.hiringOverview(active(), filter) as AuthResult.Success).value.hireRate)
        server.takeRequest()
    }

    @Test
    fun onboardingDocumentsStayScopedAndReuseProtectedFileOperations() = runTest {
        val session = login()
        val onboarding = UUID(0, 870)
        val document = UUID(0, 871)
        val resume = UUID(0, 872)
        val path = "/api/v1/onboardings/$onboarding/documents"
        val metadata = """{"id":"$document","fileName":"id.pdf","mediaType":"application/pdf","size":4,"scanStatus":"pending","createdAt":"2026-12-17T10:00:00Z","purpose":"onboarding","onboardingId":"$onboarding"}"""
        val resumeMetadata = metadata.replace(document.toString(), resume.toString()).replace("\"purpose\":\"onboarding\"", "\"purpose\":\"resume\"")
            .replace("\"onboardingId\":\"$onboarding\"", "\"onboardingId\":null")
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, member: Long) {
            val membership = UUID(0, member)
            server.enqueue(tokens("onboarding-documents-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }
        server.enqueue(MockResponse().setBody("""{"items":[$metadata,$resumeMetadata],"page":1,"pageSize":20,"total":2}"""))
        val resumes = (session.resumeDocuments(active(), 1) as AuthResult.Success).value
        assertEquals(listOf(resume), resumes.items.map { it.id })
        server.takeRequest()

        val file = ResumeUpload("id.pdf", "%PDF".encodeToByteArray())
        server.enqueue(MockResponse().setResponseCode(201).setBody(metadata))
        val uploaded = (session.uploadResume(active(), file, onboarding) {} as AuthResult.Success).value
        val post = server.takeRequest()
        assertEquals("/api/v1/documents", post.path)
        val body = post.body.readUtf8()
        assertTrue(body.contains("name=\"purpose\"") && body.contains("\r\nonboarding\r\n"))
        assertTrue(body.contains("name=\"onboardingId\"") && body.contains("\r\n$onboarding\r\n"))
        assertEquals(AuthResult.Failure(AuthIssue.ResumeNotClean), session.downloadResume(active(), uploaded))

        switch("hiringManager", 873)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.onboardingDocuments(active(), onboarding, 1))
        switch("hr", 874)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.uploadResume(active(), file, onboarding) {})
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.deleteResume(active(), document))
        val clean = metadata.replace("pending", "clean")
        server.enqueue(MockResponse().setBody("""{"items":[$clean],"page":1,"pageSize":20,"total":1}"""))
        val row = (session.onboardingDocuments(active(), onboarding, 1) as AuthResult.Success).value.items.single()
        assertEquals("$path?page=1", server.takeRequest().path)
        assertEquals(onboarding, row.onboardingId)
        server.enqueue(MockResponse().setBody(clean.replace(onboarding.toString(), UUID(0, 875).toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.resumeDocument(active(), document, onboarding))
        server.takeRequest()

        server.enqueue(MockResponse().setHeader("Content-Type", "application/pdf").setBody("%PDF"))
        assertEquals("%PDF", (session.downloadResume(active(), row) as AuthResult.Success).value.decodeToString())
        assertEquals("/api/v1/documents/$document/download", server.takeRequest().path)
    }

    @Test
    fun onboardingStartSendsVersionAndReadsActualStartForBothRoles() = runTest {
        val session = login()
        val id = UUID(0, 860)
        val application = UUID(0, 861)
        val offer = UUID(0, 862)
        val at = "2026-12-20T10:00:00Z"
        val path = "/api/v1/onboardings/$id"
        val base = """{"id":"$id","applicationId":"$application","vacancyTitle":"Engineer","startDate":"2026-12-20","status":"ready","createdAt":"$at","contacts":[]}"""
        val started = base.replace("ready", "started").dropLast(1) + ""","startedAt":"$at"}"""
        val sourceJson = base.dropLast(1) + ""","offerId":"$offer","version":3}"""
        val resultJson = started.dropLast(1) + ""","offerId":"$offer","version":4}"""
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, member: Long) {
            val membership = UUID(0, member)
            server.enqueue(tokens("onboarding-start-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }

        server.enqueue(MockResponse().setBody("""{"items":[$started],"page":1,"pageSize":20,"total":1}"""))
        val mine = (session.candidateOnboardings(active(), 1, OnboardingQuery()) as AuthResult.Success).value.items.single()
        assertEquals(Instant.parse(at), mine.startedAt)
        server.takeRequest()

        switch("hiringManager", 863)
        server.enqueue(MockResponse().setBody(sourceJson))
        val source = (session.staffOnboarding(active(), id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.confirmOnboardingStart(active(), source))
        assertEquals(false, source.canConfirmStart(java.time.LocalDate.of(2026, 12, 19)))
        assertEquals(true, source.canConfirmStart(java.time.LocalDate.of(2026, 12, 20)))

        switch("hr", 864)
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.confirmOnboardingStart(active(), source))
        server.takeRequest()
        server.enqueue(MockResponse().setBody(resultJson))
        val result = (session.confirmOnboardingStart(active(), source) as AuthResult.Success).value
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("$path/start", request.path)
        assertEquals("""{"version":3}""", request.body.readUtf8())
        assertEquals(mine, result.summary)
        assertEquals(4, result.version)
        assertEquals(AuthResult.Failure(AuthIssue.InvalidVacancyTransition), session.confirmOnboardingStart(active(), result))
    }

    @Test
    fun onboardingNoShowUsesPublishedRouteAndStaffOnlyReason() = runTest {
        val session = login()
        val id = UUID(0, 850)
        val application = UUID(0, 851)
        val offer = UUID(0, 852)
        val at = "2026-12-20T10:00:00Z"
        val path = "/api/v1/onboardings/$id"
        val base = """{"id":"$id","applicationId":"$application","vacancyTitle":"Engineer","startDate":"2026-12-20","status":"ready","createdAt":"$at","contacts":[]}"""
        val sourceJson = base.dropLast(1) + ""","offerId":"$offer","version":3}"""
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, member: Long) {
            val membership = UUID(0, member)
            server.enqueue(tokens("onboarding-no-show-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }
        server.enqueue(MockResponse().setBody("""{"items":[${base.replace("ready", "noShow")}],"page":1,"pageSize":20,"total":1}"""))
        val mine = (session.candidateOnboardings(active(), 1, OnboardingQuery()) as AuthResult.Success).value.items.single()
        assertEquals(OnboardingStatus.NoShow, mine.status)
        server.takeRequest()

        switch("hiringManager", 853)
        server.enqueue(MockResponse().setBody(sourceJson))
        val source = (session.staffOnboarding(active(), id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.recordOnboardingNoShow(active(), source, "Absent"))

        switch("hr", 854)
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.recordOnboardingNoShow(active(), source, " "))
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.recordOnboardingNoShow(active(), source, "Absent"))
        server.takeRequest()

        val closedJson = sourceJson.replace("ready", "noShow").replace("\"version\":3", "\"version\":4").dropLast(1) +
            ""","noShowAt":"$at","noShowReason":"Absent"}"""
        server.enqueue(MockResponse().setBody(closedJson))
        val result = (session.recordOnboardingNoShow(active(), source, " Absent ") as AuthResult.Success).value
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("$path/no-show", request.path)
        assertEquals("""{"version":3,"reason":"Absent"}""", request.body.readUtf8())
        assertEquals(OnboardingStatus.NoShow, result.summary.status)
        assertEquals(Instant.parse(at), result.noShow?.at)
        assertEquals(AuthResult.Failure(AuthIssue.InvalidVacancyTransition), session.recordOnboardingNoShow(active(), result, "Again"))
    }

    @Test
    fun onboardingDetailsUpdatesKeepOmittedFieldsAndCanClearContacts() = runTest {
        val session = login()
        val id = UUID(0, 843)
        val application = UUID(0, 844)
        val offer = UUID(0, 845)
        val path = "/api/v1/onboardings/$id"
        val base = """{"id":"$id","applicationId":"$application","vacancyTitle":"Engineer","startDate":"2027-01-15","status":"ready","createdAt":"2026-12-17T10:00:00Z""""
        val contact = """{"name":"HR","email":"hr@example.invalid","phone":null}"""
        val phoneContact = """{"name":"Manager","email":null,"phone":"+7 (700) 123-45-67"}"""
        fun row(version: Int, contacts: String, date: String = "2027-01-15") =
            base.replace("2027-01-15", date) + ""","offerId":"$offer","version":$version,"contacts":[$contacts]}"""
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, membership: UUID) {
            server.enqueue(tokens("onboarding-details-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }

        server.enqueue(MockResponse().setBody("""{"items":[$base,"contacts":[$contact]}],"page":1,"pageSize":20,"total":1}"""))
        val mine = (session.candidateOnboardings(active(), 1, OnboardingQuery()) as AuthResult.Success).value.items.single()
        assertEquals(listOf(OnboardingContact("HR", "hr@example.invalid")), mine.contacts)
        server.takeRequest()

        switch("hiringManager", UUID(0, 846))
        server.enqueue(MockResponse().setBody(row(2, contact)))
        val source = (session.staffOnboarding(active(), id) as AuthResult.Success).value
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.updateOnboarding(active(), source, OnboardingDetailsChanges(contacts = emptyList())))

        switch("hr", UUID(0, 847))
        val date = java.time.LocalDate.of(2027, 1, 18)
        server.enqueue(MockResponse().setBody(row(3, contact, date.toString())))
        val moved = (session.updateOnboarding(active(), source, OnboardingDetailsChanges(startDate = date)) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals(path, patch.path)
        assertEquals("""{"version":2,"startDate":"$date"}""", patch.body.readUtf8())
        assertEquals(source.summary.contacts, moved.summary.contacts)

        val replacement = listOf(OnboardingContact(" Manager ", phone = " +7 (700) 123-45-67 "), moved.summary.contacts.single())
        server.enqueue(MockResponse().setBody(row(4, "$phoneContact,$contact", date.toString())))
        val updated = (session.updateOnboarding(active(), moved, OnboardingDetailsChanges(contacts = replacement)) as AuthResult.Success).value
        assertEquals("""{"version":3,"contacts":[{"name":"Manager","phone":"+7 (700) 123-45-67"},{"name":"HR","email":"hr@example.invalid"}]}""",
            server.takeRequest().body.readUtf8())
        assertEquals(date, updated.summary.startDate)

        server.enqueue(MockResponse().setBody(row(5, "", date.toString())))
        val cleared = (session.updateOnboarding(active(), updated, OnboardingDetailsChanges(contacts = emptyList())) as AuthResult.Success).value
        assertEquals("""{"version":4,"contacts":[]}""", server.takeRequest().body.readUtf8())
        assertEquals(emptyList<OnboardingContact>(), cleared.summary.contacts)

        server.enqueue(MockResponse().setBody(row(5, "", date.toString())))
        assertEquals(AuthResult.Success(cleared), session.updateOnboarding(active(), cleared, OnboardingDetailsChanges(startDate = date)))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.updateOnboarding(active(), source, OnboardingDetailsChanges(startDate = date)))
        server.takeRequest()
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.updateOnboarding(active(), cleared,
            OnboardingDetailsChanges(contacts = listOf(OnboardingContact("HR", phone = "+---")))))
    }

    @Test
    fun onboardingTemplatesUseImmutableRevisionsAndVersionedApplication() = runTest {
        val session = login()
        val id = UUID(0, 833)
        val onboarding = UUID(0, 834)
        val assignee = UUID(0, 835)
        val taskId = UUID(0, 836)
        val timestamp = "2026-12-17T10:00:00Z"
        val path = "/api/v1/templates/onboarding"
        val applyPath = "/api/v1/onboardings/$onboarding/tasks/apply-template"
        val draft = OnboardingTemplateDraft(" Start checklist ", listOf(
            OnboardingTemplateItem(" Prepare laptop ", OnboardingTemplateOwner.HiringManager, true, "-2"),
            OnboardingTemplateItem("Welcome", OnboardingTemplateOwner.Hr, false),
        ))
        val json = """{"name":"Start checklist","tasks":[{"title":"Prepare laptop","owner":"hiringManager","required":true,"dueDaysFromStart":-2},{"title":"Welcome","owner":"hr","required":false,"dueDaysFromStart":null}]}"""
        fun template(version: Int) = """{"id":"$id","version":$version,"createdAt":"$timestamp","draft":$json}"""
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, membership: UUID) {
            server.enqueue(tokens("onboarding-template-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }
        val v1 = VersionedTemplateRef(id, 1)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.onboardingTemplates(active(), 1, "", OnboardingTemplateOrder.Recent))

        switch("admin", UUID(0, 837))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.applyOnboardingTemplate(active(), onboarding, 4, v1))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.saveOnboardingTemplate(active(), null,
            draft.copy(tasks = listOf(draft.tasks.first().copy(dueDays = "366")))))
        server.enqueue(MockResponse().setResponseCode(201).setBody(template(1)))
        val created = (session.saveOnboardingTemplate(active(), null, draft) as AuthResult.Success).value
        val create = server.takeRequest()
        assertEquals(path, create.path)
        assertEquals("POST", create.method)
        assertEquals(json, create.body.readUtf8())
        assertEquals(v1, created.ref)

        server.enqueue(MockResponse().setBody(template(2)))
        val updated = (session.saveOnboardingTemplate(active(), v1, draft) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$id", patch.path)
        assertEquals("""{"version":1,"draft":$json}""", patch.body.readUtf8())
        assertEquals(2, updated.ref.version)
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.archiveOnboardingTemplate(active(), updated.ref))
        val archive = server.takeRequest()
        assertEquals("DELETE", archive.method)
        assertEquals("$path/$id?version=2", archive.path)

        switch("hr", assignee)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.saveOnboardingTemplate(active(), null, draft))
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"Start checklist","version":2,"updatedAt":"$timestamp"}],"page":1,"pageSize":20,"total":1}"""))
        assertEquals(updated.ref, (session.onboardingTemplates(active(), 1, " Start ", OnboardingTemplateOrder.Oldest)
            as AuthResult.Success).value.items.single().ref)
        assertEquals("$path?page=1&search=Start&sort=updatedAt", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(template(1)))
        assertEquals(AuthResult.Success(created), session.onboardingTemplate(active(), id, 1))
        assertEquals("$path/$id?version=1", server.takeRequest().path)

        val task = """{"id":"$taskId","assigneeMembershipId":"$assignee","title":"Prepare laptop","required":true,"dueDate":"2027-01-13","createdAt":"$timestamp","completedAt":null,"version":1}"""
        val second = task.replace(taskId.toString(), UUID(0, 838).toString())
            .replace("Prepare laptop", "Welcome").replace("\"required\":true", "\"required\":false").replace("\"2027-01-13\"", "null")
        server.enqueue(MockResponse().setResponseCode(201).setBody(
            """{"templateId":"$id","templateVersion":1,"onboardingVersion":5,"tasks":[$task,$second]}"""))
        assertEquals(AuthResult.Success(Unit), session.applyOnboardingTemplate(active(), onboarding, 4, v1))
        val sent = server.takeRequest()
        assertEquals(applyPath, sent.path)
        assertEquals("POST", sent.method)
        assertEquals("""{"templateId":"$id","templateVersion":1,"onboardingVersion":4}""", sent.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"template_already_applied"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.OnboardingTemplateAlreadyApplied),
            session.applyOnboardingTemplate(active(), onboarding, 5, v1))
        server.takeRequest()
    }

    @Test
    fun onboardingChecklistUsesServerAssignmentsAndOptimisticVersions() = runTest {
        val session = login()
        val id = UUID(0, 820)
        val member = UUID(0, 821)
        val hrId = UUID(0, 822)
        val taskId = UUID(0, 823)
        val path = "/api/v1/onboardings/$id/tasks"
        val date = java.time.LocalDate.of(2027, 1, 15)
        val draft = NewOnboardingTask(" Prepare laptop ", member, true, date)
        val timestamp = "2026-12-17T10:00:00Z"
        fun task(version: Int, completedAt: String = "null") =
            """{"id":"$taskId","assigneeMembershipId":"$member","title":"Prepare laptop","required":true,"dueDate":"$date","createdAt":"$timestamp","completedAt":$completedAt,"version":$version}"""
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, membership: UUID) {
            server.enqueue(tokens("checklist-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }

        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.onboardingTasks(active(), id, 1, OnboardingTaskQuery()))
        switch("hr", hrId)
        server.enqueue(MockResponse().setResponseCode(201).setBody(task(1)))
        val created = (session.createOnboardingTask(active(), id, draft) as AuthResult.Success).value
        val post = server.takeRequest()
        assertEquals(path, post.path)
        assertEquals("POST", post.method)
        assertEquals("""{"title":"Prepare laptop","assigneeMembershipId":"$member","required":true,"dueDate":"$date"}""", post.body.readUtf8())

        switch("hiringManager", member)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.createOnboardingTask(active(), id, draft))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden),
            session.setOnboardingTaskCompletion(active(), id, created.copy(assigneeMembershipId = hrId), true))
        server.enqueue(MockResponse().setBody("""{"items":[${task(1)}],"page":2,"pageSize":20,"total":21}"""))
        val listed = (session.onboardingTasks(active(), id, 2, OnboardingTaskQuery(" laptop ", OnboardingTaskOrder.Latest))
            as AuthResult.Success).value.items.single()
        assertEquals(created, listed)
        assertEquals("$path?page=2&search=laptop&sort=-createdAt", server.takeRequest().path)

        server.enqueue(MockResponse().setBody(task(2, "\"$timestamp\"")))
        val completed = (session.setOnboardingTaskCompletion(active(), id, listed, true) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$taskId", patch.path)
        assertEquals("""{"version":1,"completed":true}""", patch.body.readUtf8())
        assertEquals(Instant.parse(timestamp), completed.completedAt)

        server.enqueue(MockResponse().setBody(task(3)))
        val reopened = (session.setOnboardingTaskCompletion(active(), id, completed, false) as AuthResult.Success).value
        assertEquals(null, reopened.completedAt)
        assertEquals("""{"version":2,"completed":false}""", server.takeRequest().body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.setOnboardingTaskCompletion(active(), id, listed, true))
        server.takeRequest()
    }

    @Test
    fun onboardingUsesSeparateContractsForCandidateAndAssignedStaff() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 805)
        val application = UUID(0, 806)
        val offer = UUID(0, 807)
        val member = UUID(0, 808)
        val planned = """{"id":"$id","applicationId":"$application","vacancyTitle":"Android Engineer","startDate":"2027-01-15","status":"planned","createdAt":"2026-12-16T10:00:00Z"}"""
        val ready = planned.replace("\"planned\"", "\"ready\"").dropLast(1) + ""","offerId":"$offer","version":2}"""
        fun page(item: String, number: Int = 1) =
            MockResponse().setBody("""{"items":[$item],"page":$number,"pageSize":20,"total":21}""")

        val beforeCandidate = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.staffOnboardings(candidate, 1, OnboardingQuery()))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.staffOnboarding(candidate, id))
        assertEquals(beforeCandidate, server.requestCount)

        server.enqueue(page(planned, number = 2))
        val query = OnboardingQuery(" Android ", OnboardingStatus.Planned, OnboardingOrder.Latest)
        val mine = (session.candidateOnboardings(candidate, 2, query) as AuthResult.Success).value.items.single()
        assertEquals("/api/v1/me/onboarding?page=2&search=Android&status=planned&sort=-startDate", server.takeRequest().path)
        assertEquals(id, mine.id)
        assertEquals(application, mine.applicationId)
        assertEquals(java.time.LocalDate.of(2027, 1, 15), mine.startDate)

        server.enqueue(tokens("onboarding-manager", membership = member, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.candidateOnboardings(manager, 1, OnboardingQuery()))

        server.enqueue(page(ready))
        val row = (session.staffOnboardings(manager, 1, OnboardingQuery(status = OnboardingStatus.Ready)) as AuthResult.Success).value.items.single()
        assertEquals("/api/v1/onboardings?page=1&status=ready&sort=startDate", server.takeRequest().path)
        assertEquals(OnboardingStatus.Ready, row.summary.status)
        assertEquals(offer, row.offerId)
        assertEquals(2, row.version)

        server.enqueue(MockResponse().setBody(ready))
        assertEquals(AuthResult.Success(row), session.staffOnboarding(manager, id))
        assertEquals("/api/v1/onboardings/$id", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(ready.replace(id.toString(), UUID(0, 809).toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.staffOnboarding(manager, id))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), session.staffOnboarding(manager, id))
        server.takeRequest()
    }

    @Test
    fun applicationEmailUsesPublishedOptInAndKeepsDeliveryPrivateToHr() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val hrId = UUID(0, 790)
        val application = UUID(0, 791)
        val message = UUID(0, 792)
        val template = UUID(0, 793)
        val date = "2026-12-16T09:00:00Z"
        val sendPath = "/api/v1/applications/$application/messages"
        val deliveryPath = "/api/v1/messages/$message/delivery"
        val sent = """{"id":"$message","applicationId":"$application","replyToId":null,"direction":"toCandidate","subject":"Next step","body":"Hello","createdAt":"$date"}"""
        val draft = MessageDraft.Text("Next step", "Hello", sendEmail = true)
        fun delivery(status: String, sentAt: String = "null") =
            """{"messageId":"$message","channel":"inApp","status":"delivered","deliveredAt":"$date","email":{"status":"$status","sentAt":$sentAt}}"""
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.sendApplicationMessage(candidate, application, draft))
        server.enqueue(MockResponse().setBody(delivery("pending")))
        val candidateDelivery = (session.messageDelivery(candidate, message) as AuthResult.Success).value
        assertEquals(null, candidateDelivery.email)
        assertEquals(deliveryPath, server.takeRequest().path)

        server.enqueue(tokens("mail-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account

        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"code":"email_unavailable"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.MessageEmailUnavailable), session.sendApplicationMessage(hr, application, draft))
        val request = server.takeRequest()
        assertEquals(sendPath, request.path)
        assertEquals("""{"template":null,"subject":"Next step","body":"Hello","sendEmail":true}""", request.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"candidate_email_unavailable"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.MessageCandidateEmailUnavailable),
            session.sendApplicationMessage(hr, application, MessageDraft.Template(VersionedTemplateRef(template, 2), sendEmail = true)))
        assertEquals("""{"template":{"id":"$template","version":2},"subject":null,"body":null,"sendEmail":true}""",
            server.takeRequest().body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(201).setBody(sent))
        assertEquals(message, (session.sendApplicationMessage(hr, application, draft.copy(sendEmail = false)) as AuthResult.Success).value.id)
        assertEquals("""{"template":null,"subject":"Next step","body":"Hello"}""", server.takeRequest().body.readUtf8())

        for ((status, state, timestamp) in listOf(
            Triple("pending", MessageEmailStatus.Pending, null),
            Triple("sent", MessageEmailStatus.Sent, date),
            Triple("failed", MessageEmailStatus.Failed, null),
        )) {
            server.enqueue(MockResponse().setBody(delivery(status, timestamp?.let { "\"$it\"" } ?: "null")))
            val info = (session.messageDelivery(hr, message) as AuthResult.Success).value
            assertEquals(state, info.email?.status)
            assertEquals(timestamp?.let(Instant::parse), info.email?.sentAt)
            assertEquals(deliveryPath, server.takeRequest().path)
        }
        server.enqueue(MockResponse().setBody(delivery("sent")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.messageDelivery(hr, message))
        server.takeRequest()
    }

    @Test
    fun communicationHistoryUsesPublishedRouteAndValidatesEachRole() = runTest {
        val session = login()
        val application = UUID(0, 780)
        val message = UUID(0, 781)
        val comment = UUID(0, 782)
        val path = "/api/v1/applications/$application/communications/timeline"
        val occurredAt = "2026-12-16T08:00:00Z"
        val sent = """{"kind":"messageSent","resourceId":"$message","occurredAt":"$occurredAt","version":null}"""
        val commentEvent = """{"kind":"commentAdded","resourceId":"$comment","occurredAt":"$occurredAt","version":null}"""
        fun followUp(kind: String, version: Int) =
            """{"kind":"$kind","resourceId":"$message","occurredAt":"$occurredAt","version":$version}"""
        fun page(items: String, number: Int = 1, total: Int = 20) =
            MockResponse().setBody("""{"items":[$items],"page":$number,"pageSize":20,"total":$total}""")
        fun active() = (session.state.value as SessionState.Active).account
        suspend fun switch(role: String, membership: UUID) {
            server.enqueue(tokens("history-$role", membership = membership, role = role))
            assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
            server.takeRequest()
        }

        server.enqueue(page(sent, number = 2, total = 21))
        val candidate = (session.communicationTimeline(active(), application, 2, CommunicationOrder.Oldest) as AuthResult.Success).value
        assertEquals("$path?page=2&sort=occurredAt", server.takeRequest().path)
        assertEquals(CommunicationEventKind.MessageSent, candidate.items.single().kind)
        assertEquals(message, candidate.items.single().resourceId)

        server.enqueue(page("$sent,$commentEvent"))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent))
        server.takeRequest()

        switch("hiringManager", UUID(0, 783))
        server.enqueue(page(commentEvent))
        val manager = (session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent) as AuthResult.Success).value
        assertEquals("$path?page=1&sort=-occurredAt", server.takeRequest().path)
        assertEquals(CommunicationEventKind.CommentAdded, manager.items.single().kind)
        server.enqueue(page(sent))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent))
        server.takeRequest()

        switch("hr", UUID(0, 784))
        val scheduled = followUp("followUpScheduled", 1)
        val rescheduled = followUp("followUpRescheduled", 2)
        val completed = followUp("followUpCompleted", 3)
        server.enqueue(page("$sent,$commentEvent,$scheduled,$rescheduled,$completed"))
        val hr = (session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent) as AuthResult.Success).value
        assertEquals(listOf(1, 2, 3), hr.items.mapNotNull { it.version })
        server.takeRequest()

        server.enqueue(page(followUp("followUpCompleted", 1)))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent))
        server.takeRequest()

        switch("admin", UUID(0, 785))
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.communicationTimeline(active(), application, 1, CommunicationOrder.Recent))
        assertEquals(before, server.requestCount)
    }

    @Test
    fun messageFollowUpUsesPublishedVersionsAndAppearsInHrTaskFeed() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val ref = MessageRef(UUID(0, 760), UUID(0, 761))
        val hrId = UUID(0, 762)
        val path = "/api/v1/messages/${ref.messageId}/follow-up"
        val due = Instant.parse("2030-12-17T11:00:00Z")
        val moved = due.plusSeconds(3600)
        val updated = "2026-12-16T10:00:00Z"
        fun task(version: Int, deadline: Instant, completed: Boolean = false) =
            """{"messageId":"${ref.messageId}","applicationId":"${ref.applicationId}","version":$version,"dueAt":"$deadline","updatedAt":"$updated","completedAt":${if (completed) "\"$updated\"" else "null"}}"""
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.messageFollowUp(candidate, ref))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.saveMessageFollowUp(candidate, ref, FollowUpChange(null, due)))

        server.enqueue(tokens("follow-up-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(AuthResult.Success(null), session.messageFollowUp(hr, ref))
        val lookup = server.takeRequest()
        assertEquals("GET", lookup.method)
        assertEquals(path, lookup.path)

        server.enqueue(MockResponse().setResponseCode(201).setBody(task(1, due)))
        val created = (session.saveMessageFollowUp(hr, ref, FollowUpChange(null, due)) as AuthResult.Success).value
        val creation = server.takeRequest()
        assertEquals(path, creation.path)
        assertEquals("POST", creation.method)
        assertEquals("""{"dueAt":"$due"}""", creation.body.readUtf8())

        server.enqueue(MockResponse().setBody(task(2, moved)))
        val rescheduled = (session.saveMessageFollowUp(hr, ref, FollowUpChange(created, moved)) as AuthResult.Success).value
        assertEquals("""{"dueAt":"$moved","version":1}""", server.takeRequest().body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.FollowUpChanged), session.saveMessageFollowUp(hr, ref, FollowUpChange(created, null)))
        server.takeRequest()

        server.enqueue(MockResponse().setBody("""{"items":[{"id":"follow-up","kind":"followUpMessage","entityType":"application","entityId":"${ref.applicationId}","messageId":"${ref.messageId}","dueAt":"$moved","updatedAt":"$updated","overdue":false}],"page":1,"pageSize":20,"total":1}"""))
        val row = (session.tasks(hr, 1, false) as AuthResult.Success).value.items.single()
        assertEquals(AccountTaskKind.FollowUpMessage, row.kind)
        assertEquals(ref.messageId, row.messageId)
        assertEquals(ref.applicationId, row.entityId)
        server.takeRequest()

        server.enqueue(MockResponse().setBody(task(3, moved, completed = true)))
        val completed = (session.saveMessageFollowUp(hr, ref, FollowUpChange(rescheduled, null)) as AuthResult.Success).value
        assertEquals(Instant.parse(updated), completed.completedAt)
        assertEquals("""{"dueAt":null,"version":2,"complete":true}""", server.takeRequest().body.readUtf8())
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.saveMessageFollowUp(hr, ref, FollowUpChange(completed, due)))
    }

    @Test
    fun internalCommentsUsePublishedRoutesAndActiveStaffMembership() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val application = UUID(0, 749)
        val author = UUID(0, 750)
        val recruiter = UUID(0, 751)
        val comment = UUID(0, 752)
        val date = "2026-12-13T10:00:00Z"
        val path = "/api/v1/applications/$application/comments"
        val draft = CommentDraft(" Review tomorrow ", setOf(recruiter))
        val body = """{"id":"$comment","applicationId":"$application","authorMembershipId":"$author","body":"Review tomorrow","mentionMembershipIds":["$recruiter"],"createdAt":"$date"}"""
        val notification = AccountNotification(comment, "applicationCommentMentioned", "Mention", "Body", "application", application, Instant.parse(date), null)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.applicationComments(candidate, application, 1, MessageQuery()))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.createApplicationComment(candidate, application, draft))
        assertEquals(null, notification.destination(UserRole.Candidate))
        assertEquals(NotificationDestination.ApplicationComments, notification.destination(UserRole.Hr))
        assertEquals(NotificationDestination.ApplicationComments, notification.destination(UserRole.HiringManager))

        server.enqueue(tokens("comment-manager", membership = author, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(author))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput),
            session.createApplicationComment(manager, application, CommentDraft("x".repeat(4001))))

        server.enqueue(MockResponse().setBody("""{"items":[$body],"page":2,"pageSize":20,"total":21}"""))
        val item = (session.applicationComments(manager, application, 2, MessageQuery(" Review ", MessageOrder.Oldest))
            as AuthResult.Success).value.items.single()
        assertEquals("$path?page=2&search=Review&sort=createdAt", server.takeRequest().path)
        assertEquals(author, item.authorMembershipId)

        server.enqueue(MockResponse().setResponseCode(201).setBody(body))
        assertEquals(AuthResult.Success(item), session.createApplicationComment(manager, application, draft))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals(path, request.path)
        assertEquals("""{"body":"Review tomorrow","mentionMembershipIds":["$recruiter"]}""", request.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"invalid_mention"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidCommentMention), session.createApplicationComment(manager, application, draft))
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(201).setBody(body.replace("[\"$recruiter\"]", "[]")))
        val withoutMentions = (session.createApplicationComment(manager, application, draft.copy(mentions = emptySet()))
            as AuthResult.Success).value
        assertEquals(emptySet<UUID>(), withoutMentions.mentionMembershipIds)
        assertEquals("""{"body":"Review tomorrow","mentionMembershipIds":[]}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun messageRoutesRespectRoleTemplateVersionReplyDirectionAndDelivery() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val application = UUID(0, 744)
        val original = UUID(0, 745)
        val replyId = UUID(0, 746)
        val template = UUID(0, 747)
        val hrId = UUID(0, 748)
        val date = "2026-12-13T10:00:00Z"
        val path = "/api/v1/applications/$application/messages"
        val inbound = """{"id":"$original","applicationId":"$application","replyToId":null,"direction":"toCandidate","subject":"Hello","body":"Hi candidate","createdAt":"$date"}"""
        val outbound = """{"id":"$replyId","applicationId":"$application","replyToId":"$original","direction":"toRecruiter","subject":"Hello","body":"Thank you","createdAt":"$date"}"""
        val page = """{"items":[$inbound],"page":1,"pageSize":20,"total":1}"""

        server.enqueue(MockResponse().setBody(page))
        val item = (session.applicationMessages(candidate, null, 1, MessageQuery(" Hello ", MessageOrder.Oldest)) as AuthResult.Success).value.items.single()
        assertEquals("/api/v1/me/messages?page=1&search=Hello&sort=createdAt", server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.applicationMessages(candidate, application, 1, MessageQuery()))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.sendApplicationMessage(candidate, application, MessageDraft.Text("Hello", "Body")))

        server.enqueue(MockResponse().setResponseCode(201).setBody(outbound))
        val reply = (session.replyToMessage(candidate, item, " Thank you ") as AuthResult.Success).value
        val replyRequest = server.takeRequest()
        assertEquals("/api/v1/messages/$original/reply", replyRequest.path)
        assertEquals("""{"body":"Thank you"}""", replyRequest.body.readUtf8())
        assertEquals(MessageDirection.ToRecruiter, reply.direction)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.replyToMessage(candidate, reply, "Again"))

        server.enqueue(MockResponse().setBody("""{"messageId":"$replyId","channel":"inApp","status":"delivered","deliveredAt":"$date"}"""))
        val delivery = (session.messageDelivery(candidate, replyId) as AuthResult.Success).value
        assertEquals(replyId, delivery.messageId)
        assertEquals("/api/v1/messages/$replyId/delivery", server.takeRequest().path)

        server.enqueue(tokens("messages-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.applicationMessages(hr, null, 1, MessageQuery()))
        server.enqueue(MockResponse().setBody(page))
        assertEquals(item, (session.applicationMessages(hr, application, 1, MessageQuery()) as AuthResult.Success).value.items.single())
        assertEquals("$path?page=1&sort=-createdAt", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(201).setBody(inbound))
        assertEquals(AuthResult.Success(item), session.sendApplicationMessage(hr, application, MessageDraft.Template(VersionedTemplateRef(template, 3))))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals(path, request.path)
        assertEquals("""{"template":{"id":"$template","version":3},"subject":null,"body":null}""", request.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"candidate_account_required"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.MessageCandidateAccountRequired),
            session.sendApplicationMessage(hr, application, MessageDraft.Text("Hello", "Body")))
        server.takeRequest()
    }

    @Test
    fun messageTemplatesFollowPublishedRoutesAndRequireAdminForMutations() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 735)
        val hrId = UUID(0, 736)
        val adminId = UUID(0, 737)
        val path = "/api/v1/templates/message"
        val order = MessageTemplateOrder.Oldest
        val date = "2026-12-10T10:00:00Z"
        val draft = MessageTemplateDraft("Follow up", "Hello {{candidateName}}", "Your {{vacancyTitle}} application at {{organizationName}}")
        val draftJson = """{"name":"${draft.name}","subject":"${draft.subject}","body":"${draft.body}"}"""
        fun detail(version: Int) = """{"id":"$id","version":$version,"createdAt":"$date","draft":$draftJson}"""
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.messageTemplates(candidate, 1, "", order))

        server.enqueue(tokens("message-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"${draft.name}","version":2,"updatedAt":"$date"}],"page":2,"pageSize":20,"total":21}"""))
        val page = (session.messageTemplates(hr, 2, " Follow ", order) as AuthResult.Success).value
        assertEquals(2, page.items.single().ref.version)
        assertEquals("$path?page=2&search=Follow&sort=updatedAt", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(detail(1)))
        assertEquals(draft, (session.messageTemplate(hr, id, 1) as AuthResult.Success).value.draft)
        assertEquals("$path/$id?version=1", server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.saveMessageTemplate(hr, null, draft))

        server.enqueue(tokens("message-admin", membership = adminId, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(adminId))
        server.takeRequest()
        val admin = (session.state.value as SessionState.Active).account
        listOf("{{unknown}}", "{{candidateName", "}} {{candidateName}}", "First\nSecond").forEach { badSubject ->
            assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.saveMessageTemplate(admin, null, draft.copy(subject = badSubject)))
        }
        server.enqueue(MockResponse().setResponseCode(201).setBody(detail(1)))
        val created = (session.saveMessageTemplate(admin, null, draft.copy(name = " Follow up ")) as AuthResult.Success).value
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals(path, post.path)
        assertEquals(draftJson, post.body.readUtf8())
        server.enqueue(MockResponse().setBody(detail(2)))
        val updated = (session.saveMessageTemplate(admin, created.ref, draft) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$id", patch.path)
        assertEquals("""{"version":1,"draft":$draftJson}""", patch.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.archiveMessageTemplate(admin, updated.ref))
        val remove = server.takeRequest()
        assertEquals("DELETE", remove.method)
        assertEquals("$path/$id?version=2", remove.path)
    }

    @Test
    fun staffOfferDraftsUseApplicationScopeVersionAndIdempotencyKey() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val application = UUID(0, 572)
        val id = UUID(0, 573)
        val template = VersionedTemplateRef(UUID(0, 574), 2)
        val key = UUID(0, 575)
        val start = LocalDate.parse("2099-10-21")
        val expiry = Instant.parse("2099-10-20T10:00:00.123456789Z")
        val changes = OfferChanges(start, expiry, OfferTerms(Long.MAX_VALUE, "KZT", " Hybrid "))
        val command = CreateStaffOffer(application, changes, template)
        val path = "/api/v1/offers"
        val templateJson = """{"id":"${template.id}","version":2}"""
        val termsJson = """{"compensationMinor":${Long.MAX_VALUE},"currency":"KZT","conditions":"Hybrid"}"""
        val compensation = termsJson.removePrefix("{").removeSuffix("}")
        val expires = "2099-10-20T10:00:00.123456Z"
        fun detail(version: Int, actions: String, expiresAt: String) =
            """{"id":"$id","applicationId":"$application","version":$version,"revision":$version,"status":"draft",$compensation,"startDate":"$start","expiresAt":$expiresAt,"allowedActions":$actions,"template":$templateJson}"""

        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.staffOffer(candidate, application, id))
        val managerId = UUID(0, 576)
        server.enqueue(tokens("offer-manager", membership = managerId, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(managerId))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"items":[${detail(1, "[]", "null")}],"page":1,"pageSize":20,"total":1}"""))
        val listed = (session.staffOffers(manager, application, 1) as AuthResult.Success).value.items.single()
        assertEquals(id, listed.id)
        assertEquals(false, listed.canEditDraft)
        assertEquals("$path?applicationId=$application&page=1&sort=-updatedAt", server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.createStaffOffer(manager, command, key))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.updateStaffOffer(manager, listed, changes))

        val hrId = UUID(0, 577)
        server.enqueue(tokens("offer-draft-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        val body = detail(1, """["editDraft"]""", """"$expires"""")
        server.enqueue(MockResponse().setResponseCode(201).setBody(body))
        val created = (session.createStaffOffer(hr, command, key) as AuthResult.Success<StaffOffer>).value
        val first = server.takeRequest()
        assertEquals(path, first.path)
        assertEquals("POST", first.method)
        assertEquals(key.toString(), first.getHeader("Idempotency-Key"))
        val firstBody = first.body.readUtf8()
        assertEquals("""{"applicationId":"$application","startDate":"$start","expiresAt":"$expires","template":$templateJson,"terms":$termsJson}""", firstBody)

        server.enqueue(MockResponse().setResponseCode(201).setBody(body))
        assertEquals(AuthResult.Success(created), session.createStaffOffer(hr, command, key))
        val retry = server.takeRequest()
        assertEquals(key.toString(), retry.getHeader("Idempotency-Key"))
        assertEquals(firstBody, retry.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"offer_exists"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.OfferExists), session.createStaffOffer(hr, command, UUID(0, 582)))
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        val edit = changes.copy(terms = null, expiresAt = null)
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), session.updateStaffOffer(hr, created, edit))
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$id", patch.path)
        assertEquals("""{"version":1,"startDate":"$start","expiresAt":null,"terms":null}""", patch.body.readUtf8())

        server.enqueue(MockResponse().setBody(detail(2, """["editDraft"]""", "null")))
        val revised = (session.updateStaffOffer(hr, created, edit) as AuthResult.Success).value
        assertEquals(2, revised.revision)
        assertEquals(created.terms, revised.terms)
        server.takeRequest()
        server.enqueue(MockResponse().setBody("""{"items":[{"revision":2,$compensation,"startDate":"$start","expiresAt":null,"createdAt":"2026-12-08T04:00:00Z","authorMembershipId":"$hrId","template":$templateJson}],"page":1,"pageSize":20,"total":2}"""))
        val revision = (session.offerRevisions(hr, id, 1) as AuthResult.Success).value.items.single()
        assertEquals(template, revision.template)
        assertEquals("$path/$id/versions?page=1", server.takeRequest().path)
        server.enqueue(MockResponse().setBody(body.replace(application.toString(), UUID(0, 578).toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.staffOffer(hr, application, id))
        assertEquals("$path/$id", server.takeRequest().path)
    }

    @Test
    fun offerTemplatesUsePublishedPathsAndPreserveInt64Compensation() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val path = "/api/v1/templates/offer"
        val id = UUID(0, 540)
        val order = OfferTemplateOrder.NameDescending
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.offerTemplates(candidate, 1, "", order))
        val hrId = UUID(0, 541)
        server.enqueue(tokens("offer-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"Engineer","version":2,"updatedAt":"2026-12-08T04:00:00Z"}],"page":2,"pageSize":20,"total":21}"""))
        val page = (session.offerTemplates(hr, 2, " engineer ", order) as AuthResult.Success).value
        assertEquals(VersionedTemplateRef(id, 2), page.items.single().ref)
        assertEquals("$path?page=2&search=engineer&sort=-name", server.takeRequest().path)

        val draft = OfferTemplateDraft("Engineer", Long.MAX_VALUE, "KZT", "Hybrid")
        val draftJson = """{"name":"Engineer","compensationMinor":${Long.MAX_VALUE},"currency":"KZT","conditions":"Hybrid"}"""
        fun detail(version: Int) = """{"id":"$id","version":$version,"createdAt":"2026-12-08T04:00:00Z","draft":$draftJson}"""
        server.enqueue(MockResponse().setBody(detail(1)))
        val historical = (session.offerTemplate(hr, id, 1) as AuthResult.Success).value
        assertEquals("$path/$id?version=1", server.takeRequest().path)
        assertEquals(draft, historical.draft)
        val beforeHr = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.saveOfferTemplate(hr, historical.ref, draft))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.archiveOfferTemplate(hr, historical.ref))
        assertEquals(beforeHr, server.requestCount)

        val adminId = UUID(0, 542)
        server.enqueue(tokens("offer-admin", membership = adminId, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(adminId))
        server.takeRequest()
        val admin = (session.state.value as SessionState.Active).account
        val beforeAdmin = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.saveOfferTemplate(admin, null, draft.copy(compensationMinor = 0)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.saveOfferTemplate(admin, null, draft.copy(currency = "kzt")))
        assertEquals(beforeAdmin, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(201).setBody(detail(1)))
        val created = (session.saveOfferTemplate(admin, null, draft.copy(name = " Engineer ", conditions = " Hybrid ")) as AuthResult.Success).value
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals(path, post.path)
        assertEquals(draftJson, post.body.readUtf8())

        server.enqueue(MockResponse().setBody(detail(2)))
        val latest = (session.saveOfferTemplate(admin, created.ref, draft) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("$path/$id", patch.path)
        assertEquals("""{"version":1,"draft":$draftJson}""", patch.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.archiveOfferTemplate(admin, latest.ref))
        val archive = server.takeRequest()
        assertEquals("DELETE", archive.method)
        assertEquals("$path/$id?version=2", archive.path)
    }

    @Test
    fun assessmentTemplatesUsePublishedFiltersAndRequireAdminForWrites() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 509)
        val question = UUID(0, 510)
        val criterion = UUID(0, 511)
        val query = AssessmentTemplateQuery(" sample ", AssessmentTemplateOrder.Name, AssessmentType.Test)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.assessmentTemplates(candidate, 1, query))
        val hrId = UUID(0, 512)
        server.enqueue(tokens("assessment-hr", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$id","name":"Sample","type":"test","version":4,"updatedAt":"2026-12-08T04:00:00Z"}],"page":2,"pageSize":20,"total":21}"""))
        assertEquals(id, (session.assessmentTemplates(hr, 2, query) as AuthResult.Success).value.items.single().ref.id)
        assertEquals("/api/v1/templates/assessment?page=2&search=sample&sort=name&type=test", server.takeRequest().path)

        val draft = """{"name":"Sample","type":"test","content":{"instructions":"Write an answer","questions":[{"id":"$question","prompt":"Explain","type":"freeText","required":true,"options":[]}],"criteria":[{"id":"$criterion","name":"Clarity","maxScore":5}]}}"""
        fun detail(version: Int) = """{"id":"$id","version":$version,"createdAt":"2026-12-08T04:00:00Z","draft":$draft}"""
        server.enqueue(MockResponse().setBody(detail(4)))
        val template = (session.assessmentTemplate(hr, id, 4) as AuthResult.Success).value
        assertEquals("/api/v1/templates/assessment/$id?version=4", server.takeRequest().path)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.saveAssessmentTemplate(hr, template.ref, template.draft))
        val adminId = UUID(0, 513)
        server.enqueue(tokens("assessment-admin", membership = adminId, role = "admin"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(adminId))
        server.takeRequest()
        val admin = (session.state.value as SessionState.Active).account
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidAssessmentTemplate),
            session.saveAssessmentTemplate(admin, null, template.draft.copy(criteria = emptyList())))
        assertEquals(before, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(201).setBody(detail(1)))
        assertEquals(1, (session.saveAssessmentTemplate(admin, null, template.draft) as AuthResult.Success).value.ref.version)
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals(draft, create.body.readUtf8())
        server.enqueue(MockResponse().setBody(detail(5)))
        val latest = (session.saveAssessmentTemplate(admin, template.ref, template.draft) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("""{"version":4,"draft":$draft}""", patch.body.readUtf8())
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), session.archiveAssessmentTemplate(admin, latest.ref))
        val archive = server.takeRequest()
        assertEquals("DELETE", archive.method)
        assertEquals("/api/v1/templates/assessment/$id?version=5", archive.path)
    }

    @Test
    fun roundClosureAndLockedCorrectionUseTheirOwnVersionsAndReasons() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 495)
        val managerId = UUID(0, 496)
        val member = UUID(0, 497)
        val missing = UUID(0, 498)
        val evaluation = UUID(0, 499)
        val criterion = UUID(0, 500)
        val round = com.example.mobileapp.domain.EvaluationRound(id, 2, 3, null, emptyList())
        val closure = EvaluationClosure(EvaluationDecision.Hold, " More evidence ")
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.closeEvaluationRound(candidate, round, closure))
        server.enqueue(tokens("manager-round", membership = managerId, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(managerId))
        server.takeRequest()
        val manager = (session.state.value as SessionState.Active).account
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"evaluations_missing"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.EvaluationsMissing), session.closeEvaluationRound(manager, round, closure))
        val first = server.takeRequest()
        assertEquals("POST", first.method)
        assertEquals("/api/v1/interviews/$id/close-evaluation-round", first.path)
        assertEquals("""{"version":3,"decision":"hold","reason":"More evidence"}""", first.body.readUtf8())

        fun locked(version: Int, score: Int, comment: String) =
            """{"id":"$evaluation","interviewId":"$id","evaluatorMembershipId":"$member","criteriaScores":[{"criterionId":"$criterion","score":$score}],"comment":"$comment","status":"locked","version":$version}"""
        val resultBody = """{"interviewId":"$id","planVersion":2,"version":4,"outcome":{"decision":"hold","reason":"More evidence","overrideReason":"Unavailable","missingEvaluatorMembershipIds":["$missing"],"closedAt":"2026-12-07T05:00:00Z"},"items":[${locked(5, 3, "Original")}]}"""
        server.enqueue(MockResponse().setBody(resultBody))
        val closed = (session.closeEvaluationRound(manager, round, closure.copy(overrideReason = " Unavailable ")) as AuthResult.Success).value
        assertEquals(listOf(missing), closed.outcome?.missingMemberships)
        assertEquals("""{"version":3,"decision":"hold","reason":"More evidence","overrideReason":"Unavailable"}""", server.takeRequest().body.readUtf8())

        server.enqueue(tokens("panel-correction", membership = member, role = "interviewer"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val panelist = (session.state.value as SessionState.Active).account
        val previous = closed.items.single()
        val draft = EvaluationDraft(mapOf(criterion to 4), "Added evidence")
        val count = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidEvaluation), session.saveEvaluation(panelist, id, previous, draft))
        assertEquals(count, server.requestCount)
        server.enqueue(MockResponse().setBody(locked(6, 4, "Added evidence")))
        val corrected = (session.saveEvaluation(panelist, id, previous, draft, " Checked notes ") as AuthResult.Success).value
        assertEquals(EvaluationStatus.Locked, corrected.status)
        assertEquals(6, corrected.version)
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/interviews/$id/evaluations/$evaluation", patch.path)
        assertEquals("""{"version":5,"draft":{"criteriaScores":[{"criterionId":"$criterion","score":4}],"comment":"Added evidence"},"revisionReason":"Checked notes"}""",
            patch.body.readUtf8())
    }

    @Test
    fun evaluationUsesOwnDraftVersionsAndRejectsPrematureDisclosure() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 485)
        val member = UUID(0, 486)
        val other = UUID(0, 487)
        val evaluation = UUID(0, 488)
        val criterion = UUID(0, 489)
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.evaluationRound(candidate, id))
        server.enqueue(tokens("evaluator", membership = member, role = "interviewer"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(member))
        server.takeRequest()
        val caller = (session.state.value as SessionState.Active).account
        fun item(owner: UUID, status: String, version: Int) =
            """{"id":"$evaluation","interviewId":"$id","evaluatorMembershipId":"$owner","criteriaScores":[{"criterionId":"$criterion","score":4}],"comment":"Reasoning","status":"$status","version":$version}"""
        server.enqueue(MockResponse().setBody("""{"interviewId":"$id","planVersion":2,"version":1,"outcome":null,"items":[${item(other,"submitted",2)}]}"""))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), session.evaluationRound(caller, id))
        assertEquals("/api/v1/interviews/$id/evaluations", server.takeRequest().path)

        val draft = EvaluationDraft(mapOf(criterion to 4), " Reasoning ")
        server.enqueue(MockResponse().setResponseCode(201).setBody(item(member, "draft", 1)))
        val saved = (session.saveEvaluation(caller, id, null, draft) as AuthResult.Success).value
        val create = server.takeRequest()
        val body = """{"criteriaScores":[{"criterionId":"$criterion","score":4}],"comment":"Reasoning"}"""
        assertEquals("POST", create.method)
        assertEquals("/api/v1/interviews/$id/evaluations", create.path)
        assertEquals(body, create.body.readUtf8())

        server.enqueue(MockResponse().setBody(item(member, "draft", 2)))
        val revised = (session.saveEvaluation(caller, id, saved, draft) as AuthResult.Success).value
        val patch = server.takeRequest()
        assertEquals("PATCH", patch.method)
        assertEquals("/api/v1/interviews/$id/evaluations/$evaluation", patch.path)
        assertEquals("""{"version":1,"draft":$body}""", patch.body.readUtf8())

        server.enqueue(MockResponse().setBody(item(member, "submitted", 3)))
        val submitted = (session.submitEvaluation(caller, revised) as AuthResult.Success).value
        assertEquals(EvaluationStatus.Submitted, submitted.status)
        val send = server.takeRequest()
        assertEquals("POST", send.method)
        assertEquals("/api/v1/interviews/$id/evaluations/$evaluation/submit", send.path)
        assertEquals("""{"version":2}""", send.body.readUtf8())

        val managerId = UUID(0, 490)
        server.enqueue(tokens("evaluation-manager", membership = managerId, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(managerId))
        server.takeRequest()
        val managerAccount = (session.state.value as SessionState.Active).account
        val outcome = """{"decision":"advance","reason":"Meets criteria","overrideReason":null,"missingEvaluatorMembershipIds":[],"closedAt":"2026-12-07T05:00:00Z"}"""
        server.enqueue(MockResponse().setBody("""{"interviewId":"$id","planVersion":2,"version":2,"outcome":$outcome,"items":[${item(other,"locked",4)}]}"""))
        val closed = (session.evaluationRound(managerAccount, id) as AuthResult.Success).value
        assertEquals(other, closed.items.single().membershipId)
        assertEquals(EvaluationStatus.Locked, closed.items.single().status)
        assertEquals("Meets criteria", closed.outcome?.reason)
        server.takeRequest()
    }

    @Test
    fun interviewPlanUsesScopedReadsAndSavesWithInterviewVersion() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val interviewId = UUID(0, 457)
        val criterionId = UUID(0, 458)
        val interviewerId = UUID(0, 459)
        val hrId = UUID(0, 460)
        val source = Interview(interviewId, UUID(0, 461), null, null, InterviewStatus.Scheduled, InterviewMode.InPerson,
            "Room 1", 7, setOf("editPlan"), listOf(interviewerId))
        val draft = InterviewPlanDraft(listOf(" Explain your reasoning. "),
            listOf(InterviewCriterion(criterionId, " Communication ", setOf(interviewerId))))
        val startRequests = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.interviewPlan(candidate, interviewId))
        assertEquals(startRequests, server.requestCount)

        server.enqueue(tokens("panel", membership = interviewerId, role = "interviewer"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(interviewerId))
        server.takeRequest()
        val panelist = (session.state.value as SessionState.Active).account
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.updateInterviewPlan(panelist, source, draft))
        server.enqueue(MockResponse().setBody("""
            {"interviewId":"$interviewId","interviewVersion":7,"planVersion":6,"questions":["Explain your reasoning."],
             "criteria":[{"id":"$criterionId","name":"Communication"}]}
        """.trimIndent()))
        val assigned = (session.interviewPlan(panelist, interviewId) as AuthResult.Success).value
        assertEquals(draft.normalized().questions, assigned.draft.questions)
        assertEquals(6, assigned.planVersion)
        assertEquals(emptySet<UUID>(), assigned.draft.criteria.single().membershipIds)
        assertEquals("/api/v1/interviews/$interviewId/plan", server.takeRequest().path)

        server.enqueue(tokens("owner", membership = hrId, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(hrId))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        val beforeUpdate = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInterviewPlan), session.updateInterviewPlan(hr, source,
            draft.copy(criteria = listOf(draft.criteria.single().copy(membershipIds = setOf(hrId))))))
        assertEquals(beforeUpdate, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InterviewVersionConflict), session.updateInterviewPlan(hr, source, draft))
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/v1/interviews/$interviewId", request.path)
        assertEquals("""{"version":7,"plan":{"questions":["Explain your reasoning."],"criteria":[{"id":"$criterionId","name":"Communication","interviewerMembershipIds":["$interviewerId"]}]}}""",
            request.body.readUtf8())
        server.enqueue(MockResponse().setBody("""
            {"interviewId":"$interviewId","interviewVersion":8,"planVersion":8,"questions":["Explain your reasoning."],
             "criteria":[{"id":"$criterionId","name":"Communication","interviewerMembershipIds":["$interviewerId"]}]}
        """.trimIndent()))
        val saved = (session.updateInterviewPlan(hr, source, draft) as AuthResult.Success).value
        assertEquals(draft.normalized(), saved.draft)
        assertEquals(8, saved.planVersion)
        server.takeRequest()
    }

    @Test
    fun interviewLifecycleUsesPublishedRoutesAndCurrentVersion() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val id = UUID(0, 452)
        val start = java.time.Instant.parse("2099-12-07T04:00:00Z")
        val end = start.plusSeconds(1800)
        val interview = Interview(id, UUID(0, 453), start, end, InterviewStatus.Scheduled, InterviewMode.InPerson,
            "Room 1", 4, setOf("confirm", "cancel", "reschedule", "complete", "noShow"))

        fun receipt(status: String, newStart: java.time.Instant = start, newEnd: java.time.Instant = end) =
            MockResponse().setBody("""{"id":"$id","status":"$status","version":5,"startAt":"$newStart","endAt":"$newEnd"}""")

        fun verify(action: String, body: String) {
            val sent = server.takeRequest()
            assertEquals("POST", sent.method)
            assertEquals("/api/v1/interviews/$id/$action", sent.path)
            assertEquals(body, sent.body.readUtf8())
        }

        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.changeInterview(candidate, interview,
            InterviewChange(InterviewAction.Complete)))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.changeInterview(candidate, interview.copy(allowedActions = emptySet()),
            InterviewChange(InterviewAction.Confirm)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.changeInterview(candidate, interview,
            InterviewChange(InterviewAction.Cancel, " ")))
        assertEquals(before, server.requestCount)
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InterviewVersionConflict), session.changeInterview(candidate, interview,
            InterviewChange(InterviewAction.Confirm)))
        verify("confirm", """{"version":4}""")
        server.enqueue(receipt("confirmed"))
        assertEquals(AuthResult.Success(Unit), session.changeInterview(candidate, interview, InterviewChange(InterviewAction.Confirm)))
        verify("confirm", """{"version":4}""")
        server.enqueue(receipt("cancelled"))
        assertEquals(AuthResult.Success(Unit), session.changeInterview(candidate, interview, InterviewChange(InterviewAction.Cancel, " Away ")))
        verify("cancel", """{"version":4,"reason":"Away"}""")

        val membership = UUID(0, 454)
        server.enqueue(tokens("scheduler", membership = membership, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        val newStart = end.plusSeconds(3600)
        val newEnd = newStart.plusSeconds(1800)
        server.enqueue(receipt("scheduled", newStart, newEnd))
        assertEquals(AuthResult.Success(Unit), session.changeInterview(hr, interview,
            InterviewChange(InterviewAction.Reschedule, "Room booked", newStart, newEnd)))
        verify("reschedule", """{"version":4,"startAt":"$newStart","endAt":"$newEnd","reason":"Room booked"}""")
        server.enqueue(receipt("completed"))
        assertEquals(AuthResult.Success(Unit), session.changeInterview(hr, interview, InterviewChange(InterviewAction.Complete)))
        verify("complete", """{"version":4}""")
        server.enqueue(receipt("noShow"))
        assertEquals(AuthResult.Success(Unit), session.changeInterview(hr, interview, InterviewChange(InterviewAction.NoShow, "Absent")))
        verify("no-show", """{"version":4,"reason":"Absent"}""")
    }

    @Test
    fun hrCreatesUnscheduledInterviewAndPublishesSlot() = runTest {
        val session = login()
        val candidate = (session.state.value as SessionState.Active).account
        val organization = UUID(0, 441)
        val id = UUID(0, 442)
        val application = UUID(0, 443)
        val interviewer = UUID(0, 444)
        val slot = UUID(0, 445)
        val start = java.time.Instant.parse("2099-12-07T04:00:00Z")
        val end = start.plusSeconds(1800)
        val draft = InterviewSchedule(application, null, null, InterviewMode.InPerson, "Room 1", listOf(interviewer))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), session.publishInterviewSlot(candidate, id, start, end))
        server.enqueue(tokens("scheduler", membership = organization, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(organization))
        server.takeRequest()
        val hr = (session.state.value as SessionState.Active).account
        val before = server.requestCount
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.scheduleInterview(hr, draft.copy(startAt = start)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), session.publishInterviewSlot(hr, id, end, start))
        assertEquals(before, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(201).setBody("""
            {"id":"$id","applicationId":"$application","startAt":null,"endAt":null,"status":"scheduled","mode":"inPerson",
             "locationOrJoinUrl":"Room 1","version":1,"allowedActions":["cancel"],"interviewerMembershipIds":["$interviewer"]}
        """.trimIndent()))
        val created = (session.scheduleInterview(hr, draft) as AuthResult.Success).value
        assertEquals(id, created.id)
        assertEquals(null, created.startAt)
        val creation = server.takeRequest()
        assertEquals("/api/v1/interviews", creation.path)
        assertEquals("""{"applicationId":"$application","startAt":null,"endAt":null,"mode":"inPerson","locationOrJoinUrl":"Room 1","interviewerMembershipIds":["$interviewer"]}""", creation.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"$slot","startAt":"$start","endAt":"$end","available":false,"version":1}"""))
        assertEquals(AuthResult.Success(InterviewSlot(slot, start, end, false, 1)), session.publishInterviewSlot(hr, id, start, end))
        val publication = server.takeRequest()
        assertEquals("POST", publication.method)
        assertEquals("/api/v1/interviews/$id/slots", publication.path)
        assertEquals("Bearer access-scheduler", publication.getHeader("Authorization"))
        assertEquals("""{"startAt":"$start","endAt":"$end"}""", publication.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"slot_exists"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InterviewSlotExists), session.publishInterviewSlot(hr, id, start, end))
        server.takeRequest()
    }

    @Test
    fun bookingUsesSameIdempotencyKeyAfterTemporaryFailure() = runTest {
        val session = login()
        val account = (session.state.value as SessionState.Active).account
        val id = UUID(0, 439)
        val slotId = UUID(0, 440)
        val start = "2099-12-07T04:00:00Z"
        val end = "2099-12-07T04:30:00Z"
        server.enqueue(MockResponse().setBody("""{"items":[{"id":"$slotId","startAt":"$start","endAt":"$end","available":true,"version":1}],"page":2,"pageSize":20,"total":21}"""))
        val slot = (session.interviewSlots(account, id, 2) as AuthResult.Success).value.items.single()
        assertEquals(InterviewSlot(slotId, java.time.Instant.parse(start), java.time.Instant.parse(end), true, 1), slot)
        assertEquals("/api/v1/interviews/$id/slots?page=2", server.takeRequest().path)
        val state = SavedStateHandle()
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), ApplicationAttempts(state).bookInterview(session, account, id, slot))
        val first = server.takeRequest()
        assertEquals("/api/v1/interviews/$id/book", first.path)
        assertEquals("POST", first.method)
        assertEquals("""{"slotId":"$slotId"}""", first.body.readUtf8())
        val key = checkNotNull(first.getHeader("Idempotency-Key"))
        UUID.fromString(key)

        server.enqueue(MockResponse().setBody("""{"interviewId":"$id","slotId":"$slotId","startAt":"$start","endAt":"$end","version":2}"""))
        val restored = ApplicationAttempts(state)
        assertEquals(AuthResult.Success(Unit), restored.bookInterview(session, account, id, slot))
        assertEquals(key, server.takeRequest().getHeader("Idempotency-Key"))
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"slot_taken"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InterviewSlotTaken), restored.bookInterview(session, account, id, slot))
        server.takeRequest()
    }

    @Test
    fun staffApplicationsCheckMembershipAgainBeforeRetryingAfterRefresh() = runTest {
        val session = login()
        val org = UUID(0, 156)
        val other = UUID(0, 157)
        server.enqueue(tokens("manager", membership = org, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.list(scope.copy(role = UserRole.Admin), null, 1, ApplicationQuery()))
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(tokens("different-context", membership = other, role = "hiringManager"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.detail(scope, UUID(0, 158)))
        assertEquals("Bearer access-manager", server.takeRequest().getHeader("Authorization"))
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun recruiterIntakePostsCandidateAndApplicationWithPlacementAndKey() = runTest {
        val session = login()
        val org = UUID(0, 160)
        val vacancy = UUID(0, 161)
        val id = UUID(0, 162)
        val placement = UUID(0, 163)
        val key = UUID(0, 164)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val person = RecruitingCandidate(id, vacancy, "Synthetic")
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.registerCandidate(scope.copy(membershipId = id), vacancy,
            person.displayName, "synthetic@example.test"))
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"$id","vacancyId":"$vacancy","displayName":"Synthetic"}"""))
        assertEquals(AuthResult.Success(person), repo.registerCandidate(scope, vacancy, person.displayName, "synthetic@example.test"))
        val post = server.takeRequest()
        assertEquals("/api/v1/candidates", post.path)
        assertEquals("Bearer access-hr", post.getHeader("Authorization"))
        assertEquals("""{"vacancyId":"$vacancy","displayName":"Synthetic","email":"synthetic@example.test"}""", post.body.readUtf8())

        val applicationId = UUID(0, 165)
        val body = applicationBody(applicationId, vacancy).dropLast(1) +
            ""","candidateId":"$id","candidateDisplayName":"Synthetic","publicationId":"$placement"}"""
        server.enqueue(MockResponse().setResponseCode(201).setBody(body))
        assertEquals(applicationId, (repo.createStaffApplication(scope, person, placement, key) as AuthResult.Success).value.id)
        val apply = server.takeRequest()
        assertEquals("/api/v1/applications", apply.path)
        assertEquals(key.toString(), apply.getHeader("Idempotency-Key"))
        assertEquals("""{"vacancyId":"$vacancy","candidateId":"$id","publicationId":"$placement"}""", apply.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"candidate_exists"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.RecruitingCandidateExists),
            repo.registerCandidate(scope, vacancy, "Other name", "synthetic@example.test"))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"code":"invalid_publication"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidPublication), repo.createStaffApplication(scope, person, placement, key))
        server.takeRequest()
    }

    @Test
    fun hiringManagerCannotRegisterCandidatesOrCreateApplications() = runTest {
        val session = login()
        val org = UUID(0, 166)
        val vacancy = UUID(0, 167)
        server.enqueue(tokens("manager", membership = org, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.registerCandidate(scope, vacancy, "Synthetic", "synthetic@example.test"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.createStaffApplication(scope,
            RecruitingCandidate(UUID(0, 168), vacancy, "Synthetic"), null, UUID(0, 169)))
        assertEquals(2, server.requestCount)
    }

    @Test
    fun recruiterBatchImportPreservesPerRowResultsAndRejectsMalformedReports() = runTest {
        val session = login()
        val org = UUID(0, 173)
        val vacancy = UUID(0, 174)
        val candidate = UUID(0, 175)
        val application = UUID(0, 176)
        val placement = UUID(0, 177)
        val first = UUID(0, 178)
        val second = UUID(0, 179)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val rows = listOf(
            CandidateImportRow(CandidateImportEntry("First", "first@example.test", placement), first),
            CandidateImportRow(CandidateImportEntry("Second", "second@example.test", null), second),
        )
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.importCandidates(scope.copy(membershipId = candidate), vacancy, rows))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.importCandidates(scope, vacancy, emptyList()))
        val secondResult = """{"row":2,"candidateId":null,"applicationId":null,"errorCode":"candidate_exists"}"""
        val firstResult = """{"row":1,"candidateId":"$candidate","applicationId":"$application","errorCode":null}"""
        val report = """{"succeeded":1,"failed":1,"rows":[$secondResult,$firstResult]}"""
        server.enqueue(MockResponse().setBody(report))
        val outcome = (repo.importCandidates(scope, vacancy, rows) as AuthResult.Success).value
        assertEquals(listOf(1, 2), outcome.map { it.row })
        assertEquals(application, outcome[0].applicationId)
        assertEquals("candidate_exists", outcome[1].errorCode)
        val post = server.takeRequest()
        assertEquals("POST", post.method)
        assertEquals("/api/v1/candidates/import", post.path)
        assertEquals("Bearer access-hr", post.getHeader("Authorization"))
        assertEquals("""{"vacancyId":"$vacancy","rows":[{"displayName":"First","email":"first@example.test","idempotencyKey":"$first","publicationId":"$placement"},{"displayName":"Second","email":"second@example.test","idempotencyKey":"$second"}]}""",
            post.body.readUtf8())
        server.enqueue(MockResponse().setBody(report.replace("\"row\":2", "\"row\":1")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.importCandidates(scope, vacancy, rows))
        server.takeRequest()
        assertEquals(4, server.requestCount)
    }

    @Test
    fun recruitingDirectoryUsesServerFiltersAndKeepsTheVacancyLinkInHistory() = runTest {
        val session = login()
        val org = UUID(0, 181)
        val vacancy = UUID(0, 182)
        val candidate = UUID(0, 183)
        val application = UUID(0, 184)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val card = """{"id":"$candidate","displayName":"Synthetic","origin":"staffIntake",
            "createdAt":"2026-12-05T00:01:00+00:00","applicationCount":"2","lastApplicationAt":"2026-12-05T02:03:00Z"}"""
        server.enqueue(MockResponse().setBody("""{"items":[$card],"page":2,"pageSize":20,"total":"22"}"""))
        val query = RecruitingDirectoryQuery("Synthetic", ApplicationStage.Screening, CandidateOrigin.StaffIntake, CandidateSort.NameDescending)
        val listed = (repo.candidates(scope, vacancy, 2, query) as AuthResult.Success).value.items.single()
        assertEquals(CandidateOrigin.StaffIntake, listed.origin)
        assertEquals(2L, listed.applicationCount)
        val list = server.takeRequest()
        assertEquals("/api/v1/candidates?page=2&search=Synthetic&vacancyId=$vacancy&stage=screening&origin=staffIntake&sort=-name", list.path)
        assertEquals("Bearer access-hr", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setBody(card))
        assertEquals(AuthResult.Success(listed), repo.candidate(scope, candidate))
        assertEquals("/api/v1/candidates/$candidate", server.takeRequest().path)

        val event = """{"applicationId":"$application","vacancyId":"$vacancy","vacancyTitle":"Android","version":3,
            "canonicalStage":"screening","statusReason":null,"occurredAt":"2026-12-05T02:03:00Z"}"""
        server.enqueue(MockResponse().setBody("""{"items":[$event],"page":1,"pageSize":20,"total":"1"}"""))
        val history = (repo.candidateTimeline(scope, candidate, 1) as AuthResult.Success).value.items.single()
        assertEquals(application, history.applicationId)
        assertEquals(vacancy, history.vacancyId)
        assertEquals(ApplicationStage.Screening, history.stage)
        assertEquals("/api/v1/candidates/$candidate/timeline?page=1", server.takeRequest().path)
    }

    @Test
    fun recruitingDirectoryRejectsOtherRolesAndStopsAfterContextChangeOnRefresh() = runTest {
        val session = login()
        val org = UUID(0, 185)
        val candidate = UUID(0, 186)
        server.enqueue(tokens("manager", membership = org, role = "hiringManager"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        fun scope() = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.candidate(scope(), candidate))
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()

        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"code":"not_found"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), repo.candidates(scope(), candidate, 1, RecruitingDirectoryQuery()))
        server.takeRequest()

        val current = scope()
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(tokens("other-scope", membership = candidate, role = "hr"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.candidateTimeline(current, candidate, 1))
        assertEquals("/api/v1/candidates/$candidate/timeline?page=1", server.takeRequest().path)
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        assertEquals(6, server.requestCount)
    }

    @Test
    fun recruitingClassificationUsesPublishedMethodsAndUpdatesFilters() = runTest {
        val session = login()
        val org = UUID(0, 191)
        val candidate = UUID(0, 192)
        val tag = UUID(0, 193)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val tagBody = """{"id":"$tag","name":"Available"}"""
        val card = """{"id":"$candidate","displayName":"Synthetic","origin":"staffIntake","createdAt":"2026-12-05T00:01:00Z",
            "applicationCount":"0","lastApplicationAt":null,"inReserve":false,"tags":[$tagBody]}"""
        server.enqueue(MockResponse().setBody("""{"items":[$card],"page":1,"pageSize":20,"total":"1"}"""))
        val listed = (repo.candidates(scope, null, 1, RecruitingDirectoryQuery(tag = "Available", inReserve = false))
            as AuthResult.Success).value.items.single()
        assertEquals(false, listed.inReserve)
        assertEquals(tag, listed.tags.single().id)
        assertEquals("/api/v1/candidates?page=1&sort=-createdAt&tag=Available&inReserve=false", server.takeRequest().path)

        server.enqueue(MockResponse().setBody(tagBody))
        assertEquals(tag, (repo.addTag(scope, candidate, "Available") as AuthResult.Success).value.id)
        val add = server.takeRequest()
        assertEquals("POST", add.method)
        assertEquals("/api/v1/candidates/$candidate/tags", add.path)
        assertEquals("Bearer access-hr", add.getHeader("Authorization"))
        assertEquals("""{"name":"Available"}""", add.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), repo.removeTag(scope, candidate, tag))
        val remove = server.takeRequest()
        assertEquals("DELETE", remove.method)
        assertEquals("/api/v1/candidates/$candidate/tags/$tag", remove.path)

        for (reserve in listOf(true, false)) {
            server.enqueue(MockResponse().setResponseCode(204))
            assertEquals(AuthResult.Success(Unit), repo.setReserve(scope, candidate, reserve))
            val change = server.takeRequest()
            assertEquals(if (reserve) "POST" else "DELETE", change.method)
            assertEquals("/api/v1/candidates/$candidate/reserve", change.path)
            assertEquals(0L, change.bodySize)
        }
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.addTag(scope.copy(role = UserRole.HiringManager), candidate, "Other"))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.setReserve(scope.copy(membershipId = candidate), candidate, true))
        assertEquals(7, server.requestCount)
    }

    @Test
    fun personalSegmentsUseVersionedMutationsAndServerComputedResults() = runTest {
        val session = login()
        val org = UUID(0, 194)
        val id = UUID(0, 195)
        val vacancy = UUID(0, 196)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val filters = CandidateSegmentFilters("Synthetic", vacancy, ApplicationStage.New, CandidateOrigin.StaffIntake, "Available", false)
        val body = """{"id":"$id","name":"External","filters":{"search":"Synthetic","vacancyId":"$vacancy","stage":"new",
            "origin":"staffIntake","tag":"Available","inReserve":false},"version":2}"""
        server.enqueue(MockResponse().setBody("""{"items":[$body],"page":2,"pageSize":20,"total":"21"}"""))
        val item = (repo.segments(scope, 2, "External") as AuthResult.Success).value.items.single()
        assertEquals(filters, item.filters)
        val list = server.takeRequest()
        assertEquals("/api/v1/candidate-segments?page=2&search=External", list.path)
        assertEquals("Bearer access-hr", list.getHeader("Authorization"))

        server.enqueue(MockResponse().setResponseCode(201).setBody(body.replace("\"version\":2", "\"version\":1")))
        assertEquals(1, (repo.createSegment(scope, "External", filters) as AuthResult.Success).value.version)
        val create = server.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/api/v1/candidate-segments", create.path)
        assertEquals("""{"name":"External","filters":{"search":"Synthetic","vacancyId":"$vacancy","stage":"new","origin":"staffIntake","tag":"Available","inReserve":false}}""",
            create.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"version_conflict"}"""))
        val cleared = item.copy(filters = CandidateSegmentFilters())
        assertEquals(AuthResult.Failure(AuthIssue.Conflict), repo.updateSegment(scope, cleared))
        val update = server.takeRequest()
        assertEquals("PATCH", update.method)
        assertEquals("/api/v1/candidate-segments/$id", update.path)
        assertEquals("""{"version":2,"name":"External","filters":{}}""", update.body.readUtf8())

        server.enqueue(MockResponse().setBody("""{"id":"$id","name":"External","filters":{},"version":3}"""))
        val current = (repo.updateSegment(scope, cleared) as AuthResult.Success).value
        assertEquals(3, current.version)
        server.takeRequest()
        server.enqueue(MockResponse().setBody("""{"items":[],"page":1,"pageSize":20,"total":"0"}"""))
        assertEquals(0L, (repo.segmentCandidates(scope, id, 1, CandidateSort.Name) as AuthResult.Success).value.total)
        assertEquals("/api/v1/candidate-segments/$id/candidates?page=1&sort=name", server.takeRequest().path)

        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.deleteSegment(scope.copy(membershipId = vacancy), current))
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(AuthResult.Success(Unit), repo.deleteSegment(scope, current))
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/candidate-segments/$id?version=3", delete.path)
        assertEquals(8, server.requestCount)
    }

    @Test
    fun duplicateHintsKeepServerOrderAndReasonsWithinActiveRecruiterScope() = runTest {
        val session = login()
        val membership = UUID(0, 200)
        val candidate = UUID(0, 201)
        val first = UUID(0, 202)
        val second = UUID(0, 203)
        server.enqueue(tokens("hr", membership = membership, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(membership))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.candidateDuplicates(scope.copy(role = UserRole.HiringManager), candidate, 1))
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.candidateDuplicates(scope.copy(membershipId = candidate), candidate, 1))

        val body = """{"items":[{"candidateId":"$first","displayName":"Contact match","reasons":["sameEmail","samePhone"]},
            {"candidateId":"$second","displayName":"Name match","reasons":["sameDisplayName"]}],
            "page":2,"pageSize":20,"total":"22"}"""
        server.enqueue(MockResponse().setBody(body))
        val hints = (repo.candidateDuplicates(scope, candidate, 2) as AuthResult.Success).value
        assertEquals(listOf(first, second), hints.items.map { it.candidateId })
        assertEquals(listOf(DuplicateMatchReason.SameEmail, DuplicateMatchReason.SamePhone), hints.items[0].reasons)
        assertEquals(listOf(DuplicateMatchReason.SameDisplayName), hints.items[1].reasons)
        val request = server.takeRequest()
        assertEquals("/api/v1/candidates/duplicates?candidateId=$candidate&page=2", request.path)
        assertEquals("Bearer access-hr", request.getHeader("Authorization"))

        server.enqueue(MockResponse().setBody(body.replace(first.toString(), candidate.toString())))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.candidateDuplicates(scope, candidate, 2))
        server.takeRequest()
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"code":"not_found"}"""))
        assertEquals(AuthResult.Failure(AuthIssue.NotFound), repo.candidateDuplicates(scope, candidate, 1))
        server.takeRequest()
        assertEquals(5, server.requestCount)
    }

    @Test
    fun candidateMergeSendsTwoVersionsAndKeepsDistinctConflictReasons() = runTest {
        val session = login()
        val org = UUID(0, 210)
        val source = UUID(0, 211)
        val target = UUID(0, 212)
        server.enqueue(tokens("hr", membership = org, role = "hr"))
        assertEquals(AuthResult.Success(Unit), session.switchContext(org))
        server.takeRequest()
        val scope = checkNotNull(StaffVacancyScope.from((session.state.value as SessionState.Active).account))
        val api = checkNotNull(apiTransport(server.url("/").toString(), json)).create(ApplicationApi::class.java)
        val repo = ApiApplicationRepository(api, session, json, Dispatchers.IO) { true }
        val merge = CandidateMergeRequest(source, target, 3, 7, "Verified duplicate")
        assertEquals(AuthResult.Failure(AuthIssue.Forbidden), repo.mergeCandidates(scope.copy(membershipId = target), merge))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.mergeCandidates(scope, merge.copy(sourceId = target)))
        assertEquals(AuthResult.Failure(AuthIssue.InvalidInput), repo.mergeCandidates(scope, merge.copy(reason = "  ")))

        for ((code, issue) in listOf("merge_identity_conflict" to AuthIssue.MergeIdentityConflict,
            "merge_application_conflict" to AuthIssue.MergeApplicationConflict, "version_conflict" to AuthIssue.Conflict)
        ) {
            server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"$code"}"""))
            assertEquals(AuthResult.Failure(issue), repo.mergeCandidates(scope, merge))
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/v1/candidates/merge", request.path)
            assertEquals("Bearer access-hr", request.getHeader("Authorization"))
            assertEquals("""{"sourceId":"$source","targetId":"$target","sourceVersion":3,"targetVersion":7,"reason":"Verified duplicate"}""",
                request.body.readUtf8())
        }
        server.enqueue(MockResponse().setBody("""{"mergeId":"${UUID(0, 213)}","sourceId":"$source","targetId":"$target",
            "targetVersion":8,"applicationsMoved":2,"occurredAt":"2026-12-05T00:01:00Z"}"""))
        assertEquals(AuthResult.Success(CandidateMergeReceipt(target, 2)), repo.mergeCandidates(scope, merge))
        server.takeRequest()
        assertEquals(6, server.requestCount)
    }

    private fun applicationBody(id: UUID, vacancy: UUID, withdrawn: Boolean = false): String {
        val stage = if (withdrawn) "withdrawn" else "new"
        val actions = if (withdrawn) "[]" else """["withdraw"]"""
        val version = if (withdrawn) 2 else 1
        return """{"id":"$id","vacancyId":"$vacancy","vacancyTitle":"Android","canonicalStage":"$stage",
            "statusReason":null,"version":$version,"updatedAt":"2026-12-05T00:01:00+00:00","allowedActions":$actions}"""
    }

    private fun publication(vacancy: UUID, id: UUID, version: Int) =
        """{"id":"$id","vacancyId":"$vacancy","source":"job-board","url":"https://example.test/job","cost":null,
        "publishedAt":"2026-12-04T11:00:00+00:00","endedAt":null,"updatedAt":"2026-12-04T11:10:00+00:00","version":$version}"""

    private fun staffVacancy(id: UUID, manager: UUID, status: String, version: Int, owner: UUID = USER_ID) =
        """{"id":"$id","title":"Android","companyName":"Synthetic","location":"Almaty","employmentType":"fullTime",
        "salaryMinMinor":null,"salaryMaxMinor":null,"currency":null,"status":"$status","version":$version,"departmentId":null,
        "ownerIds":["$owner","$manager"],"hiringManagerMembershipId":"$manager","description":"Synthetic",
        "requirements":["Kotlin"],"responsibilities":[],"criteria":[],"approvalRejectionReason":null}"""

    private suspend fun login(): SessionManager = manager().also { session ->
        session.restore()
        server.enqueue(tokens("initial"))
        assertEquals(AuthResult.Success(Unit), session.login("candidate@example.test", "test", null))
        val login = server.takeRequest()
        assertEquals("/api/v1/auth/login", login.path)
        assertEquals(setOf("email", "password"), json.parseToJsonElement(login.body.readUtf8()).jsonObject.keys)
    }

    private fun tokens(
        value: String,
        status: Int = 200,
        membership: UUID? = null,
        role: String = "candidate",
        quotedExpiry: Boolean = false,
        department: UUID? = null,
    ): MockResponse {
        val member = membership?.let { "\"$it\"" } ?: "null"
        val scopedDepartment = department?.let { "\"$it\"" } ?: "null"
        val expiry = if (quotedExpiry) "\"100\"" else "100"
        return MockResponse().setResponseCode(status).addHeader("Content-Type", "application/json")
            .setBody(
                """{"accessToken":"access-$value","refreshToken":"refresh-$value","expiresIn":$expiry,
                "user":{"id":"$USER_ID","displayName":"Synthetic"},
                "context":{"organizationId":$member,"membershipId":$member,"departmentId":$scopedDepartment,"role":"$role","permissions":[]}}""",
            )
    }

    private fun page() = MockResponse().setBody("""{"items":[],"page":1,"pageSize":20,"total":"0"}""")

    private class MemoryTokenStore : SessionTokenStore {
        var token: String? = null
        var rejectWrites = false
        var rejectClears = false
        override suspend fun read() = token
        override suspend fun save(token: String) {
            check(!rejectWrites)
            this.token = token
        }
        override suspend fun clear() {
            check(!rejectClears)
            token = null
        }
    }

    private companion object {
        val USER_ID: UUID = UUID.fromString("8ac85f04-9b2b-47cd-92ad-0fe4d20290ff")
    }
}
