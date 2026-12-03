package com.example.mobileapp

import com.example.mobileapp.domain.AuthField
import com.example.mobileapp.feature.auth.FieldError
import com.example.mobileapp.feature.auth.membershipUuid
import com.example.mobileapp.feature.auth.validateAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    @Test
    fun candidateRegistrationEnforcesFieldLimitsAndDoesNotRequireStaffId() {
        assertEquals(
            mapOf(
                AuthField.Email to FieldError.Email,
                AuthField.Password to FieldError.PasswordLength,
                AuthField.DisplayName to FieldError.DisplayName,
            ),
            validateAuth("bad@@example.test", " short ", " ", null),
        )
        assertEquals(emptyMap<AuthField, FieldError>(), validateAuth(" candidate@example.test ", "Aa9!" + "x".repeat(124), "Candidate", null))
    }

    @Test
    fun loginValidatesOptionalCanonicalMembershipAndKeepsShortExistingPasswords() {
        assertNull(membershipUuid("1-1-1-1-1"))
        assertEquals(
            mapOf(AuthField.MembershipId to FieldError.MembershipId),
            validateAuth("user@example.test", "existing", null, "1-1-1-1-1"),
        )
        assertEquals(
            emptyMap<AuthField, FieldError>(),
            validateAuth("user@example.test", "existing", null, " B8A0E94B-119F-4931-891E-82A93346BA9B "),
        )
    }
}
