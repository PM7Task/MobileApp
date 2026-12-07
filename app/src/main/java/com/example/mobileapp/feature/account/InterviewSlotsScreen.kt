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
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import kotlinx.coroutines.launch

@Composable
internal fun InterviewSlotsRoute(
    loadInterview: suspend () -> AuthResult<Interview>,
    loadSlots: suspend (Int) -> AuthResult<AccountPage<InterviewSlot>>,
    book: (suspend (InterviewSlot) -> AuthResult<Unit>)?,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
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
) {
    var reload by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<InterviewSlot?>(null) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var working by remember { mutableStateOf(false) }
    val coroutine = rememberCoroutineScope()
    BackHandler(working) {}

    DirectoryPage(
        R.string.interview_slots_title, R.string.interview_slots_empty, load, onBack, onLocalPermission,
        refreshKey = reload, backLabel = R.string.appearance_back,
        header = {
            if (selected == null) AuthFailure(failure, onLocalPermission)
            AuthTextAction(R.string.staff_reload, !working) { failure = null; reload++ }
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
