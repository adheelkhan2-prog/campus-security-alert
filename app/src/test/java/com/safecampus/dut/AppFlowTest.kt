package com.safecampus.dut

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.safecampus.dut.data.db.SafeCampusDatabase
import com.safecampus.dut.data.repo.SeedData
import com.safecampus.dut.ui.SafeCampusRoot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** Drives the whole app (real navigation, database and session) the way a user would. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w400dp-h860dp", application = android.app.Application::class)
class AppFlowTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var container: AppContainer

    @Before fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SafeCampusDatabase::class.java).allowMainThreadQueries().build()
        SeedData.seedIfEmpty(db)
        container = AppContainer(context, db)
        container.session.signOut()
        compose.setContent { SafeCampusRoot(container, MutableStateFlow(null)) }
    }

    // The database is left open: the compose rule disposes the app only after @After, and closing it
    // first can race with screens that are still writing.
    @After fun tearDown() { runBlocking { container.session.signOut() } }

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun settle() {
        repeat(5) { ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS); compose.waitForIdle() }
    }

    private fun waitForText(text: String) = compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun `student signs in, reports an incident, and the officer sees it`() {
        waitForText("Sign in")
        compose.onNodeWithText("Student").performClick()
        waitForText("Alerts for you")

        compose.onNode(hasText("Report") and isTab).performClick()
        waitForText("Report an incident")
        compose.onNode(hasSetTextAction() and hasText("What happened? (short title)")).performTextInput("Bag stolen")
        compose.onNode(hasSetTextAction() and hasText("Describe it")).performTextInput("Someone stole my bag with my laptop from the cafeteria table")
        settle()
        compose.onNodeWithText("Send report to Security").performScrollTo().performClick()
        settle()
        waitForText("Report sent")

        val report = runBlocking { container.incidents.all().first().first { it.title == "Bag stolen" } }
        assertEquals(com.safecampus.dut.data.model.IncidentCategory.THEFT, report.category)

        // Sign out and back in as the officer.
        runBlocking { container.session.signOut() }
        waitForText("Sign in")
        compose.onNodeWithText("Officer").performClick()
        waitForText("Security console")
        compose.onNode(hasText("Reports") and isTab).performClick()
        waitForText("Bag stolen")
    }

    @Test fun `new user registers and lands on the home screen`() {
        waitForText("Create an account")
        compose.onNodeWithText("Create an account").performClick()
        waitForText("Create your account")
        compose.onNode(hasSetTextAction() and hasText("Full name")).performTextInput("Lerato Dlamini")
        compose.onNode(hasSetTextAction() and hasText("Email")).performTextInput("lerato@dut4life.ac.za")
        compose.onNode(hasSetTextAction() and hasText("Student number")).performTextInput("23011122")
        compose.onNode(hasSetTextAction() and hasText("Cell phone number")).performTextInput("0761234567")
        compose.onNodeWithContentDescription("Home campus: Choose").performClick()
        compose.onNodeWithText("City Campus").performClick()
        compose.onNode(hasSetTextAction() and hasText("Password")).performScrollTo().performTextInput("Lerato@2026")
        compose.onNode(hasSetTextAction() and hasText("Confirm password")).performScrollTo().performTextInput("Lerato@2026")
        compose.onNodeWithText("Create account").performScrollTo().performClick()
        waitForText("Alerts for you")
        val user = runBlocking { container.session.current()!! }
        assertEquals("City Campus", user.campus)
    }

    @Test fun `wrong password shows an error`() {
        waitForText("Sign in")
        compose.onNode(hasSetTextAction() and hasText("Email")).performTextInput(SeedData.STUDENT_EMAIL)
        compose.onNode(hasSetTextAction() and hasText("Password")).performTextInput("Wrong@123")
        compose.onAllNodesWithText("Sign in")[1].performClick()
        waitForText("Email or password is incorrect (4 attempts left)")
    }
}
