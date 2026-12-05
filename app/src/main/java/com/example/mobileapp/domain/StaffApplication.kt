package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class StaffApplication(
    val id: UUID,
    val vacancyId: UUID,
    val vacancyTitle: String,
    val candidateId: UUID,
    val candidateName: String,
    val publicationId: UUID?,
    val stage: ApplicationStage?,
    val statusReason: String?,
    val updatedAt: Instant,
)

internal data class RecruitingCandidate(val id: UUID, val vacancyId: UUID, val displayName: String)

internal interface StaffApplicationRepository {
    suspend fun importCandidates(scope: StaffVacancyScope, vacancyId: UUID, rows: List<CandidateImportRow>): AuthResult<List<CandidateImportOutcome>>

    suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String): AuthResult<RecruitingCandidate>

    suspend fun createStaffApplication(
        scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?, key: UUID,
    ): AuthResult<StaffApplication>

    suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery): AuthResult<AccountPage<StaffApplication>>
    suspend fun detail(scope: StaffVacancyScope, id: UUID): AuthResult<StaffApplication>
    suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int): AuthResult<AccountPage<ApplicationEvent>>
}
