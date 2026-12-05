package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class PipelineTemplateSummary(val id: UUID, val name: String, val version: Int, val updatedAt: Instant)

internal data class PipelineTemplate(
    val id: UUID,
    val name: String,
    val version: Int,
    val createdAt: Instant,
    val stages: List<PipelineStage>,
    val transitions: List<PipelineTransition>,
)

internal data class PipelineStage(
    val id: UUID,
    val name: String,
    val canonicalStage: ApplicationStage,
    val slaHours: Int?,
    val assigneeRole: UserRole?,
)

internal data class PipelineTransition(val fromStageId: UUID, val toStageId: UUID)
