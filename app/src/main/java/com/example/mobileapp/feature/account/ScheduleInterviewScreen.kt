package com.example.mobileapp.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.mobileapp.R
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
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val model = remember(owner) { ViewModelProvider(owner)[ScheduleInterviewViewModel::class.java] }
    val form = model.form
    val zone = model.zone
    val revision = model.revision
    val loaded by produceState<Pair<Int, AuthResult<StaffApplication>>?>(null, revision) {
        value = revision to load()
    }
    val response = loaded?.takeIf { it.first == revision }?.second
    LaunchedEffect(model.scheduledId) {
        model.takeScheduled()?.let(onScheduled)
    }
    val application = (response as? AuthResult.Success)?.value
    val start = interviewLocalTime(form.start, zone)
    val end = interviewLocalTime(form.end, zone)
    val members = form.members.split(Regex("[,;\\s]+")).filter(String::isNotBlank).map(::vacancyTransferId)
    val panelValid = members.size in 1..10 && members.none { it == null } && members.distinct().size == members.size
    val editable = model.editable
    val timeValid = start != null && end != null && start >= Instant.now() && end > start
    val locationValid = interviewLocationValid(form.mode, form.location)
    val canSubmit = editable && application?.canScheduleInterview == true && (form.offerSlots || timeValid) && locationValid && panelValid

    BackHandler(model.working) {}
    AuthPage(R.string.interviews_schedule, model.working || response == null) {
        AuthFailure(model.failure ?: response as? AuthResult.Failure, onLocalPermission)
        if (model.outcomeUnknown) Text(stringResource(R.string.interviews_schedule_check_calendar))
        if (application != null) {
            Text(application.candidateName)
            Text(application.vacancyTitle)
            if (application.canScheduleInterview) {
                FilterChip(
                    selected = form.offerSlots, onClick = { model.update { it.copy(offerSlots = !it.offerSlots) } }, enabled = editable,
                    label = { Text(stringResource(R.string.interviews_schedule_offer_slots)) },
                )
                if (form.offerSlots) Text(stringResource(R.string.interviews_schedule_offer_slots_hint))
                else InterviewTimeFields(zone, form.start, form.end, editable, timeValid,
                    { value -> model.update { it.copy(start = value) } }, { value -> model.update { it.copy(end = value) } })
                StaffPicker(R.string.interviews_schedule_mode, form.mode, InterviewMode.entries, ::interviewMode, editable) { mode ->
                    model.update { it.copy(mode = mode) }
                }
                AuthTextField(form.location, { value -> model.update { it.copy(location = value.take(1000)) } },
                    if (form.mode == InterviewMode.Online) R.string.interviews_join else R.string.interviews_location, !editable, null)
                if (form.location.isNotEmpty() && !locationValid) Text(stringResource(R.string.interviews_schedule_invalid_location))
                Text(stringResource(R.string.interviews_schedule_panel_hint))
                AuthTextField(form.members, { value -> model.update { it.copy(members = value.take(420)) } }, R.string.interviews_participants, !editable, null)
                if (form.members.isNotBlank() && !panelValid) Text(stringResource(R.string.interviews_schedule_invalid_panel))
                AuthButton(R.string.interviews_schedule_save, canSubmit) {
                    if (canSubmit) model.schedule(application, InterviewSchedule(
                        application.id, start.takeUnless { form.offerSlots }, end.takeUnless { form.offerSlots },
                        form.mode, form.location.trim(), members.filterNotNull(),
                    ), submit)
                }
            } else Text(stringResource(R.string.interviews_schedule_unavailable))
        }
        if (model.sourceStale || response is AuthResult.Failure && !model.outcomeUnknown) {
            AuthTextAction(R.string.staff_reload, !model.working, model::reload)
        }
        AuthTextAction(R.string.appearance_back, !model.working, onBack)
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
