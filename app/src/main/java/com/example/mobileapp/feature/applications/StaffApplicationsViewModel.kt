package com.example.mobileapp.feature.applications

import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.StaffApplicationRepository
import com.example.mobileapp.domain.StaffVacancyScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class StaffApplicationsViewModel @Inject constructor(private val repository: StaffApplicationRepository) : ViewModel() {
    suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery) =
        repository.list(scope, vacancyId, page, query)

    suspend fun detail(scope: StaffVacancyScope, id: UUID) = repository.detail(scope, id)
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) = repository.timeline(scope, id, page)
}
