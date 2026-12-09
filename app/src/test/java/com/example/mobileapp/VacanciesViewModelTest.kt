package com.example.mobileapp

import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CachedVacancy
import com.example.mobileapp.domain.PublicVacancyRepository
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyDetails
import com.example.mobileapp.domain.VacancyQuery
import com.example.mobileapp.feature.vacancies.VacanciesViewModel
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VacanciesViewModelTest {
    @Test
    fun openSnapshotExpiresWithoutAnotherRequestAndRetryCanRestoreLiveList() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val failure = AuthResult.Failure(AuthIssue.Unavailable)
            val now = System.currentTimeMillis()
            val saved = AuthResult.Success(VacancyCatalog.Saved(
                listOf(CachedVacancy(UUID(0, 3), "Saved vacancy", "Example")),
                now - 600_000, now + 300_000, failure,
            ))
            val live = AuthResult.Success(VacancyCatalog.Live(AccountPage(emptyList(), 1, 20, 0)))
            var calls = 0
            val repository = object : PublicVacancyRepository {
                override suspend fun catalog(query: VacancyQuery, page: Int): AuthResult<VacancyCatalog> {
                    calls++
                    return if (calls == 1) saved else live
                }

                override suspend fun vacancy(id: UUID): AuthResult<VacancyDetails> = failure
            }
            val model = VacanciesViewModel(repository)
            model.open()
            runCurrent()
            assertEquals(saved, model.catalog.value.result)
            advanceTimeBy(200_000)
            assertEquals(saved, model.catalog.value.result)
            advanceTimeBy(100_001)
            runCurrent()
            assertEquals(failure, model.catalog.value.result)
            assertEquals(1, calls)

            model.reload()
            runCurrent()
            assertEquals(live, model.catalog.value.result)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
