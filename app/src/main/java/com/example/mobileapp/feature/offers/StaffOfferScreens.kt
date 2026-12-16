package com.example.mobileapp.feature.offers

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.OfferApproval
import com.example.mobileapp.domain.OfferApprovalAction
import com.example.mobileapp.domain.MAX_OFFER_RETURN_REASON
import com.example.mobileapp.domain.validOfferReturnReason
import com.example.mobileapp.domain.CreateStaffOffer
import com.example.mobileapp.domain.OfferChanges
import com.example.mobileapp.domain.OfferRevision
import com.example.mobileapp.domain.OfferStatus
import com.example.mobileapp.domain.OfferTemplate
import com.example.mobileapp.domain.StaffOffer
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

@Composable
internal fun StaffOfferListScreen(
    load: suspend (Int) -> AuthResult<AccountPage<StaffOffer>>,
    onOpen: (UUID) -> Unit, onCreate: (() -> Unit)?, onTemplate: (() -> Unit)?,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
) = OfferPageList(R.string.offers_title, load, onBack, onLocalPermission, header = {
    onCreate?.let { AuthButton(R.string.offer_new, onClick = it) }
    onTemplate?.let { AuthTextAction(R.string.offer_from_template, onClick = it) }
}) { item ->
    Text(stringResource(offerStatusLabel(item.status)), style = MaterialTheme.typography.titleMedium)
    OfferDates(item.startDate.toString(), item.expiresAt)
    AuthTextAction(R.string.offer_open) { onOpen(item.id) }
}

@Composable
internal fun StaffOfferDetailScreen(
    load: suspend () -> AuthResult<StaffOffer>, onEdit: (() -> Unit)?, onHistory: () -> Unit,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
    allowed: Set<OfferApprovalAction>,
    change: suspend (StaffOffer, OfferApprovalAction, String?) -> AuthResult<StaffOffer>,
    send: (suspend (StaffOffer) -> AuthResult<StaffOffer>)? = null,
    onOnboarding: (() -> Unit)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[OfferApprovalViewModel::class.java] }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh(load) }
    BackHandler(model.busy) {}
    AuthPage(R.string.offer_detail, model.busy) {
        when (model.failure?.issue) {
            AuthIssue.Conflict -> Text(stringResource(R.string.offer_approval_conflict))
            AuthIssue.InvalidVacancyTransition -> Text(stringResource(R.string.offer_approval_unavailable))
            else -> AuthFailure(model.failure, onLocalPermission)
        }
        val item = model.offer
        if (item != null) {
            Text(stringResource(offerStatusLabel(item.status)), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.offer_revision, item.revision))
            OfferDates(item.startDate.toString(), item.expiresAt)
            OfferTemplateSource(item.template)
            OfferTermsDetails(item.terms)
            item.sentAt?.let { OfferSentAt(it) }
            item.lastApproval?.let { OfferApprovalDetails(it) }
            item.response?.let { response ->
                Text(stringResource(R.string.offer_response_at, applicationDate(response.respondedAt)))
                response.reason?.let { Text(it) }
            }
            if (item.status == OfferStatus.Accepted && onOnboarding != null) {
                AuthTextAction(R.string.onboarding_title, !model.busy, onOnboarding)
            }
            if (item.canEditDraft && onEdit != null) AuthButton(R.string.offer_edit, !model.busy, onEdit)
            OfferApprovalAction.entries.filter { it in allowed && it in item.approvalActions }.forEach { action ->
                AuthButton(approvalButtonLabel(action), !model.busy) { model.select(action) }
            }
            if (send != null && item.canSend) AuthButton(R.string.offer_send, !model.busy) { model.selectSend(true) }
            AuthTextAction(R.string.offer_history, !model.busy, onHistory)
        } else if (model.failure != null) AuthTextAction(R.string.auth_retry, !model.busy) { model.refresh(load) }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
    val source = model.offer
    val action = model.pending
    if (source != null && send != null && model.pendingSend) AlertDialog(
        onDismissRequest = { model.selectSend(false) },
        title = { Text(stringResource(R.string.offer_send)) },
        text = { Text(stringResource(R.string.offer_send_confirm, source.revision)) },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { model.selectSend(false) } },
        confirmButton = { AuthTextAction(R.string.staff_confirm, !model.busy) { model.confirmSend(send, load) } },
    )
    if (source != null && action != null) AlertDialog(
        onDismissRequest = { model.select(null) },
        title = { Text(stringResource(approvalButtonLabel(action))) },
        text = {
            if (action == OfferApprovalAction.Return) AuthTextField(
                model.reason, { model.reason = it.take(MAX_OFFER_RETURN_REASON) }, R.string.offer_return_reason, model.busy, null,
            ) else Text(stringResource(R.string.offer_approval_confirm_revision, source.revision))
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel) { model.select(null) } },
        confirmButton = {
            val valid = action != OfferApprovalAction.Return || validOfferReturnReason(model.reason)
            AuthTextAction(R.string.staff_confirm, valid && !model.busy) { model.confirm(allowed, change, load) }
        },
    )
}

@Composable
internal fun OfferHistoryScreen(
    load: suspend (Int) -> AuthResult<AccountPage<OfferRevision>>,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
) = OfferPageList(R.string.offer_history, load, onBack, onLocalPermission) { item ->
    Text(stringResource(R.string.offer_revision, item.revision), style = MaterialTheme.typography.titleMedium)
    Text(applicationDate(item.createdAt))
    OfferDates(item.startDate.toString(), item.expiresAt)
    OfferTemplateSource(item.template)
    OfferTermsDetails(item.terms)
    item.approvals.forEach { OfferApprovalDetails(it) }
}

