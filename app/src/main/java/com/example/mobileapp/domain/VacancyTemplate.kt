package com.example.mobileapp.domain

import java.util.UUID

internal enum class VacancyTemplateOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"), Name("name"), NameDescending("-name"),
}

internal data class VacancyTemplateRef(val id: UUID, val version: Int)

internal data class VacancyTemplateSummary(val ref: VacancyTemplateRef, val name: String)

internal data class VacancyTemplate(val ref: VacancyTemplateRef, val draft: VacancyTemplateDraft)

internal data class VacancyTemplateDraft(val name: String, val fields: VacancyDraftFields)

internal data class VacancyDraftFields(
    val title: String,
    val location: String,
    val employmentType: EmploymentType,
    val description: String,
    val requirements: List<String>,
    val responsibilities: List<String>,
    val criteria: List<String>,
    val salaryMinMinor: Long?,
    val salaryMaxMinor: Long?,
    val currency: String?,
)
