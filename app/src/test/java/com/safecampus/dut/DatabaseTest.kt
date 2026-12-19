package com.safecampus.dut

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.safecampus.dut.data.db.EmergencyContactEntity
import com.safecampus.dut.data.db.SafeCampusDatabase
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.PanicStatus
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.AlertRepository
import com.safecampus.dut.data.repo.AuthRepository
import com.safecampus.dut.data.repo.AuthResult
import com.safecampus.dut.data.repo.ChatRepository
import com.safecampus.dut.data.repo.IncidentRepository
import com.safecampus.dut.data.repo.NewReport
import com.safecampus.dut.data.repo.PanicRepository
import com.safecampus.dut.data.repo.Registration
import com.safecampus.dut.data.repo.SeedData
import com.safecampus.dut.location.LocationFix
import com.safecampus.dut.ml.IncidentClassifier
import com.safecampus.dut.notify.Notifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = android.app.Application::class)
class DatabaseTest {
    private lateinit var db: SafeCampusDatabase
    private var clock = 1_000_000L
    private lateinit var auth: AuthRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), SafeCampusDatabase::class.java).allowMainThreadQueries().build()
        auth = AuthRepository(db.users(), "CODE-1", clock = { clock })
    }

    @After fun tearDown() = db.close()

    private fun registration(email: String = "thandi@dut4life.ac.za", role: Role = Role.STUDENT, code: String = "") =
        Registration("Thandi Mkhize", email, if (role == Role.STUDENT) "22012345" else "40123", "0821234567", "Steve Biko Campus", role, "Student@123", code)

    private suspend fun student() = (auth.register(registration()) as AuthResult.Success).user
    private suspend fun officer() = (auth.register(registration("officer@dut.ac.za", Role.SECURITY, "CODE-1")) as AuthResult.Success).user

    @Test fun `register then sign in`() = runTest {
        val user = student()
        assertTrue(user.id > 0)
        assertFalse(user.passwordHash.contains("Student@123"))
        assertTrue(auth.login("THANDI@dut4life.ac.za ", "Student@123") is AuthResult.Success)
        assertTrue(auth.login("thandi@dut4life.ac.za", "wrong") is AuthResult.Failure)
    }

    @Test fun `duplicate emails and weak passwords are refused`() = runTest {
        student()
        assertEquals("An account with this email already exists", (auth.register(registration()) as AuthResult.Failure).message)
        assertTrue(auth.register(registration("x@y.co").copy(password = "weak")) is AuthResult.Failure)
    }

    @Test fun `officer accounts need the access code`() = runTest {
        assertTrue(auth.register(registration("o@dut.ac.za", Role.SECURITY, "WRONG")) is AuthResult.Failure)
        assertEquals(Role.SECURITY, officer().role)
    }

    @Test fun `too many wrong passwords lock the account for a minute`() = runTest {
        student()
        repeat(AuthRepository.MAX_ATTEMPTS) { auth.login("thandi@dut4life.ac.za", "nope") }
        val locked = auth.login("thandi@dut4life.ac.za", "Student@123")
        assertTrue(locked is AuthResult.Failure && locked.message.startsWith("Too many attempts"))
        clock += AuthRepository.LOCK_WINDOW_MS + 1
        assertTrue(auth.login("thandi@dut4life.ac.za", "Student@123") is AuthResult.Success)
    }

    @Test fun `password change`() = runTest {
        val u = student()
        assertEquals("Your current password is incorrect", auth.changePassword(u.id, "bad", "NewPass@1"))
        assertNull(auth.changePassword(u.id, "Student@123", "NewPass@1"))
        assertTrue(auth.login(u.email, "NewPass@1") is AuthResult.Success)
    }

    @Test fun `report lifecycle with timeline`() = runTest {
        val s = student()
        val o = officer()
        val repo = IncidentRepository(db.incidents(), Notifier.None, IncidentClassifier(), clock = { clock })
        val id = repo.submit(s, NewReport(IncidentCategory.THEFT, Severity.WARNING, "Phone stolen", "My phone was stolen from my bag in the library", "Steve Biko Campus", "Library", null, null, null, anonymous = true))
        val inc = repo.forUser(s.id).first().single()
        assertEquals(IncidentStatus.SUBMITTED, inc.status)
        assertEquals(IncidentCategory.THEFT, inc.aiCategory)
        clock += 3_600_000
        repo.changeStatus(o, inc, IncidentStatus.INVESTIGATING, "Checking CCTV")
        val updated = repo.withReporter(id).first()!!
        assertEquals(IncidentStatus.INVESTIGATING, updated.incident.status)
        assertEquals(o.id, updated.incident.assignedOfficerId)
        assertEquals("Thandi Mkhize", updated.reporterName)
        val timeline = repo.updates(id).first()
        assertEquals(listOf("Report submitted", "Checking CCTV"), timeline.map { it.update.note })
        assertEquals(Role.SECURITY, timeline.last().authorRole)
    }

    @Test fun `report validation`() = runTest {
        val repo = IncidentRepository(db.incidents(), Notifier.None, IncidentClassifier())
        assertEquals("Describe what happened (at least 10 characters)", repo.validate(NewReport(IncidentCategory.OTHER, Severity.INFO, "Title", "short", "X", "", null, null, null, false)))
    }

    @Test fun `panic creates an incident, texts contacts and can be acknowledged`() = runTest {
        val s = student()
        val o = officer()
        db.contacts().insert(EmergencyContactEntity(userId = s.id, name = "Mama", phone = "0829876543", relationship = "Mother"))
        db.contacts().insert(EmergencyContactEntity(userId = s.id, name = "Ex", phone = "0820000000", relationship = "", notifyOnPanic = false))
        val texts = mutableListOf<Pair<String, String>>()
        val repo = PanicRepository(db.panic(), db.incidents(), db.contacts(), Notifier.None, clock = { clock })
        val fix = LocationFix(-29.8536, 31.0063, 12f, clock)
        val event = repo.trigger(s, fix, textContacts = true) { phone, text -> texts += phone to text; true }

        assertEquals(1, event.contactsNotified)
        assertEquals("0829876543", texts.single().first)
        assertTrue(texts.single().second.contains("maps.google.com/?q=-29.853600,31.006300"))
        assertEquals("Steve Biko Campus", event.campus)
        assertEquals(PanicStatus.ACTIVE, repo.activeFor(s.id).first()!!.status)
        val incident = db.incidents().observeAll().first().single()
        assertTrue(incident.fromPanic)
        assertEquals(Severity.CRITICAL, incident.severity)

        repo.acknowledge(event.id, o)
        assertEquals(PanicStatus.ACKNOWLEDGED, repo.observe(event.id).first()!!.status)
        assertEquals(IncidentStatus.ACKNOWLEDGED, db.incidents().observeAll().first().single().status)
        repo.resolve(event.id, o)
        assertNull(repo.activeFor(s.id).first())
    }

    @Test fun `panic without location or contacts still alerts security`() = runTest {
        val s = student()
        val repo = PanicRepository(db.panic(), db.incidents(), db.contacts(), Notifier.None)
        val event = repo.trigger(s, null, textContacts = true) { _, _ -> error("no contacts to text") }
        assertEquals(0, event.contactsNotified)
        assertEquals(s.campus, event.campus)
        repo.cancel(event.id, s)
        assertEquals(PanicStatus.CANCELLED, repo.observe(event.id).first()!!.status)
    }

    @Test fun `chat threads, unread counts and conversation list`() = runTest {
        val s = student()
        val o = officer()
        val chat = ChatRepository(db.messages(), Notifier.None, clock = { clock++ })
        chat.send(s, s.id, "I need an escort")
        chat.send(s, s.id, "  ")
        assertEquals(1, chat.unreadFor(o).first())
        assertEquals(0, chat.unreadFor(s).first())
        chat.send(o, s.id, "On our way")
        assertEquals(1, chat.unreadFor(s).first())
        val conv = chat.conversations().first().single()
        assertEquals("On our way", conv.lastBody)
        assertEquals(1, conv.unread)
        chat.markRead(s.id, o)
        assertEquals(0, chat.unreadFor(o).first())
        assertEquals(2, chat.thread(s.id).first().size)
    }

    @Test fun `broadcast alert and feed sync skip known alerts`() = runTest {
        val o = officer()
        val notified = mutableListOf<String>()
        val notifier = object : Notifier by Notifier.None {
            override fun alert(alert: com.safecampus.dut.data.db.AlertEntity) { notified += alert.title }
        }
        val repo = AlertRepository(db.alerts(), notifier, "https://example.invalid/feed.json", clock = { clock })
        val a = repo.broadcast(o, "Lockdown", "Stay inside", com.safecampus.dut.data.model.AlertCategory.LOCKDOWN, Severity.CRITICAL, "Ritson Campus", 2)
        assertEquals(listOf("Lockdown"), notified)
        assertEquals(clock + 2 * 3_600_000L, a.expiresAt)
        val feed = """{"alerts":[{"id":"f1","title":"Rain","message":"m","issuedAt":5}]}"""
        assertEquals(1, repo.syncFeed { feed }.getOrThrow().size)
        assertEquals("second sync adds nothing", 0, repo.syncFeed { feed }.getOrThrow().size)
        assertTrue(repo.syncFeed { throw java.io.IOException("offline") }.isFailure)
        assertEquals(2, repo.alerts.first().size)
    }

    @Test fun `the feed is downloaded off the main thread`() = runTest {
        val repo = AlertRepository(db.alerts(), Notifier.None, "https://example.invalid/feed.json")
        var onMain: Boolean? = null
        repo.syncFeed { onMain = android.os.Looper.myLooper() == android.os.Looper.getMainLooper(); """{"alerts":[]}""" }.getOrThrow()
        assertEquals("the refresh button runs on the main thread, so the download must not", false, onMain)
    }

    @Test fun `deleting a user cascades to their data`() = runTest {
        val s = student()
        db.contacts().insert(EmergencyContactEntity(userId = s.id, name = "Mama", phone = "0829876543", relationship = "Mother"))
        db.openHelper.writableDatabase.execSQL("DELETE FROM users WHERE id = ${s.id}")
        assertTrue(db.contacts().observeForUser(s.id).first().isEmpty())
    }

    @Test fun `seed data creates working demo accounts once`() = runTest {
        SeedData.seedIfEmpty(db)
        SeedData.seedIfEmpty(db)
        assertEquals(3, db.users().count())
        val a = AuthRepository(db.users(), "x")
        assertTrue(a.login(SeedData.STUDENT_EMAIL, SeedData.STUDENT_PASSWORD) is AuthResult.Success)
        assertEquals(Role.SECURITY, (a.login(SeedData.OFFICER_EMAIL, SeedData.OFFICER_PASSWORD) as AuthResult.Success).user.role)
        assertTrue(db.alerts().count() >= 4)
    }
}
