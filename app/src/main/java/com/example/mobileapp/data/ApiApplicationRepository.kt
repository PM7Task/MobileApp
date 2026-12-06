package com.example.mobileapp.data

import com.example.mobileapp.core.security.SessionManager
import com.example.mobileapp.domain.AccountPage
import com.example.mobileapp.domain.ApplicationEvent
import com.example.mobileapp.domain.ApplicationQuery
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.CandidateApplication
import com.example.mobileapp.domain.CandidateApplicationRepository
import com.example.mobileapp.domain.CandidateImportOutcome
import com.example.mobileapp.domain.CandidateImportRow
import com.example.mobileapp.domain.MAX_IMPORT_ROWS
import com.example.mobileapp.domain.RecruitingCandidate
import com.example.mobileapp.domain.RecruitingCandidateCard
import com.example.mobileapp.domain.RecruitingCandidateEvent
import com.example.mobileapp.domain.RecruitingDirectoryQuery
import com.example.mobileapp.domain.RecruitingDirectoryRepository
import com.example.mobileapp.domain.CandidateOrigin
import com.example.mobileapp.domain.CandidateDuplicateHint
import com.example.mobileapp.domain.CandidateMergeReceipt
import com.example.mobileapp.domain.CandidateMergeRequest
import com.example.mobileapp.domain.DuplicateMatchReason
import com.example.mobileapp.domain.CandidateTag
import com.example.mobileapp.domain.CandidateSegment
import com.example.mobileapp.domain.CandidateSegmentFilters
import com.example.mobileapp.domain.CandidateSort
import com.example.mobileapp.domain.UserRole
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.domain.ApplicationTransferRequest
import com.example.mobileapp.domain.StaffApplicationRepository
import com.example.mobileapp.domain.ApplicationDecisionRequest
import com.example.mobileapp.domain.StaffApplicationDecision
import com.example.mobileapp.domain.StageAssignmentEvent
import com.example.mobileapp.domain.BulkTransitionItem
import com.example.mobileapp.domain.BulkTransitionOutcome
import com.example.mobileapp.domain.MAX_BULK_TRANSITIONS
import com.example.mobileapp.domain.PipelineStage
import com.example.mobileapp.domain.StaffVacancyScope
import com.example.mobileapp.domain.parseUuid
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.Response

