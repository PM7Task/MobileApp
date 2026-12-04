package com.example.mobileapp.data

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
internal class VacancyResponse(
    val id: String,
    val title: String,
    val companyName: String,
    val location: String,
    val employmentType: String,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
    val status: String,
    val description: String? = null,
    val requirements: List<String>? = null,
    val responsibilities: List<String>? = null,
    val criteria: List<String>? = null,
)

internal interface PublicVacancyApi {
    @GET("api/v1/public/vacancies")
    suspend fun catalog(
        @Query("page") page: Int,
        @Query("search") search: String?,
        @Query("location") location: String?,
        @Query("employmentType") employmentType: String?,
        @Query("sort") sort: String?,
    ): Response<AccountPageResponse<VacancyResponse>>

    @GET("api/v1/public/vacancies/{id}")
    suspend fun vacancy(@Path("id") id: String): Response<VacancyResponse>
}
