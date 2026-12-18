package com.safecampus.dut.data.repo

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Only notify about alerts within this many km of the user (0 = every alert). */
    val alertRadiusKm: Int = 5,
    val shakeToPanic: Boolean = false,
    val sirenOnPanic: Boolean = true,
    val textContactsOnPanic: Boolean = true,
    val feedSync: Boolean = true,
    val lastFeedSync: Long = 0,
    val onboarded: Boolean = false,
)

data class SafeWalk(val destination: String, val startedAt: Long, val dueAt: Long)

private val Context.dataStore by preferencesDataStore("safecampus")

/** Small key-value settings and the signed-in session, kept in DataStore (relational data lives in Room). */
class SettingsStore(private val context: Context) {
    private object K {
        val userId = longPreferencesKey("user_id")
        val theme = stringPreferencesKey("theme")
        val radius = intPreferencesKey("alert_radius_km")
        val shake = booleanPreferencesKey("shake_to_panic")
        val siren = booleanPreferencesKey("siren_on_panic")
        val sms = booleanPreferencesKey("sms_on_panic")
        val feed = booleanPreferencesKey("feed_sync")
        val lastSync = longPreferencesKey("last_feed_sync")
        val onboarded = booleanPreferencesKey("onboarded")
        val walkDest = stringPreferencesKey("walk_destination")
        val walkStart = longPreferencesKey("walk_start")
        val walkDue = longPreferencesKey("walk_due")
        val lastLat = stringPreferencesKey("last_lat")
        val lastLng = stringPreferencesKey("last_lng")
    }

    val userId: Flow<Long?> = context.dataStore.data.map { it[K.userId] }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            themeMode = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            alertRadiusKm = p[K.radius] ?: 5,
            shakeToPanic = p[K.shake] ?: false,
            sirenOnPanic = p[K.siren] ?: true,
            textContactsOnPanic = p[K.sms] ?: true,
            feedSync = p[K.feed] ?: true,
            lastFeedSync = p[K.lastSync] ?: 0,
            onboarded = p[K.onboarded] ?: false,
        )
    }

    val safeWalk: Flow<SafeWalk?> = context.dataStore.data.map { p ->
        val dest = p[K.walkDest] ?: return@map null
        SafeWalk(dest, p[K.walkStart] ?: 0, p[K.walkDue] ?: 0)
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setUser(id: Long?) = context.dataStore.edit { if (id == null) it.remove(K.userId) else it[K.userId] = id }
    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[K.theme] = mode.name }
    suspend fun setRadius(km: Int) = context.dataStore.edit { it[K.radius] = km }
    suspend fun setShake(on: Boolean) = context.dataStore.edit { it[K.shake] = on }
    suspend fun setSiren(on: Boolean) = context.dataStore.edit { it[K.siren] = on }
    suspend fun setSms(on: Boolean) = context.dataStore.edit { it[K.sms] = on }
    suspend fun setFeedSync(on: Boolean) = context.dataStore.edit { it[K.feed] = on }
    suspend fun setLastSync(at: Long) = context.dataStore.edit { it[K.lastSync] = at }
    suspend fun setOnboarded() = context.dataStore.edit { it[K.onboarded] = true }

    suspend fun startWalk(walk: SafeWalk) = context.dataStore.edit {
        it[K.walkDest] = walk.destination
        it[K.walkStart] = walk.startedAt
        it[K.walkDue] = walk.dueAt
    }

    suspend fun endWalk() = context.dataStore.edit {
        it.remove(K.walkDest); it.remove(K.walkStart); it.remove(K.walkDue)
    }

    suspend fun saveLastLocation(lat: Double, lng: Double) = context.dataStore.edit {
        it[K.lastLat] = lat.toString(); it[K.lastLng] = lng.toString()
    }

    suspend fun lastLocation(): Pair<Double, Double>? {
        val p: Preferences = context.dataStore.data.first()
        val lat = p[K.lastLat]?.toDoubleOrNull() ?: return null
        val lng = p[K.lastLng]?.toDoubleOrNull() ?: return null
        return lat to lng
    }
}
