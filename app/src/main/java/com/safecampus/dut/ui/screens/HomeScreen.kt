package com.safecampus.dut.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.safecampus.dut.ui.components.HeroHeader
import com.safecampus.dut.ui.components.softShadow
import com.safecampus.dut.ui.theme.NavyBright
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.data.db.AlertEntity
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.SafetyTips
import com.safecampus.dut.data.repo.AlertRelevance
import com.safecampus.dut.data.repo.Settings
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.SectionTitle
import com.safecampus.dut.ui.components.SeverityPill
import com.safecampus.dut.ui.components.SosHoldButton
import com.safecampus.dut.ui.components.StatusPill
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.components.icon
import com.safecampus.dut.ui.components.rememberLocation
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.Safe
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.ui.theme.Amber
import com.safecampus.dut.ui.theme.color
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng
import com.safecampus.dut.util.TimeFormat
import java.util.Calendar

@Composable
fun HomeScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val location by rememberLocation()
    val settings by c.settings.settings.collectAsStateWithLifecycle(Settings())
    val alerts by c.alerts.alerts.collectAsStateWithLifecycle(emptyList())
    val reports by c.incidents.forUser(user.id).collectAsStateWithLifecycle(emptyList())
    val activeSos by c.panic.activeFor(user.id).collectAsStateWithLifecycle(null)
    val walk by c.settings.safeWalk.collectAsStateWithLifecycle(null)

    val here = location?.let { LatLng(it.latitude, it.longitude) }
    val now = System.currentTimeMillis()
    val relevant = alerts.filter { AlertRelevance.isActive(it, now) && AlertRelevance.isRelevant(it, here, user.campus, settings.alertRadiusKm) }
        .sortedWith(compareByDescending<AlertEntity> { it.severity }.thenByDescending { it.createdAt })
    val tip = remember { SafetyTips.dailyTips[(Calendar.getInstance().get(Calendar.DAY_OF_YEAR)) % SafetyTips.dailyTips.size] }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        // Header: greeting and where the user is.
        HeroHeader {
            Column {
                Text(greeting().uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f), letterSpacing = 1.5.sp)
                VSpace(2.dp)
                Text(user.fullName.substringBefore(' '), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                VSpace(6.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (here != null) Icons.Filled.LocationOn else Icons.Filled.LocationOff, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    HSpace(6.dp)
                    Text(locationLine(here, user.campus), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                }
                VSpace(18.dp)
                val critical = relevant.firstOrNull { it.severity >= com.safecampus.dut.data.model.Severity.WARNING }
                StatusBanner(critical) { critical?.let { nav.navigate(Routes.alert(it.id)) } }
            }
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            activeSos?.let { sos ->
                AppCard(onClick = { nav.navigate(Routes.PANIC) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Sos, SosRed)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Your SOS is active", style = MaterialTheme.typography.titleMedium, color = SosRed)
                            Text(sos.status.label + " · sent " + TimeFormat.relative(sos.createdAt), style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }
            walk?.let { w ->
                AppCard(onClick = { nav.navigate(Routes.SAFE_WALK) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.AutoMirrored.Filled.DirectionsWalk, Info)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Safe Walk to ${w.destination}", style = MaterialTheme.typography.titleMedium)
                            Text("Check in by ${TimeFormat.time(w.dueAt)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                SosHoldButton(onActivated = { nav.navigate(Routes.PANIC) }, size = 200.dp)
                Text(
                    "Alerts Security with your location and texts your emergency contacts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                VSpace(4.dp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("Call Security", Icons.Filled.Call, SosRed, Modifier.weight(1f)) { dial(context, EmergencyNumbers.securityFor(user.campus).number) }
                QuickAction("Report", Icons.Filled.EditNote, Amber, Modifier.weight(1f)) { nav.navigate(Routes.REPORT) }
                QuickAction("Safe Walk", Icons.AutoMirrored.Filled.DirectionsWalk, Info, Modifier.weight(1f)) { nav.navigate(Routes.SAFE_WALK) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("Campus map", Icons.Filled.Map, Safe, Modifier.weight(1f)) { nav.navigate(Routes.MAP) }
                QuickAction("Ask AI", Icons.Filled.SmartToy, Color(0xFF7B61FF), Modifier.weight(1f)) { nav.navigate(Routes.ASSISTANT) }
                QuickAction("Procedures", Icons.AutoMirrored.Filled.MenuBook, NavyBright, Modifier.weight(1f)) { nav.navigate(Routes.TIPS) }
            }

            SectionTitle("Alerts for you") { TextButton(onClick = { nav.navigate(Routes.ALERTS) }) { Text("See all") } }
            if (relevant.isEmpty()) {
                AppCard { Text("No active alerts near you. Stay alert and look out for each other.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                relevant.take(3).forEach { a -> AlertRow(a, here) { nav.navigate(Routes.alert(a.id)) } }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = Amber.copy(alpha = 0.12f), border = BorderStroke(1.dp, Amber.copy(alpha = 0.25f))) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
                    IconBadge(Icons.Filled.Lightbulb, Amber, 36.dp)
                    HSpace(12.dp)
                    Column {
                        Text("Safety tip of the day", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB0700F))
                        VSpace(2.dp)
                        Text(tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (reports.isNotEmpty()) {
                SectionTitle("My reports") { TextButton(onClick = { nav.navigate(Routes.MY_REPORTS) }) { Text("See all") } }
                reports.take(2).forEach { r ->
                    AppCard(onClick = { nav.navigate(Routes.incident(r.id)) }, accent = r.status.color()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("#${r.id} · ${TimeFormat.relative(r.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(r.status)
                        }
                    }
                }
            }
            VSpace(8.dp)
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

private fun locationLine(here: LatLng?, homeCampus: String): String {
    if (here == null) return "Location off · home campus: $homeCampus"
    Campuses.containing(here)?.let { return "You're on ${it.name}" }
    val (campus, d) = Campuses.nearest(here)
    return "${Geo.formatDistance(d)} from ${campus.name}"
}

@Composable
private fun StatusBanner(alert: AlertEntity?, onClick: () -> Unit) {
    val (color, title, body) = if (alert == null) {
        Triple(Safe, "All clear", "No warnings for your area right now")
    } else {
        Triple(alert.severity.color(), alert.title, alert.severity.label + " · " + TimeFormat.relative(alert.createdAt))
    }
    Surface(
        onClick = onClick, enabled = alert != null, shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.10f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(color, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                Icon(alert?.category?.icon() ?: Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(body, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
            }
            if (alert != null) Icon(Icons.Filled.ChevronRight, null, tint = Color.White)
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick, modifier = modifier.softShadow(shape, 8.dp), shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(Modifier.padding(vertical = 16.dp, horizontal = 8.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            IconBadge(icon, tint, 44.dp)
            VSpace(8.dp)
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun AlertRow(a: AlertEntity, here: LatLng?, onClick: () -> Unit) {
    AppCard(onClick = onClick, accent = a.severity.color()) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(a.category.icon(), a.severity.color(), 44.dp)
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (a.isRead) FontWeight.Medium else FontWeight.Bold)
                    HSpace(6.dp)
                    SeverityPill(a.severity)
                }
                VSpace(2.dp)
                Text(a.message, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(4.dp)
                val dist = AlertRelevance.distanceTo(a, here)
                val where = a.campus ?: "All campuses"
                Text(
                    listOfNotNull(where, dist?.let { if (it == 0.0) "you're in this area" else Geo.formatDistance(it) + " away" }, TimeFormat.relative(a.createdAt)).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
