package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal val AuthContext.canReadHiringAnalytics: Boolean
    get() = organizationId != null && membershipId != null &&
        (role == UserRole.Hr || role == UserRole.HiringManager || role == UserRole.Admin)

internal data class HiringAnalyticsFilter(
    val from: Instant, val to: Instant,
    val departmentId: UUID? = null, val vacancyId: UUID? = null, val sourceId: UUID? = null,
) {
    val valid: Boolean get() = from < to && UUID(0, 0) !in listOf(departmentId, vacancyId, sourceId)
}

internal data class HiringOverview(
    val applications: Long, val hired: Long, val rejected: Long, val withdrawn: Long, val hireRate: Double?,
)

internal data class HiringFunnelStage(
    val stage: ApplicationStage, val reached: Long, val previousReached: Long?, val conversion: Double?,
)

internal data class HiringFunnel(
    val applications: Long, val stages: List<HiringFunnelStage>, val rejected: Long, val withdrawn: Long,
)
