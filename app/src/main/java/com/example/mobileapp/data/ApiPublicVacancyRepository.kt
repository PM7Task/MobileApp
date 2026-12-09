package com.example.mobileapp.data

import com.example.mobileapp.core.database.PublicListing
import com.example.mobileapp.core.database.PublicListingsDao
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CachedVacancy
import com.example.mobileapp.domain.EmploymentType
import com.example.mobileapp.domain.PublicVacancyRepository
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyDetails
import com.example.mobileapp.domain.VacancyQuery
import com.example.mobileapp.domain.VacancySummary
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.Response

internal class ApiPublicVacancyRepository(
    private val api: PublicVacancyApi?,
    private val dao: PublicListingsDao,
    private val origin: String,
    private val io: CoroutineDispatcher,
    private val now: () -> Long,
    private val canReachServer: () -> Boolean,
) : PublicVacancyRepository {
    override suspend fun catalog(query: VacancyQuery, page: Int): AuthResult<VacancyCatalog> = withContext(io) {
        val cacheable = query == VacancyQuery() && page == 1
        when (val result = request { catalog(page, query.search.ifBlank { null }, query.location.ifBlank { null }, query.employmentType?.wireName, query.order.wireName) }
            .mapVacancy { wire ->
                require(wire.page == page && wire.pageSize in 1..100 && wire.total >= 0)
                val items = wire.items.map(VacancyResponse::summary)
                require(items.size <= wire.pageSize && items.size <= wire.total && items.distinctBy(VacancySummary::id).size == items.size)
                AccountPage(items, wire.page, wire.pageSize, wire.total)
            }
        ) {
            is AuthResult.Success -> {
                if (cacheable) optionalCache {
                    val expiry = now() + CACHE_TTL_MS
                    val records = result.value.items.mapIndexed { position, item ->
                        PublicListing(origin, item.id.toString(), item.title, item.company, expiry, position)
                    }
                    dao.replaceSnapshot(origin, records)
                }
                AuthResult.Success(VacancyCatalog.Live(result.value))
            }
            is AuthResult.Failure -> {
                if (!cacheable || result.issue !in cacheFallbackIssues) return@withContext result
                val snapshot = optionalCache {
                    val time = now()
                    dao.prune(time)
                    val records = dao.fresh(origin, time)
                    val expiry = records.minOfOrNull(PublicListing::expiresAtMillis) ?: return@optionalCache null
                    val entries = records.map { CachedVacancy(parseUuid(it.id), it.title, it.companyName) }
                    VacancyCatalog.Saved(entries, expiry - CACHE_TTL_MS, expiry, result)
                }
                if (snapshot == null) result else AuthResult.Success(snapshot)
            }
        }
    }

    override suspend fun vacancy(id: UUID): AuthResult<VacancyDetails> = withContext(io) {
        request { vacancy(id.toString()) }.mapVacancy { wire ->
            val summary = wire.summary()
            require(summary.id == id)
            VacancyDetails(
                summary, requireNotNull(wire.description), requireNotNull(wire.requirements),
                requireNotNull(wire.responsibilities), requireNotNull(wire.criteria),
            )
        }
    }

    private suspend fun <T> request(call: suspend PublicVacancyApi.() -> Response<T>): AuthResult<T> {
        if (api == null) return AuthResult.Failure(AuthIssue.NotConfigured)
        if (!canReachServer()) return AuthResult.Failure(AuthIssue.LocalPermission)
        return try {
            val response = api.call()
            if (response.code() == 200) AuthResult.Success(requireNotNull(response.body()))
            else {
                response.errorBody()?.close()
                response.toFailure(null)
            }
        } catch (_: IOException) {
            AuthResult.Failure(AuthIssue.Network)
        } catch (_: IllegalArgumentException) {
            AuthResult.Failure(AuthIssue.Unexpected)
        }
    }

    private suspend fun <T> optionalCache(run: suspend () -> T): T? = try {
        run()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        // Public browsing still works when Android cannot open or write the optional snapshot.
        null
    }

    private companion object {
        const val CACHE_TTL_MS = 15 * 60 * 1000L
        val cacheFallbackIssues = setOf(AuthIssue.Network, AuthIssue.Unavailable)
    }
}

private fun VacancyResponse.summary(): VacancySummary {
    require(status == "published")
    val type = requireNotNull(EmploymentType.entries.firstOrNull { it.wireName == employmentType })
    return VacancySummary(parseUuid(id), title, companyName, location, type, salaryMinMinor, salaryMaxMinor, currency)
}

private inline fun <T, R> AuthResult<T>.mapVacancy(map: (T) -> R): AuthResult<R> = when (this) {
    is AuthResult.Failure -> this
    is AuthResult.Success -> try {
        AuthResult.Success(map(value))
    } catch (_: IllegalArgumentException) {
        AuthResult.Failure(AuthIssue.Unexpected)
    }
}
