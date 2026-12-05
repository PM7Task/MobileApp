package com.example.mobileapp.domain

import java.util.UUID

internal const val MAX_IMPORT_ROWS = 100

internal data class CandidateImportEntry(val displayName: String, val email: String, val publicationId: UUID?)

internal data class CandidateImportRow(val entry: CandidateImportEntry, val key: UUID)

internal data class CandidateImportOutcome(val row: Int, val candidateId: UUID?, val applicationId: UUID?, val errorCode: String?)
