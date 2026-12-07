package com.example.mobileapp

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.mobileapp.domain.AuthResult
import com.example.mobileapp.domain.Interview
import com.example.mobileapp.domain.InterviewMode
import com.example.mobileapp.domain.InterviewPlan
import com.example.mobileapp.domain.InterviewPlanDraft
import com.example.mobileapp.domain.InterviewStatus
import com.example.mobileapp.feature.account.InterviewPlanScreen
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InterviewPlanRecreationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun recreatesEditorWithDraftAndDropsItWhenServerRevisionChanges() {
        val id = UUID(0, 465)
        var source = Interview(id, UUID(0, 466), null, null, InterviewStatus.Scheduled, InterviewMode.InPerson,
            "Room", 4, setOf("editPlan"))
        var saves = 0
        fun mount() {
            compose.activityRule.scenario.onActivity { activity ->
                activity.setContent {
                    val navigation = rememberNavController()
                    NavHost(navigation, startDestination = "interviews") {
                        composable("interviews") {
                            TextButton(onClick = { navigation.navigate("plan") }) { Text("Open interview plan") }
                        }
                        composable("plan") {
                            InterviewPlanScreen(
                                loadPlan = { AuthResult.Success(InterviewPlan(id, source.version, null, InterviewPlanDraft(emptyList(), emptyList()))) },
                                loadInterview = { AuthResult.Success(source) },
                                save = { _, _ -> saves++; error("The test must never submit") },
                                onBack = { navigation.popBackStack() },
                                onLocalPermission = {},
                            )
                        }
                    }
                }
            }
        }

        mount()
        compose.onNodeWithText("Open interview plan").performClick()
        click(R.string.interview_plan_edit)
        click(R.string.interview_plan_add_question)
        compose.onNode(hasSetTextAction() and hasText(compose.activity.getString(R.string.interview_plan_question)))
            .performScrollTo().performTextInput("Synthetic question")

        compose.activityRule.scenario.recreate()
        mount()
        compose.onNode(hasSetTextAction() and hasText("Synthetic question")).performScrollTo().assertIsDisplayed()

        compose.runOnIdle { source = source.copy(version = 5) }
        compose.activityRule.scenario.recreate()
        mount()
        compose.onNodeWithText(compose.activity.getString(R.string.interview_version_conflict)).performScrollTo().assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText("Synthetic question")).assertDoesNotExist()
        click(R.string.interview_plan_edit)
        compose.onNode(hasSetTextAction() and hasText("Synthetic question")).assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, saves) }
    }

    private fun click(resource: Int) {
        compose.onNodeWithText(compose.activity.getString(resource)).performScrollTo().performClick()
    }
}
