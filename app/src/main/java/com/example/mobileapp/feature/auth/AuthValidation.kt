package com.example.mobileapp.feature.auth

import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.domain.parseUuid
import java.util.UUID

internal enum class FieldError { Email, PasswordRequired, PasswordLength, DisplayName, MembershipId, Server }

internal fun validateAuth(
    email: String,
    password: String,
    displayName: String?,
    membershipId: String?,
): Map<AuthField, FieldError> = buildMap {
    val address = email.trim()
    val separator = address.indexOf('@')
    if (address.length > 254 || separator <= 0 || separator == address.lastIndex ||
        separator != address.lastIndexOf('@') || address.any(Char::isWhitespace)
    ) put(AuthField.Email, FieldError.Email)
    when {
        password.isBlank() -> put(AuthField.Password, FieldError.PasswordRequired)
        password.length > 128 || (displayName != null && password.length < 12) ->
            put(AuthField.Password, FieldError.PasswordLength)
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
