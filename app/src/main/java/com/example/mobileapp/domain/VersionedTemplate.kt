package com.example.mobileapp.domain

import java.util.UUID

internal data class VersionedTemplateRef(val id: UUID, val version: Int)

internal interface VersionedTemplate<Draft> {
    val ref: VersionedTemplateRef
    val draft: Draft
}
