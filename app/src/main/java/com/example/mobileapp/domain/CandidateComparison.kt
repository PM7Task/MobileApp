package com.example.mobileapp.domain

import java.util.UUID

internal data class CandidateComparisonQuery(val search: String = "", val descending: Boolean = false)

internal data class CandidateComparisonRow(
    val applicationId: UUID,
    val candidateId: UUID,
    val displayName: String,
    val assessmentId: UUID?,
    val status: AssessmentStatus?,
    val scores: Map<UUID, Int?>,
)

internal data class CandidateComparison(
    val template: AssessmentTemplateRef,
    val title: String,
    val criteria: List<AssessmentCriterion>,
    val candidates: AccountPage<CandidateComparisonRow>,
)
