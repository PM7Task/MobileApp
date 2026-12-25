package com.example.mobileapp.feature.analytics

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.HiringFunnel
import com.example.mobileapp.domain.HiringOverview
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.feature.applications.stageLabel
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.offers.parseOfferDate
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@Composable
internal fun HiringAnalyticsScreen(
    loadOverview: suspend (HiringAnalyticsFilter) -> AuthResult<HiringOverview>,
    loadFunnel: suspend (HiringAnalyticsFilter) -> AuthResult<HiringFunnel>,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val defaultTo = remember { LocalDate.now(ZoneOffset.UTC).plusDays(1) }
    val defaults = remember(defaultTo) { arrayListOf(defaultTo.minusDays(30).toString(), defaultTo.toString(), "", "", "") }
    var fields by rememberSaveable { mutableStateOf<List<String>>(defaults) }
    var applied by rememberSaveable { mutableStateOf<List<String>>(defaults) }
    var refresh by remember { mutableIntStateOf(0) }
    val proposed = remember(fields) { fields.toFilter() }
    val filter = remember(applied) { requireNotNull(applied.toFilter()) }
    val labels = listOf(R.string.analytics_from, R.string.analytics_to, R.string.analytics_department,
        R.string.analytics_vacancy, R.string.analytics_source)

    key(filter, refresh) {
        val overview by produceState<AuthResult<HiringOverview>?>(null) { value = loadOverview(filter) }
        val funnel by produceState<AuthResult<HiringFunnel>?>(null) { value = loadFunnel(filter) }
        AuthPage(R.string.analytics_title, overview == null || funnel == null) {
            Text(stringResource(R.string.analytics_dates_hint))
            labels.forEachIndexed { index, label ->
                AuthTextField(fields[index], { value ->
                    fields = ArrayList(fields).apply { set(index, value.take(if (index < 2) 10 else 36)) }
                }, label, false, null)
            }
            if (proposed == null) Text(stringResource(R.string.analytics_invalid_filters))
            AuthButton(R.string.analytics_apply, proposed != null) {
                applied = ArrayList(fields)
                refresh++
            }
            Text(stringResource(R.string.analytics_applied_period,
                filter.from.atOffset(ZoneOffset.UTC).toLocalDate().toString(),
                filter.to.atOffset(ZoneOffset.UTC).toLocalDate().toString()))
            if (overview is AuthResult.Failure || funnel is AuthResult.Failure) {
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            Text(stringResource(R.string.analytics_overview), style = MaterialTheme.typography.titleLarge)
            when (val result = overview) {
                is AuthResult.Success -> Overview(result.value)
                is AuthResult.Failure -> AuthFailure(result, onLocalPermission)
                null -> Unit
            }
            Text(stringResource(R.string.analytics_funnel), style = MaterialTheme.typography.titleLarge)
            when (val result = funnel) {
                is AuthResult.Success -> Funnel(result.value)
                is AuthResult.Failure -> AuthFailure(result, onLocalPermission)
                null -> Unit
            }
            AuthTextAction(R.string.appearance_back, onClick = onBack)
        }
    }
}

@Composable
private fun Overview(overview: HiringOverview) {
    Text(stringResource(R.string.analytics_applications, formattedCount(overview.applications)))
    Text(stringResource(R.string.analytics_hired, formattedCount(overview.hired)))
    Text(stringResource(R.string.analytics_rejected, formattedCount(overview.rejected)))
    Text(stringResource(R.string.analytics_withdrawn, formattedCount(overview.withdrawn)))
    Text(stringResource(R.string.analytics_hire_rate, formattedRate(overview.hireRate)))
    Text(stringResource(R.string.analytics_overview_definition))
}

@Composable
private fun Funnel(funnel: HiringFunnel) {
    Text(stringResource(R.string.analytics_funnel_definition))
    if (funnel.applications == 0L) Text(stringResource(R.string.analytics_empty))
    funnel.stages.forEach { row ->
        Text(stringResource(stageLabel(row.stage)), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.analytics_reached, formattedCount(row.reached)))
        if (funnel.applications > 0) {
            val fraction = (row.reached.toDouble() / funnel.applications).coerceIn(0.0, 1.0).toFloat()
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        }
        val previous = row.previousReached
        if (previous != null) Text(stringResource(R.string.analytics_conversion, formattedRate(row.conversion), formattedCount(previous)))
    }
    Text(stringResource(R.string.analytics_rejected, formattedCount(funnel.rejected)))
    Text(stringResource(R.string.analytics_withdrawn, formattedCount(funnel.withdrawn)))
}

@Composable
private fun formattedRate(rate: Double?): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 } }
    return rate?.let(format::format) ?: stringResource(R.string.analytics_no_rate)
}

@Composable
private fun formattedCount(count: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    return format.format(count)
}

private fun List<String>.toFilter(): HiringAnalyticsFilter? {
    val from = parseOfferDate(this[0]) ?: return null
    val to = parseOfferDate(this[1]) ?: return null
    val ids = drop(2).map { value ->
        if (value.isBlank()) null else runCatching { parseUuid(value.trim()) }.getOrNull() ?: return null
    }
    return HiringAnalyticsFilter(from.atStartOfDay().toInstant(ZoneOffset.UTC), to.atStartOfDay().toInstant(ZoneOffset.UTC),
        ids[0], ids[1], ids[2]).takeIf { it.valid }
}