internal class ApiApplicationRepository(
    private val api: ApplicationApi?,
    private val session: SessionManager,
    private val json: Json,
    private val io: CoroutineDispatcher,
    private val canReachServer: () -> Boolean,
) : CandidateApplicationRepository, StaffApplicationRepository, RecruitingDirectoryRepository {
    override suspend fun mergeCandidates(scope: StaffVacancyScope, merge: CandidateMergeRequest): AuthResult<CandidateMergeReceipt> {
        if (merge.sourceId == merge.targetId || merge.sourceVersion <= 0 || merge.targetVersion <= 0 ||
            merge.reason.isBlank() || merge.reason.length > 1000 || '\u0000' in merge.reason
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        return recruiterRequest(scope, 200, { body: CandidateMergeReceiptBody ->
            require(parseUuid(body.sourceId) == merge.sourceId && parseUuid(body.targetId) == merge.targetId &&
                body.targetVersion > merge.targetVersion && body.applicationsMoved >= 0)
            parseUuid(body.mergeId)
            Instant.parse(body.occurredAt)
            CandidateMergeReceipt(merge.targetId, body.applicationsMoved)
        }) { bearer ->
            mergeCandidates(bearer, CandidateMergeBody(
                merge.sourceId.toString(), merge.targetId.toString(), merge.sourceVersion, merge.targetVersion, merge.reason,
            ))
        }
    }

    override suspend fun candidateDuplicates(scope: StaffVacancyScope, candidateId: UUID, page: Int) =
        recruiterRequest(scope, 200, { body: AccountPageResponse<CandidateDuplicateHintBody> ->
            body.applicationPage(page) { hint ->
                val id = parseUuid(hint.candidateId)
                require(id != candidateId && hint.displayName.isNotBlank() && hint.reasons.isNotEmpty())
                CandidateDuplicateHint(id, hint.displayName, hint.reasons.map { reason ->
                    DuplicateMatchReason.entries.firstOrNull { it.wireName == reason } ?: DuplicateMatchReason.Unknown
                }.distinct())
            }
        }) { bearer -> candidateDuplicates(bearer, candidateId.toString(), page) }

    override suspend fun segments(scope: StaffVacancyScope, page: Int, search: String) =
        recruiterRequest(scope, 200, { body: AccountPageResponse<CandidateSegmentBody> ->
            body.applicationPage(page) { it.toSegment() }
        }) { bearer -> segments(bearer, page, search.ifBlank { null }) }

    override suspend fun createSegment(scope: StaffVacancyScope, name: String, filters: CandidateSegmentFilters) =
        recruiterRequest(scope, 201, { body: CandidateSegmentBody -> body.toSegment() }) {
            bearer -> createSegment(bearer, CreateSegmentBody(name, filters.toBody()))
        }

    override suspend fun updateSegment(scope: StaffVacancyScope, segment: CandidateSegment) =
        recruiterRequest(scope, 200, { body: CandidateSegmentBody -> body.toSegment(segment.id) }) {
            bearer -> updateSegment(bearer, segment.id.toString(), UpdateSegmentBody(segment.version, segment.name, segment.filters.toBody()))
        }

    override suspend fun deleteSegment(scope: StaffVacancyScope, segment: CandidateSegment) =
        recruiterNoContent(scope) { bearer -> deleteSegment(bearer, segment.id.toString(), segment.version) }

    override suspend fun segmentCandidates(scope: StaffVacancyScope, id: UUID, page: Int, sort: CandidateSort) =
        recruiterRequest(scope, 200, { body: AccountPageResponse<RecruitingCandidateCardBody> ->
            body.applicationPage(page) { it.toCandidateCard() }
        }) { bearer -> segmentCandidates(bearer, id.toString(), page, sort.wireName) }

    override suspend fun candidates(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: RecruitingDirectoryQuery) =
        recruiterRequest(scope, 200, { body: AccountPageResponse<RecruitingCandidateCardBody> ->
            body.applicationPage(page) { it.toCandidateCard() }
        }) { bearer ->
            directory(bearer, page, query.search.ifBlank { null }, vacancyId?.toString(),
                query.stage?.wireName, query.origin?.wireName, query.sort.wireName, query.tag.ifBlank { null }, query.inReserve)
        }

    override suspend fun candidate(scope: StaffVacancyScope, id: UUID) =
        recruiterRequest(scope, 200, { body: RecruitingCandidateCardBody -> body.toCandidateCard(id) }) {
            bearer -> candidateCard(bearer, id.toString())
        }

    override suspend fun addTag(scope: StaffVacancyScope, id: UUID, name: String) =
        recruiterRequest(scope, 200, CandidateTagBody::toCandidateTag) { bearer ->
            addCandidateTag(bearer, id.toString(), AddCandidateTagBody(name))
        }

    override suspend fun removeTag(scope: StaffVacancyScope, id: UUID, tagId: UUID) =
        recruiterNoContent(scope) { bearer -> removeCandidateTag(bearer, id.toString(), tagId.toString()) }

    override suspend fun setReserve(scope: StaffVacancyScope, id: UUID, inReserve: Boolean) =
        recruiterNoContent(scope) { bearer ->
            if (inReserve) enterCandidateReserve(bearer, id.toString()) else exitCandidateReserve(bearer, id.toString())
        }

    override suspend fun candidateTimeline(scope: StaffVacancyScope, id: UUID, page: Int) =
        recruiterRequest(scope, 200, { body: AccountPageResponse<RecruitingCandidateEventBody> ->
            body.applicationPage(page) {
                require(it.version > 0)
                RecruitingCandidateEvent(parseUuid(it.applicationId), parseUuid(it.vacancyId), it.vacancyTitle, it.version,
                    stage(it.canonicalStage), it.statusReason, Instant.parse(it.occurredAt))
            }
        }) { bearer -> candidateTimeline(bearer, id.toString(), page) }

    override suspend fun importCandidates(
        scope: StaffVacancyScope, vacancyId: UUID, rows: List<CandidateImportRow>,
    ): AuthResult<List<CandidateImportOutcome>> {
        if (rows.size !in 1..MAX_IMPORT_ROWS) return AuthResult.Failure(AuthIssue.InvalidInput)
        return session.staffVacancyRequest(scope, UserRole.Hr) { token ->
            request(token, 200, { report: CandidateImportReportBody -> report.toOutcomes(rows.size) }) {
                bearer -> importCandidates(bearer, CandidateImportBody(vacancyId.toString(), rows.map {
                    CandidateImportRowBody(it.entry.displayName, it.entry.email, it.key.toString(), it.entry.publicationId?.toString())
                }))
            }
        }
    }

    override suspend fun registerCandidate(scope: StaffVacancyScope, vacancyId: UUID, name: String, email: String) =
        recruiterRequest(scope, 201, { body: RegisteredCandidateBody ->
            require(parseUuid(body.vacancyId) == vacancyId && body.displayName.isNotBlank())
            RecruitingCandidate(parseUuid(body.id), vacancyId, body.displayName)
        }) { bearer -> registerCandidate(bearer, RegisterCandidateBody(vacancyId.toString(), name, email)) }

    override suspend fun createStaffApplication(
        scope: StaffVacancyScope, candidate: RecruitingCandidate, publicationId: UUID?, key: UUID,
    ) = recruiterRequest(scope, 201, { body: StaffApplicationBody ->
        body.toStaffApplication().also {
            require(it.vacancyId == candidate.vacancyId && it.candidateId == candidate.id && it.publicationId == publicationId)
        }
    }) { bearer ->
        createStaffApplication(bearer, key.toString(),
            StaffApplyBody(candidate.vacancyId.toString(), candidate.id.toString(), publicationId?.toString()))
    }

    override suspend fun assignStage(
        scope: StaffVacancyScope, source: StaffApplication, membershipId: UUID?, reason: String,
    ): AuthResult<Unit> {
        if (scope.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        val cleanReason = reason.trim()
        if (!source.canAssignStage || source.stageId == null || source.stageAssigneeRole == null ||
            source.version !in 1 until Int.MAX_VALUE || membershipId == UUID(0, 0) ||
            reason.length > 1000 || cleanReason.isEmpty() || '\u0000' in reason
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        return recruiterRequest(scope, 200, { body: StageAssignmentReceiptBody ->
            require(parseUuid(body.applicationId) == source.id && parseUuid(body.stageId) == source.stageId &&
                readStageAssignee(body.role) == source.stageAssigneeRole && body.membershipId?.let(::parseUuid) == membershipId)
            require(body.version == source.version + 1 ||
                (body.version == source.version && membershipId == source.stageAssigneeMembershipId))
            Instant.parse(body.updatedAt)
            Unit
        }) { bearer ->
            assignStage(bearer, source.id.toString(), AssignStageBody(source.version, membershipId?.toString(), cleanReason))
        }
    }

    override suspend fun stageAssignments(scope: StaffVacancyScope, id: UUID, page: Int) =
        staffRequest(scope, { body: AccountPageResponse<StageAssignmentEventBody> ->
            body.applicationPage(page) { row ->
                require(row.version > 0 && row.reason.isNotBlank() && row.previousMembershipId != row.membershipId)
                StageAssignmentEvent(row.version, parseUuid(row.stageId), parseUuid(row.changedByMembershipId),
                    row.previousMembershipId?.let(::parseUuid), row.membershipId?.let(::parseUuid),
                    row.reason, Instant.parse(row.occurredAt))
            }
        }) { bearer -> stageAssignments(bearer, id.toString(), page) }

    override suspend fun decide(
        scope: StaffVacancyScope, source: StaffApplication, request: ApplicationDecisionRequest,
    ): AuthResult<Unit> {
        if (scope.role != UserRole.HiringManager) return AuthResult.Failure(AuthIssue.Forbidden)
        val allowed = when (request.decision) {
            StaffApplicationDecision.Shortlist -> source.canShortlist && !source.shortlisted && request.stageId == null
            StaffApplicationDecision.Reject -> source.rejectionTargets.any { it.id == request.stageId }
        }
        val reason = request.reason.trim()
        if (!allowed || source.version !in 1 until Int.MAX_VALUE || request.reason.length > 1000 ||
            reason.isEmpty() || '\u0000' in reason
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        val expectedStage = if (request.decision == StaffApplicationDecision.Reject) ApplicationStage.Rejected else source.stage
        val expectedId = request.stageId ?: source.stageId
        return staffRequest(scope, { body: ApplicationDecisionReceiptBody ->
            val stageId = parseUuid(body.stageId)
            require(parseUuid(body.applicationId) == source.id && body.decision == request.decision.wireName &&
                body.version == source.version + 1 && stageId != UUID(0, 0) &&
                (expectedId == null || stageId == expectedId) && stage(body.canonicalStage) == expectedStage)
            Instant.parse(body.occurredAt)
            Unit
        }) { bearer ->
            decide(bearer, source.id.toString(),
                ApplicationDecisionBody(request.decision.wireName, source.version, reason, request.stageId?.toString()))
        }
    }

    override suspend fun bulkTransition(
        scope: StaffVacancyScope, items: List<BulkTransitionItem>, key: UUID,
    ): AuthResult<List<BulkTransitionOutcome>> {
        if (scope.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        if (items.size !in 1..MAX_BULK_TRANSITIONS || items.distinctBy { it.source.id }.size != items.size ||
            key == UUID(0, 0) || items.any {
                it.source.version !in 1 until Int.MAX_VALUE || it.target !in it.source.transitionTargets ||
                    (it.reason?.length ?: 0) > 1000 || it.reason?.contains('\u0000') == true ||
                    (it.target.canonicalStage == ApplicationStage.Rejected && it.normalizedReason == null)
            }
        ) return AuthResult.Failure(AuthIssue.InvalidInput)

        return recruiterRequest(scope, 200, { body: BulkTransitionReceiptBody ->
            require(body.items.size == items.size)
            items.zip(body.items) { submitted, result ->
                val id = parseUuid(result.applicationId)
                require(id == submitted.source.id)
                val issue = if (result.code == null) {
                    requireNotNull(result.transition).verifyTransition(submitted.source, submitted.target)
                    null
                } else {
                    require(result.transition == null && result.code.isNotBlank())
                    when (result.code) {
                        "invalid_input" -> AuthIssue.InvalidInput
                        "not_found" -> AuthIssue.NotFound
                        "version_conflict" -> AuthIssue.Conflict
                        "invalid_transition" -> AuthIssue.InvalidVacancyTransition
                        "rejection_reason_required" -> AuthIssue.RejectionReasonRequired
                        else -> AuthIssue.Unexpected
                    }
                }
                BulkTransitionOutcome(id, issue)
            }
        }) { bearer ->
            bulkTransition(bearer, key.toString(), BulkTransitionBody(items.map {
                BulkTransitionItemBody(it.source.id.toString(), it.target.id.toString(), it.source.version, it.normalizedReason)
            }))
        }
    }

    override suspend fun transition(
        scope: StaffVacancyScope, source: StaffApplication, stageId: UUID, reason: String?,
    ): AuthResult<Unit> {
        if (scope.role != UserRole.Hr) return AuthResult.Failure(AuthIssue.Forbidden)
        val target = source.transitionTargets.firstOrNull { it.id == stageId }
        if (source.version !in 1 until Int.MAX_VALUE || target == null || (reason?.length ?: 0) > 1000 ||
            reason?.contains('\u0000') == true
        ) return AuthResult.Failure(AuthIssue.InvalidInput)
        val cleanReason = reason?.trim()?.ifEmpty { null }
        if (target.canonicalStage == ApplicationStage.Rejected && cleanReason == null) {
            return AuthResult.Failure(AuthIssue.RejectionReasonRequired)
        }
        return recruiterRequest(scope, 200, { body: ApplicationTransitionReceiptBody ->
            body.verifyTransition(source, target)
        }) { bearer ->
            transition(bearer, source.id.toString(), TransitionApplicationBody(stageId.toString(), source.version, cleanReason))
        }
    }

    override suspend fun transfer(scope: StaffVacancyScope, request: ApplicationTransferRequest): AuthResult<UUID> {
        val source = request.source
        val reason = request.reason.trim()
        if (!source.canTransfer || request.targetVacancyId == source.vacancyId ||
            request.targetVacancyId == UUID(0, 0) || request.reason.length > 1000 || reason.isEmpty() || '\u0000' in reason
        ) return AuthResult.Failure(AuthIssue.InvalidInput)

        return recruiterRequest(scope, 200, { body: ApplicationTransferReceiptBody ->
            require(parseUuid(body.sourceApplicationId) == source.id && body.sourceVersion > source.version)
            require(parseUuid(body.targetVacancyId) == request.targetVacancyId && body.targetVersion > 0)
            parseUuid(body.transferId)
            Instant.parse(body.occurredAt)
            parseUuid(body.targetApplicationId).also { require(it != source.id) }
        }) { bearer ->
            transfer(bearer, source.id.toString(),
                TransferApplicationBody(request.targetVacancyId.toString(), source.version, reason))
        }
    }

    override suspend fun list(scope: StaffVacancyScope, vacancyId: UUID?, page: Int, query: ApplicationQuery) =
        staffRequest(scope, { body: AccountPageResponse<StaffApplicationBody> ->
            body.applicationPage(page) { row ->
                row.toStaffApplication().also {
                    require((vacancyId == null || it.vacancyId == vacancyId) &&
                        (query.stage == null || it.stage == query.stage) && (!query.shortlistedOnly || it.shortlisted))
                }
            }
        }) { bearer ->
            staffList(bearer, page, vacancyId?.toString(), query.search.ifBlank { null }, query.stage?.wireName, query.sort,
                true.takeIf { query.shortlistedOnly })
        }

    override suspend fun detail(scope: StaffVacancyScope, id: UUID) =
        staffRequest(scope, { body: StaffApplicationBody -> body.toStaffApplication(id) }) { bearer -> staffDetail(bearer, id.toString()) }

    override suspend fun timeline(scope: StaffVacancyScope, id: UUID, page: Int) =
        staffRequest(scope, timelinePage(page)) { bearer -> timeline(bearer, id.toString(), page) }

    override suspend fun apply(userId: UUID, vacancyId: UUID, key: UUID) =
        candidateRequest(userId, 201, { body: ApplicationBody ->
            body.toApplication().also { require(it.vacancyId == vacancyId) }
        }) { bearer -> apply(bearer, key.toString(), ApplyBody(vacancyId.toString())) }

    override suspend fun list(userId: UUID, page: Int, query: ApplicationQuery) =
        candidateRequest(userId, 200, { body: AccountPageResponse<ApplicationBody> -> body.applicationPage(page) { it.toApplication() } }) {
            bearer -> list(bearer, page, query.search.ifBlank { null }, query.stage?.wireName, query.sort)
        }

    override suspend fun detail(userId: UUID, id: UUID) =
        candidateRequest(userId, 200, { body: ApplicationBody -> body.toApplication(id) }) { bearer -> detail(bearer, id.toString()) }

    override suspend fun timeline(userId: UUID, id: UUID, page: Int) =
        candidateRequest(userId, 200, timelinePage(page)) { bearer -> timeline(bearer, id.toString(), page) }

    override suspend fun withdraw(userId: UUID, id: UUID, version: Int) =
        candidateRequest(userId, 200, { body: ApplicationBody -> body.toApplication(id) }) {
            bearer -> withdraw(bearer, id.toString(), WithdrawBody(version))
        }

    private suspend fun <T, R> candidateRequest(
        userId: UUID, expected: Int, map: (T) -> R, call: suspend ApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> = session.candidateRequest(userId) { token -> request(token, expected, map, call) }

    private suspend fun <T, R> staffRequest(
        scope: StaffVacancyScope, map: (T) -> R, call: suspend ApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> {
        if (!scope.canBrowse) return AuthResult.Failure(AuthIssue.Forbidden)
        return session.staffVacancyRequest(scope, scope.role) { token -> request(token, 200, map, call) }
    }

    private suspend fun <T, R> recruiterRequest(
        scope: StaffVacancyScope, status: Int, map: (T) -> R, call: suspend ApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> = session.staffVacancyRequest(scope, UserRole.Hr) { token -> request(token, status, map, call) }

    private suspend fun recruiterNoContent(
        scope: StaffVacancyScope, call: suspend ApplicationApi.(String) -> Response<Unit>,
    ): AuthResult<Unit> = session.staffVacancyRequest(scope, UserRole.Hr) { token ->
        responseRequest(token, 204, { Unit }, call)
    }

    private suspend fun <T, R> request(
        token: String, expected: Int, map: (T) -> R, call: suspend ApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> = responseRequest(token, expected, { map(requireNotNull(it.body())) }, call)

    private suspend fun <T, R> responseRequest(
        token: String, expected: Int, map: (Response<T>) -> R, call: suspend ApplicationApi.(String) -> Response<T>,
    ): AuthResult<R> = withContext(io) {
        if (api == null) return@withContext AuthResult.Failure(AuthIssue.NotConfigured)
        if (!canReachServer()) return@withContext AuthResult.Failure(AuthIssue.LocalPermission)
        try {
            val response = api.call("Bearer $token")
            if (response.code() == expected) {
                AuthResult.Success(map(response))
            } else {
                val problem = response.errorBody()?.use { body ->
                    try {
                        json.decodeFromString<ProblemResponse>(body.string())
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
                response.toFailure(problem)
            }
        } catch (_: IOException) {
            AuthResult.Failure(AuthIssue.Network)
        } catch (_: IllegalArgumentException) {
            AuthResult.Failure(AuthIssue.Unexpected)
        } catch (_: DateTimeParseException) {
            AuthResult.Failure(AuthIssue.Unexpected)
        }
    }
}

private fun CandidateSegmentFilters.toBody() = SegmentFiltersBody(
    search.ifBlank { null }, vacancyId?.toString(), stage?.wireName, origin?.wireName, tag.ifBlank { null }, inReserve,
)

private fun CandidateSegmentBody.toSegment(expected: UUID? = null): CandidateSegment {
    val id = parseUuid(id)
    require(version > 0 && name.isNotBlank() && (expected == null || expected == id))
    return CandidateSegment(id, version, name, CandidateSegmentFilters(
        filters.search.orEmpty(), filters.vacancyId?.let(::parseUuid),
        filters.stage?.let { requireNotNull(stage(it)) },
        filters.origin?.let { origin -> requireNotNull(CandidateOrigin.entries.firstOrNull { it.wireName == origin }) },
        filters.tag.orEmpty(), filters.inReserve,
    ))
}

private fun RecruitingCandidateCardBody.toCandidateCard(expected: UUID? = null): RecruitingCandidateCard {
    val id = parseUuid(id)
    require((expected == null || expected == id) && displayName.isNotBlank() && applicationCount >= 0 &&
        (version == null || version > 0))
    return RecruitingCandidateCard(id, displayName, CandidateOrigin.entries.firstOrNull { it.wireName == origin },
        Instant.parse(createdAt), applicationCount, lastApplicationAt?.let(Instant::parse),
        inReserve, tags.map(CandidateTagBody::toCandidateTag), version)
}

private fun CandidateTagBody.toCandidateTag(): CandidateTag {
    require(name.isNotBlank())
    return CandidateTag(parseUuid(id), name)
}

private fun CandidateImportReportBody.toOutcomes(size: Int): List<CandidateImportOutcome> {
    require(rows.size == size && rows.map { it.row }.toSet() == (1..size).toSet())
    val result = rows.sortedBy { it.row }.map {
        val candidate = it.candidateId?.let(::parseUuid)
        val application = it.applicationId?.let(::parseUuid)
        require(if (it.errorCode == null) candidate != null && application != null
            else it.errorCode.isNotBlank() && candidate == null && application == null)
        CandidateImportOutcome(it.row, candidate, application, it.errorCode)
    }
    require(succeeded == result.count { it.errorCode == null } && failed == size - succeeded)
    return result
}

private val ApplicationQuery.sort get() = if (oldestFirst) "updatedAt" else "-updatedAt"

private fun timelinePage(page: Int): (AccountPageResponse<ApplicationEventBody>) -> AccountPage<ApplicationEvent> = { body ->
    body.applicationPage(page) {
        require(it.version > 0)
        ApplicationEvent(it.version, stage(it.canonicalStage), it.statusReason, Instant.parse(it.occurredAt))
    }
}

private fun StaffApplicationBody.toStaffApplication(expected: UUID? = null): StaffApplication {
    val applicationId = parseUuid(id)
    require(version > 0 && (expected == null || expected == applicationId))
    val targets = if ("transition" in allowedActions) transitionTargets.orEmpty().map(PipelineStageBody::toPipelineStage) else emptyList()
    val rejectionTargets = if ("reject" in allowedActions) decisionTargets.orEmpty().map(PipelineStageBody::toPipelineStage) else emptyList()
    require(targets.distinctBy { it.id }.size == targets.size && rejectionTargets.distinctBy { it.id }.size == rejectionTargets.size)
    require(rejectionTargets.all { it.canonicalStage == ApplicationStage.Rejected })
    return StaffApplication(applicationId, parseUuid(vacancyId), vacancyTitle, parseUuid(candidateId), candidateDisplayName,
        publicationId?.let(::parseUuid), stage(canonicalStage), statusReason, Instant.parse(updatedAt), version,
        stageDueAt?.let(Instant::parse), readStageAssignee(stageAssigneeRole), rejectionReason, targets,
        stageId?.let(::parseUuid), shortlisted, shortlistReason, "shortlist" in allowedActions && !shortlisted, rejectionTargets,
        stageAssigneeMembershipId?.let(::parseUuid), "assignStage" in allowedActions && stageId != null && stageAssigneeRole != null)
}

private fun ApplicationTransitionReceiptBody.verifyTransition(source: StaffApplication, target: PipelineStage) {
    require(parseUuid(id) == source.id && parseUuid(stageId) == target.id)
    require(version == source.version + 1 && stage(canonicalStage) == target.canonicalStage)
    Instant.parse(updatedAt)
    stageDueAt?.let(Instant::parse)
    readStageAssignee(stageAssigneeRole)
}

private fun stage(value: String) = ApplicationStage.entries.firstOrNull { it.wireName == value }

private fun ApplicationBody.toApplication(expected: UUID? = null): CandidateApplication {
    val applicationId = parseUuid(id)
    require(version > 0 && (expected == null || expected == applicationId))
    return CandidateApplication(applicationId, parseUuid(vacancyId), vacancyTitle, stage(canonicalStage),
        statusReason, version, Instant.parse(updatedAt), allowedActions.toSet())
}

private fun <T, R> AccountPageResponse<T>.applicationPage(expected: Int, map: (T) -> R): AccountPage<R> {
    require(page == expected && pageSize in 1..100 && total >= 0)
    return AccountPage(items.map(map), page, pageSize, total)
}
