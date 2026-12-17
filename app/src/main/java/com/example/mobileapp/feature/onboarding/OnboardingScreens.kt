package com.example.mobileapp.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.mobileapp.domain.Onboarding
import com.example.mobileapp.domain.OnboardingOrder
import com.example.mobileapp.domain.OnboardingQuery
import com.example.mobileapp.domain.OnboardingStatus
import com.example.mobileapp.domain.StaffOnboarding
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun <T> OnboardingListScreen(
    load: suspend (Int, OnboardingQuery) -> AuthResult<AccountPage<T>>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    row: @Composable (T) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var submittedSearch by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<OnboardingStatus?>(null) }
    var order by rememberSaveable { mutableStateOf(OnboardingOrder.Earliest) }
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val query = OnboardingQuery(submittedSearch, status, order)
    key(query) {
        DirectoryPage(
            R.string.onboarding_title, R.string.onboarding_empty, { page -> load(page, query) },
            onBack, onLocalPermission, refreshKey = revision, backLabel = R.string.appearance_back,
            header = {
                AuthTextField(search, { search = it.take(128) }, R.string.onboarding_search, false, null)
                AuthButton(R.string.vacancies_find, OnboardingQuery(search).valid) {
                    submittedSearch = search.trim()
                    revision++
                }
                StaffPicker(R.string.onboarding_status, status, listOf(null) + OnboardingStatus.entries,
                    { it?.let(::onboardingStatusLabel) ?: R.string.onboarding_all_status }) { status = it }
                StaffPicker(R.string.vacancies_order, order, OnboardingOrder.entries,
                    { if (it == OnboardingOrder.Earliest) R.string.onboarding_earliest else R.string.onboarding_latest }) { order = it }
            },
            row = row,
        )
    }
}

@Composable
internal fun OnboardingCard(item: Onboarding, label: Int, onOpen: (() -> Unit)?) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OnboardingSummary(item)
            if (onOpen != null) AuthTextAction(label, onClick = onOpen)
        }
    }
}

@Composable
internal fun StaffOnboardingDetailScreen(
    load: suspend () -> AuthResult<StaffOnboarding>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
    onApplication: ((UUID) -> Unit)? = null,
    onChecklist: (() -> Unit)? = null,
) {
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val result = key(revision) {
        val response by produceState<AuthResult<StaffOnboarding>?>(null) { value = load() }
        response
    }
    AuthPage(R.string.onboarding_detail, result == null) {
        when (result) {
            is AuthResult.Success -> {
                OnboardingSummary(result.value.summary)
                Text(stringResource(R.string.templates_version, result.value.version))
                onApplication?.let { open ->
                    AuthTextAction(R.string.offer_open_application) { open(result.value.summary.applicationId) }
                }
                onChecklist?.let { AuthButton(R.string.onboarding_checklist, onClick = it) }
                AuthTextAction(R.string.staff_reload) { revision++ }
            }
            is AuthResult.Failure -> {
                AuthFailure(result, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { revision++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
private fun OnboardingSummary(item: Onboarding) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    Text(item.vacancyTitle, style = MaterialTheme.typography.titleMedium)
    Text(stringResource(onboardingStatusLabel(item.status)))
    Text(stringResource(R.string.onboarding_start_date, dateFormat.format(item.startDate)))
}

internal fun onboardingStatusLabel(status: OnboardingStatus): Int = when (status) {
    OnboardingStatus.Planned -> R.string.onboarding_planned
    OnboardingStatus.InProgress -> R.string.onboarding_in_progress
    OnboardingStatus.Ready -> R.string.onboarding_ready
    OnboardingStatus.Started -> R.string.onboarding_started
    OnboardingStatus.NoShow -> R.string.onboarding_no_show
    OnboardingStatus.Cancelled -> R.string.onboarding_cancelled
}
