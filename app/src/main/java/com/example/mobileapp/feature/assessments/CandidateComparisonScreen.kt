package com.example.mobileapp.feature.assessments

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateComparison
import com.example.mobileapp.domain.CandidateComparisonQuery
import com.example.mobileapp.feature.account.DirectoryPagination
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.vacancies.StaffPicker
import java.util.UUID

@Composable
internal fun CandidateComparisonScreen(
    load: suspend (Int, CandidateComparisonQuery) -> AuthResult<CandidateComparison>,
    onOpenApplication: (UUID) -> Unit,
    onOpenAssessment: (UUID) -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    var descending by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val result by produceState<AuthResult<CandidateComparison>?>(null, page, applied, descending, refresh) {
        value = null
        value = load(page, CandidateComparisonQuery(applied, descending))
    }
    AuthPage(R.string.comparison_title, result == null) {
        AuthTextField(search, { search = it.take(128) }, R.string.recruiting_candidates_search, false, null)
        StaffPicker(R.string.vacancies_order, descending, listOf(false, true), {
            if (it) R.string.vacancies_reverse_title else R.string.vacancies_title_order
        }) {
            descending = it
            page = 1
        }
        AuthButton(R.string.vacancies_find, '\u0000' !in search) {
            applied = search.trim()
            page = 1
            refresh++
        }
        when (val loaded = result) {
            is AuthResult.Success -> {
                val comparison = loaded.value
                Text(comparison.title, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.templates_version, comparison.template.version))
                if (comparison.candidates.items.isEmpty()) Text(stringResource(R.string.comparison_empty))
                else {
                    Text(stringResource(R.string.comparison_scroll))
                    CandidateComparisonTable(comparison, onOpenApplication, onOpenAssessment)
                }
                DirectoryPagination(comparison.candidates) { page = it }
            }
            is AuthResult.Failure -> {
                AuthFailure(loaded, onLocalPermission)
                AuthTextAction(R.string.auth_retry) { refresh++ }
            }
            null -> Unit
        }
        AuthTextAction(R.string.appearance_back, onClick = onBack)
    }
}

@Composable
private fun CandidateComparisonTable(comparison: CandidateComparison, onOpenApplication: (UUID) -> Unit, onOpenAssessment: (UUID) -> Unit) {
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row {
            ComparisonHeading(stringResource(R.string.comparison_candidate), Modifier.width(176.dp))
            ComparisonHeading(stringResource(R.string.assessment_status), Modifier.width(132.dp))
            comparison.criteria.forEach { ComparisonHeading(it.name, Modifier.width(132.dp)) }
        }
        HorizontalDivider()
        comparison.candidates.items.forEach { row ->
            Row {
                TextButton(onClick = { onOpenApplication(row.applicationId) }, modifier = Modifier.width(176.dp)) {
                    Text(row.displayName)
                }
                val status = stringResource(if (row.status == null) R.string.comparison_no_assessment else assessmentStatusLabel(row.status))
                if (row.assessmentId == null) Text(status, Modifier.width(132.dp).padding(8.dp))
                else TextButton(onClick = { onOpenAssessment(row.assessmentId) }, modifier = Modifier.width(132.dp)) { Text(status) }
                comparison.criteria.forEach { criterion ->
                    val score = row.scores[criterion.id]
                    val label = if (score == null) stringResource(R.string.comparison_no_score)
                    else stringResource(R.string.comparison_score, score, criterion.maxScore)
                    Text(label, Modifier.width(132.dp).padding(8.dp))
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun ComparisonHeading(text: String, modifier: Modifier) {
    Text(text, modifier.padding(8.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
}
