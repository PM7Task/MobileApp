package com.example.mobileapp.feature.messages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.AuthContext
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MessageDelivery
import com.example.mobileapp.domain.MessageDirection
import com.example.mobileapp.domain.MessageEmailStatus
import com.example.mobileapp.domain.canReadRecruiterMessages
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.MessageOrder
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.ListingCard
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun ApplicationMessagesScreen(
    context: AuthContext, load: suspend (Int, MessageQuery) -> AuthResult<AccountPage<ApplicationMessage>>,
    reply: suspend (ApplicationMessage, String) -> AuthResult<ApplicationMessage>,
    delivery: suspend (UUID) -> AuthResult<MessageDelivery>,
    onBack: () -> Unit, onLocalPermission: () -> Unit,
    send: (suspend (MessageDraft) -> AuthResult<ApplicationMessage>)? = null,
    chooseTemplate: (() -> Unit)? = null, onApplication: ((UUID) -> Unit)? = null,
    onFollowUp: ((ApplicationMessage) -> Unit)? = null,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[ApplicationMessagesViewModel::class.java] }
    val selected = model.selected
    BackHandler(model.busy || selected != null) { if (!model.busy) model.open(null) }
    if (selected == null) MessageList(
        load, model, onBack, onLocalPermission,
        onCompose = if (send == null) null else ({ model.edit(MessageEditor()) }), chooseTemplate = chooseTemplate,
    ) else MessageDetails(selected, model, context, delivery, onApplication, onFollowUp, onLocalPermission)
    val draft = model.editor
    if (draft != null) MessageEditorDialog(
        draft, model, context.canReadRecruiterMessages && send != null && draft.parent == null, onLocalPermission,
    ) { model.submit(send, reply) }
}

