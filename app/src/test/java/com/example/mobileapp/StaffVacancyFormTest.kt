package com.example.mobileapp

import com.example.mobileapp.feature.vacancies.VacancyFormInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StaffVacancyFormTest {
    @Test
    fun contentAndSalaryAreValidatedBeforeSubmission() {
        val input = VacancyFormInput(
            title = " Engineer ", location = "Almaty", manager = "14c39477-3d67-42fd-a496-8c5efe10219b",
            requirements = " Kotlin\n\n Compose ", minSalary = "100", maxSalary = "150", currency = "kzt",
        )
        val payload = input.payload()
        assertNotNull(payload)
        assertEquals("Engineer", payload?.title)
        assertEquals("KZT", payload?.currency)
        assertEquals(listOf("Kotlin", "Compose"), payload?.requirements)
        assertNull(input.copy(maxSalary = "90").payload())
        assertNull(input.copy(currency = "").payload())
        assertNull(input.copy(manager = "1-1-1-1-1").payload())
        assertNull(input.copy(criteria = "a".repeat(1001)).payload())
    }
}
