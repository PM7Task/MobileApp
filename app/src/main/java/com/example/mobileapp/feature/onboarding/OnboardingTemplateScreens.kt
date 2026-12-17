package com.example.mobileapp.feature.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OnboardingTemplate
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTemplateItem
import com.example.mobileapp.domain.OnboardingTemplateOrder
import com.example.mobileapp.domain.OnboardingTemplateOwner
import com.example.mobileapp.domain.OnboardingTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.feature.account.VersionedTemplateCatalog
import com.example.mobileapp.feature.account.VersionedTemplateScreen
import com.example.mobileapp.feature.account.VersionedTemplateViewModel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun OnboardingTemplateCatalog(
    load: suspend (Int, String, OnboardingTemplateOrder) -> AuthResult<AccountPage<OnboardingTemplateSummary>>,
    onOpen: (UUID) -> Unit, onCreate: (() -> Unit)?, onBack: () -> Unit, onLocalPermission: () -> Unit,
) = VersionedTemplateCatalog(
    R.string.onboarding_templates, OnboardingTemplateOrder.entries,
    { if (it == OnboardingTemplateOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest },
    OnboardingTemplateSummary::name, OnboardingTemplateSummary::ref, load, onOpen, onCreate, onBack, onLocalPermission,
)

@Composable
internal fun OnboardingTemplateScreen(
    load: (suspend (Int?) -> AuthResult<OnboardingTemplate>)?,
    save: (suspend (VersionedTemplateRef?, OnboardingTemplateDraft) -> AuthResult<OnboardingTemplate>)?,
    archive: (suspend (VersionedTemplateRef) -> AuthResult<Unit>)?,
    onCreated: (UUID) -> Unit, onBack: () -> Unit, onLocalPermission: () -> Unit,
    apply: (suspend (VersionedTemplateRef) -> AuthResult<Unit>)? = null,
    onApplied: () -> Unit = {},
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[OnboardingTemplateViewModel::class.java] }
    var applying by remember { mutableStateOf<OnboardingTemplate?>(null) }
    VersionedTemplateScreen(
        model, load, save, archive, onCreated, onBack, onLocalPermission,
        R.string.onboarding_template_detail, R.string.profile_save,
        R.string.offer_template_conflict, R.string.offer_template_check_catalog,
        OnboardingTemplateDraft::name, OnboardingTemplateDraft::valid,
        renderDetails = { template ->
            Text(template.draft.name)
            Text(stringResource(R.string.templates_version, template.ref.version))
            template.draft.tasks.forEach { item ->
                Text(item.title)
                Text(stringResource(item.owner.label))
                Text(stringResource(if (item.required) R.string.onboarding_task_required else R.string.onboarding_task_optional))
                item.offset?.let { Text(stringResource(R.string.onboarding_template_offset_value, it)) }
                HorizontalDivider()
            }
            if (apply != null) AuthButton(R.string.onboarding_template_apply, !model.busy) { applying = template }
        },
        renderEditor = { draft, enabled, edit -> TemplateEditor(draft, enabled, edit) },
    )
    val selected = applying
    if (selected != null && apply != null) ApplyTemplateDialog(selected, apply, onApplied, onLocalPermission) { applying = null }
}

@Composable
private fun TemplateEditor(draft: OnboardingTemplateDraft, enabled: Boolean, edit: (OnboardingTemplateDraft) -> Unit) {
    AuthTextField(draft.name, { edit(draft.copy(name = it.take(160))) }, R.string.onboarding_template_name, !enabled, null)
    draft.tasks.forEachIndexed { index, task ->
        fun update(value: OnboardingTemplateItem) =
            edit(draft.copy(tasks = draft.tasks.toMutableList().apply { set(index, value) }))
        HorizontalDivider()
        AuthTextField(task.title, { update(task.copy(title = it.take(250))) }, R.string.onboarding_task_title, !enabled, null)
        StaffPicker(R.string.onboarding_task_assignee, task.owner, OnboardingTemplateOwner.entries,
            { it.label }, enabled) { update(task.copy(owner = it)) }
        AuthTextField(task.dueDays, { update(task.copy(dueDays = it.take(4))) }, R.string.onboarding_template_offset, !enabled, null)
        if (task.dueDays.isNotBlank() && task.offset?.let { it in -365..365 } != true) {
            Text(stringResource(R.string.onboarding_template_offset_range))
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                task.required, enabled = enabled, role = Role.Checkbox,
                onValueChange = { update(task.copy(required = it)) },
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(task.required, onCheckedChange = null, enabled = enabled)
            Text(stringResource(R.string.onboarding_task_required))
        }
        if (draft.tasks.size > 1) AuthTextAction(R.string.onboarding_template_remove_task, enabled) {
            edit(draft.copy(tasks = draft.tasks.toMutableList().apply { removeAt(index) }))
        }
    }
    AuthTextAction(R.string.onboarding_task_add, enabled && draft.tasks.size < 50) {
        edit(draft.copy(tasks = draft.tasks + OnboardingTemplateItem()))
    }
}

@Composable
private fun ApplyTemplateDialog(
    template: OnboardingTemplate,
    apply: suspend (VersionedTemplateRef) -> AuthResult<Unit>,
    onApplied: () -> Unit, onLocalPermission: () -> Unit, onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy && failure == null) onCancel() },
        title = { Text(stringResource(R.string.onboarding_template_apply)) },
        text = {
            Column {
                Text(stringResource(R.string.onboarding_template_confirm, template.draft.name, template.ref.version))
                when (failure?.issue) {
                    AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected ->
                        Text(stringResource(R.string.onboarding_task_unconfirmed))
                    AuthIssue.Conflict -> Text(stringResource(R.string.onboarding_template_onboarding_conflict))
                    else -> AuthFailure(failure, onLocalPermission)
                }
            }
        },
        dismissButton = { if (failure == null) AuthTextAction(R.string.auth_cancel, !busy, onCancel) },
        confirmButton = {
            if (failure != null) AuthTextAction(R.string.onboarding_checklist, onClick = onApplied)
            else AuthTextAction(R.string.onboarding_template_apply, !busy) {
                if (!busy) {
                    busy = true
                    scope.launch {
                        try {
                            when (val result = apply(template.ref)) {
                                is AuthResult.Success -> onApplied()
                                is AuthResult.Failure -> failure = result
                            }
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        },
    )
}

private val OnboardingTemplateOwner.label: Int
    get() = if (this == OnboardingTemplateOwner.Hr) R.string.comment_recruiter else R.string.comment_manager

internal class OnboardingTemplateViewModel : VersionedTemplateViewModel<OnboardingTemplate, OnboardingTemplateDraft>(
    { OnboardingTemplateDraft() }, OnboardingTemplateDraft::valid,
)
