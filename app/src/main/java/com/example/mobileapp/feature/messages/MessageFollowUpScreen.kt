package com.example.mobileapp.feature.messages

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.FollowUpChange
import com.example.mobileapp.domain.MessageFollowUp
import com.example.mobileapp.feature.account.interviewLocalTime
import com.example.mobileapp.feature.account.scheduleFormat
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
internal fun MessageFollowUpScreen(
    load: suspend () -> AuthResult<MessageFollowUp?>,
    save: suspend (FollowUpChange) -> AuthResult<MessageFollowUp>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }
    var result by remember { mutableStateOf<AuthResult<MessageFollowUp?>?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var confirmComplete by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var notice by remember { mutableStateOf<Int?>(null) }
    var deadline by remember { mutableStateOf("") }
    fun resetDeadline(task: MessageFollowUp?) {
        val time = task?.dueAt?.atZone(zone)?.toLocalDateTime() ?: LocalDateTime.now(zone).plusDays(1)
        deadline = scheduleFormat.format(time)
    }
    LaunchedEffect(revision) {
        result = load().also { if (it is AuthResult.Success) resetDeadline(it.value) }
    }
    fun reload() {
        result = null
        revision++
    }
    fun submit(change: FollowUpChange) {
        if (saving) return
        if (change.dueAt?.isAfter(Instant.now()) == false) {
            failure = AuthResult.Failure(AuthIssue.InvalidInput)
            return
        }
        saving = true
        failure = null
        notice = null
        scope.launch {
            try {
                when (val response = save(change)) {
                    is AuthResult.Success -> {
                        result = response
                        resetDeadline(response.value)
                        notice = R.string.follow_up_saved
                    }
                    is AuthResult.Failure -> {
                        when (response.issue) {
                            AuthIssue.FollowUpChanged -> {
                                notice = R.string.follow_up_changed
                                reload()
                            }
                            AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected -> {
                                notice = R.string.follow_up_unconfirmed
                                reload()
                            }
                            else -> failure = response
                        }
                    }
                }
            } finally {
                saving = false
            }
        }
    }

    BackHandler(saving) {}
    AuthPage(R.string.tasks_follow_up_message, result == null || saving) {
        notice?.let { Text(stringResource(it)) }
        AuthFailure(failure, onLocalPermission)
        when (val loaded = result) {
            is AuthResult.Success -> {
                val task = loaded.value
                val completed = task?.completedAt
                if (task != null) Text(stringResource(R.string.tasks_due, applicationDate(task.dueAt)))
                if (completed != null) {
                    Text(stringResource(R.string.follow_up_completed, applicationDate(completed)))
                } else {
                    val due = interviewLocalTime(deadline, zone)
                    Text(stringResource(R.string.interviews_schedule_format))
                    Text(stringResource(R.string.follow_up_zone, zone.id))
                    AuthTextField(deadline, { deadline = it.take(16); failure = null }, R.string.follow_up_due, saving, null)
                    AuthButton(if (task == null) R.string.follow_up_create else R.string.follow_up_reschedule,
                        !saving && due?.isAfter(Instant.now()) == true) {
                        due?.let { submit(FollowUpChange(task, it)) }
                    }
                    if (task != null) AuthTextAction(R.string.follow_up_complete, !saving) { confirmComplete = true }
                }
                if (confirmComplete && task != null && completed == null) AlertDialog(
                    onDismissRequest = { confirmComplete = false },
                    title = { Text(stringResource(R.string.follow_up_complete)) },
                    confirmButton = {
                        AuthTextAction(R.string.follow_up_confirm) {
                            confirmComplete = false
                            submit(FollowUpChange(task, null))
                        }
                    },
                    dismissButton = { AuthTextAction(R.string.auth_cancel) { confirmComplete = false } },
                )
            }
            is AuthResult.Failure -> {
                AuthFailure(loaded, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { reload() }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, !saving, onBack)
    }
}
