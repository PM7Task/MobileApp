package com.example.mobileapp.feature.candidates

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateMergeReceipt
import com.example.mobileapp.domain.CandidateMergeRequest
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun CandidateMergeScreen(
    firstId: UUID,
    secondId: UUID,
    load: suspend (UUID) -> AuthResult<RecruitingCandidateCard>,
    merge: suspend (CandidateMergeRequest) -> AuthResult<CandidateMergeReceipt>,
    onBack: () -> Unit,
    onMerged: (UUID) -> Unit,
    onLocalPermission: () -> Unit,
) {
    var first by remember { mutableStateOf<RecruitingCandidateCard?>(null) }
    var second by remember { mutableStateOf<RecruitingCandidateCard?>(null) }
    var reverse by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    var receipt by remember { mutableStateOf<CandidateMergeReceipt?>(null) }
    val coroutine = rememberCoroutineScope()

    LaunchedEffect(firstId, secondId, revision) {
        loading = true
        first = null
        second = null
        failure = null
        when (val left = load(firstId)) {
            is AuthResult.Failure -> failure = left
            is AuthResult.Success -> when (val right = load(secondId)) {
                is AuthResult.Failure -> failure = right
                is AuthResult.Success -> {
                    first = left.value
                    second = right.value
                    if (revision == 0) reverse = right.value.origin != CandidateOrigin.StaffIntake &&
                        left.value.origin == CandidateOrigin.StaffIntake
                }
            }
        }
        loading = false
    }

    val source = if (reverse) first else second
    val target = if (reverse) second else first
    val cleanReason = reason.trim()
    val ready = source?.origin == CandidateOrigin.StaffIntake && source.version != null && target?.version != null
    val stale = failure?.issue in setOf(AuthIssue.Conflict, AuthIssue.NotFound, AuthIssue.Forbidden)
    val result = receipt
    BackHandler {
        if (!saving) {
            if (result == null) onBack() else onMerged(result.targetId)
        }
    }
    AuthPage(R.string.candidate_merge_review, loading || saving) {
        if (result != null) {
            Text(stringResource(R.string.candidate_merge_success, result.applicationsMoved))
            AuthButton(R.string.candidate_merge_open_target) { onMerged(result.targetId) }
        } else {
            if (failure?.issue == AuthIssue.Conflict) {
                Text(stringResource(R.string.candidate_merge_stale), color = MaterialTheme.colorScheme.error)
            } else AuthFailure(failure, onLocalPermission)
            if (failure != null) AuthTextAction(R.string.staff_reload, !saving && !loading) {
                loading = true
                revision++
            }

            if (source != null && target != null) {
                Text(stringResource(R.string.candidate_merge_target, target.name), style = MaterialTheme.typography.titleMedium)
                MergeCandidateSummary(target)
                Text(stringResource(R.string.candidate_merge_source, source.name), style = MaterialTheme.typography.titleMedium)
                MergeCandidateSummary(source)
                if (target.origin == CandidateOrigin.StaffIntake) {
                    AuthTextAction(R.string.candidate_merge_swap, !saving && !loading) {
                        reverse = !reverse
                        if (!stale) failure = null
                    }
                }
                if (source.version == null || target.version == null) {
                    Text(stringResource(R.string.candidate_merge_missing_versions))
                } else if (source.origin != CandidateOrigin.StaffIntake) {
                    Text(stringResource(R.string.candidate_merge_source_rule))
                }
                OutlinedTextField(
                    value = reason, onValueChange = { reason = it.take(1000) }, modifier = Modifier.fillMaxWidth(),
                    enabled = !saving && !loading, label = { Text(stringResource(R.string.candidate_merge_reason)) },
                )
                AuthButton(R.string.candidate_merge_action, ready && !loading && !saving && !stale &&
                    cleanReason.isNotEmpty() && '\u0000' !in cleanReason) { confirm = true }
            }
            AuthTextAction(R.string.appearance_back, !saving, onBack)
        }
    }
    val fromVersion = source?.version
    val toVersion = target?.version
    if (confirm && source != null && target != null && fromVersion != null && toVersion != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirm = false },
            title = { Text(stringResource(R.string.candidate_merge_action)) },
            text = { Text(stringResource(R.string.candidate_merge_confirm, source.name, target.name)) },
            dismissButton = { AuthTextAction(R.string.auth_cancel, !saving) { confirm = false } },
            confirmButton = {
                AuthTextAction(R.string.staff_confirm, !saving) {
                    if (saving) return@AuthTextAction
                    saving = true
                    failure = null
                    coroutine.launch {
                        try {
                            when (val response = merge(CandidateMergeRequest(source.id, target.id, fromVersion, toVersion, cleanReason))) {
                                is AuthResult.Success -> receipt = response.value
                                is AuthResult.Failure -> failure = response
                            }
                        } finally {
                            confirm = false
                            saving = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun MergeCandidateSummary(candidate: RecruitingCandidateCard) {
    Text(stringResource(R.string.recruiting_candidates_since, applicationDate(candidate.createdAt)))
    Text(stringResource(R.string.recruiting_candidates_count, candidate.applicationCount))
    Text(stringResource(R.string.candidate_merge_record, candidate.id.toString()))
}
