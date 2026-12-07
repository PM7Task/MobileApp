package com.example.mobileapp.feature.account

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.InterviewWindow
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.vacancies.ListingCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import java.util.UUID

@Composable
internal fun InterviewCalendar(
    load: suspend (Int, InterviewWindow) -> AuthResult<AccountPage<Interview>>,
    onOpen: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayLabel = remember(locale) { DateTimeFormatter.ofPattern("EEE d", locale) }
    val fullDate = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    var weekAnchor by rememberSaveable { mutableLongStateOf(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var all by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val week = LocalDate.ofEpochDay(weekAnchor)
    val day = selectedDay?.let(LocalDate::ofEpochDay)
    val window = if (all) InterviewWindow() else InterviewWindow.days(day ?: week, day?.plusDays(1) ?: week.plusWeeks(1), zone)

    key(weekAnchor, selectedDay, all) {
        DirectoryPage(
            R.string.interviews_title, R.string.interviews_empty,
            { page -> load(page, window) }, onBack, onLocalPermission,
            refreshKey = refresh, backLabel = R.string.appearance_back,
            header = {
                FilterChip(all, { all = !all }, { Text(stringResource(R.string.interviews_all)) })
                if (!all) {
                    Text(stringResource(R.string.interviews_week_range, fullDate.format(week), fullDate.format(week.plusDays(6))))
                    Text(stringResource(R.string.interviews_timezone, zone.id))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuthTextAction(R.string.interviews_previous_week) { weekAnchor -= 7; selectedDay = null }
                        AuthTextAction(R.string.interviews_next_week) { weekAnchor += 7; selectedDay = null }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(day == null, { selectedDay = null }, { Text(stringResource(R.string.interviews_all_week)) })
                        for (offset in 0L..6L) {
                            val option = week.plusDays(offset)
                            FilterChip(day == option, { selectedDay = option.toEpochDay() }, { Text(dayLabel.format(option)) })
                        }
                    }
                }
                AuthTextAction(R.string.staff_reload) { refresh++ }
            },
        ) { item ->
            val time = item.startAt?.let { applicationDate(it) } ?: stringResource(R.string.interviews_time_pending)
            ListingCard(time, stringResource(interviewMode(item.mode)), { onOpen(item.id) }) {
                Text(stringResource(interviewStatus(item.status)))
            }
        }
    }
}

@Composable
internal fun InterviewDetails(
    load: suspend () -> AuthResult<Interview>,
    onApplication: ((UUID) -> Unit)?,
    onSlots: (() -> Unit)? = null,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val details by produceState<AuthResult<Interview>?>(null, refresh) {
        value = null
        value = load()
    }
    AuthPage(R.string.interviews_detail, details == null) {
        when (val result = details) {
            is AuthResult.Success -> {
                val item = result.value
                Text(stringResource(interviewStatus(item.status)), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(interviewMode(item.mode)))
                if (item.startAt == null) Text(stringResource(R.string.interviews_time_pending))
                else Text(stringResource(R.string.interviews_start, applicationDate(item.startAt)))
                item.endAt?.let { Text(stringResource(R.string.interviews_end, applicationDate(it))) }
                Text(stringResource(if (item.mode == InterviewMode.Online) R.string.interviews_join else R.string.interviews_location))
                Text(item.location)
                if (item.interviewerMembershipIds.isNotEmpty()) {
                    Text(stringResource(R.string.interviews_participants), style = MaterialTheme.typography.titleMedium)
                    item.interviewerMembershipIds.forEach { Text(it.toString()) }
                }
                if (item.startAt == null) onSlots?.let {
                    AuthTextAction(R.string.interview_slots_title, onClick = it)
                }
                onApplication?.let { AuthTextAction(R.string.interviews_application) { it(item.applicationId) } }
            }
            is AuthResult.Failure -> AuthFailure(result, onLocalPermission)
            null -> Unit
        }
        AuthTextAction(R.string.staff_reload, details != null) { refresh++ }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

internal fun interviewMode(mode: InterviewMode) = when (mode) {
    InterviewMode.Online -> R.string.interviews_online
    InterviewMode.InPerson -> R.string.interviews_in_person
}

private fun interviewStatus(status: InterviewStatus) = when (status) {
    InterviewStatus.Scheduled -> R.string.interviews_scheduled
    InterviewStatus.Confirmed -> R.string.interviews_confirmed
    InterviewStatus.Completed -> R.string.interviews_completed
    InterviewStatus.Cancelled -> R.string.interviews_cancelled
    InterviewStatus.NoShow -> R.string.interviews_no_show
}
