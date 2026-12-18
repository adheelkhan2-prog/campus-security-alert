package com.safecampus.dut

import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.panic.ShakeDetector
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng
import com.safecampus.dut.util.PasswordHasher
import com.safecampus.dut.util.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test fun `same password and salt give the same hash`() {
        val salt = PasswordHasher.newSalt()
        assertEquals(PasswordHasher.hash("Secret@123", salt), PasswordHasher.hash("Secret@123", salt))
    }

    @Test fun `different salts give different hashes`() {
        assertNotEquals(PasswordHasher.hash("Secret@123", PasswordHasher.newSalt()), PasswordHasher.hash("Secret@123", PasswordHasher.newSalt()))
    }

    @Test fun `verify accepts the right password only`() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("Secret@123", salt)
        assertTrue(PasswordHasher.verify("Secret@123", salt, hash))
        assertFalse(PasswordHasher.verify("secret@123", salt, hash))
        assertFalse(hash.contains("Secret"))
    }
}

class ValidationTest {
    @Test fun emails() {
        assertNull(Validation.email("22012345@dut4life.ac.za"))
        assertNotNull(Validation.email("not-an-email"))
        assertNotNull(Validation.email(""))
    }

    @Test fun passwords() {
        assertNull(Validation.password("Student@123"))
        assertNotNull(Validation.password("short1A"))
        assertNotNull(Validation.password("alllowercase1"))
        assertNotNull(Validation.password("ALLUPPERCASE1"))
        assertNotNull(Validation.password("NoDigitsHere"))
    }

    @Test fun `password strength grows with complexity`() {
        assertEquals(0, Validation.passwordStrength(""))
        assertTrue(Validation.passwordStrength("abc") < Validation.passwordStrength("Abcdefgh1!xyz"))
        assertEquals(4, Validation.passwordStrength("Abcdefgh1!xyz"))
    }

    @Test fun `south african phone numbers`() {
        assertNull(Validation.phone("082 123 4567"))
        assertNull(Validation.phone("+27821234567"))
        assertNull(Validation.phone("0313732181"))
        assertNotNull(Validation.phone("12345"))
        assertNotNull(Validation.phone("0021234567"))
    }

    @Test fun `student and staff numbers`() {
        assertNull(Validation.studentNumber("22012345", staff = false))
        assertNotNull(Validation.studentNumber("2201234", staff = false))
        assertNotNull(Validation.studentNumber("22O12345", staff = false))
        assertNull(Validation.studentNumber("40123", staff = true))
    }
}

class GeoTest {
    @Test fun `distance between Durban and Pietermaritzburg campuses is about 70 km`() {
        val d = Geo.distanceMeters(Campuses.byName("Steve Biko Campus")!!.center, Campuses.byName("Indumiso Campus")!!.center)
        assertTrue("was $d", d in 65_000.0..75_000.0)
    }

    @Test fun `zero distance to itself`() {
        val p = LatLng(-29.85, 31.0)
        assertEquals(0.0, Geo.distanceMeters(p, p), 0.001)
    }

    @Test fun formatting() {
        assertEquals("250 m", Geo.formatDistance(250.4))
        assertEquals("1.5 km", Geo.formatDistance(1500.0))
        assertEquals("42 km", Geo.formatDistance(42_300.0))
    }

    @Test fun `campus lookup`() {
        val biko = Campuses.byName("steve biko campus")!!
        assertEquals("Steve Biko Campus", Campuses.containing(biko.center)?.name)
        assertNull(Campuses.containing(LatLng(-26.2, 28.04))) // Johannesburg
        assertEquals("Indumiso Campus", Campuses.nearest(LatLng(-29.62, 30.34)).first.name)
    }
}

class ShakeDetectorTest {
    @Test fun `three hard shakes trigger once, gentle movement does not`() {
        var now = 0L
        var count = 0
        val d = ShakeDetector(onShake = { count++ }, clock = { now })
        repeat(10) { now += 100; d.onAcceleration(0f, 9.8f, 0f) }
        assertEquals(0, count)
        repeat(3) { now += 300; d.onAcceleration(30f, 9.8f, 5f) }
        assertEquals(1, count)
        repeat(3) { now += 300; d.onAcceleration(30f, 9.8f, 5f) }
        assertEquals("cool-down stops repeats", 1, count)
    }

    @Test fun `shakes spread out over too long do not trigger`() {
        var now = 0L
        var count = 0
        val d = ShakeDetector(onShake = { count++ }, clock = { now })
        repeat(3) { now += 1500; d.onAcceleration(30f, 9.8f, 5f) }
        assertEquals(0, count)
    }

    @Test fun `security number follows the home campus`() {
        assertEquals("0338458979", com.safecampus.dut.data.model.EmergencyNumbers.securityFor("Riverside Campus").number)
        assertEquals("0313732181", com.safecampus.dut.data.model.EmergencyNumbers.securityFor("Steve Biko Campus").number)
        assertEquals("0313732181", com.safecampus.dut.data.model.EmergencyNumbers.securityFor(null).number)
    }
}
