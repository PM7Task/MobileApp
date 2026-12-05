package com.example.mobileapp.feature.applications

import androidx.activity.compose.BackHandler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.RecruitingCandidate
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.VacancyPublication
import com.example.mobileapp.feature.account.DirectoryPage
import com.example.mobileapp.feature.auth.AuthButton
import com.example.mobileapp.feature.auth.AuthFailure
import com.example.mobileapp.feature.auth.AuthPage
import com.example.mobileapp.feature.auth.AuthTextAction
import com.example.mobileapp.feature.auth.AuthTextField
import com.example.mobileapp.feature.auth.FieldError
import com.example.mobileapp.feature.auth.validEmail
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
internal fun RecruitingCandidateScreen(
    vacancyTitle: String,
    loadPublications: suspend (Int) -> AuthResult<AccountPage<VacancyPublication>>,
    register: suspend (String, String) -> AuthResult<RecruitingCandidate>,
    apply: suspend (RecruitingCandidate, UUID?) -> AuthResult<StaffApplication>,
    onApplied: (UUID) -> Unit,
    onApplications: () -> Unit,
    onBack: () -> Unit,
    onLocalPermission: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var candidate by remember { mutableStateOf<RecruitingCandidate?>(null) }
    var placement by remember { mutableStateOf<VacancyPublication?>(null) }
    var pickingPlacement by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<AuthResult.Failure?>(null) }
    val coroutine = rememberCoroutineScope()
    val storedCandidate = candidate
    BackHandler(working || pickingPlacement) {
        if (!working) pickingPlacement = false
    }
    if (pickingPlacement) {
        DirectoryPage(
            R.string.intake_pick_publication, R.string.intake_empty_publications,
            { page ->
                when (val result = loadPublications(page)) {
                    is AuthResult.Success -> AuthResult.Success(result.value.copy(items = result.value.items.filter { it.endedAt == null }))
                    is AuthResult.Failure -> result
                }
            },
            { pickingPlacement = false }, onLocalPermission,
            header = {
                AuthTextAction(R.string.intake_no_publication) {
                    placement = null
                    failure = null
                    pickingPlacement = false
                }
            },
        ) { publication ->
            HorizontalDivider()
            Text(publication.source)
            Text(publication.url)
            AuthTextAction(R.string.intake_select_placement) {
                placement = publication
                failure = null
                pickingPlacement = false
            }
        }
        return
    }

    val cleanName = name.trim()
    val cleanEmail = email.trim()
    val nameValid = cleanName.length in 1..160 && name.none(::invalidContactCharacter)
    val emailValid = validEmail(cleanEmail) && email.none(::invalidContactCharacter)
    AuthPage(R.string.intake_title, working) {
        Text(vacancyTitle)
        when (failure?.issue) {
            AuthIssue.InvalidVacancyTransition, AuthIssue.NotFound -> Text(stringResource(R.string.intake_vacancy_unavailable))
            AuthIssue.ApplicationExists -> Text(stringResource(R.string.intake_application_exists))
            else -> AuthFailure(failure, onLocalPermission)
        }
        if (storedCandidate == null) {
            Text(stringResource(R.string.intake_intro))
            AuthTextField(name, { name = it; failure = null }, R.string.auth_name, working,
                if (name.isNotEmpty() && !nameValid) FieldError.DisplayName else null)
            AuthTextField(email, { email = it; failure = null }, R.string.auth_email, working,
                if (email.isNotEmpty() && !emailValid) FieldError.Email else null, KeyboardType.Email)
            AuthButton(R.string.intake_save_candidate, !working && nameValid && emailValid) {
                if (working) return@AuthButton
                working = true
                failure = null
                coroutine.launch {
                    try {
                        when (val result = register(cleanName, cleanEmail)) {
                            is AuthResult.Success -> {
                                candidate = result.value
                                name = ""
                                email = ""
                            }
                            is AuthResult.Failure -> failure = result
                        }
                    } finally {
                        working = false
                    }
                }
            }
        } else {
            Text(stringResource(R.string.intake_saved, storedCandidate.displayName))
            Text(placement?.source ?: stringResource(R.string.intake_no_publication))
            AuthTextAction(R.string.intake_pick_publication, !working) { pickingPlacement = true }
            if (failure?.issue in setOf(AuthIssue.ApplicationExists, AuthIssue.IdempotencyConflict)) {
                AuthButton(R.string.staff_applications_title, !working, onApplications)
            } else {
                AuthButton(R.string.intake_create_application, !working && failure?.issue != AuthIssue.InvalidPublication) {
                    if (working) return@AuthButton
                    working = true
                    failure = null
                    coroutine.launch {
                        try {
                            when (val result = apply(storedCandidate, placement?.id)) {
                                is AuthResult.Success -> onApplied(result.value.id)
                                is AuthResult.Failure -> failure = result
                            }
                        } finally {
                            working = false
                        }
                    }
                }
            }
        }
        AuthTextAction(R.string.appearance_back, !working, onBack)
    }
}

internal fun invalidContactCharacter(character: Char): Boolean = character < ' ' || character == '\u007F'
