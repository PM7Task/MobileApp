package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewSlot
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
internal fun InterviewSlotsRoute(
    loadInterview: suspend () -> AuthResult<Interview>,
    loadSlots: suspend (Int) -> AuthResult<AccountPage<InterviewSlot>>,
    book: (suspend (InterviewSlot) -> AuthResult<Unit>)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    publish: (suspend (Instant, Instant) -> AuthResult<InterviewSlot>)? = null,
) {
    var reloadInterview by remember { mutableIntStateOf(0) }
    val detail by produceState<AuthResult<Interview>?>(null, reloadInterview) {
        value = null
        value = loadInterview()
    }
    val interview = (detail as? AuthResult.Success)?.value
    if (interview != null) InterviewSlotsScreen(
        load = loadSlots, book = book.takeIf { "book" in interview.allowedActions },
        onBack = onBack, onBooked = onBack, onLocalPermission = onLocalPermission,
        publish = publish.takeIf { interview.startAt == null && interview.status == InterviewStatus.Scheduled },
    )
    else AuthPage(R.string.interview_slots_title, detail == null) {
        AuthFailure(detail as? AuthResult.Failure, onLocalPermission)
        AuthTextAction(R.string.staff_reload, detail != null) { reloadInterview++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
internal fun InterviewSlotsScreen(
    load: suspend (Int) -> AuthResult<AccountPage<InterviewSlot>>,
    book: (suspend (InterviewSlot) -> AuthResult<Unit>)?,
    onBack: () -> Unit,
    onBooked: () -> Unit,
    onLocalPermission: () -> Unit,
    publish: (suspend (Instant, Instant) -> AuthResult<InterviewSlot>)? = null,
) {
    var reload by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<InterviewSlot?>(null) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var working by remember { mutableStateOf(false) }
    var published by remember { mutableStateOf<InterviewSlot?>(null) }
    val coroutine = rememberCoroutineScope()
    BackHandler(working) {}

    DirectoryPage(
        R.string.interview_slots_title, R.string.interview_slots_empty, load, { if (!working) onBack() }, onLocalPermission,
        refreshKey = reload, backLabel = R.string.appearance_back,
        header = {
            if (selected == null) AuthFailure(failure, onLocalPermission)
            if (published != null) Text(stringResource(
                if (published?.available == true) R.string.interview_slot_published else R.string.interview_slot_published_unavailable,
            ))
            AuthTextAction(R.string.staff_reload, !working) { failure = null; reload++ }
            if (publish != null) PublishInterviewSlotForm(!working) { start, end ->
                if (working) return@PublishInterviewSlotForm
                failure = null
                published = null
                working = true
                coroutine.launch {
                    try {
                        when (val result = publish(start, end)) {
                            is AuthResult.Success -> published = result.value
                            is AuthResult.Failure -> failure = result
                        }
                        reload++
                    } finally {
                        working = false
                    }
                }
            }
        },
    ) { slot ->
        Text(stringResource(R.string.interview_slot_times, applicationDate(slot.startAt), applicationDate(slot.endAt)))
        if (!slot.available) Text(stringResource(R.string.interview_slot_unavailable))
        else if (book != null) AuthTextAction(R.string.interview_slot_book, !working) {
            failure = null
            selected = slot
        }
    }

    val slot = selected
    if (slot != null && book != null) AlertDialog(
        onDismissRequest = { if (!working) selected = null },
        title = { Text(stringResource(R.string.interview_slot_book)) },
        text = {
            Text(stringResource(R.string.interview_slot_times, applicationDate(slot.startAt), applicationDate(slot.endAt)))
        },
        dismissButton = { AuthTextAction(R.string.auth_cancel, !working) { selected = null } },
        confirmButton = {
            AuthTextAction(R.string.staff_confirm, !working) {
                if (working) return@AuthTextAction
                working = true
                failure = null
                coroutine.launch {
                    try {
                        when (val outcome = book(slot)) {
                            is AuthResult.Success -> onBooked()
                            is AuthResult.Failure -> {
                                failure = outcome
                                selected = null
                                if (outcome.issue == AuthIssue.InterviewSlotTaken) reload++
                            }
                        }
                    } finally {
                        working = false
                    }
                }
            }
        },
    )
}

@Composable
private fun PublishInterviewSlotForm(editable: Boolean, publish: (Instant, Instant) -> Unit) {
    val zone = ZoneId.systemDefault()
    val initial = remember { LocalDateTime.now(zone).withSecond(0).withNano(0).plusMinutes(30) }
    var startText by remember { mutableStateOf(scheduleFormat.format(initial)) }
    var endText by remember { mutableStateOf(scheduleFormat.format(initial.plusMinutes(30))) }
    val start = interviewLocalTime(startText, zone)
    val end = interviewLocalTime(endText, zone)
    val valid = start != null && end != null && start > Instant.now() && end > start
    Text(stringResource(R.string.interview_slot_publish_title))
    InterviewTimeFields(zone, startText, endText, editable, valid, { startText = it }, { endText = it })
    AuthButton(R.string.interview_slot_publish, editable && valid) {
        if (editable && start != null && end != null && start > Instant.now() && end > start) publish(start, end)
    }
}