@Composable
private fun MessageList(
    load: suspend (Int, MessageQuery) -> AuthResult<AccountPage<ApplicationMessage>>,
    model: ApplicationMessagesViewModel, onBack: () -> Unit, onLocalPermission: () -> Unit,
    onCompose: (() -> Unit)?, chooseTemplate: (() -> Unit)?,
) {
    val query = model.query
    val page = model.page
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result = key(page, query, model.revision, refresh) {
        val response by produceState<AuthResult<AccountPage<ApplicationMessage>>?>(null) { value = load(page, query) }
        response
    }
    AuthPage(R.string.messages_title, result == null) {
        if (model.unconfirmed) Text(stringResource(R.string.message_unconfirmed))
        AuthFailure(model.failure, onLocalPermission)
        onCompose?.let { AuthButton(R.string.message_compose, !model.busy, it) }
        chooseTemplate?.let { AuthTextAction(R.string.message_choose_template, !model.busy, it) }
        AuthTextField(model.search, { model.search = it.take(128) }, R.string.message_search, false, null)
        StaffPicker(R.string.vacancies_order, query.order, MessageOrder.entries,
            { if (it == MessageOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest }) {
            model.page = 1
            model.query = query.copy(order = it)
        }
        AuthButton(R.string.vacancies_find, MessageQuery(model.search).valid) {
            model.page = 1
            model.query = query.copy(search = model.search.trim())
            refresh++
        }
        when (result) {
            is AuthResult.Success -> {
                if (result.value.items.isEmpty()) Text(stringResource(R.string.messages_empty))
                result.value.items.forEach { item ->
                    ListingCard(item.subject, stringResource(messageDirectionLabel(item)), { model.open(item) }) {
                        Text(applicationDate(item.createdAt))
                    }
                }
                DirectoryPagination(result.value) { model.page = it }
                AuthTextAction(R.string.staff_reload) { refresh++ }
            }
            is AuthResult.Failure -> {
                AuthFailure(result, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, !model.busy, onBack)
    }
}

@Composable
private fun MessageDetails(
    message: ApplicationMessage, model: ApplicationMessagesViewModel, context: AuthContext,
    loadDelivery: suspend (UUID) -> AuthResult<MessageDelivery>, onApplication: ((UUID) -> Unit)?,
    onFollowUp: ((ApplicationMessage) -> Unit)?,
    onLocalPermission: () -> Unit,
) {
    var retryDelivery by remember(message.id) { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { retryDelivery++ }
    val delivery by produceState<AuthResult<MessageDelivery>?>(null, message.id, retryDelivery) {
        value = null
        value = loadDelivery(message.id)
    }
    AuthPage(R.string.message_detail, model.busy) {
        Text(message.subject, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(messageDirectionLabel(message)))
        Text(applicationDate(message.createdAt))
        Text(message.body)
        when (val result = delivery) {
            is AuthResult.Success -> {
                Text(stringResource(R.string.message_delivered, applicationDate(result.value.deliveredAt)))
                if (context.canReadRecruiterMessages) result.value.email?.let { email ->
                    val sentAt = email.sentAt
                    val status = when (email.status) {
                        MessageEmailStatus.Pending -> stringResource(R.string.message_email_pending)
                        MessageEmailStatus.Sent -> if (sentAt == null) stringResource(R.string.message_email_sent)
                            else stringResource(R.string.message_email_sent_at, applicationDate(sentAt))
                        MessageEmailStatus.Failed -> stringResource(R.string.message_email_failed)
                    }
                    Text(status)
                    if (email.status == MessageEmailStatus.Pending) {
                        AuthTextAction(R.string.message_delivery_retry, !model.busy) { retryDelivery++ }
                    }
                }
            }
            is AuthResult.Failure -> {
                AuthFailure(result, onLocalPermission)
                AuthTextAction(R.string.message_delivery_retry, !model.busy) { retryDelivery++ }
            }
            null -> Text(stringResource(R.string.message_delivery_loading))
        }
        if (message.canReply(context)) AuthButton(R.string.message_reply, !model.busy) { model.edit(MessageEditor(parent = message)) }
        onFollowUp?.let { open -> AuthTextAction(R.string.tasks_follow_up_message, !model.busy) { open(message) } }
        onApplication?.let { open -> AuthTextAction(R.string.offer_open_application, !model.busy) { open(message.applicationId) } }
        AuthTextAction(R.string.appearance_back, !model.busy) { model.open(null) }
    }
}

@Composable
private fun MessageEditorDialog(
    draft: MessageEditor, model: ApplicationMessagesViewModel, canSendEmail: Boolean,
    onLocalPermission: () -> Unit, submit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { model.edit(null) },
        title = { Text(stringResource(if (draft.parent == null) R.string.message_compose else R.string.message_reply)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                AuthFailure(model.failure, onLocalPermission)
                val template = draft.template
                if (template != null) {
                    Text(template.draft.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.templates_version, template.ref.version))
                    Text(template.draft.subject)
                    Text(template.draft.body)
                    Text(stringResource(R.string.message_template_render_notice))
                } else {
                    if (draft.parent == null) AuthTextField(draft.subject, { model.edit(draft.copy(subject = it.take(250))) },
                        R.string.message_template_subject, model.busy, null)
                    OutlinedTextField(
                        draft.body, { model.edit(draft.copy(body = it.take(8000))) }, Modifier.fillMaxWidth(),
                        enabled = !model.busy, label = { Text(stringResource(R.string.message_template_body)) }, minLines = 4,
                    )
                }
                if (canSendEmail) Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                        draft.sendEmail, enabled = !model.busy, role = Role.Checkbox,
                        onValueChange = { model.edit(draft.copy(sendEmail = it)) },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(draft.sendEmail, onCheckedChange = null, enabled = !model.busy)
                    Text(stringResource(R.string.message_send_email))
                }
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !model.busy) { model.edit(null) } },
        confirmButton = { AuthTextAction(R.string.message_send, draft.valid && !model.busy, submit) },
    )
}

private fun messageDirectionLabel(item: ApplicationMessage) = when (item.direction) {
    MessageDirection.ToCandidate -> R.string.message_to_candidate
    MessageDirection.ToRecruiter -> R.string.message_to_recruiter
}
