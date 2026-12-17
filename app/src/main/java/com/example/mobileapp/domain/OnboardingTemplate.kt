package com.example.mobileapp.domain

import java.time.Instant

internal val AuthContext.canReadOnboardingTemplates: Boolean
    get() = organizationId != null && membershipId != null && (role == UserRole.Hr || role == UserRole.Admin)

internal enum class OnboardingTemplateOrder(val wireName: String) {
    Recent("-updatedAt"), Oldest("updatedAt"),
}

internal enum class OnboardingTemplateOwner(val wireName: String) {
    Hr("hr"), HiringManager("hiringManager"),
}

internal data class OnboardingTemplateItem(
    val title: String = "", val owner: OnboardingTemplateOwner = OnboardingTemplateOwner.Hr,
    val required: Boolean = true, val dueDays: String = "",
) {
    val offset: Int? get() = dueDays.trim().toIntOrNull()
    val valid: Boolean get() = validMessageSubject(title) && (dueDays.isBlank() || offset?.let { it in -365..365 } == true)
}

internal data class OnboardingTemplateDraft(
    val name: String = "", val tasks: List<OnboardingTemplateItem> = listOf(OnboardingTemplateItem()),
) {
    val valid: Boolean get() = name.length <= 160 && validMessageSubject(name) &&
        tasks.size in 1..50 && tasks.all(OnboardingTemplateItem::valid)

    fun normalized() = copy(name = name.trim(), tasks = tasks.map {
        it.copy(title = it.title.trim(), dueDays = it.offset?.toString().orEmpty())
    })
}

internal data class OnboardingTemplateSummary(val ref: VersionedTemplateRef, val name: String, val updatedAt: Instant)

internal data class OnboardingTemplate(
    override val ref: VersionedTemplateRef, val createdAt: Instant, override val draft: OnboardingTemplateDraft,
) : VersionedTemplate<OnboardingTemplateDraft>
