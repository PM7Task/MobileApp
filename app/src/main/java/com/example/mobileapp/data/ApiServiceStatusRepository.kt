package com.example.mobileapp.data

import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.domain.ServiceStatusRepository
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ApiServiceStatusRepository(
    private val api: HealthApi?,
    private val hasNetwork: () -> Boolean,
) : ServiceStatusRepository {
    override suspend fun check(): ServiceStatus = withContext(Dispatchers.IO) {
        if (api == null) return@withContext ServiceStatus.NotConfigured
        try {
            val response = api.liveness()
            response.errorBody()?.close()
            when (response.code()) {
                200 -> response.body()?.use { body ->
                    val isPlainText = body.contentType()?.let {
                        it.type == "text" && it.subtype == "plain"
                    } == true
                    val source = body.source()
                    if (isPlainText && !source.request(8) && source.readUtf8() == "Healthy") {
                        ServiceStatus.Available
                    } else {
                        ServiceStatus.UnexpectedResponse
                    }
                } ?: ServiceStatus.UnexpectedResponse
                429 -> ServiceStatus.RateLimited
                in 500..599 -> ServiceStatus.ServiceError
                else -> ServiceStatus.UnexpectedResponse
            }
        } catch (_: InterruptedIOException) {
            ServiceStatus.Timeout
        } catch (_: IOException) {
            if (hasNetwork()) ServiceStatus.ConnectionError else ServiceStatus.Offline
        }
    }
}
