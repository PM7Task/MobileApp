package com.example.mobileapp.feature.applications

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.ApplicationTransferRequest
import com.example.mobileapp.domain.BulkTransitionItem
import java.security.MessageDigest
import com.example.mobileapp.domain.RecruitingCandidate
import com.example.mobileapp.domain.CandidateImportEntry
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.StaffApplicationRepository
import com.example.mobileapp.domain.ApplicationDecisionRequest
import com.example.mobileapp.domain.StaffVacancyScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class StaffApplicationsViewModel @Inject constructor(
    private val repository: StaffApplicationRepository,
    state: SavedStateHandle,
) : ViewModel() {
    private val submissions = ApplicationAttempts(state)
    private val imports = CandidateImportAttempts(state)

    suspend fun importCandidates(scope: StaffVacancyScope, vacancyId: UUID, entries: List<CandidateImportEntry>) =
        repository.importCandidates(scope, vacancyId, imports.prepare(scope, vacancyId, entries))

    suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String) =
        repository.registerCandidate(scope, vacancyId, name, email)

    suspend fun createApplication(scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?) =
        submissions.submit("staff.${scope.userId}.${scope.organizationId}.${candidate.vacancyId}.${candidate.id}.$publicationId") {
            repository.createStaffApplication(scope, candidate, publicationId, it)
        }

    suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery) =
        repository.list(scope, vacancyId, page, query)

    suspend fun assignStage(scope: StaffVacancyScope, source: StaffApplication, memberId: UUID?, reason: String) =
        repository.assignStage(scope, source, memberId, reason)

    suspend fun stageAssignments(scope: StaffVacancyScope, id: UUID, page: Int) = repository.stageAssignments(scope, id, page)

    suspend fun decide(scope: StaffVacancyScope, source: StaffApplication, request: ApplicationDecisionRequest) =
        repository.decide(scope, source, request)

    suspend fun bulkTransition(scope: StaffVacancyScope, items: List<BulkTransitionItem>) =
        submissions.submit("bulk.${scope.userId}.${scope.organizationId}.${scope.membershipId}.${bulkFingerprint(items)}") {
            repository.bulkTransition(scope, items, it)
        }

    suspend fun transition(scope: StaffVacancyScope, source: StaffApplication, target: UUID, reason: String?) =
        repository.transition(scope, source, target, reason)

    suspend fun transfer(scope: StaffVacancyScope, request: ApplicationTransferRequest) = repository.transfer(scope, request)

    suspend fun detail(scope: StaffVacancyScope, id: UUID) = repository.detail(scope, id)
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) = repository.timeline(scope, id, page)
}

private fun bulkFingerprint(items: List<BulkTransitionItem>): String {
    val payload = buildString {
        for (item in items) {
            val reason = item.normalizedReason.orEmpty()
            append(item.source.id).append('|').append(item.target.id).append('|').append(item.source.version)
            append('|').append(reason.length).append(':').append(reason)
        }
    }
    return MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
}
