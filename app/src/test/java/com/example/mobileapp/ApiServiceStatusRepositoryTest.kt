package com.example.mobileapp

import com.example.mobileapp.data.ApiServiceStatusRepository
import com.example.mobileapp.data.HealthApi
import com.example.mobileapp.domain.ServiceStatus
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

class ApiServiceStatusRepositoryTest {
    private val server = MockWebServer()
    private lateinit var repository: ApiServiceStatusRepository

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().followRedirects(false).build())
            .build()
            .create(HealthApi::class.java)
        repository = ApiServiceStatusRepository(api) { true }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun requestsTheServerLivenessRoute() = runBlocking {
        server.enqueue(MockResponse().setHeader("Content-Type", "text/plain; charset=utf-8").setBody("Healthy"))
        assertEquals(ServiceStatus.Available, repository.check())
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/health/live", request.path)
    }

    @Test
    fun distinguishesUnexpectedContentRateLimitAndServerError() = runBlocking {
        server.enqueue(MockResponse().setHeader("Content-Type", "text/html").setBody("Healthy"))
        server.enqueue(MockResponse().setHeader("Content-Type", "text/plain").setBody("Healthy?"))
        server.enqueue(MockResponse().setResponseCode(429))
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(ServiceStatus.UnexpectedResponse, repository.check())
        assertEquals(ServiceStatus.UnexpectedResponse, repository.check())
        assertEquals(ServiceStatus.RateLimited, repository.check())
        assertEquals(ServiceStatus.ServiceError, repository.check())
    }

    @Test
    fun doesNotFollowARedirectToAnotherService() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "/login"))
        assertEquals(ServiceStatus.UnexpectedResponse, repository.check())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun reportsAnUnconfiguredBuildWithoutUsingTheNetwork() = runBlocking {
        val unconfigured = ApiServiceStatusRepository(api = null) { false }
        assertEquals(ServiceStatus.NotConfigured, unconfigured.check())
        assertEquals(0, server.requestCount)
    }
}
