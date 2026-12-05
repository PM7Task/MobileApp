package com.example.mobileapp.feature.candidates

import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.domain.RecruitingDirectoryRepository
import com.example.mobileapp.domain.StaffVacancyScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class RecruitingDirectoryViewModel @Inject constructor(private val repository: RecruitingDirectoryRepository) : ViewModel() {
    suspend fun candidates(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: RecruitingDirectoryQuery) =
        repository.candidates(scope, vacancyId, page, query)

    suspend fun candidate(scope: StaffVacancyScope, id: UUID) = repository.candidate(scope, id)
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) = repository.candidateTimeline(scope, id, page)
}