@Composable
private fun OfferApprovalDetails(approval: OfferApproval) {
    val label = when (approval.action) {
        OfferApprovalAction.Submit -> R.string.offer_event_submitted
        OfferApprovalAction.Approve -> R.string.offer_event_approved
        OfferApprovalAction.Return -> R.string.offer_event_returned
    }
    Text(stringResource(label, applicationDate(approval.occurredAt)))
    approval.reason?.let { Text(it) }
}

@StringRes
private fun approvalButtonLabel(action: OfferApprovalAction) = when (action) {
    OfferApprovalAction.Submit -> R.string.offer_approval_submit
    OfferApprovalAction.Approve -> R.string.offer_approval_approve
    OfferApprovalAction.Return -> R.string.offer_approval_return
}

@Composable
internal fun <T> OfferPageList(
    @StringRes title: Int, load: suspend (Int) -> AuthResult<AccountPage<T>>,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
    header: @Composable () -> Unit = {}, criteria: Any? = null,
    controls: @Composable () -> Unit = {}, row: @Composable (T) -> Unit,
) {
    var page by rememberSaveable(criteria) { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result = key(criteria, page, refresh) {
        val response by produceState<AuthResult<AccountPage<T>>?>(null) { value = load(page) }
        response
    }
    AuthPage(title, result == null) {
        controls()
        when (val response = result) {
            is AuthResult.Success -> {
                header()
                if (response.value.items.isEmpty()) Text(stringResource(R.string.offer_empty))
                response.value.items.forEach { item ->
                    HorizontalDivider()
                    row(item)
                }
                DirectoryPagination(response.value) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(response, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun OfferDraftScreen(
    application: UUID, template: OfferTemplate?, existing: StaffOffer?,
    create: (suspend (CreateStaffOffer, UUID) -> AuthResult<StaffOffer>)?,
    update: (suspend (StaffOffer, OfferChanges) -> AuthResult<StaffOffer>)?,
    onSaved: (UUID) -> Unit, onBack: () -> Unit, onLocalPermission: () -> Unit,
    onReload: () -> Unit = onBack,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[OfferDraftViewModel::class.java] }
    LaunchedEffect(model) { model.initialize(existing, template) }
    LaunchedEffect(model.saved) { model.saved?.let(onSaved) }
    BackHandler(model.busy) {}

    val editable = model.canEditFields
    val now = Instant.now()
    val changesValid = model.changes()?.validAt(now) == true
    AuthPage(if (existing == null) R.string.offer_new else R.string.offer_edit, model.busy) {
        AuthFailure(model.failure, onLocalPermission)
        if (template != null) Text(stringResource(R.string.offer_template_selected, template.draft.name, template.ref.version))
        OfferTemplateSource(existing?.template)
        AuthTextField(model.startDate, { model.startDate = it }, R.string.offer_start_input, !editable, null)
        if (model.startDate.isNotBlank() && parseOfferDate(model.startDate)?.let { it >= now.atOffset(ZoneOffset.UTC).toLocalDate() } != true) {
            Text(stringResource(R.string.offer_start_invalid), color = MaterialTheme.colorScheme.error)
        }
        AuthTextField(model.expiresAt, { model.expiresAt = it }, R.string.offer_expiry_input, !editable, null)
        if (model.expiresAt.isNotBlank() && parseOfferExpiry(model.expiresAt)?.let { it > now } != true) {
            Text(stringResource(R.string.offer_expiry_invalid), color = MaterialTheme.colorScheme.error)
        } else if (model.expiresAt.isBlank() && editable) {
            Text(stringResource(R.string.offer_expiry_example, "2026-12-31T18:00:00Z"))
        }
        if (template != null || existing != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(model.useEnteredTerms, { model.useEnteredTerms = it }, enabled = editable)
                Text(stringResource(R.string.offer_override_terms))
            }
        }
        if (model.useEnteredTerms) OfferTermsFields(model.terms, editable) { model.terms = it }
        else OfferTermsDetails(model.terms)

        when {
            model.needsReload -> AuthButton(R.string.offer_reload, onClick = onReload)
            model.hasPendingCreate && create != null -> {
                Text(stringResource(R.string.offer_retry_same))
                AuthButton(R.string.auth_retry, !model.busy) { model.create(application, template, create) }
            }
            create != null -> AuthButton(R.string.offer_save, editable && changesValid) { model.create(application, template, create) }
            existing != null && update != null ->
                AuthButton(R.string.offer_save, editable && changesValid) { model.update(existing, update) }
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
}

@Composable
internal fun OfferDates(startDate: String, expiresAt: Instant?) {
    Text(stringResource(R.string.offer_start_value, startDate))
    if (expiresAt != null) Text(stringResource(R.string.offer_expiry_value, applicationDate(expiresAt)))
}

@Composable
internal fun OfferSentAt(sentAt: Instant) {
    Text(stringResource(R.string.offer_sent_at, applicationDate(sentAt)))
}

@Composable
private fun OfferTemplateSource(ref: VersionedTemplateRef?) {
    if (ref != null) Text(stringResource(R.string.offer_template_source, ref.id.toString(), ref.version))
}

@StringRes
internal fun offerStatusLabel(status: OfferStatus) = when (status) {
    OfferStatus.Draft -> R.string.offer_status_draft
    OfferStatus.PendingApproval -> R.string.offer_status_pending
    OfferStatus.Approved -> R.string.offer_status_approved
    OfferStatus.Sent -> R.string.offer_status_sent
    OfferStatus.Accepted -> R.string.offer_status_accepted
    OfferStatus.Declined -> R.string.offer_status_declined
    OfferStatus.Expired -> R.string.offer_status_expired
    OfferStatus.Withdrawn -> R.string.offer_status_withdrawn
}
