package com.example.mobileapp

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.domain.ApplicationStage
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewSchedule
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.domain.StaffApplication
import com.example.mobileapp.feature.account.ScheduleInterviewScreen
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ScheduleInterviewRecreationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun restoresUnscheduledDraftAndFinishesOneRequestAcrossActivityRecreation() {
        val source = StaffApplication(UUID(0, 475), UUID(0, 476), "Synthetic vacancy", UUID(0, 477), "Synthetic candidate",
            null, ApplicationStage.Interview, null, Instant.EPOCH, version = 1)
        val id = UUID(0, 478)
        val member = UUID(0, 479)
        val url = "https://example.test/meeting"
        val complete = CompletableDeferred<Unit>()
        val submissions = mutableListOf<InterviewSchedule>()
        var navigations = 0
        fun mount() {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    val navigation = rememberNavController()
                    NavHost(navigation, startDestination = "application") {
                        composable("application") {
                            TextButton(onClick = { navigation.navigate("schedule") }) { Text("Open schedule") }
                        }
                        composable("schedule") {
                            ScheduleInterviewScreen(
                                load = { AuthResult.Success(source) },
                                submit = { draft ->
                                    submissions += draft
                                    complete.await()
                                    AuthResult.Success(Interview(id, source.id, draft.startAt, draft.endAt,
                                        InterviewStatus.Scheduled, draft.mode, draft.location, 1, emptySet()))
                                },
                                onScheduled = { scheduled ->
                                    assertEquals(id, scheduled)
                                    navigations++
                                    navigation.navigate("interview") { popUpTo("schedule") { inclusive = true } }
                                },
                                onBack = { navigation.popBackStack() }, onLocalPermission = {},
                            )
                        }
                        composable("interview") { Text("Interview created") }
                    }
                }
            }
        }

        mount()
        compose.onNodeWithText("Open schedule").performClick()
        click(R.string.interviews_schedule_offer_slots)
        enter(R.string.interviews_join, url)
        enter(R.string.interviews_participants, member.toString())
        compose.activityRule.scenario.recreate()
        mount()
        compose.onNode(hasSetTextAction() and hasText(url)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(compose.activity.getString(R.string.interviews_schedule_start)).assertDoesNotExist()

        click(R.string.interviews_schedule_save)
        compose.runOnIdle { assertEquals(1, submissions.size) }
        compose.activityRule.scenario.recreate()
        mount()
        compose.onNodeWithText(compose.activity.getString(R.string.interviews_schedule_save)).assertIsNotEnabled()
        compose.runOnIdle { complete.complete(Unit) }

        compose.onNodeWithText("Interview created").assertIsDisplayed()
        compose.runOnIdle {
            val draft = submissions.single()
            assertNull(draft.startAt)
            assertNull(draft.endAt)
            assertEquals(url, draft.location)
            assertEquals(listOf(member), draft.interviewerMembershipIds)
            assertEquals(1, navigations)
        }
    }

    private fun click(resource: Int) {
        compose.onNodeWithText(compose.activity.getString(resource)).performScrollTo().performClick()
    }

    private fun enter(resource: Int, value: String) {
        compose.onNode(hasSetTextAction() and hasText(compose.activity.getString(resource))).performScrollTo().performTextInput(value)
    }
}
