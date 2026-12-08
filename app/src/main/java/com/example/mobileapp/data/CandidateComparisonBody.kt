package com.example.mobileapp.data

import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentStatus
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.CandidateComparison
import com.example.mobileapp.domain.CandidateComparisonRow
import com.example.mobileapp.domain.parseUuid
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class CandidateComparisonBody(
    val vacancyId: String, val templateId: String, val templateVersion: Int, val title: String,
    val criteria: List<AssessmentCriterionBody>, val items: List<CandidateComparisonRowBody>,
    val page: Int, val pageSize: Int, val total: Long,
) {
    fun toComparison(vacancy: UUID, template: AssessmentTemplateRef, requestedPage: Int): CandidateComparison {
        require(parseUuid(vacancyId) == vacancy && parseUuid(templateId) == template.id && templateVersion == template.version)
        require(title.isNotBlank() && page == requestedPage && pageSize in 1..100 && items.size <= pageSize && total >= items.size)
        val rubric = criteria.map { AssessmentCriterion(parseUuid(it.id), it.name, it.maxScore) }
        require(rubric.size in 1..30 && rubric.distinctBy(AssessmentCriterion::id).size == rubric.size &&
            rubric.all { it.id != UUID(0, 0) && it.name.isNotBlank() && it.maxScore in 1..100 })
        val maximums = rubric.associate { it.id to it.maxScore }
        val rows = items.map { it.toRow(maximums) }
        require(rows.distinctBy(CandidateComparisonRow::applicationId).size == rows.size)
        return CandidateComparison(template, title, rubric, AccountPage(rows, page, pageSize, total))
    }
}

@Serializable
internal class CandidateComparisonRowBody(
    val applicationId: String, val candidateId: String, val displayName: String,
    val assessmentId: String?, val assessmentStatus: String?, val scores: List<CandidateComparisonScoreBody>,
) {
    fun toRow(maximums: Map<UUID, Int>): CandidateComparisonRow {
        val application = parseUuid(applicationId)
        val candidate = parseUuid(candidateId)
        val assessment = assessmentId?.let(::parseUuid)
        val status = assessmentStatus?.let { value -> requireNotNull(AssessmentStatus.entries.firstOrNull { it.wireName == value }) }
        require(application != UUID(0, 0) && candidate != UUID(0, 0) && assessment != UUID(0, 0) &&
            displayName.isNotBlank() && (assessment == null) == (status == null))
        val values = scores.associate { parseUuid(it.criterionId) to it.score }
        require(values.size == scores.size && values.keys == maximums.keys && values.all { (criterion, score) ->
            score == null || status == AssessmentStatus.Reviewed && score in 0..maximums.getValue(criterion)
        })
        return CandidateComparisonRow(application, candidate, displayName, assessment, status, values)
    }
}

@Serializable
internal class CandidateComparisonScoreBody(val criterionId: String, val score: Int?)
