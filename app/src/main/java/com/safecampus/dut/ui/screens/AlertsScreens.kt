package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import com.safecampus.dut.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.AlertRelevance
import com.safecampus.dut.data.repo.Settings
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.EmptyState
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.MapPin
import com.safecampus.dut.ui.components.OsmMap
import com.safecampus.dut.ui.components.Pill
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.SeverityPill
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.components.icon
import com.safecampus.dut.ui.components.rememberLocation
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.shareText
import com.safecampus.dut.ui.theme.color
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng
import com.safecampus.dut.util.TimeFormat
import com.safecampus.dut.work.AlertFeedWorker
import kotlinx.coroutines.launch

private enum class AlertFilter(val label: String) { ACTIVE("Active"), NEAR("Near me"), CRITICAL("Critical"), ALL("All, incl. past") }

@Composable
fun AlertsScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val alerts by c.alerts.alerts.collectAsStateWithLifecycle(emptyList())
    val settings by c.settings.settings.collectAsStateWithLifecycle(Settings())
    val location by rememberLocation()
    var filter by rememberSaveable { mutableStateOf(AlertFilter.ACTIVE) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var syncing by remember { mutableStateOf(false) }
    val here = location?.let { LatLng(it.latitude, it.longitude) }
    val now = System.currentTimeMillis()

    val shown = alerts.filter { a ->
        when (filter) {
            AlertFilter.ACTIVE -> AlertRelevance.isActive(a, now)
            AlertFilter.NEAR -> AlertRelevance.isActive(a, now) && AlertRelevance.isRelevant(a, here, user.campus, settings.alertRadiusKm.takeIf { it > 0 } ?: 5)
            AlertFilter.CRITICAL -> a.severity >= Severity.WARNING && AlertRelevance.isActive(a, now)
            AlertFilter.ALL -> true
        }
    }.let { list -> if (filter == AlertFilter.NEAR && here != null) list.sortedBy { AlertRelevance.distanceTo(it, here) ?: 0.0 } else list }

    ScreenScaffold(
        title = "Campus alerts",
        snackbar = snackbar,
        actions = {
            IconButton(enabled = !syncing, onClick = {
                scope.launch {
                    syncing = true
                    val r = AlertFeedWorker.syncAndNotify(c)
                    syncing = false
                    snackbar.showSnackbar(r.fold({ if (it == 0) "You're up to date" else "$it new alert(s)" }, { "Couldn't reach the alert feed. Check your connection." }))
                }
            }) { Icon(Icons.Filled.Refresh, "Check for new alerts") }
            IconButton(onClick = { scope.launch { c.alerts.markAllRead() } }) { Icon(Icons.Filled.DoneAll, "Mark all as read") }
        },
        floating = {
            if (user.role == Role.SECURITY) {
                ExtendedFloatingActionButton(onClick = { nav.navigate(Routes.BROADCAST) }, icon = { Icon(Icons.Filled.Campaign, null) }, text = { Text("Broadcast") })
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AlertFilter.entries) { f -> AppChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) }) }
                }
                if (filter == AlertFilter.NEAR && here == null) {
                    Text("Turn on location to see alerts near you. Showing your home campus and campus-wide alerts.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (shown.isEmpty()) item { EmptyState(Icons.Filled.NotificationsNone, "No alerts", "When Security sends an alert, it shows up here and on your lock screen.") }
            items(shown, key = { it.id }) { a -> AlertRow(a, here) { nav.navigate(Routes.alert(a.id)) } }
            item {
                if (settings.lastFeedSync > 0) Text("Feed last checked ${TimeFormat.relative(settings.lastFeedSync)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

fun AlertCategory.guideId(): String? = when (this) {
    AlertCategory.LOCKDOWN, AlertCategory.CRIME -> if (this == AlertCategory.LOCKDOWN) "lockdown" else "theft"
    AlertCategory.FIRE -> "fire"
    AlertCategory.MEDICAL -> "medical"
    AlertCategory.PROTEST -> "protest"
    AlertCategory.WEATHER -> "weather"
    AlertCategory.POWER -> "loadshedding"
    AlertCategory.GENERAL -> null
}

@Composable
fun AlertDetailScreen(nav: NavHostController, id: String) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val alert by c.alerts.alert(id).collectAsStateWithLifecycle(null)
    val location by rememberLocation()
    val scope = rememberCoroutineScope()
    LaunchedEffect(id) { c.alerts.markRead(id) }

    ScreenScaffold(
        title = "Alert",
        onBack = { nav.popBackStack() },
        actions = {
            alert?.let { a -> IconButton(onClick = { shareText(context, "${a.severity.label.uppercase()}: ${a.title}\n${a.message}\n— SafeCampus DUT") }) { Icon(Icons.Filled.Share, "Share") } }
        },
    ) { padding ->
        val a = alert ?: return@ScreenScaffold
        val now = System.currentTimeMillis()
        ScrollBody(padding) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(a.category.icon(), a.severity.color(), 52.dp)
                HSpace(12.dp)
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeverityPill(a.severity)
                        Pill(a.category.label, MaterialTheme.colorScheme.secondary)
                        if (!AlertRelevance.isActive(a, now)) Pill("Ended", MaterialTheme.colorScheme.outline)
                    }
                    VSpace(4.dp)
                    Text("Issued ${TimeFormat.dateTime(a.createdAt)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(a.title, style = MaterialTheme.typography.headlineSmall)
            Text(a.message, style = MaterialTheme.typography.bodyLarge)

            AppCard {
                Text("Where", style = MaterialTheme.typography.labelLarge)
                Text(a.campus ?: "All DUT campuses", style = MaterialTheme.typography.bodyMedium)
                val here = location?.let { LatLng(it.latitude, it.longitude) }
                AlertRelevance.distanceTo(a, here)?.let { d ->
                    Text(if (d == 0.0) "You are inside this alert area" else "${Geo.formatDistance(d)} from you", style = MaterialTheme.typography.bodyMedium, color = a.severity.color())
                }
                a.expiresAt?.let { Text((if (it > now) "Until " else "Ended ") + TimeFormat.dateTime(it), style = MaterialTheme.typography.bodySmall) }
            }
            if (a.latitude != null && a.longitude != null) {
                OsmMap(
                    pins = listOf(MapPin(a.latitude, a.longitude, a.title, a.campus.orEmpty(), a.severity.color(), a.radiusMeters)),
                    centerLat = a.latitude, centerLng = a.longitude, zoom = 15.5,
                    myLocation = location?.let { it.latitude to it.longitude },
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { dial(context, EmergencyNumbers.securityFor(user.campus).number) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Call, null); HSpace(6.dp); Text("Call Security")
                }
                a.category.guideId()?.let { g ->
                    OutlinedButton(onClick = { nav.navigate(Routes.guide(g)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, null); HSpace(6.dp); Text("What to do")
                    }
                }
            }
            if (user.role == Role.SECURITY && AlertRelevance.isActive(a, now)) {
                OutlinedButton(onClick = { scope.launch { c.alerts.resolve(a.id) } }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.TaskAlt, null); HSpace(6.dp); Text("Mark as all-clear (end alert)")
                }
            }
        }
    }
}
