package com.example.mobileapp.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.NewOnboardingTask
import com.example.mobileapp.domain.OnboardingTask
import com.example.mobileapp.domain.OnboardingTaskOrder
import com.example.mobileapp.domain.OnboardingTaskQuery
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.domain.canEditChecklist
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.offers.parseOfferDate
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun OnboardingChecklistScreen(
    context: AuthContext,
    loadOnboarding: suspend () -> AuthResult<StaffOnboarding>,
    loadTasks: suspend (Int, OnboardingTaskQuery) -> AuthResult<AccountPage<OnboardingTask>>,
    loadParticipants: (suspend (UUID) -> AuthResult<List<VacancyParticipant>>)?,
    createTask: suspend (NewOnboardingTask) -> AuthResult<OnboardingTask>,
    setCompletion: suspend (OnboardingTask, Boolean) -> AuthResult<OnboardingTask>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onChooseTemplate: ((Int) -> Unit)? = null,
) {
    var refresh by remember { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(OnboardingTaskOrder.Oldest) }
    var saving by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<TaskEditor?>(null) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var notice by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (!saving) refresh++ }
    BackHandler(saving) {}

    val onboardingResult = key(refresh) {
        val result by produceState<AuthResult<StaffOnboarding>?>(null) { value = loadOnboarding() }
        result
    }
    val onboarding = (onboardingResult as? AuthResult.Success)?.value
    val canEdit = onboarding?.summary?.status?.canEditChecklist == true
    val participantsResult = key(onboarding?.summary?.applicationId, refresh) {
        val result by produceState<AuthResult<List<VacancyParticipant>>?>(null) {
            val application = onboarding?.summary?.applicationId
            if (application != null) value = loadParticipants?.invoke(application)
        }
        result
    }
    val participants = (participantsResult as? AuthResult.Success)?.value.orEmpty()

    fun submit(operation: suspend () -> AuthResult<OnboardingTask>) {
        if (saving || !canEdit) return
        saving = true
        failure = null
        notice = null
        scope.launch {
            try {
                when (val result = operation()) {
                    is AuthResult.Success -> {
                        draft = null
                        refresh++
                    }
                    is AuthResult.Failure -> when (result.issue) {
                        AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected -> {
                            draft = null
                            notice = R.string.onboarding_task_unconfirmed
                            refresh++
                        }
                        AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound, AuthIssue.Forbidden -> {
                            draft = null
                            failure = result
                            refresh++
                        }
                        AuthIssue.InvalidStageAssignee -> {
                            draft = draft?.copy(assignee = null)
                            notice = R.string.onboarding_task_assignee_changed
                            refresh++
                        }
                        else -> failure = result
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    val query = OnboardingTaskQuery(appliedSearch, order)
    key(query) {
        DirectoryPage(
            R.string.onboarding_checklist, R.string.onboarding_checklist_empty, { page -> loadTasks(page, query) },
            { if (!saving) onBack() }, onLocalPermission, refreshKey = refresh, backLabel = R.string.appearance_back,
            header = {
                notice?.let { Text(stringResource(it)) }
                AuthFailure(failure, onLocalPermission)
                AuthFailure(onboardingResult as? AuthResult.Failure, onLocalPermission)
                onboarding?.let { Text(stringResource(onboardingStatusLabel(it.summary.status))) }
                if (canEdit && onChooseTemplate != null) {
                    AuthButton(R.string.onboarding_template_choose, !saving) { onChooseTemplate(onboarding.version) }
                }
                if (canEdit && context.role == UserRole.Hr) {
                    AuthFailure(participantsResult as? AuthResult.Failure, onLocalPermission)
                    if (participants.isNotEmpty()) AuthButton(R.string.onboarding_task_add, !saving) { draft = TaskEditor() }
                    else if (loadParticipants == null || participantsResult != null)
                        Text(stringResource(R.string.onboarding_task_assignees_unavailable))
                }
                AuthTextField(search, { search = it.take(128) }, R.string.onboarding_task_search, saving, null)
                StaffPicker(R.string.vacancies_order, order, OnboardingTaskOrder.entries,
                    { if (it == OnboardingTaskOrder.Oldest) R.string.vacancies_oldest else R.string.vacancies_recent },
                    enabled = !saving) { order = it }
                AuthButton(R.string.vacancies_find, !saving && OnboardingTaskQuery(search).valid) {
                    appliedSearch = search.trim()
                    refresh++
                }
                AuthTextAction(R.string.staff_reload, !saving) { refresh++ }
            },
        ) { task ->
            Text(task.title)
            Text(stringResource(if (task.required) R.string.onboarding_task_required else R.string.onboarding_task_optional))
            val assignee = participants.firstOrNull { it.id == task.assigneeMembershipId }
            val assigneeName = assignee?.let { stringResource(it.roleLabel) } ?: task.assigneeMembershipId.toString()
            Text(stringResource(R.string.onboarding_task_assignee_value, assigneeName))
            task.dueDate?.let { Text(stringResource(R.string.onboarding_task_due_value, it.toString())) }
            val completed = task.completedAt != null
            Text(stringResource(if (completed) R.string.onboarding_task_completed else R.string.onboarding_task_open))
            if (canEdit && task.canChangeCompletion(context)) {
                AuthTextAction(if (completed) R.string.onboarding_task_reopen else R.string.onboarding_task_complete, !saving) {
                    submit { setCompletion(task, !completed) }
                }
            }
            HorizontalDivider()
        }
    }
    val editor = draft ?: return
    TaskEditorDialog(editor, participants, saving, canEdit, failure, notice, onLocalPermission,
        onEdit = { draft = it; failure = null }, onDismiss = { if (!saving) draft = null },
        onSave = { task -> submit { createTask(task) } })
}

private data class TaskEditor(
    val title: String = "", val assignee: UUID? = null, val required: Boolean = true, val dueDate: String = "",
)

@Composable
private fun TaskEditorDialog(
    editor: TaskEditor, participants: List<VacancyParticipant>, saving: Boolean, canEdit: Boolean,
    failure: AuthResult.Failure?, notice: Int?, onLocalPermission: () -> Unit,
    onEdit: (TaskEditor) -> Unit, onDismiss: () -> Unit, onSave: (NewOnboardingTask) -> Unit,
) {
    val assignee = participants.firstOrNull { it.id == editor.assignee }
    val date = parseOfferDate(editor.dueDate)
    val task = assignee?.let { NewOnboardingTask(editor.title, it.id, editor.required, date) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onboarding_task_add)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                notice?.let { Text(stringResource(it)) }
                AuthFailure(failure, onLocalPermission)
                AuthTextField(editor.title, { onEdit(editor.copy(title = it.take(250))) }, R.string.onboarding_task_title, saving, null)
                StaffPicker(R.string.onboarding_task_assignee, assignee, listOf(null) + participants,
                    { it?.roleLabel ?: R.string.onboarding_task_assignee_select }, enabled = !saving) {
                    onEdit(editor.copy(assignee = it?.id))
                }
                AuthTextField(editor.dueDate, { onEdit(editor.copy(dueDate = it.take(10))) }, R.string.onboarding_task_due, saving, null)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                        editor.required, enabled = !saving, role = Role.Checkbox,
                        onValueChange = { onEdit(editor.copy(required = it)) },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(editor.required, onCheckedChange = null, enabled = !saving)
                    Text(stringResource(R.string.onboarding_task_required))
                }
            }
        },
        confirmButton = {
            AuthTextAction(R.string.profile_save, canEdit && !saving && task?.valid == true && (editor.dueDate.isBlank() || date != null)) {
                task?.let(onSave)
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !saving, onDismiss) },
    )
}

private val VacancyParticipant.roleLabel: Int
    get() = if (role == UserRole.Hr) R.string.comment_recruiter else R.string.comment_manager
