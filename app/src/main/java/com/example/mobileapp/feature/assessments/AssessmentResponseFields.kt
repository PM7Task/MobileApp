package com.example.mobileapp.feature.assessments

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.mobileapp.R
import com.example.mobileapp.domain.AssessmentAnswer
import com.example.mobileapp.domain.AssessmentCriterion
import com.example.mobileapp.domain.AssessmentDetails
import com.example.mobileapp.domain.AssessmentQuestionType
import com.example.mobileapp.domain.AssessmentReviewDraft
import com.example.mobileapp.domain.StaffAssessmentDetails
import com.example.mobileapp.feature.applications.applicationDate
import com.example.mobileapp.feature.auth.AuthTextField

@Composable
internal fun AssessmentQuestionSection(
    detail: AssessmentDetails,
    draft: List<AssessmentAnswer>?,
    enabled: Boolean,
    onEdit: (AssessmentAnswer) -> Unit,
) {
    val values = (draft ?: detail.answers).orEmpty().associateBy(AssessmentAnswer::questionId)
    for (question in detail.questions) {
        val answer = values[question.id] ?: AssessmentAnswer(question.id)
        Text(question.prompt, style = MaterialTheme.typography.titleMedium)
        if (question.required) Text(stringResource(R.string.assessment_question_required))
        if (draft != null) {
            if (question.type == AssessmentQuestionType.FreeText) {
                OutlinedTextField(answer.text.orEmpty(), { onEdit(answer.copy(text = it.take(8000))) }, Modifier.fillMaxWidth(),
                    enabled = enabled, label = { Text(stringResource(R.string.assessment_answer)) }, minLines = 2)
            } else {
                for (option in question.options) {
                    val selected = option.id in answer.optionIds
                    FilterChip(selected, onClick = {
                        val ids = when {
                            selected -> answer.optionIds - option.id
                            question.type == AssessmentQuestionType.SingleChoice -> setOf(option.id)
                            else -> answer.optionIds + option.id
                        }
                        onEdit(answer.copy(optionIds = ids))
                    }, label = { Text(option.text) }, enabled = enabled)
                }
            }
        } else if (detail.answers != null) {
            answer.text?.let { Text(it) }
            question.options.filter { it.id in answer.optionIds }.forEach { Text(it.text) }
            if (answer.text == null && answer.optionIds.isEmpty()) Text(stringResource(R.string.assessment_no_answer))
        } else question.options.forEach { Text(it.text) }
    }
}

@Composable
internal fun AssessmentReviewEditor(
    criteria: List<AssessmentCriterion>, draft: AssessmentReviewDraft, enabled: Boolean, onEdit: (AssessmentReviewDraft) -> Unit,
) {
    for (criterion in criteria) {
        Text(stringResource(R.string.assessment_criterion_score, criterion.name, criterion.maxScore))
        AuthTextField(draft.scores[criterion.id]?.toString().orEmpty(), { value ->
            if (value.length <= 3 && value.all { it in '0'..'9' }) {
                val score = value.toIntOrNull()
                val scores = if (score == null) draft.scores - criterion.id else draft.scores + (criterion.id to score)
                onEdit(draft.copy(scores = scores))
            }
        }, R.string.assessment_score, !enabled, null, keyboard = KeyboardType.Number)
    }
    OutlinedTextField(draft.comment, { onEdit(draft.copy(comment = it.take(2000))) }, Modifier.fillMaxWidth(),
        enabled = enabled, label = { Text(stringResource(R.string.assessment_review_comment)) }, minLines = 2)
}

@Composable
internal fun AssessmentReviewSummary(staff: StaffAssessmentDetails) {
    val review = staff.review
    if (review == null) {
        staff.criteria.forEach { Text(stringResource(R.string.assessment_criterion_score, it.name, it.maxScore)) }
        return
    }
    val scores = review.scores.associateBy { it.criterionId }
    for (criterion in staff.criteria) {
        val score = scores[criterion.id]
        if (score != null) Text(stringResource(R.string.assessment_score_value, criterion.name, score.score, score.maxScore))
        else Text(stringResource(R.string.assessment_score_missing, criterion.name))
    }
    Text(stringResource(R.string.assessment_review_date, applicationDate(review.reviewedAt)))
    Text(review.comment)
}
