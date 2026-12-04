package com.example.mobileapp.feature.auth

import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.parseUuid
import java.util.UUID

internal enum class FieldError { Email, PasswordRequired, PasswordLength, DisplayName, MembershipId, PasswordComplexity, Token, TimeZone, CandidatePhone, ResumeTitle, Server }

internal fun validateAuth(
    email: String,
    password: String,
    displayName: String?,
    membershipId: String?,
): Map<AuthField, FieldError> = buildMap {
    if (!validEmail(email)) put(AuthField.Email, FieldError.Email)
    when {
        password.isBlank() -> put(AuthField.Password, FieldError.PasswordRequired)
        password.length > 128 || (displayName != null && password.length < 12) ->
            put(AuthField.Password, FieldError.PasswordLength)
        displayName != null && !strongPassword(password) -> put(AuthField.Password, FieldError.PasswordComplexity)
    }
    if (displayName != null && (displayName.isBlank() || displayName.trim().length > 160)) {
        put(AuthField.DisplayName, FieldError.DisplayName)
    }
    if (!membershipId.isNullOrBlank() && membershipUuid(membershipId) == null) {
        put(AuthField.MembershipId, FieldError.MembershipId)
    }
}

internal fun membershipUuid(input: String): UUID? = try {
    parseUuid(input.trim())
} catch (_: IllegalArgumentException) {
    null
}

internal fun validEmail(email: String): Boolean {
    val address = email.trim()
    val separator = address.indexOf('@')
    return address.length <= 254 && separator > 0 && separator < address.lastIndex &&
        separator == address.lastIndexOf('@') && address.none(Char::isWhitespace)
}

private fun strongPassword(password: String) =
    password.any { it in 'A'..'Z' } && password.any { it in 'a'..'z' } && password.any { it in '0'..'9' } &&
        password.any { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' }

internal fun validateRecovery(flow: AccountFlow, state: AuthUiState): Map<AuthField, FieldError> = buildMap {
    if (flow == AccountFlow.RequestReset) {
        if (!validEmail(state.value(AuthField.Email))) put(AuthField.Email, FieldError.Email)
        return@buildMap
    }
    if (!state.value(AuthField.Token).trim().matches(Regex("[A-Za-z0-9_-]{43}"))) {
        put(AuthField.Token, FieldError.Token)
    }
    val password = state.value(AuthField.Password)
    when {
        password.isBlank() -> put(AuthField.Password, FieldError.PasswordRequired)
        password.length > 128 || (flow == AccountFlow.Reset && password.length < 12) ->
            put(AuthField.Password, FieldError.PasswordLength)
        flow == AccountFlow.Reset && !strongPassword(password) ->
            put(AuthField.Password, FieldError.PasswordComplexity)
    }
    if (flow == AccountFlow.Invitation && state.value(AuthField.DisplayName).trim().length !in 1..160) {
        put(AuthField.DisplayName, FieldError.DisplayName)
    }
}
