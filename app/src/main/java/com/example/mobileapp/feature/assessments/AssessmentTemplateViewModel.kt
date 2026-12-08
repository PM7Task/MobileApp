package com.example.mobileapp.feature.assessments

import com.example.mobileapp.domain.AssessmentTemplate
import com.example.mobileapp.domain.AssessmentTemplateDraft
import com.example.mobileapp.feature.account.VersionedTemplateViewModel

internal class AssessmentTemplateViewModel : VersionedTemplateViewModel<AssessmentTemplate, AssessmentTemplateDraft>(
    { AssessmentTemplateDraft() }, AssessmentTemplateDraft::valid,
)
