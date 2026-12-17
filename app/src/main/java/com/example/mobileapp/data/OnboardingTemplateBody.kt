package com.example.mobileapp.data

import com.example.mobileapp.domain.OnboardingTemplate
import com.example.mobileapp.domain.OnboardingTemplateDraft
import com.example.mobileapp.domain.OnboardingTemplateItem
import com.example.mobileapp.domain.OnboardingTemplateOwner
import com.example.mobileapp.domain.OnboardingTemplateSummary
import com.example.mobileapp.domain.VersionedTemplateRef
import com.example.mobileapp.domain.parseUuid
import com.example.mobileapp.domain.validMessageSubject
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
internal class OnboardingTemplateItemBody(
    val title: String, val owner: String, val required: Boolean, val dueDaysFromStart: Int?,
) {
    fun toItem(): OnboardingTemplateItem {
        val role = requireNotNull(OnboardingTemplateOwner.entries.firstOrNull { it.wireName == owner })
        return OnboardingTemplateItem(title, role, required, dueDaysFromStart?.toString().orEmpty())
    }
}

@Serializable
internal class OnboardingTemplateDraftBody(val name: String, val tasks: List<OnboardingTemplateItemBody>) {
    fun toDraft(): OnboardingTemplateDraft =
        OnboardingTemplateDraft(name, tasks.map(OnboardingTemplateItemBody::toItem)).also { require(it.valid) }
}

@Serializable
internal class OnboardingTemplateSummaryBody(val id: String, val name: String, val version: Int, val updatedAt: String) {
    fun toSummary(): OnboardingTemplateSummary {
        require(name.length <= 160 && validMessageSubject(name))
        return OnboardingTemplateSummary(templateRef(id, version), name, Instant.parse(updatedAt))
    }
}

@Serializable
internal class OnboardingTemplateBody(val id: String, val version: Int, val createdAt: String, val draft: OnboardingTemplateDraftBody) {
    fun toTemplate(): OnboardingTemplate =
        OnboardingTemplate(templateRef(id, version), Instant.parse(createdAt), draft.toDraft())
}

@Serializable
internal class UpdateOnboardingTemplateBody(val version: Int, val draft: OnboardingTemplateDraftBody)

@Serializable
internal class ApplyOnboardingTemplateBody(val templateId: String, val templateVersion: Int, val onboardingVersion: Int)

@Serializable
internal class AppliedOnboardingTemplateBody(
    val templateId: String, val templateVersion: Int, val onboardingVersion: Int, val tasks: List<OnboardingTaskBody>,
) {
    fun validate(ref: VersionedTemplateRef, sourceVersion: Int) {
        require(templateRef(templateId, templateVersion) == ref && onboardingVersion.toLong() == sourceVersion.toLong() + 1)
        val created = tasks.map(OnboardingTaskBody::toTask)
        require(created.size in 1..50 && created.distinctBy { it.id }.size == created.size &&
            created.all { it.version == 1 && it.completedAt == null })
    }
}

internal fun OnboardingTemplateDraft.toBody() =
    OnboardingTemplateDraftBody(name, tasks.map { OnboardingTemplateItemBody(it.title, it.owner.wireName, it.required, it.offset) })

private fun templateRef(id: String, version: Int): VersionedTemplateRef {
    val uuid = parseUuid(id)
    require(uuid != UUID(0, 0) && version > 0)
    return VersionedTemplateRef(uuid, version)
}
