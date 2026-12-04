package com.example.mobileapp.feature.vacancies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.PublicVacancyRepository
import com.example.mobileapp.domain.VacancyCatalog
import com.example.mobileapp.domain.VacancyQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class CatalogState(
    val query: VacancyQuery = VacancyQuery(),
    val page: Int = 1,
    val result: AuthResult<VacancyCatalog>? = null,
)

@HiltViewModel
internal class VacanciesViewModel @Inject constructor(private val repository: PublicVacancyRepository) : ViewModel() {
    private val mutableCatalog = MutableStateFlow(CatalogState())
    val catalog = mutableCatalog.asStateFlow()
    private var request: Job? = null

    fun open() {
        if (request?.isActive != true) reload()
    }

    fun reload() = load(catalog.value.query, catalog.value.page)

    fun search(query: VacancyQuery) = load(query.copy(search = query.search.trim(), location = query.location.trim()), 1)

    fun page(number: Int) = load(catalog.value.query, number)

    suspend fun vacancy(id: UUID) = repository.vacancy(id)

    private fun load(query: VacancyQuery, page: Int) {
        request?.cancel()
        mutableCatalog.value = CatalogState(query, page)
        request = viewModelScope.launch {
            mutableCatalog.value = CatalogState(query, page, repository.catalog(query, page))
        }
    }
}
