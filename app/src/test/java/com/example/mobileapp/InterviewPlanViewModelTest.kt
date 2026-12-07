package com.example.mobileapp

import com.example.mobileapp.domain.AuthIssue
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.feature.account.InterviewPlanViewModel
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InterviewPlanViewModelTest {
    private val interview = Interview(UUID(0, 1), UUID(0, 2), null, null, InterviewStatus.Scheduled,
        InterviewMode.InPerson, "Room", 4, setOf("editPlan"))
    private val emptyPlan = InterviewPlan(interview.id, interview.version, null, InterviewPlanDraft(emptyList(), emptyList()))
    private val draft = InterviewPlanDraft(listOf("Describe one trade-off"), emptyList())

    @Test
    fun acceptsOnlyOneSaveAndRetainsTheFailureAfterReload() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val model = InterviewPlanViewModel()
            val pending = CompletableDeferred<AuthResult<InterviewPlan>>()
            val requests = mutableListOf<InterviewPlanDraft>()
            val submit: suspend (Interview, InterviewPlanDraft) -> AuthResult<InterviewPlan> = { source, data ->
                assertEquals(4, source.version)
                requests += data
                pending.await()
            }
            model.open(emptyPlan, interview)
            model.update(draft)
            model.save(interview, submit)
            model.save(interview, submit)
            model.reload()
            runCurrent()
            assertTrue(model.saving)
            assertEquals(listOf(draft), requests)
            assertEquals(draft, model.draft)

            pending.complete(AuthResult.Failure(AuthIssue.InterviewVersionConflict))
            runCurrent()
            assertEquals(1, model.revision)
            assertNull(model.draft)
            assertEquals(AuthIssue.InterviewVersionConflict, model.failure?.issue)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun keepsDraftForMatchingVersionAndDropsItWhenPermissionsChange() {
        val model = InterviewPlanViewModel()
        model.open(emptyPlan, interview)
        model.update(draft)
        model.reconcile(emptyPlan, interview)
        assertEquals(draft, model.draft)

        val locked = interview.copy(allowedActions = emptySet())
        model.reconcile(emptyPlan, locked)
        assertNull(model.draft)
        assertEquals(AuthIssue.InterviewActionUnavailable, model.failure?.issue)
    }
}
