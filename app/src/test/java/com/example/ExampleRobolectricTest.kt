package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string and verify resources decode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(context.getString(R.string.app_name).isNotBlank())
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
        assertNotNull(BitmapFactory.decodeResource(context.resources, R.drawable.ic_xecution_logo))
        assertNotNull(BitmapFactory.decodeResource(context.resources, R.drawable.img_hero_command))
        assertNotNull(BitmapFactory.decodeResource(context.resources, R.drawable.img_agent_core))
    }

    @Test
    fun `main activity launches to auth screen without crashing`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("XECUTION.ORG").assertIsDisplayed()
        composeTestRule.onNodeWithText("EXECUTE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }
}
