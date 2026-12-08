package com.example.mobileapp.data

import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentOption
import com.example.mobileapp.domain.AssessmentQuestion
import com.example.mobileapp.domain.AssessmentQuestionType
import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.domain.AssessmentTemplateRef
import com.example.mobileapp.domain.AssessmentTemplateSummary
import com.example.mobileapp.domain.AssessmentType
import com.example.mobileapp.domain.parseUuid
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class AssessmentOptionBody(val id: String, val text: String)

@Serializable
internal class AssessmentQuestionBody(
    val id: String, val prompt: String, val type: String, val required: Boolean,
    val options: List<AssessmentOptionBody>? = null,
)

@Serializable
internal class AssessmentCriterionBody(val id: String, val name: String, val maxScore: Int)

@Serializable
internal class AssessmentTemplateContentBody(
    val instructions: String, val questions: List<AssessmentQuestionBody>, val criteria: List<AssessmentCriterionBody>,
)

@Serializable
internal class AssessmentTemplateDraftBody(val name: String, val type: String, val content: AssessmentTemplateContentBody)

@Serializable
internal class UpdateAssessmentTemplateBody(val version: Int, val draft: AssessmentTemplateDraftBody)

@Serializable
internal class AssessmentTemplateSummaryBody(val id: String, val name: String, val type: String, val version: Int, val updatedAt: String) {
    fun toSummary(): AssessmentTemplateSummary {
        require(name.isNotBlank())
        return AssessmentTemplateSummary(templateRef(id, version), name, assessmentType(type), Instant.parse(updatedAt))
    }
}

@Serializable
internal class AssessmentTemplateBody(val id: String, val version: Int, val createdAt: String, val draft: AssessmentTemplateDraftBody) {
    fun toTemplate(): AssessmentTemplate {
        val content = draft.content
        val value = AssessmentTemplateDraft(draft.name, assessmentType(draft.type), content.instructions,
            content.questions.map { question ->
                question.toQuestion()
            }, content.criteria.map { AssessmentCriterion(parseUuid(it.id), it.name, it.maxScore) })
        require(value.valid)
        return AssessmentTemplate(templateRef(id, version), Instant.parse(createdAt), value)
    }
}

internal fun AssessmentTemplateDraft.toAssessmentBody() = AssessmentTemplateDraftBody(name, type.wireName,
    AssessmentTemplateContentBody(instructions,
        questions.map { question -> AssessmentQuestionBody(question.id.toString(), question.prompt, question.type.wireName,
            question.required, question.options.map { AssessmentOptionBody(it.id.toString(), it.text) }) },
        criteria.map { AssessmentCriterionBody(it.id.toString(), it.name, it.maxScore) }))

private fun templateRef(id: String, version: Int): AssessmentTemplateRef {
    val parsed = parseUuid(id)
    require(parsed != UUID(0, 0) && version > 0)
    return AssessmentTemplateRef(parsed, version)
}

internal fun AssessmentQuestionBody.toQuestion(): AssessmentQuestion {
    val questionType = requireNotNull(AssessmentQuestionType.entries.firstOrNull { it.wireName == type })
    return AssessmentQuestion(parseUuid(id), prompt, questionType, required, options.orEmpty().map {
        AssessmentOption(parseUuid(it.id), it.text)
    })
}

internal fun assessmentType(wireName: String) = requireNotNull(AssessmentType.entries.firstOrNull { it.wireName == wireName })
