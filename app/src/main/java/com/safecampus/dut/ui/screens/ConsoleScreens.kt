package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.sp
import com.safecampus.dut.ui.components.HeroHeader
import com.safecampus.dut.ui.theme.NavyBright
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.safecampus.dut.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.analytics.IncidentAnalytics
import com.safecampus.dut.data.db.PanicWithUser
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.PanicStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.ml.AlertCategorizer
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.BarList
import com.safecampus.dut.ui.components.ColumnChart
import com.safecampus.dut.ui.components.Dot
import com.safecampus.dut.ui.components.Dropdown
import com.safecampus.dut.ui.components.EmptyState
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.Pill
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.SectionTitle
import com.safecampus.dut.ui.components.SeverityPill
import com.safecampus.dut.ui.components.StatTile
import com.safecampus.dut.ui.components.StatusPill
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.components.icon
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.openMap
import com.safecampus.dut.ui.theme.Amber
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.Safe
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.ui.theme.color
import com.safecampus.dut.util.TimeFormat
import kotlinx.coroutines.launch

/** The security officer's dashboard: live SOS requests, the open queue and incident analytics. */
@Composable
fun ConsoleScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val incidents by c.incidents.all().collectAsStateWithLifecycle(emptyList())
    val panics by c.panic.allWithUser().collectAsStateWithLifecycle(emptyList())
    val summary = remember(incidents, panics) { IncidentAnalytics.summarize(incidents, panics.map { it.event }) }
    val activeSos = panics.filter { it.event.status == PanicStatus.ACTIVE || it.event.status == PanicStatus.ACKNOWLEDGED }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        HeroHeader {
            Column {
                Text("PROTECTION SERVICES", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f), letterSpacing = 1.5.sp)
                VSpace(2.dp)
                Text("Security console", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("${user.fullName} · ${user.campus}", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                VSpace(18.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { nav.navigate(Routes.BROADCAST) }, colors = ButtonDefaults.buttonColors(containerColor = SosRed), modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Filled.Campaign, null); HSpace(6.dp); Text("Broadcast")
                    }
                    OutlinedButton(
                        onClick = { nav.navigate(Routes.MAP) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, containerColor = Color.White.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.Map, null); HSpace(6.dp); Text("Live map")
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (activeSos.isNotEmpty()) {
                SectionTitle("Active SOS (${activeSos.size})") { TextButton(onClick = { nav.navigate(Routes.CONSOLE_SOS) }) { Text("All") } }
                activeSos.forEach { SosCard(it) }
            } else {
                Surface(shape = RoundedCornerShape(16.dp), color = Safe.copy(alpha = 0.12f)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, tint = Safe); HSpace(10.dp)
                        Text("No active SOS requests", style = MaterialTheme.typography.titleSmall)
                        Spacer1()
                        TextButton(onClick = { nav.navigate(Routes.CONSOLE_SOS) }) { Text("History") }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${summary.open}", "Open reports", Amber, icon = Icons.Filled.Inbox, modifier = Modifier.weight(1f))
                StatTile("${summary.critical}", "Critical open", SosRed, icon = Icons.Filled.PriorityHigh, modifier = Modifier.weight(1f))
                StatTile("${(summary.resolvedRate * 100).toInt()}%", "Closed", Safe, icon = Icons.Filled.TaskAlt, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(summary.avgResponseHours?.let { if (it < 1) "${(it * 60).toInt()} min" else "%.1f h".format(it) } ?: "—", "Avg. response", Info, icon = Icons.Filled.Timer, modifier = Modifier.weight(1f))
                StatTile("${summary.sosTotal}", "SOS (all time)", SosRed, icon = Icons.Filled.Sos, modifier = Modifier.weight(1f))
                StatTile("${summary.total}", "Reports total", NavyBright, icon = Icons.Filled.BarChart, modifier = Modifier.weight(1f))
            }

            val queue = incidents.filter { it.status.isOpen }.sortedWith(compareByDescending<com.safecampus.dut.data.db.IncidentEntity> { it.severity }.thenBy { it.createdAt })
            SectionTitle("Priority queue") { TextButton(onClick = { nav.navigate(Routes.CONSOLE_INCIDENTS) }) { Text("All reports") } }
            if (queue.isEmpty()) Text("No open reports.", style = MaterialTheme.typography.bodyMedium)
            queue.take(4).forEach { i ->
                AppCard(onClick = { nav.navigate(Routes.incident(i.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(i.category.icon(), i.severity.color())
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(i.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${i.campus} · ${TimeFormat.relative(i.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(i.status)
                    }
                }
            }

            SectionTitle("Insights")
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Insights, null, tint = MaterialTheme.colorScheme.primary); HSpace(8.dp)
                    Text("What the data shows", style = MaterialTheme.typography.titleSmall)
                }
                VSpace(6.dp)
                insights(summary).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            }
            AppCard {
                Text("Reports in the last 7 days", style = MaterialTheme.typography.titleSmall)
                VSpace(8.dp)
                val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
                val days = (6 downTo 0).map { ago -> java.text.SimpleDateFormat("EEE", locale).format(java.util.Date(System.currentTimeMillis() - ago * 86_400_000L)).take(2) }
                ColumnChart(summary.last7Days, days, MaterialTheme.colorScheme.primary, highlight = 6)
            }
            AppCard {
                Text("Time of day", style = MaterialTheme.typography.titleSmall)
                VSpace(8.dp)
                val blocks = IntArray(8) { b -> (0 until 3).sumOf { summary.byHour[b * 3 + it] } }
                ColumnChart(blocks, listOf("0h", "3h", "6h", "9h", "12h", "15h", "18h", "21h"), Amber, highlight = blocks.indices.maxByOrNull { blocks[it] }?.takeIf { blocks[it] > 0 })
            }
            AppCard {
                Text("By type", style = MaterialTheme.typography.titleSmall)
                VSpace(8.dp)
                BarList(summary.byCategory.map { it.first.label to it.second }, SosRed)
            }
            AppCard {
                Text("By campus (hotspots)", style = MaterialTheme.typography.titleSmall)
                VSpace(8.dp)
                BarList(summary.byCampus, Info)
            }
            VSpace(8.dp)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Spacer1() = androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))

fun insights(s: com.safecampus.dut.analytics.AnalyticsSummary): List<String> = buildList {
    if (s.total == 0) { add("No reports yet."); return@buildList }
    s.hotspot?.let { add("Most reports come from $it.") }
    s.byCategory.firstOrNull()?.let { add("Most common: ${it.first.label.lowercase()} (${it.second} of ${s.total}).") }
    s.peakHour?.let { add("Busiest time: %02d:00–%02d:00 — consider extra patrols then.".format(it, (it + 1) % 24)) }
    s.trendPercent?.let { add(if (it >= 0) "Reports are up $it% on last week." else "Reports are down ${-it}% on last week.") }
    if (s.critical > 0) add("${s.critical} critical report(s) still open.")
}

@Composable
private fun SosCard(p: PanicWithUser) {
    val c = LocalContainer.current
    val me = LocalUser.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val e = p.event
    val active = e.status == PanicStatus.ACTIVE
    Surface(shape = RoundedCornerShape(18.dp), color = if (active) SosRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Filled.Sos, SosRed)
                HSpace(10.dp)
                Column(Modifier.weight(1f)) {
                    Text(p.userName, style = MaterialTheme.typography.titleMedium)
                    Text("${e.campus ?: "Unknown location"} · ${TimeFormat.relative(e.createdAt)}", style = MaterialTheme.typography.bodySmall)
                }
                Pill(e.status.label, if (active) SosRed else if (e.status == PanicStatus.ACKNOWLEDGED) Amber else MaterialTheme.colorScheme.outline)
            }
            if (e.latitude != null && e.longitude != null) Text("GPS %.5f, %.5f (±%s m)".format(e.latitude, e.longitude, e.accuracyMeters?.toInt() ?: "?"), style = MaterialTheme.typography.labelSmall)
            if (e.status == PanicStatus.ACTIVE || e.status == PanicStatus.ACKNOWLEDGED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (active) Button(onClick = { scope.launch { c.panic.acknowledge(e.id, me) } }, colors = ButtonDefaults.buttonColors(containerColor = SosRed), modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Respond", maxLines = 1) }
                    else Button(onClick = { scope.launch { c.panic.resolve(e.id, me) } }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Resolve", maxLines = 1) }
                    OutlinedButton(onClick = { dial(context, p.userPhone) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Icon(Icons.Filled.Call, null); HSpace(4.dp); Text("Call", maxLines = 1) }
                    if (e.latitude != null && e.longitude != null) OutlinedButton(onClick = { openMap(context, e.latitude, e.longitude, "SOS: ${p.userName}") }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) { Icon(Icons.Filled.Map, null); HSpace(4.dp); Text("Map", maxLines = 1) }
                }
            }
        }
    }
}

@Composable
fun SosListScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val panics by c.panic.allWithUser().collectAsStateWithLifecycle(emptyList())
    ScreenScaffold("SOS requests", onBack = { nav.popBackStack() }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (panics.isEmpty()) item { EmptyState(Icons.Filled.Sos, "No SOS requests", "When someone presses the panic button, it appears here with their location.") }
            items(panics, key = { it.event.id }) { SosCard(it) }
        }
    }
}

@Composable
fun ConsoleIncidentsScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val list by c.incidents.allWithReporter().collectAsStateWithLifecycle(emptyList())
    var filter by rememberSaveable { mutableStateOf<IncidentStatus?>(null) }
    var openOnly by rememberSaveable { mutableStateOf(true) }
    val shown = list.filter { w -> (filter == null || w.incident.status == filter) && (!openOnly || filter != null || w.incident.status.isOpen) }

    ScreenScaffold("Reports") { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { AppChip(filter == null && openOnly, { filter = null; openOnly = true }, label = { Text("Open") }) }
                    item { AppChip(filter == null && !openOnly, { filter = null; openOnly = false }, label = { Text("All") }) }
                    items(IncidentStatus.entries) { s -> AppChip(filter == s, { filter = s }, label = { Text(s.label) }, leadingIcon = { Dot(s.color()) }) }
                }
            }
            if (shown.isEmpty()) item { EmptyState(Icons.Filled.Inbox, "Nothing here", "No reports match this filter.") }
            items(shown, key = { it.incident.id }) { w ->
                val i = w.incident
                AppCard(onClick = { nav.navigate(Routes.incident(i.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(i.category.icon(), i.severity.color())
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(i.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${i.id} · ${if (i.anonymous) "Anonymous" else w.reporterName} · ${i.campus}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(TimeFormat.relative(i.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SeverityPill(i.severity)
                            StatusPill(i.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BroadcastScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(AlertCategory.GENERAL) }
    var severity by rememberSaveable { mutableStateOf(Severity.ADVISORY) }
    var touched by rememberSaveable { mutableStateOf(false) }
    var campus by rememberSaveable { mutableStateOf<String?>(null) }
    var hours by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(6) }
    var confirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(title, message) {
        if (!touched && (title + message).length > 8) {
            AlertCategorizer.categorize("$title $message")?.let { category = it }
            severity = AlertCategorizer.severity("$title $message")
        }
    }

    val templates = listOf(
        Triple("Lockdown", "LOCKDOWN: stay where you are", "Lock doors, switch off lights, stay away from windows and keep quiet. Do not leave until Security announces the all-clear."),
        Triple("Evacuate", "Evacuate the building now", "Leave by the nearest exit, use stairs not lifts, and go to your assembly point. Follow the fire marshals."),
        Triple("Avoid area", "Avoid the area", "Security is attending to an incident. Please avoid the area and use another route."),
        Triple("All clear", "All clear", "The situation has been resolved. Normal activities may resume. Thank you for your cooperation."),
    )

    ScreenScaffold("Broadcast alert", onBack = { nav.popBackStack() }) { padding ->
        ScrollBody(padding) {
            Text("Templates", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(templates) { (label, t, m) -> AppChip(false, { title = t; message = m; touched = false }, label = { Text(label) }) }
            }
            OutlinedTextField(title, { title = it.take(80) }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(message, { message = it.take(500) }, label = { Text("Message — what should people do?") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            if (!touched && (title + message).length > 8) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)); HSpace(6.dp)
                    Text("Category and severity suggested from your text", style = MaterialTheme.typography.labelMedium)
                }
            }
            Dropdown("Category", category, AlertCategory.entries, { it.label }, { category = it; touched = true }, Modifier.fillMaxWidth())
            Text("Severity", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Severity.entries) { s -> AppChip(severity == s, { severity = s; touched = true }, label = { Text(s.label) }, leadingIcon = { Dot(s.color()) }) }
            }
            Dropdown("Who should get it", campus ?: "All campuses", listOf("All campuses") + Campuses.names, { it }, { campus = if (it == "All campuses") null else it }, Modifier.fillMaxWidth())
            Text("Valid for", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(1, 3, 6, 12, 24, 72, 0)) { h -> AppChip(hours == h, { hours = h }, label = { Text(if (h == 0) "Until ended" else "$h h") }) }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { error = if (title.isBlank() || message.isBlank()) "Add a headline and a message" else null; if (error == null) confirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = if (severity == Severity.CRITICAL) SosRed else MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Icon(Icons.Filled.Campaign, null); HSpace(6.dp); Text("Send alert") }
            Text("Critical alerts sound an alarm on phones, even on silent where the phone allows it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Send ${severity.label.lowercase()} alert?") },
            text = { Text("\"$title\" will go to ${campus ?: "everyone on all campuses"} straight away.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    scope.launch {
                        val a = c.alerts.broadcast(user, title, message, category, severity, campus, hours)
                        nav.popBackStack()
                        nav.navigate(Routes.alert(a.id))
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}
