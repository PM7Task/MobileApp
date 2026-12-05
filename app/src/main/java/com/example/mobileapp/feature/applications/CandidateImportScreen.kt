package com.example.mobileapp.feature.applications

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.mobileapp.R
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.domain.CandidateImportOutcome
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CandidateImportScreen(
    vacancyTitle: String,
    submit: suspend (List<CandidateImportEntry>) -> AuthResult<List<CandidateImportOutcome>>,
    onApplications: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    val resolver = LocalContext.current.contentResolver
    val coroutine = rememberCoroutineScope()
    var csv by remember { mutableStateOf<CandidateCsv?>(null) }
    var working by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<Map<Int, CandidateImportOutcome>?>(null) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !working) {
            working = true
            csv = null
            report = null
            failure = null
            coroutine.launch {
                try {
                    csv = readCandidateCsv(resolver, uri)
                } finally {
                    working = false
                }
            }
        }
    }
    val rows = (csv as? CandidateCsv.Rows)?.rows.orEmpty()
    val valid = rows.mapNotNull { row -> row.entry?.let { row.number to it } }
    val completed = report
    BackHandler(working) {}
    AuthPage(R.string.candidate_import_title, working) {
        Text(vacancyTitle, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.candidate_import_format))
        AuthTextAction(R.string.candidate_import_choose, !working) { picker.launch(arrayOf("*/*")) }
        if (csv is CandidateCsv.Failure) {
            Text(stringResource(csvIssueLabel((csv as CandidateCsv.Failure).issue)), color = MaterialTheme.colorScheme.error)
        }
        AuthFailure(failure, onLocalPermission)
        if (rows.isNotEmpty()) {
            if (completed == null) {
                Text(stringResource(R.string.candidate_import_preview, valid.size, rows.size - valid.size))
                AuthButton(R.string.candidate_import_send, !working && valid.isNotEmpty()) {
                    if (working) return@AuthButton
                    working = true
                    failure = null
                    coroutine.launch {
                        try {
                            when (val response = submit(valid.map { it.second })) {
                                is AuthResult.Success -> report = response.value.associateBy { valid[it.row - 1].first }
                                is AuthResult.Failure -> failure = response
                            }
                        } finally {
                            working = false
                        }
                    }
                }
            } else {
                val succeeded = completed.values.count { it.errorCode == null }
                Text(stringResource(R.string.candidate_import_result, succeeded, rows.size - succeeded))
                if (succeeded > 0) AuthTextAction(R.string.staff_applications_title, onClick = onApplications)
            }
            for (row in rows) {
                val outcome = completed?.get(row.number)
                HorizontalDivider()
                Text(stringResource(R.string.candidate_import_row, row.number), style = MaterialTheme.typography.labelLarge)
                row.entry?.let { Text(it.displayName); Text(it.email) }
                when {
                    row.issue != null -> Text(stringResource(rowIssueLabel(row.issue)), color = MaterialTheme.colorScheme.error)
                    outcome?.errorCode != null -> Text(stringResource(importErrorLabel(outcome.errorCode)), color = MaterialTheme.colorScheme.error)
                    outcome != null -> Text(stringResource(R.string.candidate_import_created))
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

private const val MAX_CSV_BYTES = 512 * 1024

private suspend fun readCandidateCsv(resolver: ContentResolver, uri: Uri): CandidateCsv = withContext(Dispatchers.IO) {
    try {
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                ensureActive()
                val count = input.read(buffer)
                if (count == -1) break
                if (output.size() + count > MAX_CSV_BYTES) return@withContext CandidateCsv.Failure(CsvIssue.TooLarge)
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: return@withContext CandidateCsv.Failure(CsvIssue.Read)
        val text = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
        parseCandidateCsv(text.toString())
    } catch (_: CharacterCodingException) {
        CandidateCsv.Failure(CsvIssue.Encoding)
    } catch (_: IOException) {
        CandidateCsv.Failure(CsvIssue.Read)
    } catch (_: SecurityException) {
        CandidateCsv.Failure(CsvIssue.Read)
    }
}

private fun csvIssueLabel(issue: CsvIssue): Int = when (issue) {
    CsvIssue.Read -> R.string.candidate_import_read
    CsvIssue.TooLarge -> R.string.candidate_import_too_large
    CsvIssue.Encoding -> R.string.candidate_import_encoding
    CsvIssue.Format -> R.string.candidate_import_invalid_format
    CsvIssue.Header -> R.string.candidate_import_header
    CsvIssue.Empty -> R.string.candidate_import_empty
    CsvIssue.TooManyRows -> R.string.candidate_import_too_many
}

private fun rowIssueLabel(issue: CsvRowIssue): Int = when (issue) {
    CsvRowIssue.Columns -> R.string.candidate_import_columns
    CsvRowIssue.Name -> R.string.auth_error_name
    CsvRowIssue.Email -> R.string.auth_error_email
    CsvRowIssue.Publication -> R.string.candidate_import_publication
}

private fun importErrorLabel(code: String): Int = when (code) {
    "invalid_input" -> R.string.auth_invalid_input
    "invalid_publication" -> R.string.intake_invalid_publication
    "candidate_exists" -> R.string.intake_candidate_exists
    "application_exists" -> R.string.intake_application_exists
    "idempotency_conflict" -> R.string.applications_key_conflict
    "invalid_transition" -> R.string.intake_vacancy_unavailable
    "not_found" -> R.string.auth_not_found
    "forbidden" -> R.string.auth_forbidden
    else -> R.string.candidate_import_failed_row
}
