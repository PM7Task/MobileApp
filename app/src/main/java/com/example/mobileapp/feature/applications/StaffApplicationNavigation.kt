package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.canScheduleInterview
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.ApplicationDecisionRequest
import com.example.mobileapp.domain.StaffApplicationDecision
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.candidates.openRecruitingCandidate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.pipeline.pipelineRoleLabel
import com.example.mobileapp.feature.vacancies.ListingCard
import java.time.Instant
import kotlinx.coroutines.launch
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel
import java.util.UUID

private const val LIST = "staff-applications"
private const val BULK = "staff-applications-bulk"
private const val BOARD = "staff-applications-board"
private const val DETAIL = "staff-application"
private const val TIMELINE = "staff-application-timeline"
private const val ASSIGN_STAGE = "staff-application-assign-stage"
private const val ASSIGNMENT_HISTORY = "staff-application-assignment-history"
private const val TRANSFER = "staff-application-transfer"

internal fun NavController.openStaffApplications(vacancyId: UUID? = null) {
    navigate(if (vacancyId == null) LIST else "$LIST?vacancyId=$vacancyId") { launchSingleTop = true }
}

internal fun NavController.openStaffApplication(id: UUID) {
    navigate("$DETAIL/$id") { launchSingleTop = true }
}

internal fun NavGraphBuilder.staffApplicationRoutes(
    navigation: NavController,
    scope: StaffVacancyScope,
    model: StaffApplicationsViewModel,
    onLocalPermission: () -> Unit,
    showCandidate: Boolean = false,
    vacancies: StaffVacanciesViewModel? = null,
    onScheduleInterview: ((UUID) -> Unit)? = null,
    onAssessments: ((UUID) -> Unit)? = null,
    onOffers: ((UUID) -> Unit)? = null,
    onMessages: ((UUID) -> Unit)? = null,
    onComments: ((UUID) -> Unit)? = null,
    onCommunicationTimeline: ((UUID) -> Unit)? = null,
) {
    if (!scope.canBrowse) return
    val back = { navigation.popBackStack(); Unit }
    val isHr = scope.role == UserRole.Hr
    val canTransfer = isHr && vacancies != null
    val vacancyArguments = listOf(navArgument("vacancyId") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    })
    composable("$LIST?vacancyId={vacancyId}", arguments = vacancyArguments) { entry ->
        val filter = entry.arguments?.getString("vacancyId")
        val vacancyId = filter?.let(::applicationId)
        if (filter == null || vacancyId != null) ApplicationListScreen(
            if (vacancyId == null) R.string.staff_applications_title else R.string.staff_applications_vacancy,
            R.string.staff_applications_search,
            { page, query -> model.list(scope, vacancyId, page, query) },
            back, onLocalPermission, shortlistFilter = true,
            onBoard = {
                navigation.navigate(if (vacancyId == null) BOARD else "$BOARD?vacancyId=$vacancyId") { launchSingleTop = true }
            },
            onBulkTransition = if (isHr) ({
                navigation.navigate(if (vacancyId == null) BULK else "$BULK?vacancyId=$vacancyId") { launchSingleTop = true }
            }) else null,
        ) { application ->
            ListingCard(application.candidateName, application.vacancyTitle, {
                navigation.openStaffApplication(application.id)
            }) {
                Text(stringResource(stageLabel(application.stage)))
                if (application.shortlisted) Text(stringResource(R.string.application_shortlisted))
                Text(applicationDate(application.updatedAt))
            }
        }
    }
    composable("$BOARD?vacancyId={vacancyId}", arguments = vacancyArguments) { entry ->
        val argument = entry.arguments?.getString("vacancyId")
        val vacancyId = argument?.let(::applicationId)
        if (argument == null || vacancyId != null) PipelineBoardScreen(
            load = { page, query -> model.list(scope, vacancyId, page, query) },
            onOpen = navigation::openStaffApplication,
            onBack = back,
            onLocalPermission = onLocalPermission,
        )
    }
    if (isHr) composable("$BULK?vacancyId={vacancyId}", arguments = vacancyArguments) { entry ->
        val argument = entry.arguments?.getString("vacancyId")
        val vacancyId = argument?.let(::applicationId)
        if (argument == null || vacancyId != null) BulkTransitionScreen(
            list = { page, query -> model.list(scope, vacancyId, page, query) },
            detail = { id -> model.detail(scope, id) },
            submit = { items -> model.bulkTransition(scope, items) },
            onBack = back,
            onLocalPermission = onLocalPermission,
        )
    }
    composable("$DETAIL/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) StaffApplicationDetailScreen(
            { model.detail(scope, id) },
            { navigation.navigate("$TIMELINE/$id") { launchSingleTop = true } },
            if (showCandidate) navigation::openRecruitingCandidate else null,
            if (canTransfer) ({ navigation.navigate("$TRANSFER/$id") { launchSingleTop = true } }) else null,
            back, onLocalPermission,
            transition = if (scope.role == UserRole.Hr) ({ source, stage, reason -> model.transition(scope, source, stage, reason) }) else null,
            decide = if (scope.role == UserRole.HiringManager) ({ source, request -> model.decide(scope, source, request) }) else null,
            onAssignStage = if (scope.role == UserRole.Hr) ({ navigation.navigate("$ASSIGN_STAGE/$id") { launchSingleTop = true } }) else null,
            onAssignmentHistory = { navigation.navigate("$ASSIGNMENT_HISTORY/$id") { launchSingleTop = true } },
            onScheduleInterview = onScheduleInterview.takeIf { isHr },
            onAssessments = onAssessments,
            onOffers = onOffers,
            onMessages = onMessages,
            onComments = onComments,
            onCommunicationTimeline = onCommunicationTimeline,
        )
    }
    if (vacancies != null && canTransfer) composable("$TRANSFER/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) ApplicationTransferScreen(
            loadSource = { model.detail(scope, id) },
            loadVacancies = { page, search ->
                vacancies.list(scope, StaffVacancyQuery(search = search, status = VacancyStatus.Published), page)
            },
            transfer = { model.transfer(scope, it) },
            onBack = back,
            onTransferred = { target ->
                navigation.popBackStack()
                navigation.openStaffApplication(target)
            },
            onLocalPermission = onLocalPermission,
        )
    }
    if (scope.role == UserRole.Hr) composable("$ASSIGN_STAGE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) StageAssignmentScreen(
            load = { model.detail(scope, id) },
            assign = { source, member, reason -> model.assignStage(scope, source, member, reason) },
            onBack = back, onSaved = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$ASSIGNMENT_HISTORY/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) StageAssignmentHistory(
            load = { page -> model.stageAssignments(scope, id, page) },
            onBack = back, onLocalPermission = onLocalPermission,
        )
    }
    composable("$TIMELINE/{id}") { entry ->
        val id = entry.arguments?.getString("id")?.let(::applicationId)
        if (id != null) ApplicationTimelineScreen({ page -> model.timeline(scope, id, page) }, back, onLocalPermission)
    }
}

