package com.example.mobileapp.feature.vacancies

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Department
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.domain.VacancyDraftFields
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.account.DepartmentSelector
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun StaffVacancyForm(
    staff: StaffVacancyScope,
    id: UUID?,
    load: suspend (UUID) -> AuthResult<StaffVacancyDetails>,
    loadDepartments: suspend (Int) -> AuthResult<AccountPage<Department>>,
    save: suspend (Int?, StaffVacancyDraft) -> AuthResult<StaffVacancyDetails>,
    onSaved: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var revision by remember { mutableIntStateOf(0) }
    val response by produceState<AuthResult<StaffVacancyDetails>?>(null, id, revision) {
        value = null
        if (id != null) value = load(id)
    }
    val details = (response as? AuthResult.Success)?.value
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var failure by remember(revision) { mutableStateOf<AuthResult.Failure?>(null) }
    val initial = remember(details, staff) { details?.toFormInput() ?: VacancyFormInput(departmentId = staff.departmentId) }
    var form by remember(initial, revision) { mutableStateOf(initial) }
    var departmentName by remember(revision) { mutableStateOf<String?>(null) }

    val stale = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound)
    val mayEdit = id == null || details?.canRevise(staff) == true
    val payload = form.payload()
    BackHandler(working) {}
    AuthPage(if (id == null) R.string.staff_create else R.string.staff_edit, working || (id != null && response == null)) {
        StaffVacancyFailure(failure ?: (response as? AuthResult.Failure), onLocalPermission)
        if (id != null && (response is AuthResult.Failure || stale)) {
            AuthTextAction(R.string.staff_reload, !working) { revision++ }
        }
        if (details != null && !mayEdit) Text(stringResource(R.string.staff_invalid_transition))
        if (mayEdit) {
            if (details?.summary?.status == VacancyStatus.Approved) Text(stringResource(R.string.staff_edit_approved))
            VacancyContentFields(form, { form = it }, working)
            AuthTextField(form.manager, { form = form.copy(manager = it) }, R.string.staff_manager_id, working, null)
            Text(stringResource(R.string.staff_manager_help))
            if (id == null) {
                val label = departmentName ?: stringResource(
                    if (form.departmentId != null) R.string.membership_existing_department else R.string.staff_default_department,
                )
                DepartmentSelector(label, !working, loadDepartments, onLocalPermission, noDepartment = R.string.staff_default_department) {
                    form = form.copy(departmentId = it?.id ?: staff.departmentId)
                    departmentName = it?.name
                }
            }
            if (payload == null) Text(stringResource(R.string.staff_form_help))
            AuthButton(R.string.profile_save, !working && !stale && payload != null && (id == null || form != initial)) {
                val draft = payload ?: return@AuthButton
                if (working) return@AuthButton
                working = true
                failure = null
                scope.launch {
                    try {
                        when (val result = save(details?.summary?.version, draft)) {
                            is AuthResult.Success -> onSaved(result.value.summary.vacancy.id)
                            is AuthResult.Failure -> failure = result
                        }
                    } finally {
                        working = false
                    }
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

@Composable
internal fun VacancyContentFields(form: VacancyFormInput, edit: (VacancyFormInput) -> Unit, working: Boolean) {
    AuthTextField(form.title, { edit(form.copy(title = it)) }, R.string.staff_title, working, null)
    AuthTextField(form.location, { edit(form.copy(location = it)) }, R.string.vacancies_location, working, null)
    StaffPicker<EmploymentType>(R.string.vacancies_employment, form.employmentType, EmploymentType.entries, ::employmentLabel, !working) {
        edit(form.copy(employmentType = it))
    }
    VacancyParagraph(form.description, { edit(form.copy(description = it)) }, R.string.staff_description, working)
    Text(stringResource(R.string.staff_one_per_line))
    VacancyParagraph(form.requirements, { edit(form.copy(requirements = it)) }, R.string.vacancies_requirements, working)
    VacancyParagraph(form.responsibilities, { edit(form.copy(responsibilities = it)) }, R.string.vacancies_responsibilities, working)
    VacancyParagraph(form.criteria, { edit(form.copy(criteria = it)) }, R.string.vacancies_criteria, working)
    AuthTextField(form.minSalary, { edit(form.copy(minSalary = it)) }, R.string.staff_salary_min, working, null, KeyboardType.Number)
    AuthTextField(form.maxSalary, { edit(form.copy(maxSalary = it)) }, R.string.staff_salary_max, working, null, KeyboardType.Number)
    AuthTextField(form.currency, { edit(form.copy(currency = it)) }, R.string.staff_currency, working, null)
    Text(stringResource(R.string.staff_salary_help))
}

@Composable
private fun VacancyParagraph(value: String, onChange: (String) -> Unit, @StringRes label: Int, busy: Boolean) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = !busy, minLines = 2, maxLines = 5,
        label = { Text(stringResource(label)) },
    )
}

internal data class VacancyFormInput(
    val title: String = "",
    val location: String = "",
    val employmentType: EmploymentType = EmploymentType.FullTime,
    val manager: String = "",
    val departmentId: UUID? = null,
    val description: String = "",
    val requirements: String = "",
    val responsibilities: String = "",
    val criteria: String = "",
    val minSalary: String = "",
    val maxSalary: String = "",
    val currency: String = "",
) {
    fun payload(): StaffVacancyDraft? {
        val fields = fields() ?: return null
        val managerId = vacancyFormId(manager) ?: return null
        return StaffVacancyDraft(fields.title, fields.location, fields.employmentType, fields.description,
            fields.requirements, fields.responsibilities, fields.criteria, fields.salaryMinMinor, fields.salaryMaxMinor,
            fields.currency, managerId, departmentId)
    }

    fun fields(): VacancyDraftFields? {
        val cleanTitle = title.trim()
        val cleanLocation = location.trim()
        val minText = minSalary.trim()
        val maxText = maxSalary.trim()
        val min = minText.toLongOrNull()
        val max = maxText.toLongOrNull()
        val code = currency.trim().uppercase(Locale.ROOT).ifEmpty { null }
        val lists = listOf(requirements, responsibilities, criteria).map { text ->
            text.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        }
        if (cleanTitle.length !in 1..200 || cleanLocation.length !in 1..160 || description.length > 12_000 ||
            listOf(title, location, description).any { '\u0000' in it } ||
            lists.any { items -> items.size > 50 || items.any { it.length > 1000 || '\u0000' in it } }
        ) return null
        if ((minText.isNotEmpty() && (min == null || min < 0)) ||
            (maxText.isNotEmpty() && (max == null || max < 0)) ||
            (min != null && max != null && min > max) ||
            ((min != null || max != null) != (code != null)) ||
            (code != null && !currencyCode.matches(code))
        ) return null
        return VacancyDraftFields(cleanTitle, cleanLocation, employmentType, description, lists[0], lists[1], lists[2], min, max, code)
    }
}

internal fun vacancyFormId(value: String): UUID? =
    runCatching { parseUuid(value.trim()) }.getOrNull()?.takeUnless { it == UUID(0, 0) }

internal fun VacancyDraftFields.toFormInput() = VacancyFormInput(
    title = title, location = location, employmentType = employmentType, description = description,
    requirements = requirements.joinToString("\n"), responsibilities = responsibilities.joinToString("\n"),
    criteria = criteria.joinToString("\n"), minSalary = salaryMinMinor?.toString().orEmpty(),
    maxSalary = salaryMaxMinor?.toString().orEmpty(), currency = currency.orEmpty(),
)

private val currencyCode = Regex("[A-Z]{3}")

private fun StaffVacancyDetails.toFormInput() = VacancyFormInput(
    title = summary.vacancy.title,
    location = summary.vacancy.location,
    employmentType = summary.vacancy.employmentType,
    manager = managerMembershipId?.toString().orEmpty(),
    departmentId = summary.departmentId,
    description = content.description,
    requirements = content.requirements.joinToString("\n"),
    responsibilities = content.responsibilities.joinToString("\n"),
    criteria = content.criteria.joinToString("\n"),
    minSalary = summary.vacancy.salaryMinMinor?.toString().orEmpty(),
    maxSalary = summary.vacancy.salaryMaxMinor?.toString().orEmpty(),
    currency = summary.vacancy.currency.orEmpty(),
)
