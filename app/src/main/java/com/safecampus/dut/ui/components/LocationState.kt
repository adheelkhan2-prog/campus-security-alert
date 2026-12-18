package com.safecampus.dut.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.safecampus.dut.location.LocationFix
import com.safecampus.dut.ui.LocalContainer

/** The user's location: the last known fix at once, then a fresh one. Null without permission. */
@Composable
fun rememberLocation(refreshKey: Any? = Unit): State<LocationFix?> {
    val c = LocalContainer.current
    val state = remember { mutableStateOf(c.location.lastKnown()) }
    LaunchedEffect(refreshKey) {
        val fix = c.location.current() ?: return@LaunchedEffect
        state.value = fix
        c.settings.saveLastLocation(fix.latitude, fix.longitude)
    }
    return state
}
