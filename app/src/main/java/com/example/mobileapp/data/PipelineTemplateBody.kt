package com.example.mobileapp.data

import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.PipelineTemplateSummary
import com.example.mobileapp.domain.PipelineTransition
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.VacancyPipeline
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.domain.pipelineAssigneeRoles
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class PipelineTemplateSummaryBody(val id: String, val name: String, val version: Int, val updatedAt: String)

@Serializable
internal class PipelineTemplateBody(val id: String, val version: Int, val createdAt: String, val draft: PipelineDraftBody)

@Serializable
internal class PipelineDraftBody(val name: String, val stages: List<PipelineStageBody>, val transitions: List<PipelineTransitionBody>)

@Serializable
internal class PipelineStageBody(
    val id: String,
    val name: String,
    val canonicalStage: String?,
    val slaHours: Int?,
    val assigneeRole: String?,
)

@Serializable
internal class PipelineTransitionBody(val fromStageId: String, val toStageId: String)

internal fun PipelineTemplateSummaryBody.toPipelineSummary(): PipelineTemplateSummary {
    require(version > 0 && name.isNotBlank())
    return PipelineTemplateSummary(parseUuid(id), name, version, Instant.parse(updatedAt))
}

@Serializable
internal class AssignVacancyPipelineBody(val version: Int, val templateId: String, val templateVersion: Int)

@Serializable
internal class VacancyPipelineBody(val vacancyId: String, val version: Int, val updatedAt: String?, val template: PipelineTemplateBody?)

internal fun VacancyPipelineBody.toVacancyPipeline(expectedId: UUID): VacancyPipeline {
    require(parseUuid(vacancyId) == expectedId && version >= 0)
    require(if (version == 0) template == null && updatedAt == null else template != null && updatedAt != null)
    return VacancyPipeline(expectedId, version, updatedAt?.let(Instant::parse), template?.toPipelineTemplate(null, null))
}

@Serializable
internal class UpdatePipelineTemplateBody(val version: Int, val draft: PipelineDraftBody)

internal fun PipelineDraft.toPipelineBody() = PipelineDraftBody(
    name.trim(),
    stages.map { stage -> PipelineStageBody(stage.id.toString(), stage.name.trim(), stage.canonicalStage.wireName,
        stage.slaHours, stage.assigneeRole?.wireName) },
    transitions.map { edge -> PipelineTransitionBody(edge.fromStageId.toString(), edge.toStageId.toString()) },
)

internal fun readStageAssignee(wire: String?): UserRole? = wire?.let { name ->
    requireNotNull(pipelineAssigneeRoles.firstOrNull { it.wireName == name })
}

internal fun PipelineStageBody.toPipelineStage(): PipelineStage {
    val uuid = parseUuid(id)
    require(uuid != UUID(0, 0) && name.isNotBlank() && (slaHours == null || slaHours in 1..8760))
    val canonical = requireNotNull(ApplicationStage.entries.firstOrNull { it.wireName == canonicalStage })
    return PipelineStage(uuid, name, canonical, slaHours, readStageAssignee(assigneeRole))
}

internal fun PipelineTemplateBody.toPipelineTemplate(expectedId: UUID?, expectedVersion: Int?): PipelineTemplate {
    val templateId = parseUuid(id)
    require(templateId != UUID(0, 0) && (expectedId == null || templateId == expectedId) &&
        version > 0 && (expectedVersion == null || expectedVersion == version))
    require(draft.name.isNotBlank() && draft.stages.isNotEmpty())
    val stages = draft.stages.map(PipelineStageBody::toPipelineStage)
    val stageIds = stages.map(PipelineStage::id).toSet()
    require(stageIds.size == stages.size)
    val transitions = draft.transitions.map { transition ->
        val from = parseUuid(transition.fromStageId)
        val to = parseUuid(transition.toStageId)
        require(from in stageIds && to in stageIds && from != to)
        PipelineTransition(from, to)
    }
    return PipelineTemplate(templateId, draft.name, version, Instant.parse(createdAt), stages, transitions)
}
