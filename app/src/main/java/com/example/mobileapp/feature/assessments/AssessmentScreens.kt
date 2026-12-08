package com.example.mobileapp.feature.assessments

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.validFor
import com.example.mobileapp.domain.AssessmentAssignment
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentSummary
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.validAssessmentCancellation
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.account.interviewLocalTime
import com.example.mobileapp.feature.account.scheduleFormat
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun AssessmentListScreen(
    load: suspend (Int, AssessmentStatus?) -> AuthResult<AccountPage<AssessmentSummary>>,
    onOpen: (UUID) -> Unit,
    onAssign: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var status by rememberSaveable { mutableStateOf<AssessmentStatus?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    key(status) {
        DirectoryPage(
            R.string.assessments_title, R.string.assessments_empty, { page -> load(page, status) },
            onBack, onLocalPermission, refreshKey = refresh, backLabel = R.string.appearance_back,
            header = {
                onAssign?.let { AuthButton(R.string.assessment_assign, onClick = it) }
                StaffPicker(R.string.assessment_status, status, listOf(null) + AssessmentStatus.entries, ::assessmentStatusLabel) { status = it }
                AuthTextAction(R.string.staff_reload) { refresh++ }
            },
        ) { row ->
            ListingCard(row.title, stringResource(assessmentStatusLabel(row.status)), { onOpen(row.id) }) {
                Text(stringResource(R.string.assessment_due, applicationDate(row.dueAt)))
            }
        }
    }
}

@Composable
internal fun AssignAssessmentScreen(
    loadSource: suspend () -> AuthResult<StaffApplication>,
    loadTemplate: suspend (Int?) -> AuthResult<AssessmentTemplate>,
    assign: suspend (AssessmentAssignment) -> AuthResult<AssessmentSummary>,
    onAssigned: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val model = assessmentActionModel()
    var version by rememberSaveable { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val templateKey = version to refresh
    val loadedSource by produceState<Pair<Int, AuthResult<StaffApplication>>?>(null, refresh) { value = refresh to loadSource() }
    val loadedTemplate by produceState<Pair<Pair<Int?, Int>, AuthResult<AssessmentTemplate>>?>(null, templateKey) {
        value = templateKey to loadTemplate(templateKey.first)
    }
    val sourceResult = loadedSource?.takeIf { it.first == refresh }?.second
    val templateResult = loadedTemplate?.takeIf { it.first == templateKey }?.second
    val source = (sourceResult as? AuthResult.Success)?.value
    val template = (templateResult as? AuthResult.Success)?.value
    val deadline = interviewLocalTime(model.deadline, model.zone)
    val enabled = !model.busy && !model.uncertain && model.result !is AuthResult.Success
    val command = if (source?.canTransfer == true && template != null && deadline != null &&
        (version == null || version == template.ref.version)) AssessmentAssignment(source.id, template.ref, deadline) else null
    val outcome = model.result
    LaunchedEffect(outcome) { if (outcome is AuthResult.Success) model.takeSuccess()?.let { onAssigned(it.id) } }
    BackHandler(model.busy) {}

    AuthPage(R.string.assessment_assign, model.busy || sourceResult == null || templateResult == null) {
        AuthFailure(outcome as? AuthResult.Failure ?: sourceResult as? AuthResult.Failure ?: templateResult as? AuthResult.Failure, onLocalPermission)
        if (model.uncertain) Text(stringResource(R.string.assessment_check_assignments))
        source?.let {
            Text(it.candidateName)
            Text(it.vacancyTitle)
            if (!it.canTransfer) Text(stringResource(R.string.assessment_action_unavailable))
        }
        if (template != null) {
            Text(template.draft.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.templates_version, template.ref.version))
            Text(template.draft.instructions)
            if (template.ref.version > 1) AuthTextAction(R.string.templates_previous, enabled) { version = template.ref.version - 1 }
        }
        if (version != null) AuthTextAction(R.string.templates_latest, enabled) { version = null; refresh++ }
        Text(stringResource(R.string.interviews_timezone, model.zone.id))
        Text(stringResource(R.string.interviews_schedule_format))
        AuthTextField(model.deadline, { model.deadline = it.take(16) }, R.string.assessment_deadline, !enabled, null)
        if (deadline == null || deadline <= Instant.now()) Text(stringResource(R.string.assessment_deadline_invalid))
        AuthButton(R.string.assessment_assign, enabled && command?.valid(Instant.now()) == true) {
            if (command != null && command.valid(Instant.now())) model.run { assign(command) }
        }
        if (sourceResult is AuthResult.Failure || templateResult is AuthResult.Failure ||
            (outcome as? AuthResult.Failure)?.issue in setOf(AuthIssue.NotFound, AuthIssue.AssessmentActionUnavailable)) {
            AuthTextAction(R.string.staff_reload, enabled) { model.clearResult(); refresh++ }
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
}

@Composable
internal fun AssessmentDetailScreen(
    load: suspend () -> AuthResult<AssessmentDetails>,
    cancel: (suspend (AssessmentSummary, String) -> AuthResult<AssessmentSummary>)?,
    submit: (suspend (AssessmentDetails, List<AssessmentAnswer>) -> AuthResult<AssessmentSummary>)? = null,
    review: (suspend (AssessmentDetails, AssessmentReviewDraft) -> AuthResult<AssessmentSummary>)? = null,
    onCompare: ((UUID, AssessmentTemplateRef) -> Unit)? = null,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val model = assessmentActionModel()
    var refresh by remember { mutableIntStateOf(0) }
    val outcome = model.result
    val loadKey = refresh to outcome
    val loaded by produceState<Pair<Pair<Int, AuthResult<AssessmentSummary>?>, AuthResult<AssessmentDetails>>?>(null, loadKey) {
        value = loadKey to load()
    }
    val result = loaded?.takeIf { it.first == loadKey }?.second
    val detail = (result as? AuthResult.Success)?.value
    var confirmation by remember { mutableStateOf<AssessmentConfirmation?>(null) }
    BackHandler(model.busy) {}
    AuthPage(R.string.assessment_detail, model.busy || result == null) {
        AuthFailure(outcome as? AuthResult.Failure ?: result as? AuthResult.Failure, onLocalPermission)
        if (detail != null) {
            val item = detail.summary
            Text(item.title, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(assessmentStatusLabel(item.status)))
            Text(stringResource(R.string.assessment_due, applicationDate(item.dueAt)))
            item.submittedAt?.let { Text(stringResource(R.string.assessment_submitted_at, applicationDate(it))) }
            Text(detail.instructions)
            AssessmentQuestionSection(
                detail, if (submit != null && item.canSubmit(Instant.now())) model.answers(item.version) else null,
                enabled = !model.busy, onEdit = { model.updateAnswer(item.version, it) },
            )
            if (submit != null && item.canSubmit(Instant.now())) {
                val answers = model.answers(item.version)
                val valid = answers.validFor(detail.questions)
                if (!valid) Text(stringResource(R.string.assessment_answers_hint))
                AuthButton(R.string.assessment_submit, !model.busy && valid) { confirmation = AssessmentConfirmation.Submit }
            }
            detail.staff?.let { data ->
                Text(stringResource(R.string.templates_version, data.template.version))
                onCompare?.let { open -> AuthTextAction(R.string.comparison_title, !model.busy) { open(item.applicationId, data.template) } }
                Text(stringResource(R.string.assessment_criteria))
                if (review != null && item.status == AssessmentStatus.Submitted) {
                    val draft = model.review(item.version)
                    AssessmentReviewEditor(data.criteria, draft, !model.busy) { model.updateReview(item.version, it) }
                    AuthButton(R.string.assessment_review, !model.busy && draft.validFor(data.criteria)) {
                        confirmation = AssessmentConfirmation.Review
                    }
                } else AssessmentReviewSummary(data)
                data.cancellationReason?.let { Text(stringResource(R.string.assessment_cancel_reason, it)) }
            }
            if (cancel != null && item.canCancel(Instant.now())) {
                val reason = model.cancelReason
                if (reason == null) AuthTextAction(R.string.assessment_cancel, !model.busy) { model.cancelReason = "" }
                else {
                    OutlinedTextField(reason, { model.cancelReason = it.take(1000) }, Modifier.fillMaxWidth(), enabled = !model.busy,
                        label = { Text(stringResource(R.string.assessment_reason)) }, minLines = 2)
                    AuthButton(R.string.assessment_confirm_cancel, !model.busy && reason.validAssessmentCancellation()) {
                        model.cancelReason = null
                        model.run { cancel(item, reason) }
                    }
                    AuthTextAction(R.string.auth_cancel, !model.busy) { model.cancelReason = null }
                }
            }
        }
        AuthTextAction(R.string.staff_reload, !model.busy) { model.clearResult(); refresh++ }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }

    val action = confirmation
    if (action != null && detail != null) AlertDialog(
        onDismissRequest = { confirmation = null },
        title = { Text(stringResource(action.title)) },
        text = { Text(stringResource(action.message)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { confirmation = null } },
        confirmButton = { AuthTextAction(R.string.staff_confirm, !model.busy) {
            confirmation = null
            if (action == AssessmentConfirmation.Submit && submit != null && detail.summary.canSubmit(Instant.now())) {
                val answers = model.answers(detail.summary.version)
                if (answers.validFor(detail.questions)) model.run { submit(detail, answers) }
            }
            if (action == AssessmentConfirmation.Review && review != null && detail.summary.status == AssessmentStatus.Submitted) {
                val draft = model.review(detail.summary.version)
                if (detail.staff?.criteria?.let(draft::validFor) == true) model.run { review(detail, draft) }
            }
        } },
    )
}

private enum class AssessmentConfirmation(@get:StringRes val title: Int, @get:StringRes val message: Int) {
    Submit(R.string.assessment_submit, R.string.assessment_submit_confirm),
    Review(R.string.assessment_review, R.string.assessment_review_confirm),
}

@Composable
private fun assessmentActionModel(): AssessmentActionViewModel {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    return remember(owner) { ViewModelProvider(owner)[AssessmentActionViewModel::class.java] }
}

internal class AssessmentActionViewModel : ViewModel() {
    val zone = ZoneId.systemDefault()
    var deadline by mutableStateOf(scheduleFormat.format(LocalDate.now(zone).plusDays(1).atTime(17, 0)))
    var cancelReason by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var result by mutableStateOf<AuthResult<AssessmentSummary>?>(null)
        private set
    private var delivered = false
    private var answersVersion by mutableIntStateOf(0)
    private var answersDraft by mutableStateOf(emptyList<AssessmentAnswer>())
    private var reviewVersion by mutableIntStateOf(0)
    private var reviewDraft by mutableStateOf(AssessmentReviewDraft())

    fun answers(version: Int): List<AssessmentAnswer> = answersDraft.takeIf { answersVersion == version }.orEmpty()

    fun updateAnswer(version: Int, answer: AssessmentAnswer) {
        if (busy) return
        val previous = answers(version).filterNot { it.questionId == answer.questionId }
        answersVersion = version
        answersDraft = if (answer.text.isNullOrBlank() && answer.optionIds.isEmpty()) previous else previous + answer
    }

    fun review(version: Int): AssessmentReviewDraft = reviewDraft.takeIf { reviewVersion == version } ?: AssessmentReviewDraft()

    fun updateReview(version: Int, draft: AssessmentReviewDraft) {
        if (busy) return
        reviewVersion = version
        reviewDraft = draft
    }
    val uncertain: Boolean get() = (result as? AuthResult.Failure)?.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)

    fun run(operation: suspend () -> AuthResult<AssessmentSummary>) {
        if (busy) return
        busy = true
        result = null
        viewModelScope.launch {
            try { result = operation() } finally { busy = false }
        }
    }

    fun clearResult() { if (!busy) result = null }

    fun takeSuccess(): AssessmentSummary? = (result as? AuthResult.Success)?.value?.takeUnless { delivered }?.also { delivered = true }
}

@StringRes
internal fun assessmentStatusLabel(status: AssessmentStatus?) = when (status) {
    AssessmentStatus.Assigned -> R.string.assessment_assigned
    AssessmentStatus.Submitted -> R.string.assessment_submitted
    AssessmentStatus.Reviewed -> R.string.assessment_reviewed
    AssessmentStatus.Expired -> R.string.assessment_expired
    AssessmentStatus.Cancelled -> R.string.assessment_cancelled
    null -> R.string.assessment_all_statuses
}
