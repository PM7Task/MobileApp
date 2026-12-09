package com.example.mobileapp.domain

import java.util.UUID

internal enum class EmploymentType(val wireName: String) {
    FullTime("fullTime"), PartTime("partTime"), Contract("contract"), Internship("internship"), Temporary("temporary"),
}

internal enum class VacancyOrder(val wireName: String?) {
    Recent(null), Oldest("updatedAt"), Title("title"), ReverseTitle("-title"),
}

internal data class VacancyQuery(
    val search: String = "",
    val location: String = "",
    val employmentType: EmploymentType? = null,
    val order: VacancyOrder = VacancyOrder.Recent,
)

internal data class VacancySummary(
    val id: UUID,
    val title: String,
    val company: String,
    val location: String,
    val employmentType: EmploymentType,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
)

internal data class VacancyDetails(
    val summary: VacancySummary,
    val description: String,
    val requirements: List<String>,
    val responsibilities: List<String>,
    val criteria: List<String>,
)

internal data class CachedVacancy(val id: UUID, val title: String, val company: String)

internal sealed interface VacancyCatalog {
    data class Live(val page: AccountPage<VacancySummary>) : VacancyCatalog
    data class Saved(
        val items: List<CachedVacancy>, val savedAtMillis: Long, val expiresAtMillis: Long,
        val fallback: AuthResult.Failure,
    ) : VacancyCatalog
}

internal interface PublicVacancyRepository {
    suspend fun catalog(query: VacancyQuery, page: Int): AuthResult<VacancyCatalog>
    suspend fun vacancy(id: UUID): AuthResult<VacancyDetails>
}
