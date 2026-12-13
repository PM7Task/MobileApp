package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal enum class NotificationDestination { CandidateApplication, StaffApplication, ApplicationComments, Interview }

internal data class AccountNotification(
    val id: UUID,
    val type: String,
    val title: String,
    val body: String,
    val entityType: String,
    val entityId: UUID?,
    val createdAt: Instant,
    val readAt: Instant?,
) {
    fun destination(role: UserRole): NotificationDestination? {
        if (entityId == null) return null
        return when {
            type == "applicationCommentMentioned" && entityType == "application" &&
                (role == UserRole.Hr || role == UserRole.HiringManager) -> NotificationDestination.ApplicationComments
            type in setOf("newApplication", "offerResponded") && entityType == "application" && role == UserRole.Hr -> NotificationDestination.StaffApplication
            type == "applicationStatusChanged" && entityType == "application" && role == UserRole.Candidate -> NotificationDestination.CandidateApplication
            type == "interviewReminder" && entityType == "interview" &&
                (role == UserRole.Candidate || role == UserRole.Interviewer) -> NotificationDestination.Interview
            else -> null
        }
    }
}