private fun applicationId(value: String) = runCatching { parseUuid(value) }.getOrNull()

private data class ApplicationSelection(val stage: PipelineStage?, val decision: StaffApplicationDecision? = null)

@Composable
internal fun StaffApplicationDetailScreen(
    load: suspend () -> AuthResult<StaffApplication>,
    onHistory: () -> Unit,
    onCandidate: ((UUID) -> Unit)?,
    onTransfer: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    transition: (suspend (StaffApplication, UUID, String?) -> AuthResult<Unit>)? = null,
    decide: (suspend (StaffApplication, ApplicationDecisionRequest) -> AuthResult<Unit>)? = null,
    onAssignStage: (() -> Unit)? = null,
    onAssignmentHistory: (() -> Unit)? = null,
    onScheduleInterview: ((UUID) -> Unit)? = null,
    onAssessments: ((UUID) -> Unit)? = null,
    onOffers: ((UUID) -> Unit)? = null,
    onMessages: ((UUID) -> Unit)? = null,
    onComments: ((UUID) -> Unit)? = null,
    onCommunicationTimeline: ((UUID) -> Unit)? = null,
) {
    var revision by remember { mutableIntStateOf(0) }
    var choosing by remember(revision) { mutableStateOf(false) }
    var pending by remember(revision) { mutableStateOf<ApplicationSelection?>(null) }
    var working by remember { mutableStateOf(false) }
    var failure by remember(revision) { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val requiresReload = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound,
        AuthIssue.Forbidden, AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected, AuthIssue.AlreadyShortlisted)
    RefreshApplicationsOnResume { if (!working) revision++ }
    BackHandler(working) {}
    val result by produceState<AuthResult<StaffApplication>?>(null, revision) {
        value = null
        value = load()
    }
    val itemToChange = (result as? AuthResult.Success)?.value
    AuthPage(R.string.applications_detail, result == null || working) {
        if (requiresReload && failure?.issue != AuthIssue.AlreadyShortlisted) {
            Text(stringResource(R.string.application_update_reload), color = MaterialTheme.colorScheme.error)
        } else AuthFailure(failure, onLocalPermission)
        when (val response = result) {
            is AuthResult.Success -> {
                val item = response.value
                Text(item.candidateName, style = MaterialTheme.typography.headlineSmall)
                Text(item.vacancyTitle)
                Text(stringResource(stageLabel(item.stage)))
                ApplicationReason(item.statusReason)
                Text(applicationDate(item.updatedAt))
                item.stageDueAt?.let { due ->
                    val label = if (due.isBefore(Instant.now())) R.string.application_stage_overdue else R.string.application_stage_due
                    Text(stringResource(label, applicationDate(due)))
                }
                item.stageAssigneeRole?.let { role ->
                    Text(stringResource(R.string.pipeline_assignee, stringResource(pipelineRoleLabel(role))))
                    StageAssignmentMember(item.stageAssigneeMembershipId)
                }
                if (item.canAssignStage && onAssignStage != null) {
                    AuthTextAction(R.string.stage_assignment_title, !working && !requiresReload, onAssignStage)
                }
                onAssignmentHistory?.let { AuthTextAction(R.string.stage_assignment_history, !working, it) }
                item.rejectionReason?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.application_transition_reason_required), style = MaterialTheme.typography.titleMedium)
                    Text(it)
                }
                if (item.shortlisted) {
                    Text(stringResource(R.string.application_shortlisted), style = MaterialTheme.typography.titleMedium)
                    item.shortlistReason?.takeIf { it.isNotBlank() }?.let { Text(it) }
                }
                val enabled = !working && !requiresReload
                if (decide != null && item.canShortlist) {
                    AuthButton(R.string.application_shortlist_add, enabled) {
                        pending = ApplicationSelection(null, StaffApplicationDecision.Shortlist)
                    }
                }
                val stageChoices = when {
                    transition != null -> item.transitionTargets
                    decide != null -> item.rejectionTargets
                    else -> emptyList()
                }
                val decision = StaffApplicationDecision.Reject.takeIf { transition == null }
                if (stageChoices.isNotEmpty()) {
                    val label = if (decision == null) R.string.application_transition_title else R.string.application_manager_reject
                    AuthButton(label, enabled) { choosing = !choosing }
                    if (choosing && enabled) stageChoices.forEach { option ->
                        ListingCard(option.name, stringResource(stageLabel(option.canonicalStage)), {
                            pending = ApplicationSelection(option, decision)
                        }) {
                            option.slaHours?.let { Text(stringResource(R.string.pipeline_sla_hours, it)) }
                        }
                    }
                }
                onAssessments?.let { open -> AuthTextAction(R.string.assessments_title, !working && !requiresReload) { open(item.id) } }
                onOffers?.let { open -> AuthTextAction(R.string.offers_title, !working && !requiresReload) { open(item.id) } }
                onMessages?.let { open -> AuthTextAction(R.string.messages_title, !working && !requiresReload) { open(item.id) } }
                onComments?.let { open -> AuthTextAction(R.string.application_comments, !working && !requiresReload) { open(item.id) } }
                onCommunicationTimeline?.let { open ->
                    AuthTextAction(R.string.communication_timeline, !working && !requiresReload) { open(item.id) }
                }
                if (onScheduleInterview != null && item.canScheduleInterview) {
                    AuthTextAction(R.string.interviews_schedule, !working && !requiresReload) { onScheduleInterview(item.id) }
                }
                item.publicationId?.let { Text(stringResource(R.string.staff_applications_source, it.toString())) }
                AuthButton(R.string.applications_history, onClick = onHistory)
                if (onTransfer != null && item.canTransfer) AuthTextAction(R.string.application_transfer_title, onClick = onTransfer)
                onCandidate?.let { AuthTextAction(R.string.recruiting_candidate_card) { it(item.candidateId) } }
            }
            is AuthResult.Failure -> AuthFailure(response, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, result != null && !working) { revision++ }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }

    val selection = pending
    if (selection != null && itemToChange != null) {
        ApplicationActionDialog(selection.stage, selection.decision, working, { pending = null }) { reason ->
            if (!working) {
                working = true
                failure = null
                coroutine.launch {
                    try {
                        val outcome = if (selection.decision == null) {
                            checkNotNull(transition)(itemToChange, checkNotNull(selection.stage).id, reason)
                        } else {
                            checkNotNull(decide)(itemToChange,
                                ApplicationDecisionRequest(selection.decision, checkNotNull(reason), selection.stage?.id))
                        }
                        when (outcome) {
                            is AuthResult.Success -> revision++
                            is AuthResult.Failure -> failure = outcome
                        }
                    } finally {
                        working = false
                        pending = null
                        choosing = false
                    }
                }
            }
        }
    }
}
