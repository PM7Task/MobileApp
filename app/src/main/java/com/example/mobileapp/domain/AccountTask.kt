package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class AccountTaskKind(val wireName: String, val role: UserRole, val entityType: String) {
    CompleteResume("completeResume", UserRole.Candidate, "profile"),
    SubmitVacancy("submitVacancy", UserRole.Hr, "vacancy"),
    PublishVacancy("publishVacancy", UserRole.Hr, "vacancy"),
    FollowUpMessage("followUpMessage", UserRole.Hr, "application"),
    ReviewApplication("reviewApplication", UserRole.Hr, "application"),
    ApproveVacancy("approveVacancy", UserRole.HiringManager, "vacancy"),
    DecideApplication("decideApplication", UserRole.HiringManager, "application"),
    PrepareInterview("prepareInterview", UserRole.Interviewer, "stageAssignment"),
    CreateDepartment("createDepartment", UserRole.Admin, "organization"),
}

internal data class AccountTask(
    val id: String,
    val kind: AccountTaskKind?,
    val entityId: UUID?,
    val dueAt: Instant?,
    val updatedAt: Instant,
    val overdue: Boolean,
    val messageId: UUID? = null,
)
