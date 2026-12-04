package com.example.mobileapp.domain

import java.time.Instant
import java.util.UUID

internal data class VacancyPublication(
    val id: UUID,
    val source: String,
    val url: String,
    val cost: PublicationCost?,
    val publishedAt: Instant,
    val endedAt: Instant?,
    val version: Int,
)

// A present cost with two null fields clears the amount in PATCH.
internal data class PublicationCost(val amountMinor: Long?, val currency: String?)

internal data class PublicationChanges(
    val url: String? = null,
    val cost: PublicationCost? = null,
    val end: Boolean = false,
)
