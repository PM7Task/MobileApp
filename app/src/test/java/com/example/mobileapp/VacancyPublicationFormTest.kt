package com.example.mobileapp

import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.feature.vacancies.PublicationInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VacancyPublicationFormTest {
    @Test
    fun validatesPublishedSourceWebUrlAndOptionalCost() {
        val input = PublicationInput("job-board-2", "https://example.test/job?ref=1", "2500", "KZT")
        assertTrue(input.valid)
        assertEquals(PublicationCost(2500, "KZT"), input.cost)
        assertTrue(input.copy(amount = "", currency = "").valid)
        assertFalse(input.copy(source = "Job--Board").valid)
        assertFalse(input.copy(url = "https://user:password@example.test/job").valid)
        assertFalse(input.copy(url = "https:example.test").valid)
        assertFalse(input.copy(url = "file://example.test/job").valid)
        assertFalse(input.copy(amount = "9223372036854775808").valid)
        assertFalse(input.copy(amount = "0", currency = "").valid)
    }
}
