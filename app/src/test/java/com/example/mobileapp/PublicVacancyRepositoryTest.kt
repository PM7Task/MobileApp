package com.example.mobileapp

import com.example.mobileapp.core.database.PublicListing
import com.example.mobileapp.core.database.PublicListingsDao
import com.example.mobileapp.data.ApiPublicVacancyRepository
import com.example.mobileapp.data.PublicVacancyApi
import com.example.mobileapp.data.apiTransport
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyOrder
import com.example.mobileapp.domain.VacancyQuery
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PublicVacancyRepositoryTest {
    @get:Rule val server = MockWebServer()
    private val dao = MemoryListings()
    private var now = 100L
    private val api by lazy {
        val transport = checkNotNull(apiTransport(server.url("/").toString(), Json { ignoreUnknownKeys = true }))
        transport.create(PublicVacancyApi::class.java)
    }
    private fun repository() = ApiPublicVacancyRepository(api, dao, "https://example.test", Dispatchers.IO, { now }) { true }

    @Test
    fun catalogAndDetailUseAnonymousPublicRoutesAndTypedFilters() = runTest {
        val repo = repository()
        server.enqueue(listResponse(summary()))
        val filters = VacancyQuery("Android", "Almaty", EmploymentType.FullTime, VacancyOrder.Title)
        val catalog = (repo.catalog(filters, 1) as AuthResult.Success).value as VacancyCatalog.Live
        assertEquals(EmploymentType.FullTime, catalog.page.items.single().employmentType)
        val request = server.takeRequest()
        assertEquals("/api/v1/public/vacancies?page=1&search=Android&location=Almaty&employmentType=fullTime&sort=title", request.path)
        assertNull(request.getHeader("Authorization"))
        assertEquals(emptyList<PublicListing>(), dao.items)

        server.enqueue(MockResponse().setBody(summary().dropLast(1) +
            ""","description":"Synthetic description","requirements":["Kotlin"],"responsibilities":[],"criteria":[]}""",
        ))
        val details = (repo.vacancy(ID) as AuthResult.Success).value
        assertEquals(listOf("Kotlin"), details.requirements)
        val detail = server.takeRequest()
        assertEquals("/api/v1/public/vacancies/$ID", detail.path)
        assertNull(detail.getHeader("Authorization"))
    }

    @Test
    fun defaultFirstPageHasTimeLimitedFallbackAndSuccessfulEmptyPageClearsIt() = runTest {
        val repo = repository()
        server.enqueue(listResponse(summary()))
        repo.catalog(VacancyQuery(), 1)
        server.enqueue(MockResponse().setResponseCode(503))
        val saved = (repo.catalog(VacancyQuery(), 1) as AuthResult.Success).value as VacancyCatalog.Saved
        assertEquals(ID, saved.items.single().id)
        assertEquals(now, saved.savedAtMillis)
        assertEquals(now + 15 * 60 * 1000L, saved.expiresAtMillis)
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), saved.fallback)

        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), repo.catalog(VacancyQuery(location = "Almaty"), 1))
        now += 15 * 60 * 1000L
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), repo.catalog(VacancyQuery(), 1))

        server.enqueue(listResponse(summary()))
        repo.catalog(VacancyQuery(), 1)
        server.enqueue(listResponse(""))
        repo.catalog(VacancyQuery(), 1)
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(AuthResult.Failure(AuthIssue.Unavailable), repo.catalog(VacancyQuery(), 1))
    }

    @Test
    fun snapshotUsesServerPositionsAndRejectsDuplicateResponseIds() = runTest {
        val repo = repository()
        val other = UUID(0, 697)
        val first = summary().replace("Engineer", "Zebra")
        val second = summary().replace(ID.toString(), other.toString()).replace("Engineer", "Alpha")
        fun page(items: String) = MockResponse().setBody("""{"items":[$items],"page":1,"pageSize":20,"total":2}""")
        server.enqueue(page("$first,$second"))
        repo.catalog(VacancyQuery(), 1)
        assertEquals(listOf(0, 1), dao.items.map(PublicListing::position))
        server.enqueue(page("$second,$second"))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repo.catalog(VacancyQuery(), 1))
        server.enqueue(MockResponse().setResponseCode(503))
        val saved = (repo.catalog(VacancyQuery(), 1) as AuthResult.Success).value as VacancyCatalog.Saved
        assertEquals(listOf(ID, other), saved.items.map { it.id })
    }

    @Test
    fun unpublishedVacancyIsRejectedByThePublicClient() = runTest {
        server.enqueue(listResponse(summary().replace("published", "draft")))
        assertEquals(AuthResult.Failure(AuthIssue.Unexpected), repository().catalog(VacancyQuery(), 1))
        assertEquals(emptyList<PublicListing>(), dao.items)
    }

    private fun summary() =
        """{"id":"$ID","title":"Engineer","companyName":"Synthetic","location":"Almaty","employmentType":"fullTime","salaryMinMinor":"10000","salaryMaxMinor":null,"currency":"KZT","status":"published"}"""

    private fun listResponse(items: String) =
        MockResponse().setBody("""{"items":[$items],"page":1,"pageSize":20,"total":${if (items.isBlank()) 0 else 1}}""")

    private class MemoryListings : PublicListingsDao {
        var items = emptyList<PublicListing>()
        override suspend fun upsert(listings: List<PublicListing>) { items = items + listings }
        override suspend fun fresh(origin: String, now: Long) = items.filter { it.origin == origin && it.expiresAtMillis > now }
        override suspend fun clearOrigin(origin: String) { items = items.filterNot { it.origin == origin } }
        override suspend fun prune(now: Long) { items = items.filter { it.expiresAtMillis > now } }
    }

    private companion object {
        val ID = UUID.fromString("14c39477-3d67-42fd-a496-8c5efe10219b")
    }
}
