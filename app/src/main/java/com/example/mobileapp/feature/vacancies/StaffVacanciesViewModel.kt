package com.example.mobileapp.feature.vacancies

import androidx.lifecycle.ViewModel
import com.example.mobileapp.domain.PublicationChanges
import com.example.mobileapp.domain.PublicationCost
import com.example.mobileapp.domain.VacancyPublication
import com.example.mobileapp.domain.StaffVacancyDraft
import com.example.mobileapp.domain.StaffVacancyQuery
import com.example.mobileapp.domain.StaffVacancyRepository
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.VacancyAction
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.mobileapp.domain.PipelineDraft
import com.example.mobileapp.domain.VacancyPipeline
import com.example.mobileapp.domain.PipelineTemplate
import com.example.mobileapp.domain.VacancyTemplateDraft
import com.example.mobileapp.domain.VacancyTemplateOrder
import com.example.mobileapp.domain.VacancyTemplateRef
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
internal class StaffVacanciesViewModel @Inject constructor(private val repository: StaffVacancyRepository) : ViewModel() {
    suspend fun list(scope: StaffVacancyScope, query: StaffVacancyQuery, page: Int) = repository.list(scope, query, page)
    suspend fun detail(scope: StaffVacancyScope, id: UUID) = repository.detail(scope, id)
    suspend fun create(scope: StaffVacancyScope, draft: StaffVacancyDraft) = repository.create(scope, draft)
    suspend fun revise(scope: StaffVacancyScope, id: UUID, version: Int, draft: StaffVacancyDraft) =
        repository.revise(scope, id, version, draft)
    suspend fun vacancyPipeline(scope: StaffVacancyScope, id: UUID) = repository.vacancyPipeline(scope, id)

    suspend fun assignVacancyPipeline(scope: StaffVacancyScope, binding: VacancyPipeline, template: PipelineTemplate) =
        repository.assignVacancyPipeline(scope, binding, template)

    suspend fun pipelineTemplates(scope: StaffVacancyScope, page: Int) = repository.pipelineTemplates(scope, page)

    suspend fun pipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int?) =
        repository.pipelineTemplate(scope, id, version)

    suspend fun savePipelineTemplate(
        scope: StaffVacancyScope, original: PipelineTemplate?, draft: PipelineDraft,
    ) = repository.savePipelineTemplate(scope, original, draft)

    suspend fun archivePipelineTemplate(scope: StaffVacancyScope, id: UUID, version: Int) =
        repository.archivePipelineTemplate(scope, id, version)

    suspend fun templates(scope: StaffVacancyScope, page: Int, search: String, order: VacancyTemplateOrder) =
        repository.templates(scope, page, search, order)
    suspend fun template(scope: StaffVacancyScope, id: UUID, version: Int?) = repository.template(scope, id, version)
    suspend fun saveTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef?, draft: VacancyTemplateDraft) =
        if (template == null) repository.createTemplate(scope, draft) else repository.updateTemplate(scope, template, draft)
    suspend fun archiveTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef) = repository.archiveTemplate(scope, template)
    suspend fun createFromTemplate(scope: StaffVacancyScope, template: VacancyTemplateRef, manager: UUID, department: UUID?) =
        repository.createFromTemplate(scope, template, manager, department)
    suspend fun reassignRecruiter(scope: StaffVacancyScope, id: UUID, version: Int, recruiterId: UUID) =
        repository.reassignRecruiter(scope, id, version, recruiterId)
    suspend fun publications(scope: StaffVacancyScope, vacancyId: UUID, page: Int) =
        repository.publications(scope, vacancyId, page)
    suspend fun registerPublication(scope: StaffVacancyScope, vacancyId: UUID, source: String, url: String, cost: PublicationCost?) =
        repository.registerPublication(scope, vacancyId, source, url, cost)
    suspend fun revisePublication(scope: StaffVacancyScope, vacancyId: UUID, record: VacancyPublication, changes: PublicationChanges) =
        repository.revisePublication(scope, vacancyId, record.id, record.version, changes)
    suspend fun act(scope: StaffVacancyScope, id: UUID, version: Int, action: VacancyAction, reason: String?) =
        repository.act(scope, id, version, action, reason)
}
