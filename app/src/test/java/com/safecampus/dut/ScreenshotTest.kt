package com.safecampus.dut

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasContentDescription
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.safecampus.dut.data.db.SafeCampusDatabase
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.repo.SeedData
import com.safecampus.dut.data.repo.ThemeMode
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.screens.AlertsScreen
import com.safecampus.dut.ui.screens.AssistantScreen
import com.safecampus.dut.ui.screens.ChatThreadScreen
import com.safecampus.dut.ui.screens.ConsoleIncidentsScreen
import com.safecampus.dut.ui.screens.ConsoleScreen
import com.safecampus.dut.ui.screens.ContactsScreen
import com.safecampus.dut.ui.screens.GuideScreen
import com.safecampus.dut.ui.screens.HomeScreen
import com.safecampus.dut.ui.screens.LoginScreen
import com.safecampus.dut.ui.screens.MoreScreen
import com.safecampus.dut.ui.screens.MyReportsScreen
import com.safecampus.dut.ui.screens.RegisterScreen
import com.safecampus.dut.ui.screens.ReportScreen
import com.safecampus.dut.ui.screens.SafeWalkScreen
import com.safecampus.dut.ui.screens.SosListScreen
import com.safecampus.dut.ui.screens.TipsScreen
import com.safecampus.dut.ui.screens.BroadcastScreen
import com.safecampus.dut.ui.screens.ProfileScreen
import com.safecampus.dut.ui.theme.SafeCampusTheme
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens with the demo data, both to check the layouts and to produce the screenshots in
 * docs/screenshots. Record with: ./gradlew recordRoborazziDebug
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi", application = android.app.Application::class)
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var container: AppContainer
    private lateinit var student: UserEntity
    private lateinit var officer: UserEntity

    @Before fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SafeCampusDatabase::class.java).allowMainThreadQueries().build()
        SeedData.seedIfEmpty(db)
        container = AppContainer(context, db)
        student = db.users().findByEmail(SeedData.STUDENT_EMAIL)!!
        officer = db.users().findByEmail(SeedData.OFFICER_EMAIL)!!
        // One live SOS, so the officer screens show how a panic alert looks.
        val sipho = db.users().findByEmail("sipho@safecampus.demo")!!
        container.panic.trigger(sipho, com.safecampus.dut.location.LocationFix(-29.8577, 31.0119, 9f, 0), textContacts = false) { _, _ -> false }
        Unit
    }

    // The in-memory database is not closed here: the compose rule disposes the screen only after @After runs,
    // so screens that still write (e.g. chat marking messages read) would hit a closed database. It is freed
    // with the test.

    private fun shot(name: String, user: UserEntity? = null, dark: Boolean = false, content: @Composable (NavHostController) -> Unit) {
        compose.setContent {
            SafeCampusTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                CompositionLocalProvider(LocalContainer provides container, LocalUser provides (user ?: student)) {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "screen") { composable("screen") { content(nav) } }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../docs/screenshots/$name.png", RoborazziOptions())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onRoot() = onNode(androidx.compose.ui.test.isRoot())

    @Test fun login() = shot("01-login") { LoginScreen(onRegister = {}) }
    @Test fun register() = shot("02-register") { RegisterScreen(onBack = {}) }
    @Test fun home() = shot("03-home", student) { HomeScreen(it) }
    @Test fun homeDark() = shot("03b-home-dark", student, dark = true) { HomeScreen(it) }
    @Test fun alerts() = shot("04-alerts", student) { AlertsScreen(it) }

    @Test fun reportWithAiSuggestion() {
        shot("05-report", student) { ReportScreen(it) }
        compose.onNodeWithText("Describe it").performTextInput("A man grabbed my phone at the main gate and ran towards the taxi rank")
        // The suggestion is debounced on the main looper; let that time pass.
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS)
        compose.waitForIdle()
        compose.onNodeWithText("AI suggestion").assertExists()
        compose.onRoot().captureRoboImage("../docs/screenshots/05-report.png")
    }

    @Test fun myReports() = shot("06-my-reports", student) { MyReportsScreen(it) }
    @Test fun chat() = shot("07-chat", student) { ChatThreadScreen(it, student.id, showBack = false) }

    @Test fun assistant() {
        shot("08-assistant", student) { AssistantScreen(it) }
        compose.onNodeWithText("Ask about staying safe").performTextInput("what do I do if there's a shooter on campus")
        compose.onNode(hasContentDescription("Ask")).performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../docs/screenshots/08-assistant.png")
    }

    @Test fun tips() = shot("09-tips", student) { TipsScreen(it) }
    @Test fun guide() = shot("10-guide-lockdown", student) { GuideScreen(it, "lockdown") }
    @Test fun contacts() = shot("11-contacts", student) { ContactsScreen(it) }
    @Test fun safeWalk() = shot("12-safe-walk", student) { SafeWalkScreen(it) }
    @Test fun more() = shot("13-more", student) { MoreScreen(it) }
    @Test fun profile() = shot("14-settings", student) { ProfileScreen(it) }
    @Test fun console() = shot("20-officer-console", officer) { ConsoleScreen(it) }
    @Test fun officerReports() = shot("21-officer-reports", officer) { ConsoleIncidentsScreen(it) }
    @Test fun officerSos() = shot("22-officer-sos", officer) { SosListScreen(it) }
    @Test fun broadcast() = shot("23-officer-broadcast", officer) { BroadcastScreen(it) }
}
