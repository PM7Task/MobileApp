package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal val UserRole.canReadAssessmentTemplates: Boolean get() = this == UserRole.Admin || this == UserRole.Hr

internal enum class AssessmentType(val wireName: String) {
    Questionnaire("questionnaire"), Test("test"), Case("case"), PracticalTask("practicalTask"),
}

internal enum class AssessmentQuestionType(val wireName: String) {
    FreeText("freeText"), SingleChoice("singleChoice"), MultipleChoice("multipleChoice"),
}

internal enum class AssessmentTemplateOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"), Name("name"), NameDescending("-name"),
}

internal data class AssessmentTemplateQuery(
    val search: String = "",
    val order: AssessmentTemplateOrder = AssessmentTemplateOrder.Recent,
    val type: AssessmentType? = null,
)

internal data class AssessmentOption(val id: UUID, val text: String)

internal data class AssessmentQuestion(
    val id: UUID, val prompt: String = "", val type: AssessmentQuestionType = AssessmentQuestionType.FreeText,
    val required: Boolean = true, val options: List<AssessmentOption> = emptyList(),
) {
    val valid: Boolean get() = id != UUID(0, 0) && prompt.validTemplateText(1000) && when (type) {
        AssessmentQuestionType.FreeText -> options.isEmpty()
        AssessmentQuestionType.SingleChoice, AssessmentQuestionType.MultipleChoice ->
            options.size in 2..12 && options.distinctBy(AssessmentOption::id).size == options.size &&
                options.map { it.text.trim() }.toSortedSet(String.CASE_INSENSITIVE_ORDER).size == options.size &&
                options.all { it.id != UUID(0, 0) && it.text.validTemplateText(300) }
    }
}

internal data class AssessmentCriterion(val id: UUID, val name: String = "", val maxScore: Int = 0)

internal data class AssessmentTemplateDraft(
    val name: String = "",
    val type: AssessmentType = AssessmentType.Questionnaire,
    val instructions: String = "",
    val questions: List<AssessmentQuestion> = emptyList(),
    val criteria: List<AssessmentCriterion> = emptyList(),
) {
    val valid: Boolean get() = name.validTemplateText(160) && instructions.validTemplateText(4000) &&
        questions.size in 1..30 && questions.distinctBy(AssessmentQuestion::id).size == questions.size &&
        questions.all(AssessmentQuestion::valid) &&
        criteria.size in 1..30 && criteria.distinctBy(AssessmentCriterion::id).size == criteria.size &&
        criteria.map { it.name.trim() }.toSortedSet(String.CASE_INSENSITIVE_ORDER).size == criteria.size &&
        criteria.all { it.id != UUID(0, 0) && it.name.validTemplateText(160) && it.maxScore in 1..100 }

    fun normalized(): AssessmentTemplateDraft = copy(
        name = name.trim(), instructions = instructions.trim(),
        questions = questions.map { question ->
            question.copy(prompt = question.prompt.trim(), options = question.options.map { it.copy(text = it.text.trim()) })
        },
        criteria = criteria.map { it.copy(name = it.name.trim()) },
    )
}

internal typealias AssessmentTemplateRef = VersionedTemplateRef

internal data class AssessmentTemplateSummary(
    val ref: AssessmentTemplateRef, val name: String, val type: AssessmentType, val updatedAt: Instant,
)

internal data class AssessmentTemplate(
    override val ref: AssessmentTemplateRef, val createdAt: Instant, override val draft: AssessmentTemplateDraft,
) : VersionedTemplate<AssessmentTemplateDraft>

private fun String.validTemplateText(maximum: Int) = isNotBlank() && length <= maximum && '\u0000' !in this
