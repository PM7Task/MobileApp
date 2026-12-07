package com.example.mobileapp.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.canScheduleInterview
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.launch

internal data class InterviewScheduleForm(
    val start: String,
    val end: String,
    val offerSlots: Boolean = false,
    val mode: InterviewMode = InterviewMode.Online,
    val location: String = "",
    val members: String = "",
)

internal class ScheduleInterviewViewModel : ViewModel() {
    val zone: ZoneId = ZoneId.systemDefault()
    var form by mutableStateOf(initialForm(zone))
        private set
    var working by mutableStateOf(false)
        private set
    var failure by mutableStateOf<AuthResult.Failure?>(null)
        private set
    var revision by mutableIntStateOf(0)
        private set
    var scheduledId by mutableStateOf<UUID?>(null)
        private set
    private var delivered = false

    val outcomeUnknown: Boolean
        get() = failure?.issue in setOf(AuthIssue.Network, AuthIssue.Unavailable, AuthIssue.Unexpected)

    val sourceStale: Boolean
        get() = failure?.issue in setOf(AuthIssue.NotFound, AuthIssue.InvalidVacancyTransition, AuthIssue.Forbidden)

    val editable: Boolean
        get() = !working && scheduledId == null && !sourceStale && !outcomeUnknown

    fun update(transform: (InterviewScheduleForm) -> InterviewScheduleForm) {
        if (editable) form = transform(form)
    }

    fun reload() {
        if (working || outcomeUnknown || scheduledId != null) return
        failure = null
        revision++
    }

    fun schedule(
        source: StaffApplication,
        draft: InterviewSchedule,
        submit: suspend (InterviewSchedule) -> AuthResult<Interview>,
    ) {
        if (!editable || !source.canScheduleInterview || source.id != draft.applicationId || !draft.isValid(Instant.now())) return
        working = true
        failure = null
        viewModelScope.launch {
            try {
                when (val result = submit(draft)) {
                    is AuthResult.Success -> scheduledId = result.value.id
                    is AuthResult.Failure -> failure = result
                }
            } finally {
                working = false
            }
        }
    }

    fun takeScheduled(): UUID? = scheduledId?.takeUnless { delivered }?.also { delivered = true }
}

private fun initialForm(zone: ZoneId): InterviewScheduleForm {
    val start = LocalDateTime.now(zone).withSecond(0).withNano(0).plusMinutes(30)
    return InterviewScheduleForm(scheduleFormat.format(start), scheduleFormat.format(start.plusMinutes(30)))
}
