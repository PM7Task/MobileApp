package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class ApplicationStage(val wireName: String) {
    New("new"), Screening("screening"), Interview("interview"), Assessment("assessment"),
    FinalDecision("finalDecision"), Offer("offer"), Hired("hired"), Rejected("rejected"), Withdrawn("withdrawn"),
}

internal data class CandidateApplication(
    val id: UUID,
    val vacancyId: UUID,
    val vacancyTitle: String,
    val stage: ApplicationStage?,
    val statusReason: String?,
    val version: Int,
    val updatedAt: Instant,
    val allowedActions: Set<String>,
) {
    val canWithdraw: Boolean get() = "withdraw" in allowedActions
}

internal data class ApplicationEvent(val version: Int, val stage: ApplicationStage?, val statusReason: String?, val occurredAt: Instant)

internal data class ApplicationQuery(
    val search: String = "",
    val stage: ApplicationStage? = null,
    val oldestFirst: Boolean = false,
    val shortlistedOnly: Boolean = false,
)

internal interface CandidateApplicationRepository {
    suspend fun apply(userId: UUID, vacancyId: UUID, key: UUID): AuthResult<CandidateApplication>
    suspend fun list(userId: UUID, page: Int, query: ApplicationQuery): AuthResult<AccountPage<CandidateApplication>>
    suspend fun detail(userId: UUID, id: UUID): AuthResult<CandidateApplication>
    suspend fun timeline(userId: UUID, id: UUID, page: Int): AuthResult<AccountPage<ApplicationEvent>>
    suspend fun withdraw(userId: UUID, id: UUID, version: Int): AuthResult<CandidateApplication>
}
