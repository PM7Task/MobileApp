package com.example.mobileapp.feature.vacancies

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyDetails
import com.example.mobileapp.domain.VacancyOrder
import com.example.mobileapp.domain.VacancyQuery
import com.example.mobileapp.domain.VacancySummary
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.math.BigDecimal
import java.time.Instant
import java.text.NumberFormat
import java.util.Currency
import java.util.UUID

@Composable
internal fun VacancyCatalogScreen(
    state: CatalogState,
    onSearch: (VacancyQuery) -> Unit,
    onPage: (Int) -> Unit,
    onRetry: () -> Unit,
    onVacancy: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val list = rememberLazyListState()
    LaunchedEffect(state.page, state.query) { list.scrollToItem(0) }
    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                state = list,
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        stringResource(R.string.vacancies_title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    AuthTextAction(R.string.appearance_back, onClick = onBack)
                }
                item { VacancyFilters(state.query, onSearch) }
                when (val result = state.result) {
                    null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    is AuthResult.Failure -> item {
                        AuthFailure(result, onLocalPermission)
                        AuthTextAction(R.string.auth_retry, onClick = onRetry)
                    }
                    is AuthResult.Success -> when (val data = result.value) {
                        is VacancyCatalog.Live -> {
                            if (data.page.items.isEmpty()) item { Text(stringResource(R.string.vacancies_empty)) }
                            items(data.page.items, key = { it.id.toString() }) { vacancy ->
                                ListingCard(vacancy.title, vacancy.company, { onVacancy(vacancy.id) }) {
                                    Text(vacancy.location)
                                    Text(stringResource(employmentLabel(vacancy.employmentType)))
                                }
                            }
                            item {
                                DirectoryPagination(data.page, onPage = onPage)
                                AuthTextAction(R.string.vacancies_refresh, onClick = onRetry)
                            }
                        }
                        is VacancyCatalog.Saved -> {
                            item {
                                Text(stringResource(R.string.vacancies_cached, applicationDate(Instant.ofEpochMilli(data.savedAtMillis))),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AuthTextAction(R.string.auth_retry, onClick = onRetry)
                            }
                            items(data.items, key = { it.id.toString() }) {
                                ListingCard(it.title, it.company, { onVacancy(it.id) }) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VacancyFilters(query: VacancyQuery, onSearch: (VacancyQuery) -> Unit) {
    var keyword by rememberSaveable { mutableStateOf(query.search) }
    var location by rememberSaveable { mutableStateOf(query.location) }
    var type by rememberSaveable { mutableStateOf(query.employmentType) }
    var order by rememberSaveable { mutableStateOf(query.order) }
    AuthTextField(keyword, { keyword = it.take(128) }, R.string.vacancies_search, false, null)
    AuthTextField(location, { location = it.take(160) }, R.string.vacancies_location, false, null)
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        VacancyFilter(R.string.vacancies_employment, type?.let(::employmentLabel) ?: R.string.vacancies_all_types) { close ->
            DropdownMenuItem(text = { Text(stringResource(R.string.vacancies_all_types)) }, onClick = { type = null; close() })
            for (option in EmploymentType.entries) {
                DropdownMenuItem(text = { Text(stringResource(employmentLabel(option))) }, onClick = { type = option; close() })
            }
        }
        VacancyFilter(R.string.vacancies_order, sortLabel(order)) { close ->
            for (option in VacancyOrder.entries) {
                DropdownMenuItem(text = { Text(stringResource(sortLabel(option))) }, onClick = { order = option; close() })
            }
        }
    }
    AuthButton(R.string.vacancies_find) { onSearch(VacancyQuery(keyword, location, type, order)) }
}

@Composable
private fun VacancyFilter(@StringRes label: Int, @StringRes current: Int, content: @Composable (() -> Unit) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(end = 8.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
        AuthTextAction(current) { open = true }
        DropdownMenu(open, onDismissRequest = { open = false }) { content { open = false } }
    }
}

@Composable
internal fun ListingCard(title: String, company: String, onClick: () -> Unit, extra: @Composable () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(company)
            extra()
        }
    }
}

@Composable
internal fun VacancyDetailsScreen(
    id: UUID,
    load: suspend (UUID) -> AuthResult<VacancyDetails>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    applicationAction: @Composable (VacancyDetails) -> Unit = {},
) {
    var reload by rememberSaveable { mutableIntStateOf(0) }
    val result by produceState<AuthResult<VacancyDetails>?>(null, id, reload) {
        value = null
        value = load(id)
    }
    val detail = (result as? AuthResult.Success)?.value
    AuthPage(R.string.vacancies_detail, result == null) {
        val error = result as? AuthResult.Failure
        if (error != null) {
            AuthFailure(error, onLocalPermission)
            AuthTextAction(R.string.auth_retry) { reload++ }
        }
        if (detail != null) {
            Text(detail.summary.title, style = MaterialTheme.typography.headlineSmall)
            Text(detail.summary.company)
            Text(detail.summary.location)
            Text(stringResource(employmentLabel(detail.summary.employmentType)))
            VacancySalary(detail.summary)
            applicationAction(detail)
            Text(detail.description)
            VacancyDetailList(R.string.vacancies_requirements, detail.requirements)
            VacancyDetailList(R.string.vacancies_responsibilities, detail.responsibilities)
            VacancyDetailList(R.string.vacancies_criteria, detail.criteria)
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun VacancyDetailList(@StringRes title: Int, items: List<String>) {
    if (items.isEmpty()) return
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    items.forEach { Text(it) }
}

@Composable
internal fun VacancySalary(summary: VacancySummary) =
    VacancySalary(summary.currency, summary.salaryMinMinor, summary.salaryMaxMinor)

@Composable
internal fun VacancySalary(code: String?, minMinor: Long?, maxMinor: Long?) {
    if (code == null) return
    val currency = runCatching { Currency.getInstance(code) }.getOrNull() ?: return
    val scale = currency.defaultFractionDigits
    if (scale < 0) return
    val formatter = NumberFormat.getCurrencyInstance(LocalConfiguration.current.locales[0]).apply { this.currency = currency }
    val min = minMinor?.let { formatter.format(BigDecimal.valueOf(it, scale)) }
    val max = maxMinor?.let { formatter.format(BigDecimal.valueOf(it, scale)) }
    val salary = when {
        min != null && max != null && min != max -> stringResource(R.string.vacancies_salary_range, min, max)
        min != null && max == null -> stringResource(R.string.vacancies_salary_from, min)
        max != null && min == null -> stringResource(R.string.vacancies_salary_to, max)
        else -> min
    }
    salary?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
}

@StringRes
internal fun employmentLabel(type: EmploymentType) = when (type) {
    EmploymentType.FullTime -> R.string.vacancies_full_time
    EmploymentType.PartTime -> R.string.vacancies_part_time
    EmploymentType.Contract -> R.string.vacancies_contract
    EmploymentType.Internship -> R.string.vacancies_internship
    EmploymentType.Temporary -> R.string.vacancies_temporary
}

@StringRes
internal fun sortLabel(order: VacancyOrder) = when (order) {
    VacancyOrder.Recent -> R.string.vacancies_recent
    VacancyOrder.Oldest -> R.string.vacancies_oldest
    VacancyOrder.Title -> R.string.vacancies_title_order
    VacancyOrder.ReverseTitle -> R.string.vacancies_reverse_title
}
