package com.example.mobileapp.feature.messages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.ApplicationMessage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.MessageDraft
import com.example.mobileapp.domain.MessageQuery
import com.example.mobileapp.domain.MessageTemplate
import com.example.mobileapp.domain.validMessageBody
import com.example.mobileapp.domain.validMessageSubject
import kotlinx.coroutines.launch

internal class ApplicationMessagesViewModel : ViewModel() {
    var selected by mutableStateOf<ApplicationMessage?>(null)
        private set
    var editor by mutableStateOf<MessageEditor?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var unconfirmed by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var search by mutableStateOf("")
    var query by mutableStateOf(MessageQuery())
    var page by mutableIntStateOf(1)
    var revision by mutableIntStateOf(0)
        private set

    fun open(message: ApplicationMessage?) {
        if (!busy) selected = message
    }

    fun edit(draft: MessageEditor?) {
        if (busy) return
        editor = draft
        failure = null
    }

    fun submit(
        send: (suspend (MessageDraft) -> AuthResult<ApplicationMessage>)?,
        reply: suspend (ApplicationMessage, String) -> AuthResult<ApplicationMessage>,
    ) {
        val draft = editor ?: return
        if (busy || !draft.valid || draft.parent == null && send == null) return
        busy = true
        failure = null
        unconfirmed = false
        viewModelScope.launch {
            try {
                val result = if (draft.parent != null) reply(draft.parent, draft.body) else requireNotNull(send)(draft.toDraft())
                when (result) {
                    is AuthResult.Success -> {
                        editor = null
                        selected = result.value
                        page = 1
                        revision++
                    }
                    is AuthResult.Failure -> {
                        failure = result
                        if (result.issue in uncertain) {
                            editor = null
                            selected = null
                            unconfirmed = true
                            revision++
                        }
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private companion object {
        val uncertain = setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    }
}

internal data class MessageEditor(
    val parent: ApplicationMessage? = null, val template: MessageTemplate? = null,
    val subject: String = "", val body: String = "", val sendEmail: Boolean = false,
) {
    val valid: Boolean get() = template != null || validMessageBody(body) && (parent != null || validMessageSubject(subject))

    fun toDraft(): MessageDraft = template?.let { MessageDraft.Template(it.ref, sendEmail) }
        ?: MessageDraft.Text(subject, body, sendEmail)
}
