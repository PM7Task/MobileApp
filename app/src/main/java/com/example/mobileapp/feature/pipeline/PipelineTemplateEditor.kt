package com.example.mobileapp.feature.pipeline

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PipelineTransition
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.pipelineAssigneeRoles
import com.example.mobileapp.feature.applications.stageLabel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID
import kotlinx.coroutines.launch

private data class StageInput(val stage: PipelineStage, val sla: String = stage.slaHours?.toString().orEmpty()) {
    val slaValid: Boolean get() = sla.isEmpty() || sla.toIntOrNull()?.let { it in 1..8760 } == true
}

@Composable
internal fun PipelineTemplateEditor(
    original: PipelineTemplate?,
    save: suspend (PipelineDraft) -> AuthResult<PipelineTemplate>,
    onSaved: (UUID) -> Unit,
    onReload: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val initialName = stringResource(R.string.applications_new)
    var name by remember(original) { mutableStateOf(original?.name.orEmpty()) }
    var stages by remember(original) {
        mutableStateOf(original?.stages?.map { StageInput(it) } ?:
            listOf(StageInput(PipelineStage(UUID.randomUUID(), initialName, ApplicationStage.New, null, null))))
    }
    var transitions by remember(original) { mutableStateOf(original?.transitions.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val draft = PipelineDraft(name, stages.map { it.stage.copy(slaHours = it.sla.toIntOrNull()) }, transitions)
    val valid = stages.all(StageInput::slaValid) && draft.isValid()
    val stale = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.NotFound)
    val uncertain = failure?.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    val enabled = !saving && !stale && !uncertain

    BackHandler(saving) {}
    AuthPage(if (original == null) R.string.pipeline_edit_create else R.string.pipeline_edit_title, saving) {
        AuthFailure(failure, onLocalPermission)
        if (stale || uncertain) {
            Text(stringResource(if (original == null) R.string.pipeline_edit_check_catalog else R.string.pipeline_edit_reload_notice))
            onReload?.let { AuthTextAction(R.string.templates_latest, onClick = it) }
        }
        PipelineField(name, R.string.pipeline_edit_name, enabled) { name = it.take(160) }
        original?.let { Text(stringResource(R.string.templates_version, it.version)) }

        stages.forEachIndexed { index, input ->
            key(input.stage.id) {
                HorizontalDivider()
                PipelineStageEditor(input, index, stages.lastIndex, enabled,
                    onChange = { updated ->
                        stages = stages.map { if (it.stage.id == input.stage.id) updated else it }
                    },
                    move = { direction ->
                        stages = stages.toMutableList().apply {
                            val neighbor = this[index + direction]
                            this[index + direction] = this[index]
                            this[index] = neighbor
                        }
                    },
                    remove = {
                        val id = input.stage.id
                        stages = stages.filterNot { it.stage.id == id }
                        transitions = transitions.filterNot { it.fromStageId == id || it.toStageId == id }
                    },
                )
            }
        }
        AuthTextAction(R.string.pipeline_edit_add_stage, enabled && stages.size < 50) {
            stages = stages + StageInput(PipelineStage(UUID.randomUUID(), "", ApplicationStage.Screening, null, null))
        }
        PipelineTransitionEditor(stages.map(StageInput::stage), transitions, enabled) { transitions = it }
        if (name.isNotBlank() && !valid) {
            Text(stringResource(R.string.pipeline_edit_invalid), color = MaterialTheme.colorScheme.error)
        }
        AuthButton(R.string.pipeline_edit_save, enabled && valid) {
            if (saving) return@AuthButton
            saving = true
            failure = null
            coroutine.launch {
                try {
                    when (val outcome = save(draft)) {
                        is AuthResult.Success -> onSaved(outcome.value.id)
                        is AuthResult.Failure -> failure = outcome
                    }
                } finally {
                    saving = false
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }
}

@Composable
private fun PipelineStageEditor(
    input: StageInput,
    index: Int,
    lastIndex: Int,
    enabled: Boolean,
    onChange: (StageInput) -> Unit,
    move: (Int) -> Unit,
    remove: () -> Unit,
) {
    PipelineField(input.stage.name, R.string.pipeline_edit_stage_name, enabled) {
        onChange(input.copy(stage = input.stage.copy(name = it.take(160))))
    }
    if (index == 0) Text(stringResource(R.string.applications_new))
    else StaffPicker(
        R.string.pipeline_edit_canonical, input.stage.canonicalStage, ApplicationStage.entries.drop(1), ::stageLabel, enabled,
    ) { onChange(input.copy(stage = input.stage.copy(canonicalStage = it))) }
    OutlinedTextField(
        value = input.sla,
        onValueChange = { next -> if (next.length <= 4 && next.all { it in '0'..'9' }) onChange(input.copy(sla = next)) },
        label = { Text(stringResource(R.string.pipeline_edit_sla)) },
        singleLine = true,
        isError = !input.slaValid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    StaffPicker(
        R.string.pipeline_edit_assignee, input.stage.assigneeRole, listOf<UserRole?>(null) + pipelineAssigneeRoles,
        ::pipelineRoleLabel, enabled,
    ) { onChange(input.copy(stage = input.stage.copy(assigneeRole = it))) }
    if (index > 0) {
        if (index > 1) AuthTextAction(R.string.pipeline_edit_move_up, enabled) { move(-1) }
        if (index < lastIndex) AuthTextAction(R.string.pipeline_edit_move_down, enabled) { move(1) }
        AuthTextAction(R.string.pipeline_edit_remove_stage, enabled, remove)
    }
}

@Composable
private fun PipelineTransitionEditor(
    stages: List<PipelineStage>,
    transitions: List<PipelineTransition>,
    enabled: Boolean,
    onChange: (List<PipelineTransition>) -> Unit,
) {
    if (stages.size < 2) return
    HorizontalDivider()
    Text(stringResource(R.string.pipeline_edit_transitions), style = MaterialTheme.typography.titleMedium)
    val byId = stages.associateBy(PipelineStage::id)
    var fromId by remember { mutableStateOf<UUID?>(null) }
    val from = fromId?.let(byId::get)?.takeIf { it.allowsOutgoing }
    for (edge in transitions) {
        val source = byId[edge.fromStageId] ?: continue
        val target = byId[edge.toStageId] ?: continue
        Text(stringResource(R.string.pipeline_edit_edge, displayName(source), displayName(target)))
        AuthTextAction(R.string.pipeline_edit_remove_edge, enabled) { onChange(transitions - edge) }
    }
    StageMenu(R.string.pipeline_edit_from, from, stages.filter { it.allowsOutgoing }, enabled) { fromId = it.id }
    if (from != null) {
        val targets = stages.drop(1).filter { it.id != from.id && PipelineTransition(from.id, it.id) !in transitions }
        StageMenu(R.string.pipeline_edit_to, null, targets, enabled && transitions.size < 300) {
            onChange(transitions + PipelineTransition(from.id, it.id))
        }
    }
}

@Composable
private fun StageMenu(label: Int, selected: PipelineStage?, stages: List<PipelineStage>, enabled: Boolean, select: (PipelineStage) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton({ expanded = true }, enabled = enabled && stages.isNotEmpty()) {
            Text(if (selected == null) stringResource(label) else stringResource(R.string.pipeline_edit_selected_stage, displayName(selected)))
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            stages.forEach { stage ->
                DropdownMenuItem(text = { Text(displayName(stage)) }, onClick = { expanded = false; select(stage) })
            }
        }
    }
}

@Composable
private fun displayName(stage: PipelineStage) = stage.name.ifBlank { stringResource(stageLabel(stage.canonicalStage)) }

@Composable
private fun PipelineField(value: String, label: Int, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(stringResource(label)) }, singleLine = true)
}

internal fun pipelineRoleLabel(role: UserRole?) = when (role) {
    UserRole.Hr -> R.string.pipeline_assignee_hr
    UserRole.HiringManager -> R.string.pipeline_assignee_manager
    UserRole.Interviewer -> R.string.pipeline_assignee_interviewer
    else -> R.string.pipeline_edit_unassigned
}
