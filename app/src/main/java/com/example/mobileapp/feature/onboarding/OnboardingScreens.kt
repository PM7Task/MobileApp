package com.example.mobileapp.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.OnboardingContact
import com.example.mobileapp.domain.OnboardingDetailsChanges
import com.example.mobileapp.domain.MAX_ONBOARDING_CONTACTS
import com.example.mobileapp.domain.canEditChecklist
import com.example.mobileapp.domain.validOnboardingNoShowReason
import com.example.mobileapp.domain.MAX_ONBOARDING_NO_SHOW_REASON
import com.example.mobileapp.feature.applications.applicationDate
import java.time.LocalDate
import java.time.ZoneOffset
import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingOrder
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import com.example.mobileapp.feature.offers.parseOfferDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun <T> OnboardingListScreen(
    load: suspend (Int, OnboardingQuery) -> AuthResult<AccountPage<T>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    row: @Composable (T) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var submittedSearch by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<OnboardingStatus?>(null) }
    var order by rememberSaveable { mutableStateOf(OnboardingOrder.Earliest) }
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val query = OnboardingQuery(submittedSearch, status, order)
    key(query) {
        DirectoryPage(
            R.string.onboarding_title, R.string.onboarding_empty, { page -> load(page, query) },
            onBack, onLocalPermission, refreshKey = revision, backLabel = R.string.appearance_back,
            header = {
                AuthTextField(search, { search = it.take(128) }, R.string.onboarding_search, false, null)
                AuthButton(R.string.vacancies_find, OnboardingQuery(search).valid) {
                    submittedSearch = search.trim()
                    revision++
                }
                StaffPicker(R.string.onboarding_status, status, listOf(null) + OnboardingStatus.entries,
                    { it?.let(::onboardingStatusLabel) ?: R.string.onboarding_all_status }) { status = it }
                StaffPicker(R.string.vacancies_order, order, OnboardingOrder.entries,
                    { if (it == OnboardingOrder.Earliest) R.string.onboarding_earliest else R.string.onboarding_latest }) { order = it }
            },
            row = row,
        )
    }
}

@Composable
internal fun OnboardingCard(item: Onboarding, label: Int, onOpen: (() -> Unit)?, showContacts: Boolean = false,
    onDocuments: (() -> Unit)? = null,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OnboardingSummary(item)
            if (showContacts) OnboardingContacts(item.contacts)
            onDocuments?.let { AuthTextAction(R.string.onboarding_documents, onClick = it) }
            if (onOpen != null) AuthTextAction(label, onClick = onOpen)
        }
    }
}

@Composable
internal fun StaffOnboardingDetailScreen(
    load: suspend () -> AuthResult<StaffOnboarding>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onApplication: ((UUID) -> Unit)? = null,
    onChecklist: (() -> Unit)? = null,
    onDocuments: ((StaffOnboarding) -> Unit)? = null,
    update: (suspend (StaffOnboarding, OnboardingDetailsChanges) -> AuthResult<StaffOnboarding>)? = null,
    confirmStart: (suspend (StaffOnboarding) -> AuthResult<StaffOnboarding>)? = null,
    recordNoShow: (suspend (StaffOnboarding, String) -> AuthResult<StaffOnboarding>)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[OnboardingDetailsViewModel::class.java] }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh(load) }
    var showStartConfirmation by rememberSaveable { mutableStateOf(false) }
    val item = model.details
    val draft = model.draft
    BackHandler(model.busy || draft != null) { if (!model.busy) model.edit(null) }
    AuthPage(if (draft != null) R.string.onboarding_edit_details else R.string.onboarding_detail, model.busy) {
        if (model.unconfirmed) Text(stringResource(R.string.onboarding_details_unconfirmed))
        if (model.noShowReason == null) when (model.failure?.issue) {
            AuthIssue.Conflict -> Text(stringResource(R.string.onboarding_details_conflict))
            AuthIssue.InvalidVacancyTransition -> Text(stringResource(R.string.onboarding_transition_unavailable))
            else -> AuthFailure(model.failure, onLocalPermission)
        }
        if (item != null && draft != null && update != null) {
            OnboardingDetailsEditor(draft, model.busy, model::edit)
            AuthButton(R.string.profile_save, !model.busy && draft.changesFrom(item) != null) { model.save(update, load) }
            AuthTextAction(R.string.auth_cancel, !model.busy) { model.edit(null) }
        } else {
            if (item != null) {
                OnboardingSummary(item.summary)
                OnboardingContacts(item.summary.contacts)
                item.noShow?.let { event ->
                    Text(stringResource(R.string.onboarding_no_show_recorded, applicationDate(event.at)))
                    Text(event.reason)
                }
                Text(stringResource(R.string.templates_version, item.version))
                if (update != null && item.summary.status.canEditChecklist) {
                    AuthButton(R.string.onboarding_edit_details, !model.busy, model::startEdit)
                }
                if (confirmStart != null && item.canConfirmStart(LocalDate.now(ZoneOffset.UTC))) {
                    AuthButton(R.string.onboarding_confirm_start, !model.busy) { showStartConfirmation = true }
                }
                if (recordNoShow != null && item.canRecordNoShow(LocalDate.now(ZoneOffset.UTC))) {
                    AuthTextAction(R.string.onboarding_record_no_show, !model.busy) { model.editNoShow("") }
                }
                onApplication?.let { open ->
                    AuthTextAction(R.string.offer_open_application, !model.busy) { open(item.summary.applicationId) }
                }
                onDocuments?.takeIf { item.summary.status != OnboardingStatus.NoShow && item.summary.status != OnboardingStatus.Cancelled }
                    ?.let { open -> AuthTextAction(R.string.onboarding_documents, !model.busy) { open(item) } }
                onChecklist?.let { AuthButton(R.string.onboarding_checklist, !model.busy, it) }
                AuthTextAction(R.string.staff_reload, !model.busy) { model.refresh(load) }
            } else if (model.failure != null) AuthTextAction(R.string.auth_retry, !model.busy) { model.refresh(load) }
            AuthTextAction(R.string.appearance_back, !model.busy, onBack)
        }
    }
    if (showStartConfirmation && confirmStart != null && item?.canConfirmStart(LocalDate.now(ZoneOffset.UTC)) == true) {
        AlertDialog(
            onDismissRequest = { showStartConfirmation = false },
            title = { Text(stringResource(R.string.onboarding_confirm_start)) },
            text = { Text(stringResource(R.string.onboarding_confirm_start_message)) },
            confirmButton = {
                AuthTextAction(R.string.onboarding_confirm_start, !model.busy) {
                    showStartConfirmation = false
                    model.confirmStart(confirmStart, load)
                }
            },
            dismissButton = { AuthTextAction(R.string.auth_cancel) { showStartConfirmation = false } },
        )
    }
    val reason = model.noShowReason
    if (reason != null && recordNoShow != null) AlertDialog(
        onDismissRequest = { model.editNoShow(null) },
        title = { Text(stringResource(R.string.onboarding_record_no_show)) },
        text = {
            Column {
                AuthFailure(model.failure, onLocalPermission)
                OutlinedTextField(
                    reason, { model.editNoShow(it.take(MAX_ONBOARDING_NO_SHOW_REASON)) },
                    enabled = !model.busy, label = { Text(stringResource(R.string.onboarding_no_show_reason)) },
                    maxLines = 5,
                )
            }
        },
        confirmButton = {
            AuthTextAction(R.string.onboarding_record_no_show, !model.busy && validOnboardingNoShowReason(reason)) {
                model.recordNoShow(recordNoShow, load)
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !model.busy) { model.editNoShow(null) } },
    )
}

