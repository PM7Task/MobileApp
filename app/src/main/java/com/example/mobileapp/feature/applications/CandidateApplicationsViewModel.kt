package com.example.mobileapp.feature.applications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.CandidateApplicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class CandidateApplicationsViewModel @Inject constructor(
    private val repository: CandidateApplicationRepository,
    state: SavedStateHandle,
) : ViewModel() {
    private val submissions = ApplicationAttempts(state)

    suspend fun apply(userId: UUID, vacancyId: UUID) =
        submissions.submit("$userId.$vacancyId") { repository.apply(userId, vacancyId, it) }

    suspend fun list(userId: UUID, page: Int, query: ApplicationQuery) = repository.list(userId, page, query)
    suspend fun detail(userId: UUID, id: UUID) = repository.detail(userId, id)
    suspend fun timeline(userId: UUID, id: UUID, page: Int) = repository.timeline(userId, id, page)
    suspend fun withdraw(userId: UUID, id: UUID, version: Int) = repository.withdraw(userId, id, version)

}
