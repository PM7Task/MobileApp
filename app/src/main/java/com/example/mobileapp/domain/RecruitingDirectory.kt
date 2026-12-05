package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class CandidateOrigin(val wireName: String) {
    SelfApplied("selfApplied"), StaffIntake("staffIntake"),
}

internal enum class CandidateSort(val wireName: String) {
    Recent("-createdAt"), Oldest("createdAt"), Name("name"), NameDescending("-name"),
}

internal data class RecruitingDirectoryQuery(
    val search: String = "",
    val stage: ApplicationStage? = null,
    val origin: CandidateOrigin? = null,
    val sort: CandidateSort = CandidateSort.Recent,
    val tag: String = "",
    val inReserve: Boolean? = null,
)

internal data class RecruitingCandidateCard(
    val id: UUID,
    val name: String,
    val origin: CandidateOrigin?,
    val createdAt: Instant,
    val applicationCount: Long,
    val lastApplicationAt: Instant?,
    val inReserve: Boolean? = null,
    val tags: List<CandidateTag> = emptyList(),
    val version: Int? = null,
)

internal data class CandidateTag(val id: UUID, val name: String)

internal data class RecruitingCandidateEvent(
    val applicationId: UUID,
    val vacancyId: UUID,
    val vacancyTitle: String,
    val version: Int,
    val stage: ApplicationStage?,
    val statusReason: String?,
    val occurredAt: Instant,
)

internal data class CandidateSegmentFilters(
    val search: String = "",
    val vacancyId: UUID? = null,
    val stage: ApplicationStage? = null,
    val origin: CandidateOrigin? = null,
    val tag: String = "",
    val inReserve: Boolean? = null,
)

internal data class CandidateSegment(val id: UUID, val version: Int, val name: String, val filters: CandidateSegmentFilters)

internal enum class DuplicateMatchReason(val wireName: String) {
    SameEmail("sameEmail"), SamePhone("samePhone"), SameDisplayName("sameDisplayName"), Unknown(""),
}

internal data class CandidateDuplicateHint(val candidateId: UUID, val displayName: String, val reasons: List<DuplicateMatchReason>)

internal data class CandidateMergeRequest(
    val sourceId: UUID, val targetId: UUID, val sourceVersion: Int, val targetVersion: Int, val reason: String,
)

internal data class CandidateMergeReceipt(val targetId: UUID, val applicationsMoved: Int)

internal interface RecruitingDirectoryRepository {
    suspend fun mergeCandidates(scope: StaffVacancyScope, merge: CandidateMergeRequest): AuthResult<CandidateMergeReceipt>
    suspend fun candidateDuplicates(scope: StaffVacancyScope, candidateId: UUID, page: Int): AuthResult<AccountPage<CandidateDuplicateHint>>
    suspend fun segments(scope: StaffVacancyScope, page: Int, search: String): AuthResult<AccountPage<CandidateSegment>>
    suspend fun createSegment(scope: StaffVacancyScope, name: String, filters: CandidateSegmentFilters): AuthResult<CandidateSegment>
    suspend fun updateSegment(scope: StaffVacancyScope, segment: CandidateSegment): AuthResult<CandidateSegment>
    suspend fun deleteSegment(scope: StaffVacancyScope, segment: CandidateSegment): AuthResult<Unit>
    suspend fun segmentCandidates(scope: StaffVacancyScope, id: UUID, page: Int, sort: CandidateSort): AuthResult<AccountPage<RecruitingCandidateCard>>
    suspend fun candidates(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: RecruitingDirectoryQuery): AuthResult<AccountPage<RecruitingCandidateCard>>
    suspend fun candidate(scope: StaffVacancyScope, id: UUID): AuthResult<RecruitingCandidateCard>
    suspend fun addTag(scope: StaffVacancyScope, id: UUID, name: String): AuthResult<CandidateTag>
    suspend fun removeTag(scope: StaffVacancyScope, id: UUID, tagId: UUID): AuthResult<Unit>
    suspend fun setReserve(scope: StaffVacancyScope, id: UUID, inReserve: Boolean): AuthResult<Unit>
    suspend fun candidateTimeline(scope: StaffVacancyScope, id: UUID, page: Int): AuthResult<AccountPage<RecruitingCandidateEvent>>
}
