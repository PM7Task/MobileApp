package com.example.mobileapp.data

import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.HiringAnalyticsFilter
import com.example.mobileapp.domain.HiringFunnel
import com.example.mobileapp.domain.HiringFunnelStage
import com.example.mobileapp.domain.HiringOverview
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal class HiringAnalyticsFilterBody(
    val from: String, val to: String, val departmentId: String?, val vacancyId: String?, val sourceId: String?,
) {
    fun validate(expected: HiringAnalyticsFilter) {
        require(HiringAnalyticsFilter(Instant.parse(from), Instant.parse(to),
            departmentId?.let(::parseUuid), vacancyId?.let(::parseUuid), sourceId?.let(::parseUuid)) == expected)
    }
}

@Serializable
internal class HiringOverviewBody(
    val filter: HiringAnalyticsFilterBody, val applications: Long, val hired: Long, val rejected: Long,
    val withdrawn: Long, val hireRate: Double?,
) {
    fun toOverview(expected: HiringAnalyticsFilter): HiringOverview {
        filter.validate(expected)
        require(listOf(applications, hired, rejected, withdrawn).all { it >= 0 })
        validateRate(hired, applications, hireRate)
        return HiringOverview(applications, hired, rejected, withdrawn, hireRate)
    }
}

@Serializable
internal class HiringFunnelStageBody(val stage: String, val reached: Long, val previousReached: Long?, val conversionFromPrevious: Double?)

@Serializable
internal class HiringFunnelBody(
    val filter: HiringAnalyticsFilterBody, val applications: Long, val stages: List<HiringFunnelStageBody>,
    val rejected: Long, val withdrawn: Long,
) {
    fun toFunnel(expected: HiringAnalyticsFilter): HiringFunnel {
        filter.validate(expected)
        require(listOf(applications, rejected, withdrawn).all { it >= 0 })
        require(stages.map { it.stage } == funnelStages.map { it.wireName } && stages.first().reached == applications)
        val rows = stages.mapIndexed { index, row ->
            require(row.reached >= 0 && row.previousReached == stages.getOrNull(index - 1)?.reached)
            validateRate(row.reached, row.previousReached ?: 0, row.conversionFromPrevious)
            HiringFunnelStage(funnelStages[index], row.reached, row.previousReached, row.conversionFromPrevious)
        }
        return HiringFunnel(applications, rows, rejected, withdrawn)
    }
}

private val funnelStages = listOf(ApplicationStage.New, ApplicationStage.Screening, ApplicationStage.Interview,
    ApplicationStage.Assessment, ApplicationStage.FinalDecision, ApplicationStage.Offer, ApplicationStage.Hired)

private fun validateRate(count: Long, denominator: Long, rate: Double?) {
    if (denominator == 0L) require(rate == null)
    else require(rate != null && rate.isFinite() && rate >= 0 &&
        kotlin.math.abs(rate - count.toDouble() / denominator) <= 1e-9 * maxOf(1.0, rate))
}

internal fun HiringAnalyticsFilter.toQuery(): Map<String, String> = buildMap {
    put("from", from.toString())
    put("to", to.toString())
    departmentId?.let { put("departmentId", it.toString()) }
    vacancyId?.let { put("vacancyId", it.toString()) }
    sourceId?.let { put("sourceId", it.toString()) }
}
