package com.example.mobileapp.feature.vacancies

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Department
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.VacancyTemplate
import com.example.mobileapp.domain.VacancyTemplateDraft
import com.example.mobileapp.domain.VacancyTemplateOrder
import com.example.mobileapp.domain.VacancyTemplateRef
import com.example.mobileapp.domain.VacancyTemplateSummary
import com.example.mobileapp.feature.account.DepartmentSelector
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun VacancyTemplateCatalog(
    load: suspend (Int, String, VacancyTemplateOrder) -> AuthResult<AccountPage<VacancyTemplateSummary>>,
    onOpen: (UUID) -> Unit,
    onCreate: (() -> Unit)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(VacancyTemplateOrder.Recent) }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var appliedOrder by rememberSaveable { mutableStateOf(VacancyTemplateOrder.Recent) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    val records by produceState<AuthResult<AccountPage<VacancyTemplateSummary>>?>(null, page, appliedSearch, appliedOrder, refresh) {
        value = null
        value = load(page, appliedSearch, appliedOrder)
    }
    AuthPage(R.string.templates_title, records == null) {
        onCreate?.let { AuthButton(R.string.templates_create, onClick = it) }
        AuthTextField(search, { search = it.take(128) }, R.string.templates_search, false, null)
        StaffPicker(R.string.vacancies_order, order, VacancyTemplateOrder.entries, { sort ->
            when (sort) {
                VacancyTemplateOrder.Recent -> R.string.vacancies_recent
                VacancyTemplateOrder.Oldest -> R.string.vacancies_oldest
                VacancyTemplateOrder.Name -> R.string.vacancies_title_order
                VacancyTemplateOrder.NameDescending -> R.string.vacancies_reverse_title
            }
        }) { order = it }
        AuthButton(R.string.vacancies_find, '\u0000' !in search) {
            appliedSearch = search.trim()
            appliedOrder = order
            page = 1
            refresh++
        }
        when (val result = records) {
            is AuthResult.Success -> {
                if (result.value.items.isEmpty()) Text(stringResource(R.string.templates_empty))
                result.value.items.forEach {
                    HorizontalDivider()
                    Text(it.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.templates_version, it.ref.version))
                    AuthTextAction(R.string.templates_open) { onOpen(it.ref.id) }
                }
                DirectoryPagination(result.value) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(result, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun VacancyTemplateDetail(
    load: suspend (Int?) -> AuthResult<VacancyTemplate>,
    archive: (suspend (VacancyTemplateRef) -> AuthResult<Unit>)?,
    onEdit: (() -> Unit)?,
    onUse: ((VacancyTemplateRef) -> Unit)?,
    onArchived: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var version by rememberSaveable { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var error by remember(refresh) { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val result by produceState<AuthResult<VacancyTemplate>?>(null, version, refresh) {
        value = null
        value = load(version)
    }
    val item = (result as? AuthResult.Success)?.value
    val stale = error?.issue == AuthIssue.Conflict || error?.issue == AuthIssue.NotFound
    BackHandler(working) {}
    AuthPage(R.string.templates_detail, working || result == null) {
        TemplateFailure(error ?: result as? AuthResult.Failure, onLocalPermission)
        if (item != null) {
            val fields = item.draft.fields
            Text(item.draft.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.templates_version, item.ref.version))
            Text(fields.title)
            Text(fields.location)
            Text(stringResource(employmentLabel(fields.employmentType)))
            VacancySalary(fields.currency, fields.salaryMinMinor, fields.salaryMaxMinor)
            Text(fields.description)
            VacancyDetailList(R.string.vacancies_requirements, fields.requirements)
            VacancyDetailList(R.string.vacancies_responsibilities, fields.responsibilities)
            VacancyDetailList(R.string.vacancies_criteria, fields.criteria)
            if (!working && !stale) {
                if (onUse != null) AuthButton(R.string.templates_use) { onUse(item.ref) }
                if (version == null) {
                    onEdit?.let { AuthTextAction(R.string.templates_edit, onClick = it) }
                    if (archive != null) AuthTextAction(R.string.templates_archive) { confirm = true }
                }
                if (item.ref.version > 1) AuthTextAction(R.string.templates_previous) { version = item.ref.version - 1 }
            }
        }
        if (version != null || stale || result is AuthResult.Failure) {
            AuthTextAction(R.string.templates_latest, !working) { version = null; refresh++ }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
    if (confirm && item != null && archive != null) {
        AlertDialog(
            onDismissRequest = { if (!working) confirm = false },
            title = { Text(stringResource(R.string.templates_archive)) },
            text = { Text(stringResource(R.string.templates_archive_confirm, item.draft.name)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirm = false } },
            confirmButton = { AuthTextAction(R.string.staff_confirm, !working) {
                if (working) return@AuthTextAction
                working = true
                coroutine.launch {
                    try {
                        when (val response = archive(item.ref)) {
                            is AuthResult.Success -> onArchived()
                            is AuthResult.Failure -> error = response
                        }
                    } finally {
                        working = false
                        confirm = false
                    }
                }
            } },
        )
    }
}

@Composable
internal fun VacancyTemplateEditor(
    original: VacancyTemplate?,
    save: suspend (VacancyTemplateDraft) -> AuthResult<VacancyTemplate>,
    onSaved: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var name by remember { mutableStateOf(original?.draft?.name.orEmpty()) }
    var form by remember { mutableStateOf(original?.draft?.fields?.toFormInput() ?: VacancyFormInput()) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val cleanName = name.trim()
    val draft = form.fields()?.takeIf { cleanName.length in 1..160 && '\u0000' !in cleanName }
        ?.let { VacancyTemplateDraft(cleanName, it) }
    BackHandler(working) {}
    AuthPage(if (original == null) R.string.templates_create else R.string.templates_edit, working) {
        TemplateFailure(failure, onLocalPermission)
        AuthTextField(name, { name = it.take(160) }, R.string.templates_name, working, null)
        VacancyContentFields(form, { form = it }, working)
        if (draft == null) Text(stringResource(R.string.templates_form_hint))
        AuthButton(R.string.profile_save, !working && draft != null && draft != original?.draft &&
            failure?.issue !in setOf(AuthIssue.Conflict, AuthIssue.NotFound)) {
            if (working || draft == null) return@AuthButton
            working = true
            coroutine.launch {
                try {
                    when (val response = save(draft)) {
                        is AuthResult.Success -> onSaved(response.value.ref.id)
                        is AuthResult.Failure -> failure = response
                    }
                } finally {
                    working = false
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

@Composable
internal fun VacancyFromTemplateForm(
    template: VacancyTemplate,
    defaultDepartment: UUID?,
    loadDepartments: suspend (Int) -> AuthResult<AccountPage<Department>>,
    save: suspend (UUID, UUID?) -> AuthResult<StaffVacancyDetails>,
    onSaved: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var manager by rememberSaveable { mutableStateOf("") }
    var departmentId by remember { mutableStateOf(defaultDepartment) }
    var departmentName by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val managerId = vacancyFormId(manager)
    BackHandler(working) {}
    AuthPage(R.string.templates_use, working) {
        TemplateFailure(failure, onLocalPermission)
        Text(template.draft.name)
        Text(stringResource(R.string.templates_version, template.ref.version))
        AuthTextField(manager, { manager = it.take(40) }, R.string.staff_manager_id, working, null)
        Text(stringResource(R.string.staff_manager_help))
        val departmentLabel = departmentName ?: stringResource(
            if (departmentId != null) R.string.membership_existing_department else R.string.staff_default_department,
        )
        DepartmentSelector(departmentLabel, !working, loadDepartments, onLocalPermission, noDepartment = R.string.staff_default_department) {
            departmentId = it?.id ?: defaultDepartment
            departmentName = it?.name
        }
        AuthButton(R.string.staff_create, !working && managerId != null && failure?.issue != AuthIssue.NotFound) {
            if (working || managerId == null) return@AuthButton
            working = true
            coroutine.launch {
                try {
                    when (val response = save(managerId, departmentId)) {
                        is AuthResult.Success -> onSaved(response.value.summary.vacancy.id)
                        is AuthResult.Failure -> failure = response
                    }
                } finally {
                    working = false
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

@Composable
private fun TemplateFailure(failure: AuthResult.Failure?, onLocalPermission: () -> Unit) {
    if (failure?.issue == AuthIssue.Conflict) {
        Text(stringResource(R.string.templates_conflict), color = MaterialTheme.colorScheme.error)
    } else AuthFailure(failure, onLocalPermission)
}
