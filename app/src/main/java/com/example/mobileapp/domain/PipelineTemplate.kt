package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class VacancyPipeline(
    val vacancyId: UUID,
    val version: Int,
    val updatedAt: Instant?,
    val template: PipelineTemplate?,
)

internal data class PipelineTemplateSummary(val id: UUID, val name: String, val version: Int, val updatedAt: Instant)

internal data class PipelineTemplate(
    val id: UUID,
    val name: String,
    val version: Int,
    val createdAt: Instant,
    val stages: List<PipelineStage>,
    val transitions: List<PipelineTransition>,
)

internal data class PipelineDraft(val name: String, val stages: List<PipelineStage>, val transitions: List<PipelineTransition>) {
    fun isValid(): Boolean {
        if (!name.validPipelineName() || stages.size !in 1..50 || transitions.size > 300) return false
        val first = stages.first()
        if (first.canonicalStage != ApplicationStage.New || stages.count { it.canonicalStage == ApplicationStage.New } != 1) return false
        val byId = stages.associateBy(PipelineStage::id)
        if (byId.size != stages.size || UUID(0, 0) in byId || stages.any { !it.valid }) return false
        if (transitions.toSet().size != transitions.size || transitions.any { edge ->
                edge.fromStageId == edge.toStageId || edge.toStageId == first.id ||
                    byId[edge.fromStageId]?.allowsOutgoing != true || edge.toStageId !in byId
            }
        ) return false

        val outgoing = transitions.groupBy(PipelineTransition::fromStageId, PipelineTransition::toStageId)
        val reached = mutableSetOf(first.id)
        val pending = ArrayDeque(listOf(first.id))
        while (pending.isNotEmpty()) {
            for (target in outgoing[pending.removeFirst()].orEmpty()) {
                if (reached.add(target)) pending.addLast(target)
            }
        }
        return reached.size == stages.size
    }
}

internal val pipelineAssigneeRoles = listOf(UserRole.Hr, UserRole.HiringManager, UserRole.Interviewer)

private fun String.validPipelineName() = isNotBlank() && length <= 160 && '\u0000' !in this

internal data class PipelineStage(
    val id: UUID,
    val name: String,
    val canonicalStage: ApplicationStage,
    val slaHours: Int?,
    val assigneeRole: UserRole?,
) {
    val allowsOutgoing: Boolean get() = when (canonicalStage) {
        ApplicationStage.Hired, ApplicationStage.Rejected, ApplicationStage.Withdrawn -> false
        else -> true
    }

    val valid: Boolean get() = name.validPipelineName() && (slaHours == null || slaHours in 1..8760) &&
        (assigneeRole == null || assigneeRole in pipelineAssigneeRoles)
}

internal data class PipelineTransition(val fromStageId: UUID, val toStageId: UUID)
