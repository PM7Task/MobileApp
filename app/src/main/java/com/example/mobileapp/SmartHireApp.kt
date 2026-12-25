package com.example.mobileapp

import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.core.security.SessionState
import com.example.mobileapp.data.ThemeMode
import com.example.mobileapp.domain.Account
import com.example.mobileapp.domain.AccountProfile
import com.example.mobileapp.domain.AccountTaskKind
import com.example.mobileapp.domain.canReadInterviews
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.account.InterviewCalendar
import com.example.mobileapp.feature.account.InterviewDetails
import com.example.mobileapp.feature.account.ScheduleInterviewScreen
import com.example.mobileapp.feature.account.InterviewSlotsRoute
import com.example.mobileapp.feature.account.InterviewPlanScreen
import com.example.mobileapp.domain.canManageResumes
import com.example.mobileapp.domain.canReadAssessmentTemplates
import com.example.mobileapp.domain.canReadCandidateMessages
import com.example.mobileapp.domain.canReadRecruiterMessages
import com.example.mobileapp.domain.canReadMessageTemplates
import com.example.mobileapp.domain.canReadOfferTemplates
import com.example.mobileapp.domain.canReadAssessments
import com.example.mobileapp.feature.assessments.assessmentRoutes
import com.example.mobileapp.feature.assessments.openAssessments
import com.example.mobileapp.feature.assessments.AssessmentTemplateCatalog
import com.example.mobileapp.feature.assessments.AssessmentTemplateScreen
import com.example.mobileapp.feature.messages.CANDIDATE_MESSAGES
import com.example.mobileapp.feature.messages.applicationMessageRoutes
import com.example.mobileapp.feature.messages.applicationCommentRoutes
import com.example.mobileapp.feature.messages.communicationTimelineRoutes
import com.example.mobileapp.feature.messages.openCommunicationTimeline
import com.example.mobileapp.domain.canReadCommunicationTimeline
import com.example.mobileapp.feature.messages.openApplicationComments
import com.example.mobileapp.domain.canReadApplicationComments
import com.example.mobileapp.domain.assignedParticipants
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.feature.messages.openRecruiterMessages
import com.example.mobileapp.feature.messages.openMessageFollowUp
import com.example.mobileapp.domain.MessageRef
import com.example.mobileapp.feature.messages.MESSAGE_TEMPLATES
import com.example.mobileapp.feature.messages.messageTemplateRoutes
import com.example.mobileapp.feature.offers.OFFER_TEMPLATES
import com.example.mobileapp.feature.offers.candidateOfferRoutes
import com.example.mobileapp.feature.onboarding.onboardingRoutes
import com.example.mobileapp.feature.analytics.HiringAnalyticsScreen
import com.example.mobileapp.domain.canReadHiringAnalytics
import com.example.mobileapp.feature.onboarding.ONBOARDING_TEMPLATES
import com.example.mobileapp.feature.onboarding.onboardingTemplateRoutes
import com.example.mobileapp.domain.canReadOnboardingTemplates
import com.example.mobileapp.feature.onboarding.openOnboarding
import com.example.mobileapp.domain.canReadCandidateOnboarding
import com.example.mobileapp.domain.canReadStaffOnboarding
import com.example.mobileapp.feature.offers.openCandidateOffers
import com.example.mobileapp.feature.documents.RESUMES
import com.example.mobileapp.feature.documents.resumeRoutes
import com.example.mobileapp.feature.offers.offerTemplateRoutes
import com.example.mobileapp.feature.offers.openStaffOffers
import com.example.mobileapp.feature.offers.staffOfferRoutes
import com.example.mobileapp.feature.account.InterviewEvaluationScreen
import com.example.mobileapp.domain.canReadInterviewPlan
import com.example.mobileapp.domain.MANAGE_ORGANIZATION
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.feature.vacancies.STAFF_VACANCIES
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel
import com.example.mobileapp.feature.pipeline.openPipelineTemplates
import com.example.mobileapp.feature.pipeline.pipelineTemplateRoutes
import com.example.mobileapp.feature.vacancies.staffVacancyRoutes
import com.example.mobileapp.feature.vacancies.ADMIN_RECRUITER_TRANSFER
import com.example.mobileapp.feature.vacancies.VACANCY_TEMPLATES
import com.example.mobileapp.feature.vacancies.VACANCY_CATALOG
import com.example.mobileapp.feature.vacancies.VacanciesViewModel
import com.example.mobileapp.feature.vacancies.vacancyRoutes
import com.example.mobileapp.feature.vacancies.openPublicVacancy
import com.example.mobileapp.feature.applications.CandidateApplicationsViewModel
import com.example.mobileapp.feature.applications.StaffApplicationsViewModel
import com.example.mobileapp.feature.applications.openStaffApplications
import com.example.mobileapp.feature.applications.staffApplicationRoutes
import com.example.mobileapp.feature.candidates.RecruitingDirectoryViewModel
import com.example.mobileapp.feature.candidates.openRecruitingDirectory
import com.example.mobileapp.feature.candidates.recruitingDirectoryRoutes
import com.example.mobileapp.feature.applications.MY_APPLICATIONS
import com.example.mobileapp.feature.applications.VacancyApplicationAction
import com.example.mobileapp.feature.applications.applicationRoutes
import com.example.mobileapp.feature.applications.openApplication
import java.util.UUID
import com.example.mobileapp.feature.account.ORGANIZATION
import com.example.mobileapp.feature.account.PROFILE
import com.example.mobileapp.feature.account.accountRoutes
import com.example.mobileapp.feature.account.activeOrganization
import com.example.mobileapp.feature.account.TaskFeedScreen
import com.example.mobileapp.feature.account.NotificationInboxScreen
import com.example.mobileapp.domain.NotificationDestination
import com.example.mobileapp.feature.account.openOrganizationDepartments
import com.example.mobileapp.feature.applications.openStaffApplication
import com.example.mobileapp.feature.vacancies.openStaffVacancy
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthForm
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthUiState
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.auth.ContextScreen
import com.example.mobileapp.feature.auth.AccountFlow
import com.example.mobileapp.feature.auth.AccountRecoveryScreen
import com.example.mobileapp.feature.auth.SessionsScreen
import com.example.mobileapp.feature.auth.WorkspaceScreen
import com.example.mobileapp.feature.settings.AppearanceScreen
import com.example.mobileapp.feature.settings.AppearanceViewModel
import com.example.mobileapp.feature.status.ServiceStatusRoute
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.ui.theme.MobileAppTheme

