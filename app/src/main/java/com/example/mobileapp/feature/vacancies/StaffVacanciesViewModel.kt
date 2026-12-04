package com.example.mobileapp.feature.vacancies

import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyRepository
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.VacancyAction
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class StaffVacanciesViewModel @Inject constructor(private val repository: StaffVacancyRepository) : ViewModel() {
    suspend fun list(scope: StaffVacancyScope, query: StaffVacancyQuery, page: Int) = repository.list(scope, query, page)
    suspend fun detail(scope: StaffVacancyScope, id: UUID) = repository.detail(scope, id)
    suspend fun create(scope: StaffVacancyScope, draft: StaffVacancyDraft) = repository.create(scope, draft)
    suspend fun revise(scope: StaffVacancyScope, id: UUID, version: Int, draft: StaffVacancyDraft) =
        repository.revise(scope, id, version, draft)
    suspend fun act(scope: StaffVacancyScope, id: UUID, version: Int, action: VacancyAction, reason: String?) =
        repository.act(scope, id, version, action, reason)
}
