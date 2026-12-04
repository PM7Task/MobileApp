package com.example.mobileapp.feature.vacancies

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PublicationChanges
import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.domain.StaffVacancyDetails
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyPublication
import com.example.mobileapp.domain.VacancyStatus
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
internal fun VacancyPublicationScreen(
    id: UUID,
    staff: StaffVacancyScope,
    model: StaffVacanciesViewModel,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by rememberSaveable { mutableIntStateOf(0) }
    val vacancy by produceState<AuthResult<StaffVacancyDetails>?>(null, staff, id, refresh) {
        value = null
        value = model.detail(staff, id)
    }
    val detail = (vacancy as? AuthResult.Success)?.value
    val records by produceState<AuthResult<AccountPage<VacancyPublication>>?>(null, detail, page, refresh) {
        value = null
        if (detail != null) value = model.publications(staff, id, page)
    }
    var editor by remember { mutableStateOf<PublicationEditor?>(null) }
    fun reload() {
        editor = null
        refresh++
    }

    val draft = editor
    if (draft != null) {
        PublicationForm(
            draft.record,
            save = { source, url, cost ->
                val record = draft.record
                if (record == null) model.registerPublication(staff, id, source, url, cost)
                else model.revisePublication(staff, id, record, PublicationChanges(
                    url = url.takeIf { it != record.url },
                    cost = if (cost == record.cost) null else cost ?: PublicationCost(null, null),
                ))
            },
            end = { record -> model.revisePublication(staff, id, record, PublicationChanges(end = true)) },
            onSaved = {
                if (draft.record == null) page = 1
                reload()
            },
            onReload = ::reload,
            onBack = { editor = null },
            onLocalPermission = onLocalPermission,
        )
        return
    }

    val loading = vacancy == null || (detail != null && records == null)
    AuthPage(R.string.publication_title, loading) {
        AuthFailure((vacancy as? AuthResult.Failure) ?: (records as? AuthResult.Failure), onLocalPermission)
        if (detail != null) Text(detail.summary.vacancy.title, style = MaterialTheme.typography.headlineSmall)
        val loaded = (records as? AuthResult.Success)?.value
        if (loaded != null && detail != null) {
            val canWrite = staff.role == UserRole.Hr && detail.summary.status != VacancyStatus.Archived
            if (canWrite && detail.summary.status == VacancyStatus.Published) {
                AuthButton(R.string.publication_register) { editor = PublicationEditor(null) }
            }
            if (loaded.items.isEmpty()) Text(stringResource(R.string.publication_empty))
            for (record in loaded.items) {
                PublicationRow(record)
                if (canWrite && record.endedAt == null) {
                    AuthTextAction(R.string.publication_edit) { editor = PublicationEditor(record) }
                }
                HorizontalDivider()
            }
            DirectoryPagination(loaded) { page = it }
        }
        AuthTextAction(R.string.staff_reload, !loading, ::reload)
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

private data class PublicationEditor(val record: VacancyPublication?)

@Composable
private fun PublicationRow(record: VacancyPublication) {
    val locales = LocalConfiguration.current.locales
    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
        .withLocale(locales[0]).withZone(ZoneId.systemDefault())
    Text(record.source, style = MaterialTheme.typography.titleMedium)
    SelectionContainer { Text(record.url) }
    record.cost?.let {
        Text(stringResource(R.string.publication_cost_value, it.amountMinor.toString(), it.currency.orEmpty()))
    }
    Text(stringResource(R.string.publication_since, formatter.format(record.publishedAt)))
    val ended = record.endedAt
    Text(if (ended == null) stringResource(R.string.publication_active)
        else stringResource(R.string.publication_ended, formatter.format(ended)))
}

@Composable
private fun PublicationForm(
    record: VacancyPublication?,
    save: suspend (String, String, PublicationCost?) -> AuthResult<VacancyPublication>,
    end: suspend (VacancyPublication) -> AuthResult<VacancyPublication>,
    onSaved: () -> Unit,
    onReload: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val coroutine = rememberCoroutineScope()
    var source by rememberSaveable { mutableStateOf(record?.source.orEmpty()) }
    var url by rememberSaveable { mutableStateOf(record?.url.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(record?.cost?.amountMinor?.toString().orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(record?.cost?.currency.orEmpty()) }
    var confirmEnd by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val blocked = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.InvalidVacancyTransition)
    val input = PublicationInput(source.trim(), url.trim(), amount.trim(), currency.trim().uppercase(Locale.ROOT))
    val changed = record == null || input.url != record.url || input.cost != record.cost

    fun submit(action: suspend () -> AuthResult<VacancyPublication>) {
        if (working) return
        working = true
        failure = null
        coroutine.launch {
            try {
                when (val result = action()) {
                    is AuthResult.Success -> onSaved()
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                working = false
                confirmEnd = false
            }
        }
    }

    BackHandler { if (!working) onBack() }
    AuthPage(if (record == null) R.string.publication_register else R.string.publication_edit, working) {
        if (failure?.issue == AuthIssue.Conflict) {
            Text(stringResource(R.string.publication_conflict), color = MaterialTheme.colorScheme.error)
        } else AuthFailure(failure, onLocalPermission)
        if (blocked) AuthTextAction(R.string.staff_reload, !working, onReload)
        if (record == null) {
            AuthTextField(source, { source = it }, R.string.publication_source, working, null)
            if (!input.sourceValid) Text(stringResource(R.string.publication_source_hint))
        } else Text(record.source, style = MaterialTheme.typography.titleMedium)
        AuthTextField(url, { url = it }, R.string.publication_url, working, null, KeyboardType.Uri)
        if (url.isNotBlank() && !input.urlValid) Text(stringResource(R.string.publication_invalid_url))
        AuthTextField(amount, { amount = it }, R.string.publication_amount, working, null, KeyboardType.Number)
        AuthTextField(currency, { currency = it }, R.string.staff_currency, working, null)
        if (!input.costValid) Text(stringResource(R.string.publication_cost_hint))
        AuthButton(R.string.profile_save, !working && !blocked && changed && input.valid) {
            submit { save(input.source, input.url, input.cost) }
        }
        if (record != null) AuthTextAction(R.string.publication_end, !working && !blocked) { confirmEnd = true }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
    if (confirmEnd && record != null) {
        AlertDialog(
            onDismissRequest = { if (!working) confirmEnd = false },
            title = { Text(stringResource(R.string.publication_end)) },
            text = { Text(stringResource(R.string.publication_end_confirm, record.source)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { confirmEnd = false } },
            confirmButton = { AuthTextAction(R.string.staff_confirm, !working) { submit { end(record) } } },
        )
    }
}

internal data class PublicationInput(val source: String, val url: String, val amount: String, val currency: String) {
    val sourceValid = source.length in 1..64 && PublicationSource.matches(source)
    private val authority = url.substringAfter("://", "").takeWhile { it !in "/?#" }
    private val link = url.toHttpUrlOrNull()
    val urlValid = authority.isNotEmpty() && '@' !in authority && url.length in 1..2048 && url.none { it.isISOControl() || it.isWhitespace() || it == '\\' } &&
        link != null && link.username.isEmpty() && link.password.isEmpty()
    private val minor = amount.toLongOrNull()
    val cost = minor?.let { PublicationCost(it, currency) }
    val costValid = (amount.isEmpty() && currency.isEmpty()) ||
        (minor != null && minor >= 0 && CurrencyCode.matches(currency))
    val valid = sourceValid && urlValid && costValid
}

private val PublicationSource = Regex("[a-z0-9]+(?:-[a-z0-9]+)*")
private val CurrencyCode = Regex("[A-Z]{3}")