private const val LOGIN = "login"
private const val REGISTER = "register"
private const val STATUS = "status"
private const val APPEARANCE = "appearance"
private const val INVITE = "invitation"
private const val RESET_CODE = "reset-code"
private const val RESET = "password-reset"
private const val CONTEXT = "context"
private const val SESSIONS = "sessions"
private const val TASKS = "account-tasks"
private const val NOTIFICATIONS = "account-notifications"
private const val INTERVIEWS = "account-interviews"
private const val INTERVIEW = "account-interview"
private const val INTERVIEW_SLOTS = "interview-slots"
private const val INTERVIEW_PLAN = "interview-plan"
private const val ASSESSMENT_TEMPLATES = "assessment-templates"
private const val ASSESSMENT_TEMPLATE = "assessment-template"
private const val ASSESSMENT_TEMPLATE_CREATE = "assessment-template-create"
private const val INTERVIEW_EVALUATIONS = "interview-evaluations"
private const val SCHEDULE_INTERVIEW = "schedule-interview"

@Composable
internal fun SmartHireApp(
    service: ServiceStatusViewModel,
    appearance: AppearanceViewModel,
    auth: AuthViewModel,
    onThemeApplied: (Boolean) -> Unit,
    onLocalPermission: () -> Unit,
    onRefresh: () -> Unit,
    vacancies: VacanciesViewModel? = null,
    staffVacancies: StaffVacanciesViewModel? = null,
    applications: CandidateApplicationsViewModel? = null,
    staffApplications: StaffApplicationsViewModel? = null,
    recruitingDirectory: RecruitingDirectoryViewModel? = null,
) {
    var pendingVacancy by rememberSaveable { mutableStateOf<String?>(null) }
    val theme by appearance.theme.collectAsStateWithLifecycle()
    val session by auth.session.collectAsStateWithLifecycle()
    val ui by auth.ui.collectAsStateWithLifecycle()
    val darkTheme = when (theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    SideEffect { onThemeApplied(darkTheme) }
    MobileAppTheme(darkTheme = darkTheme) {
        when (val state = session) {
            SessionState.Restoring -> AuthPage(R.string.auth_restoring, busy = true) {}
            is SessionState.Locked -> AuthPage(R.string.auth_session_locked, ui.busy) {
                AuthFailure(ui.failure ?: state.failure, onLocalPermission)
                AuthButton(R.string.auth_retry, !ui.busy, auth::retrySession)
                AuthTextAction(R.string.auth_forget_session, !ui.busy) { auth.logout() }
            }
            is SessionState.SignedOut -> key("public") {
                PublicNavigation(
                    state, ui, auth, service, appearance, theme, onLocalPermission, onRefresh, vacancies,
                    if (applications != null) ({ id -> pendingVacancy = id.toString() }) else null,
                )
            }
            is SessionState.Active -> {
                val account = state.account
                key(
                    account.user.id,
                    account.context.organizationId,
                    account.context.membershipId,
                    account.context.departmentId,
                    account.context.role,
                ) {
                    WorkspaceNavigation(
                        account, ui, auth, appearance, theme, onLocalPermission, vacancies, staffVacancies,
                        applications, staffApplications, recruitingDirectory, pendingVacancy, { pendingVacancy = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicNavigation(
    session: SessionState.SignedOut,
    ui: AuthUiState,
    auth: AuthViewModel,
    service: ServiceStatusViewModel,
    appearance: AppearanceViewModel,
    theme: ThemeMode,
    onLocalPermission: () -> Unit,
    onRefresh: () -> Unit,
    vacancies: VacanciesViewModel? = null,
    onSignInToApply: ((UUID) -> Unit)? = null,
) {
    val navigation = rememberNavController()
    val closeRegistration = {
        auth.resetForm()
        navigation.popBackStack()
        Unit
    }
    NavHost(navigation, startDestination = LOGIN) {
        composable(LOGIN) {
            AuthForm(
                register = false,
                state = ui,
                onEdit = auth::edit,
                onSubmit = { auth.submit(register = false) },
                onChangeForm = {
                    auth.resetForm()
                    navigation.open(REGISTER)
                },
                onLocalPermission = onLocalPermission,
                reason = session.reason,
            ) {
                AuthTextAction(R.string.auth_reset) {
                    auth.resetForm()
                    navigation.open(RESET)
                }
                AuthTextAction(R.string.auth_invite) {
                    auth.resetForm()
                    navigation.open(INVITE)
                }
                if (vacancies != null) AuthTextAction(R.string.vacancies_title) { navigation.open(VACANCY_CATALOG) }
                AuthTextAction(R.string.appearance_open) { navigation.open(APPEARANCE) }
                AuthTextAction(R.string.connection_title) { navigation.open(STATUS) }
            }
        }
        composable(REGISTER) {
            BackHandler(enabled = !ui.busy, onBack = closeRegistration)
            BackHandler(enabled = ui.busy) {}
            AuthForm(
                register = true,
                state = ui,
                onEdit = auth::edit,
                onSubmit = { auth.submit(register = true) },
                onChangeForm = closeRegistration,
                onLocalPermission = onLocalPermission,
                reason = null,
            )
        }
        composable(STATUS) {
            ServiceStatusRoute(service, onRefresh) { navigation.open(APPEARANCE) }
        }
        recovery(INVITE, AccountFlow.Invitation, navigation, auth, ui, onLocalPermission)
        recovery(RESET, AccountFlow.RequestReset, navigation, auth, ui, onLocalPermission)
        recovery(RESET_CODE, AccountFlow.Reset, navigation, auth, ui, onLocalPermission)
        vacancyRoutes(navigation, vacancies, onLocalPermission) { id, _ ->
            if (onSignInToApply != null) AuthButton(R.string.applications_sign_in) {
                onSignInToApply(id)
                auth.resetForm()
                navigation.popBackStack(LOGIN, inclusive = false)
            }
        }
        appearance(navigation, appearance, theme)
    }
}

private fun NavGraphBuilder.recovery(
    route: String,
    flow: AccountFlow,
    navigation: NavController,
    auth: AuthViewModel,
    ui: AuthUiState,
    onLocalPermission: () -> Unit,
) {
    composable(route) {
        val close = {
            auth.resetForm()
            navigation.popBackStack(LOGIN, inclusive = false)
            Unit
        }
        BackHandler { if (!ui.busy) close() }
        AccountRecoveryScreen(
            flow, ui, auth::edit, { auth.submitRecovery(flow) },
            onEnterCode = {
                auth.resetForm()
                navigation.open(RESET_CODE)
            },
            onBack = close,
            onLocalPermission = onLocalPermission,
        )
    }
}

@Composable
private fun WorkspaceNavigation(
    account: Account,
    ui: AuthUiState,
    auth: AuthViewModel,
    appearance: AppearanceViewModel,
    theme: ThemeMode,
    onLocalPermission: () -> Unit,
    vacancies: VacanciesViewModel?,
    staffVacancies: StaffVacanciesViewModel?,
    applications: CandidateApplicationsViewModel?,
    staffApplications: StaffApplicationsViewModel?,
    recruitingDirectory: RecruitingDirectoryViewModel?,
    pendingVacancy: String?,
    clearPendingVacancy: () -> Unit,
) {
    val navigation = rememberNavController()
    var reloadProfile by remember { mutableIntStateOf(0) }
    val profileResult by produceState<AuthResult<AccountProfile>?>(null, reloadProfile) {
        value = null
        value = auth.profile()
    }
    val home = "workspace/${account.context.role.wireName}"
    val staffScope = StaffVacancyScope.from(account)
    val candidateApplications = applications.takeIf { account.context.role == UserRole.Candidate }
    LaunchedEffect(pendingVacancy) {
        if (pendingVacancy != null) {
            val id = runCatching { UUID.fromString(pendingVacancy) }.getOrNull()
            if (candidateApplications != null && vacancies != null && id != null) {
                navigation.open(VACANCY_CATALOG)
                navigation.openPublicVacancy(id)
            }
            clearPendingVacancy()
        }
    }
    NavHost(navigation, startDestination = home) {
        accountRoutes(
            navigation, { profileResult }, { reloadProfile++ }, auth, onLocalPermission,
            onResumes = if (account.context.canManageResumes) ({ navigation.open(RESUMES) }) else null,
            onTransferToRecruiter = if (staffScope?.role == UserRole.Admin && staffVacancies != null) {
                { recruiterId -> navigation.open("$ADMIN_RECRUITER_TRANSFER/$recruiterId") }
            } else null,
        )
        resumeRoutes(
            navigation, account, onLocalPermission,
            { page -> auth.resumeDocuments(account, page) },
            { id -> auth.resumeDocument(account, id) },
            { document -> auth.downloadResume(account, document) },
            { id -> auth.deleteResume(account, id) },
            { file, progress -> auth.uploadResume(account, file, progress) },
        )
        val canReadStaffApplications = staffScope?.canBrowse == true && staffApplications != null
        val canReadDirectory = staffScope?.role == UserRole.Hr && recruitingDirectory != null && staffApplications != null
        val loadAssignedParticipants: (suspend (UUID) -> AuthResult<List<VacancyParticipant>>)? =
            if (staffScope?.canBrowse == true && staffApplications != null && staffVacancies != null) {
                { id ->
                    when (val application = staffApplications.detail(staffScope, id)) {
                        is AuthResult.Failure -> application
                        is AuthResult.Success -> when (val vacancy = staffVacancies.detail(staffScope, application.value.vacancyId)) {
                            is AuthResult.Failure -> vacancy
                            is AuthResult.Success -> AuthResult.Success(vacancy.value.assignedParticipants())
                        }
                    }
                }
            } else null
        staffVacancyRoutes(navigation, staffVacancies, staffScope, auth, onLocalPermission, staffApplications, canReadDirectory)
        if (staffScope?.canReadTemplates == true && staffVacancies != null) {
            pipelineTemplateRoutes(navigation, staffScope, staffVacancies, onLocalPermission)
        }
        assessmentRoutes(navigation, account, auth, if (staffScope?.canBrowse == true && staffApplications != null) {
            { id -> staffApplications.detail(staffScope, id) }
        } else null, onLocalPermission)
        if (staffScope?.canBrowse == true && staffApplications != null) {
            staffOfferRoutes(navigation, account, auth, { id -> staffApplications.detail(staffScope, id) }, onLocalPermission)
            staffApplicationRoutes(navigation, staffScope, staffApplications, onLocalPermission, canReadDirectory, staffVacancies,
                onOffers = navigation::openStaffOffers,
                onMessages = if (account.context.canReadRecruiterMessages) navigation::openRecruiterMessages else null,
                onComments = if (account.context.canReadApplicationComments) navigation::openApplicationComments else null,
                onCommunicationTimeline = if (account.context.canReadCommunicationTimeline) navigation::openCommunicationTimeline else null,
                onAssessments = { id -> navigation.openAssessments(id) },
                onScheduleInterview = { id -> navigation.open("$SCHEDULE_INTERVIEW/$id") })
            applicationCommentRoutes(
                navigation, account, auth,
                loadParticipants = loadAssignedParticipants,
                onLocalPermission = onLocalPermission,
            )
            if (staffScope.role == UserRole.Hr) composable("$SCHEDULE_INTERVIEW/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) ScheduleInterviewScreen(
                    load = { staffApplications.detail(staffScope, id) },
                    submit = { auth.scheduleInterview(account, it) },
                    onScheduled = { interviewId ->
                        navigation.popBackStack()
                        navigation.open("$INTERVIEW/$interviewId")
                    },
                    onBack = { navigation.popBackStack() },
                    onLocalPermission = onLocalPermission,
                )
            }
        }
        if (staffScope?.role == UserRole.Hr && recruitingDirectory != null && staffApplications != null) {
            recruitingDirectoryRoutes(
                navigation, staffScope, recruitingDirectory, onLocalPermission,
                loadVacancies = staffVacancies?.let { model -> { page -> model.list(staffScope, StaffVacancyQuery(), page) } },
            )
        }
        onboardingRoutes(navigation, account, auth, candidateApplications != null, canReadStaffApplications, onLocalPermission,
            loadParticipants = loadAssignedParticipants)
        candidateOfferRoutes(navigation, account, auth, candidateApplications != null, onLocalPermission)
        applicationMessageRoutes(navigation, account, auth, candidateApplications != null, onLocalPermission)
        communicationTimelineRoutes(navigation, account, auth, onLocalPermission)
        if (candidateApplications != null) applicationRoutes(navigation, account.user.id, candidateApplications, onLocalPermission,
            onOffers = if (account.context.role == UserRole.Candidate) navigation::openCandidateOffers else null,
            onCommunicationTimeline = if (account.context.canReadCandidateMessages) navigation::openCommunicationTimeline else null)
        if (account.context.canReadHiringAnalytics) composable("hiring-analytics") {
            HiringAnalyticsScreen(
                loadOverview = { auth.hiringOverview(account, it) },
                loadFunnel = { auth.hiringFunnel(account, it) },
                onBack = { navigation.popBackStack() },
                onLocalPermission = onLocalPermission,
            )
        }
        composable(home) {
            WorkspaceScreen(
                (profileResult as? AuthResult.Success)?.value?.account ?: account, ui,
                onContext = {
                    auth.resetForm()
                    navigation.open(CONTEXT)
                },
                onSessions = {
                    auth.resetForm()
                    navigation.open(SESSIONS)
                },
                onSettings = { navigation.open(APPEARANCE) },
                onLogout = { auth.logout() },
                onLocalPermission = onLocalPermission,
                onProfile = { navigation.open(PROFILE) },
                onTasks = { navigation.open(TASKS) },
                onNotifications = { navigation.open(NOTIFICATIONS) },
                onInterviews = if (account.context.role.canReadInterviews) ({ navigation.open(INTERVIEWS) }) else null,
                onStaffVacancies = if (staffScope?.canBrowse == true && staffVacancies != null) {
                    { navigation.open(STAFF_VACANCIES) }
                } else null,
                onApplications = if (candidateApplications != null) ({ navigation.open(MY_APPLICATIONS) }) else null,
                onStaffApplications = if (canReadStaffApplications) ({ navigation.openStaffApplications() }) else null,
                onRecruitingDirectory = if (canReadDirectory) ({ navigation.openRecruitingDirectory() }) else null,
                onCandidateMessages = if (account.context.canReadCandidateMessages) ({ navigation.open(CANDIDATE_MESSAGES) }) else null,
                onCandidateOffers = if (account.context.role == UserRole.Candidate) ({ navigation.openCandidateOffers() }) else null,
                onAnalytics = if (account.context.canReadHiringAnalytics) ({ navigation.open("hiring-analytics") }) else null,
                onOnboardingTemplates = if (account.context.canReadOnboardingTemplates) {
                    { navigation.open(ONBOARDING_TEMPLATES) }
                } else null,
                onOnboarding = if (account.context.canReadCandidateOnboarding || account.context.canReadStaffOnboarding)
                    navigation::openOnboarding else null,
                onAssessments = if (account.context.role.canReadAssessments) ({ navigation.openAssessments() }) else null,
                onAssessmentTemplates = if (account.context.role.canReadAssessmentTemplates) ({ navigation.open(ASSESSMENT_TEMPLATES) }) else null,
                onMessageTemplates = if (account.context.canReadMessageTemplates) ({ navigation.open(MESSAGE_TEMPLATES) }) else null,
                onOfferTemplates = if (account.context.canReadOfferTemplates) ({ navigation.open(OFFER_TEMPLATES) }) else null,
                onPipelineTemplates = if (staffScope?.canReadTemplates == true && staffVacancies != null) {
                    { navigation.openPipelineTemplates() }
                } else null,
                onVacancyTemplates = if (staffScope?.role == UserRole.Admin && staffVacancies != null) {
                    { navigation.open(VACANCY_TEMPLATES) }
                } else null,
                onVacancies = if (vacancies != null && account.context.role == UserRole.Candidate) {
                    { navigation.open(VACANCY_CATALOG) }
                } else null,
                onOrganization = if (activeOrganization(profileResult) != null) {
                    { navigation.open(ORGANIZATION) }
                } else null,
            )
        }
        if (account.context.role.canReadInterviews) {
            composable(INTERVIEWS) {
                InterviewCalendar(
                    load = { page, window -> auth.interviews(account, page, window) },
                    onOpen = { id -> navigation.open("$INTERVIEW/$id") },
                    onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                )
            }
            composable("$INTERVIEW/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) InterviewDetails(
                    load = { auth.interview(account, id) },
                    role = account.context.role,
                    applyChange = { interview, change -> auth.changeInterview(account, interview, change) },
                    onApplication = when {
                        canReadStaffApplications -> navigation::openStaffApplication
                        candidateApplications != null -> navigation::openApplication
                        else -> null
                    },
                    onSlots = { navigation.open("$INTERVIEW_SLOTS/$id") },
                    onPlan = if (account.context.role.canReadInterviewPlan) ({ navigation.open("$INTERVIEW_PLAN/$id") }) else null,
                    onEvaluations = if (account.context.role.canReadInterviewPlan) ({ navigation.open("$INTERVIEW_EVALUATIONS/$id") }) else null,
                    onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                )
            }
            if (account.context.role.canReadInterviewPlan) composable("$INTERVIEW_EVALUATIONS/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) {
                    val canWrite = account.context.role == UserRole.Interviewer
                    InterviewEvaluationScreen(
                        membership = account.context.membershipId.takeIf { canWrite },
                        loadInterview = { auth.interview(account, id) },
                        loadPlan = { auth.interviewPlan(account, id) },
                        loadRound = { auth.evaluationRound(account, id) },
                        save = if (canWrite) ({ previous, draft, reason -> auth.saveEvaluation(account, id, previous, draft, reason) }) else null,
                        close = if (account.context.role == UserRole.HiringManager) ({ round, closure ->
                            auth.closeEvaluationRound(account, round, closure)
                        }) else null,
                        submit = if (canWrite) ({ evaluation -> auth.submitEvaluation(account, evaluation) }) else null,
                        onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                    )
                }
            }
            if (account.context.role.canReadInterviewPlan) composable("$INTERVIEW_PLAN/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) {
                    val canEdit = account.context.role == UserRole.Hr
                    InterviewPlanScreen(
                        loadPlan = { auth.interviewPlan(account, id) },
                        loadInterview = if (canEdit) ({ auth.interview(account, id) }) else null,
                        save = if (canEdit) ({ source, draft -> auth.updateInterviewPlan(account, source, draft) }) else null,
                        onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                    )
                }
            }
            composable("$INTERVIEW_SLOTS/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) InterviewSlotsRoute(
                    loadInterview = { auth.interview(account, id) },
                    loadSlots = { page -> auth.interviewSlots(account, id, page) },
                    book = if (account.context.role == UserRole.Candidate) ({ slot -> auth.bookInterview(account, id, slot) }) else null,
                    publish = if (staffScope?.role == UserRole.Hr) ({ start, end -> auth.publishInterviewSlot(account, id, start, end) }) else null,
                    onBack = { navigation.popBackStack() },
                    onLocalPermission = onLocalPermission,
                )
            }
        }
        offerTemplateRoutes(navigation, account, auth, onLocalPermission)
        messageTemplateRoutes(navigation, account, auth, onLocalPermission)
        onboardingTemplateRoutes(navigation, account, auth, onLocalPermission)
        if (account.context.role.canReadAssessmentTemplates) {
            val canWrite = account.context.role == UserRole.Admin
            composable(ASSESSMENT_TEMPLATES) {
                AssessmentTemplateCatalog(
                    load = { page, query -> auth.assessmentTemplates(account, page, query) },
                    onOpen = { navigation.open("$ASSESSMENT_TEMPLATE/$it") },
                    onCreate = if (canWrite) ({ navigation.open(ASSESSMENT_TEMPLATE_CREATE) }) else null,
                    onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                )
            }
            composable("$ASSESSMENT_TEMPLATE/{id}") { entry ->
                val id = entry.arguments?.getString("id")?.let { runCatching { parseUuid(it) }.getOrNull() }
                if (id != null) AssessmentTemplateScreen(
                    load = { version -> auth.assessmentTemplate(account, id, version) },
                    save = if (canWrite) ({ ref, draft -> auth.saveAssessmentTemplate(account, ref, draft) }) else null,
                    archive = if (canWrite) ({ ref -> auth.archiveAssessmentTemplate(account, ref) }) else null,
                    onCreated = {}, onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                )
            }
            if (canWrite) composable(ASSESSMENT_TEMPLATE_CREATE) {
                AssessmentTemplateScreen(
                    load = null, save = { ref, draft -> auth.saveAssessmentTemplate(account, ref, draft) }, archive = null,
                    onCreated = {
                        navigation.popBackStack()
                        navigation.open("$ASSESSMENT_TEMPLATE/$it")
                    },
                    onBack = { navigation.popBackStack() }, onLocalPermission = onLocalPermission,
                )
            }
        }
        composable(NOTIFICATIONS) {
            NotificationInboxScreen(
                load = { page -> auth.notifications(account, page) },
                onBack = { navigation.popBackStack() },
                onLocalPermission = onLocalPermission,
                action = { item ->
                    item.entityId?.let { id ->
                        when (item.destination(account.context.role)) {
                            NotificationDestination.CandidateApplication ->
                                if (candidateApplications != null) ({ navigation.openApplication(id) }) else null
                            NotificationDestination.StaffApplication ->
                                if (canReadStaffApplications) ({ navigation.openStaffApplication(id) }) else null
                            NotificationDestination.ApplicationComments ->
                                if (canReadStaffApplications && account.context.canReadApplicationComments)
                                    ({ navigation.openApplicationComments(id) }) else null
                            NotificationDestination.Interview -> ({ navigation.open("$INTERVIEW/$id") })
                            null -> null
                        }
                    }
                },
            )
        }
        composable(TASKS) {
            TaskFeedScreen(
                load = { page, overdueOnly -> auth.tasks(account, page, overdueOnly) },
                onBack = { navigation.popBackStack() },
                onLocalPermission = onLocalPermission,
                action = { task ->
                    val kind = task.kind?.takeIf { it.role == account.context.role }
                    val id = task.entityId
                    when (kind) {
                        AccountTaskKind.CompleteResume -> ({ navigation.open(PROFILE) })
                        AccountTaskKind.SubmitVacancy, AccountTaskKind.PublishVacancy, AccountTaskKind.ApproveVacancy ->
                            if (id != null && staffScope?.canBrowse == true && staffVacancies != null)
                                ({ navigation.openStaffVacancy(id) }) else null
                        AccountTaskKind.FollowUpMessage -> task.messageId?.let { message ->
                            id?.let { application -> { navigation.openMessageFollowUp(MessageRef(application, message)) } }
                        }
                        AccountTaskKind.ReviewApplication, AccountTaskKind.DecideApplication ->
                            if (id != null && canReadStaffApplications) ({ navigation.openStaffApplication(id) }) else null
                        AccountTaskKind.CreateDepartment ->
                            if (id != null && id == account.context.organizationId &&
                                activeOrganization(profileResult)?.allowedActions?.contains(MANAGE_ORGANIZATION) == true
                            ) navigation::openOrganizationDepartments else null
                        AccountTaskKind.PrepareInterview, null -> null
                    }
                },
            )
        }
        composable(CONTEXT) {
            ContextScreen(account, ui, auth::switchContext, auth::memberships, { navigation.popBackStack() }, onLocalPermission)
        }
        composable(SESSIONS) {
            LaunchedEffect(Unit) { auth.loadSessions() }
            SessionsScreen(
                state = ui,
                onLoad = auth::loadSessions,
                onRevoke = auth::revoke,
                onLogoutAll = { auth.logout(all = true) },
                onBack = { navigation.popBackStack() },
                onLocalPermission = onLocalPermission,
            )
        }
        vacancyRoutes(navigation, vacancies, onLocalPermission) { id, details ->
            if (candidateApplications != null) VacancyApplicationAction(
                details.summary.title,
                apply = { candidateApplications.apply(account.user.id, id) },
                onApplied = { applicationId ->
                    navigation.open(MY_APPLICATIONS)
                    navigation.openApplication(applicationId)
                },
                onApplications = { navigation.open(MY_APPLICATIONS) },
                onLocalPermission = onLocalPermission,
            )
        }
        appearance(navigation, appearance, theme)
    }
}

private fun NavGraphBuilder.appearance(navigation: NavController, appearance: AppearanceViewModel, theme: ThemeMode) {
    composable(APPEARANCE) {
        val saveStatus by appearance.saveStatus.collectAsStateWithLifecycle()
        AppearanceScreen(
            theme = theme,
            saveStatus = saveStatus,
            languageTag = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag().orEmpty(),
            onThemeSelected = appearance::selectTheme,
            onLanguageSelected = { tag ->
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            },
            onBack = { navigation.popBackStack() },
        )
    }
}

private fun NavController.open(route: String) = navigate(route) { launchSingleTop = true }
