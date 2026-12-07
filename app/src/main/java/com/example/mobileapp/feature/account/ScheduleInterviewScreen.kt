package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.material3.FilterChip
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
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.canScheduleInterview
import com.example.mobileapp.domain.interviewLocationValid
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import com.example.mobileapp.feature.vacancies.vacancyTransferId
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

internal val scheduleFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

internal fun interviewLocalTime(value: String, zone: ZoneId): Instant? {
    val time = runCatching { LocalDateTime.parse(value.trim(), scheduleFormat) }.getOrNull() ?: return null
    return zone.rules.getValidOffsets(time).singleOrNull()?.let(time::toInstant)
}

@Composable
internal fun ScheduleInterviewScreen(
    load: suspend () -> AuthResult<StaffApplication>,
    submit: suspend (InterviewSchedule) -> AuthResult<Interview>,
    onScheduled: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val initial = remember { LocalDateTime.now(zone).withSecond(0).withNano(0).plusMinutes(30) }
    var offerSlots by remember { mutableStateOf(false) }
    var startText by remember { mutableStateOf(scheduleFormat.format(initial)) }
    var endText by remember { mutableStateOf(scheduleFormat.format(initial.plusMinutes(30))) }
    var mode by remember { mutableStateOf(InterviewMode.Online) }
    var location by remember { mutableStateOf("") }
    var membersText by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var failure by remember(revision) { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val response by produceState<AuthResult<StaffApplication>?>(null, revision) {
        value = null
        value = load()
    }
    val application = (response as? AuthResult.Success)?.value
    val start = interviewLocalTime(startText, zone)
    val end = interviewLocalTime(endText, zone)
    val members = membersText.split(Regex("[,;\\s]+")).filter(String::isNotBlank).map(::vacancyTransferId)
    val panelValid = members.size in 1..10 && members.none { it == null } && members.distinct().size == members.size
    val scheduling = failure?.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)
    val stale = failure?.issue in setOf(AuthIssue.NotFound, AuthIssue.InvalidVacancyTransition, AuthIssue.Forbidden)
    val editable = !working && !stale && !scheduling
    val timeValid = start != null && end != null && start >= Instant.now() && end > start
    val locationValid = interviewLocationValid(mode, location)
    val canSubmit = editable && application?.canScheduleInterview == true && (offerSlots || timeValid) && locationValid && panelValid

    BackHandler(working) {}
    AuthPage(R.string.interviews_schedule, working || response == null) {
        AuthFailure(failure ?: response as? AuthResult.Failure, onLocalPermission)
        if (scheduling) Text(stringResource(R.string.interviews_schedule_check_calendar))
        if (application != null) {
            Text(application.candidateName)
            Text(application.vacancyTitle)
            if (application.canScheduleInterview) {
                FilterChip(
                    selected = offerSlots, onClick = { offerSlots = !offerSlots }, enabled = editable,
                    label = { Text(stringResource(R.string.interviews_schedule_offer_slots)) },
                )
                if (offerSlots) Text(stringResource(R.string.interviews_schedule_offer_slots_hint))
                else InterviewTimeFields(zone, startText, endText, editable, timeValid, { startText = it }, { endText = it })
                StaffPicker(R.string.interviews_schedule_mode, mode, InterviewMode.entries, ::interviewMode, editable) {
                    mode = it
                }
                AuthTextField(location, { location = it.take(1000) },
                    if (mode == InterviewMode.Online) R.string.interviews_join else R.string.interviews_location, !editable, null)
                if (location.isNotEmpty() && !locationValid) Text(stringResource(R.string.interviews_schedule_invalid_location))
                Text(stringResource(R.string.interviews_schedule_panel_hint))
                AuthTextField(membersText, { membersText = it.take(420) }, R.string.interviews_participants, !editable, null)
                if (membersText.isNotBlank() && !panelValid) Text(stringResource(R.string.interviews_schedule_invalid_panel))
                AuthButton(R.string.interviews_schedule_save, canSubmit) {
                    if (canSubmit && !working) {
                        val draft = InterviewSchedule(
                            application.id, start.takeUnless { offerSlots }, end.takeUnless { offerSlots },
                            mode, location.trim(), members.filterNotNull(),
                        )
                        if (draft.isValid(Instant.now())) {
                            working = true
                            failure = null
                            coroutine.launch {
                                try {
                                    when (val result = submit(draft)) {
                                        is AuthResult.Success -> onScheduled(result.value.id)
                                        is AuthResult.Failure -> failure = result
                                    }
                                } finally {
                                    working = false
                                }
                            }
                        }
                    }
                }
            } else Text(stringResource(R.string.interviews_schedule_unavailable))
        }
        if (stale || response is AuthResult.Failure) AuthTextAction(R.string.staff_reload, !working) { revision++ }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

@Composable
internal fun InterviewTimeFields(
    zone: ZoneId,
    start: String,
    end: String,
    editable: Boolean,
    valid: Boolean,
    onStart: (String) -> Unit,
    onEnd: (String) -> Unit,
) {
    Text(stringResource(R.string.interviews_timezone, zone.id))
    Text(stringResource(R.string.interviews_schedule_format))
    AuthTextField(start, { onStart(it.take(16)) }, R.string.interviews_schedule_start, !editable, null)
    AuthTextField(end, { onEnd(it.take(16)) }, R.string.interviews_schedule_end, !editable, null)
    if (!valid) Text(stringResource(R.string.interviews_schedule_invalid_time))
}
