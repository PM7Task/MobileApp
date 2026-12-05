package com.example.mobileapp.feature.candidates

import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.domain.CandidateMergeRequest
import com.example.mobileapp.domain.CandidateSegment
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.RecruitingDirectoryRepository
import com.example.mobileapp.domain.StaffVacancyScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class RecruitingDirectoryViewModel @Inject constructor(private val repository: RecruitingDirectoryRepository) : ViewModel() {
    suspend fun merge(scope: StaffVacancyScope, request: CandidateMergeRequest) = repository.mergeCandidates(scope, request)

    suspend fun duplicates(scope: StaffVacancyScope, candidateId: UUID, page: Int) =
        repository.candidateDuplicates(scope, candidateId, page)

    suspend fun segments(scope: StaffVacancyScope, page: Int, search: String) = repository.segments(scope, page, search)

    suspend fun saveSegment(scope: StaffVacancyScope, original: CandidateSegment?, name: String, filters: CandidateSegmentFilters) =
        if (original == null) repository.createSegment(scope, name, filters)
        else repository.updateSegment(scope, original.copy(name = name, filters = filters))

    suspend fun deleteSegment(scope: StaffVacancyScope, segment: CandidateSegment) = repository.deleteSegment(scope, segment)

    suspend fun segmentCandidates(scope: StaffVacancyScope, id: UUID, page: Int, sort: CandidateSort) =
        repository.segmentCandidates(scope, id, page, sort)

    suspend fun candidates(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: RecruitingDirectoryQuery) =
        repository.candidates(scope, vacancyId, page, query)

    suspend fun candidate(scope: StaffVacancyScope, id: UUID) = repository.candidate(scope, id)
    suspend fun addTag(scope: StaffVacancyScope, id: UUID, name: String) = repository.addTag(scope, id, name)
    suspend fun removeTag(scope: StaffVacancyScope, id: UUID, tagId: UUID) = repository.removeTag(scope, id, tagId)
    suspend fun setReserve(scope: StaffVacancyScope, id: UUID, inReserve: Boolean) = repository.setReserve(scope, id, inReserve)
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) = repository.candidateTimeline(scope, id, page)
}
