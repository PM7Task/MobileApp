package com.example.mobileapp.feature.messages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationComment
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CommentDraft
import com.example.mobileapp.domain.VacancyParticipant
import com.example.mobileapp.domain.MAX_COMMENT_LENGTH
import com.example.mobileapp.domain.MessageOrder
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
internal fun ApplicationCommentsScreen(
    load: suspend (Int, MessageQuery) -> AuthResult<AccountPage<ApplicationComment>>,
    loadParticipants: (suspend () -> AuthResult<List<VacancyParticipant>>)?,
    create: suspend (CommentDraft) -> AuthResult<ApplicationComment>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    model: ApplicationCommentsViewModel = viewModel(),
) {
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    BackHandler(model.busy) {}
    val participants = key(model.participantsRevision) {
        val result by produceState<AuthResult<List<VacancyParticipant>>?>(null) {
            value = loadParticipants?.invoke()
        }
        result
    }
    val choices = (participants as? AuthResult.Success)?.value.orEmpty()
    val result = key(model.page, model.query, model.revision, refresh) {
        val response by produceState<AuthResult<AccountPage<ApplicationComment>>?>(null) {
            value = load(model.page, model.query)
        }
        response
    }
    AuthPage(R.string.application_comments, result == null) {
        if (model.unconfirmed) Text(stringResource(R.string.comment_unconfirmed))
        if (result is AuthResult.Success) {
            AuthButton(R.string.comment_add, !model.busy) { model.edit(CommentDraft()) }
        }
        AuthTextField(model.search, { model.search = it.take(128) }, R.string.comment_search, false, null)
        StaffPicker(R.string.vacancies_order, model.query.order, MessageOrder.entries,
            { if (it == MessageOrder.Recent) R.string.vacancies_recent else R.string.vacancies_oldest }) {
            model.page = 1
            model.query = model.query.copy(order = it)
        }
        AuthButton(R.string.vacancies_find, MessageQuery(model.search).valid) {
            model.page = 1
            model.query = model.query.copy(search = model.search.trim())
            refresh++
        }
        when (result) {
            is AuthResult.Success -> {
                if (result.value.items.isEmpty()) Text(stringResource(R.string.comment_empty))
                result.value.items.forEach { item ->
                    Text(stringResource(R.string.comment_author, participantName(item.authorMembershipId, choices)))
                    Text(applicationDate(item.createdAt))
                    Text(item.body)
                    if (item.mentionMembershipIds.isNotEmpty()) {
                        val names = item.mentionMembershipIds.sorted().map { participantName(it, choices) }
                        Text(stringResource(R.string.comment_mentioned, names.joinToString(", ")))
                    }
                    HorizontalDivider()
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

    val draft = model.draft ?: return
    AlertDialog(
        onDismissRequest = { model.edit(null) },
        title = { Text(stringResource(R.string.comment_add)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                AuthFailure(model.failure, onLocalPermission)
                OutlinedTextField(
                    draft.body, { model.edit(draft.copy(body = it.take(MAX_COMMENT_LENGTH))) },
                    Modifier.fillMaxWidth(), enabled = !model.busy,
                    label = { Text(stringResource(R.string.comment_body)) }, minLines = 4,
                )
                if (choices.isEmpty()) {
                    val label = if (participants == null && loadParticipants != null) R.string.comment_participants_loading
                    else R.string.comment_participants_unavailable
                    Text(stringResource(label))
                    if (participants is AuthResult.Failure) {
                        AuthTextAction(R.string.auth_retry, !model.busy) { model.reloadParticipants() }
                    }
                } else {
                    Text(stringResource(R.string.comment_mentions))
                    choices.forEach { participant ->
                        val selected = participant.id in draft.mentions
                        FilterChip(selected, {
                            val ids = if (selected) draft.mentions - participant.id else draft.mentions + participant.id
                            model.edit(draft.copy(mentions = ids))
                        }, label = { Text(stringResource(participant.label)) }, enabled = !model.busy)
                    }
                }
            }
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !model.busy) { model.edit(null) } },
        confirmButton = { AuthTextAction(R.string.comment_submit, draft.valid && !model.busy) { model.submit(create) } },
    )
}

private val VacancyParticipant.label: Int
    get() = if (role == UserRole.Hr) R.string.comment_recruiter else R.string.comment_manager

@Composable
private fun participantName(id: UUID, choices: List<VacancyParticipant>): String =
    choices.firstOrNull { it.id == id }?.let { stringResource(it.label) } ?: id.toString()

internal class ApplicationCommentsViewModel : ViewModel() {
    var draft by mutableStateOf<CommentDraft?>(null)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var unconfirmed by mutableStateOf(false)
        private set
    var search by mutableStateOf("")
    var query by mutableStateOf(MessageQuery())
    var page by mutableIntStateOf(1)
    var revision by mutableIntStateOf(0)
        private set
    var participantsRevision by mutableIntStateOf(0)
        private set

    fun edit(value: CommentDraft?) {
        if (busy) return
        draft = value
        failure = null
    }

    fun reloadParticipants() {
        draft = draft?.copy(mentions = emptySet())
        participantsRevision++
    }

    fun submit(create: suspend (CommentDraft) -> AuthResult<ApplicationComment>) {
        val input = draft ?: return
        if (busy || !input.valid) return
        busy = true
        failure = null
        unconfirmed = false
        viewModelScope.launch {
            try {
                when (val result = create(input)) {
                    is AuthResult.Success -> reloadHistory()
                    is AuthResult.Failure -> when (result.issue) {
                        AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected -> {
                            unconfirmed = true
                            reloadHistory()
                        }
                        AuthIssue.InvalidCommentMention -> {
                            failure = result
                            reloadParticipants()
                        }
                        else -> failure = result
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private fun reloadHistory() {
        draft = null
        page = 1
        search = ""
        query = MessageQuery()
        revision++
    }
}
