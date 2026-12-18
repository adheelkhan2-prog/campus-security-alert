package com.safecampus.dut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.repo.AlertRelevance
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.Dot
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.MapPin
import com.safecampus.dut.ui.components.OsmMap
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.rememberLocation
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.Navy
import com.safecampus.dut.ui.theme.color

/** Campus map with active alert areas, reports (officers see all, others see their own) and campuses. */
@Composable
fun MapScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val location by rememberLocation()
    val alerts by c.alerts.alerts.collectAsStateWithLifecycle(emptyList())
    val incidents by (if (user.role == Role.SECURITY) c.incidents.all() else c.incidents.forUser(user.id)).collectAsStateWithLifecycle(emptyList())
    var showAlerts by rememberSaveable { mutableStateOf(true) }
    var showReports by rememberSaveable { mutableStateOf(true) }
    var showCampuses by rememberSaveable { mutableStateOf(true) }
    var focus by rememberSaveable { mutableStateOf(user.campus) }
    val now = System.currentTimeMillis()

    val pins = buildList {
        if (showCampuses) Campuses.all.forEach { add(MapPin(it.center.latitude, it.center.longitude, it.name, it.city, Navy)) }
        if (showAlerts) alerts.filter { AlertRelevance.isActive(it, now) && it.latitude != null && it.longitude != null }.forEach { a ->
            add(MapPin(a.latitude!!, a.longitude!!, a.title, a.severity.label, a.severity.color(), a.radiusMeters) { nav.navigate(Routes.alert(a.id)) })
        }
        if (showReports) incidents.filter { it.latitude != null && it.longitude != null && it.status.isOpen }.forEach { i ->
            add(MapPin(i.latitude!!, i.longitude!!, i.title, i.status.label, i.severity.color()) { nav.navigate(Routes.incident(i.id)) })
        }
    }
    val center = Campuses.byName(focus)?.center ?: Campuses.all.first().center

    ScreenScaffold("Campus safety map", onBack = { nav.popBackStack() }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyRow(Modifier.padding(vertical = 8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(showAlerts, { showAlerts = !showAlerts }, label = { Text("Alerts") }) }
                item { FilterChip(showReports, { showReports = !showReports }, label = { Text(if (user.role == Role.SECURITY) "Open reports" else "My reports") }) }
                item { FilterChip(showCampuses, { showCampuses = !showCampuses }, label = { Text("Campuses") }) }
                items(Campuses.all) { cp -> FilterChip(focus == cp.name, { focus = cp.name }, label = { Text(cp.name.removeSuffix(" Campus")) }) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                androidx.compose.runtime.key(focus) {
                    OsmMap(pins, center.latitude, center.longitude, 16.0, Modifier.fillMaxSize(), location?.let { it.latitude to it.longitude })
                }
                Surface(Modifier.align(Alignment.BottomStart).padding(12.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Legend(com.safecampus.dut.ui.theme.SosRed, "Critical")
                        Legend(com.safecampus.dut.ui.theme.Amber, "Warning")
                        Legend(Info, "Info / you")
                        Legend(Navy, "Campus")
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) { Dot(color, 10.dp); HSpace(6.dp); Text(label, style = MaterialTheme.typography.labelSmall) }
}
