package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.localization.AppLanguage
import com.example.core.localization.agentCopyFor
import com.example.core.localization.moduleCopyFor
import com.example.core.model.AgentId
import com.example.core.model.DashboardModuleId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxxhdpi")
class AppLaunchCrashTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `MainActivity launches and opens Chief Orchestrator without crashing`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_open_orchestrator_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("navin_ai_mode_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_orchestrator_spotlight").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_back_button").assertIsDisplayed()
    }

    @Test
    fun `all DashboardModuleId and AgentId links resolve non-null across all languages`() {
        DashboardModuleId.entries.forEach { moduleId ->
            if (moduleId == DashboardModuleId.PROFILE_SETTINGS) {
                assertTrue(moduleId.linkedAgent == null)
            } else {
                assertNotNull("linkedAgent must be non-null for $moduleId", moduleId.linkedAgent)
                AppLanguage.entries.forEach { lang ->
                    assertTrue(agentCopyFor(moduleId.linkedAgent!!, lang).title.isNotBlank())
                }
            }
        }
        AgentId.entries.forEach { agentId ->
            val linked = agentId.linkedModule
            assertNotNull("linkedModule must be non-null for $agentId", linked)
            AppLanguage.entries.forEach { lang ->
                assertFalse(moduleCopyFor(linked, lang).title.isBlank())
            }
        }
    }

    @Test
    fun `Google Web Client ID resource is configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = context.getString(R.string.google_web_client_id)
        assertTrue(
            "Expected valid Google Web Client ID",
            clientId.endsWith(".apps.googleusercontent.com")
        )
    }

    @Test
    fun `GoogleAuthHelper error formatter handles missing certificates safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val formatted = com.example.core.firebase.GoogleAuthHelper.formatAuthError(
            context = context,
            detail = "Developer console is not set up correctly.",
            errorType = "android.credentials.GetCredentialException.TYPE_NO_CREDENTIAL"
        )
        assertTrue(formatted.contains("Developer console is not set up correctly."))
    }
}