@Composable
private fun OnboardingContacts(contacts: List<OnboardingContact>) {
    if (contacts.isEmpty()) return
    Text(stringResource(R.string.onboarding_contacts), style = MaterialTheme.typography.titleSmall)
    contacts.forEach { contact ->
        Text(contact.name)
        contact.email?.let { Text(it) }
        contact.phone?.let { Text(it) }
    }
}

@Composable
private fun OnboardingDetailsEditor(
    draft: OnboardingDetailsDraft, busy: Boolean, edit: (OnboardingDetailsDraft) -> Unit,
) {
    AuthTextField(draft.date, { edit(draft.copy(date = it.take(10))) }, R.string.onboarding_edit_date, busy, null)
    if (parseOfferDate(draft.date) == null) Text(stringResource(R.string.onboarding_date_invalid))
    Text(stringResource(R.string.onboarding_contacts), style = MaterialTheme.typography.titleMedium)
    draft.contacts.forEachIndexed { index, contact ->
        fun update(value: OnboardingContact) =
            edit(draft.copy(contacts = draft.contacts.toMutableList().apply { set(index, value) }))
        HorizontalDivider()
        AuthTextField(contact.name, { update(contact.copy(name = it.take(160))) }, R.string.onboarding_contact_name, busy, null)
        AuthTextField(contact.email.orEmpty(), { update(contact.copy(email = it.take(254))) }, R.string.auth_email,
            busy, null, KeyboardType.Email)
        AuthTextField(contact.phone.orEmpty(), { update(contact.copy(phone = it.take(40))) }, R.string.candidate_phone,
            busy, null, KeyboardType.Phone)
        if (!contact.normalized().valid) Text(stringResource(R.string.onboarding_contact_invalid))
        AuthTextAction(R.string.onboarding_remove_contact, !busy) {
            edit(draft.copy(contacts = draft.contacts.toMutableList().apply { removeAt(index) }))
        }
    }
    if (draft.contacts.size < MAX_ONBOARDING_CONTACTS) AuthTextAction(R.string.onboarding_add_contact, !busy) {
        edit(draft.copy(contacts = draft.contacts + OnboardingContact()))
    }
}

@Composable
private fun OnboardingSummary(item: Onboarding) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Text(item.vacancyTitle, style = MaterialTheme.typography.titleMedium)
    Text(stringResource(onboardingStatusLabel(item.status)))
    Text(stringResource(R.string.onboarding_start_date, dateFormat.format(item.startDate)))
    item.startedAt?.let { Text(stringResource(R.string.onboarding_actual_start, applicationDate(it))) }
}

internal fun onboardingStatusLabel(status: OnboardingStatus): Int = when (status) {
    OnboardingStatus.Planned -> R.string.onboarding_planned
    OnboardingStatus.InProgress -> R.string.onboarding_in_progress
    OnboardingStatus.Ready -> R.string.onboarding_ready
    OnboardingStatus.Started -> R.string.onboarding_started
    OnboardingStatus.NoShow -> R.string.onboarding_no_show
    OnboardingStatus.Cancelled -> R.string.onboarding_cancelled
}
