package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import com.safecampus.dut.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.safecampus.dut.AppContainer
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.NewReport
import com.safecampus.dut.location.LocationFix
import com.safecampus.dut.ml.Prediction
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.appViewModel
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.Dot
import com.safecampus.dut.ui.components.Dropdown
import com.safecampus.dut.ui.components.EmptyState
import com.safecampus.dut.ui.components.Evidence
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.MapPin
import com.safecampus.dut.ui.components.OsmMap
import com.safecampus.dut.ui.components.Pill
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.SectionTitle
import com.safecampus.dut.ui.components.SeverityPill
import com.safecampus.dut.ui.components.StatusPill
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.components.icon
import com.safecampus.dut.ui.components.rememberImage
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.navigateTab
import com.safecampus.dut.ui.theme.color
import com.safecampus.dut.util.LatLng
import com.safecampus.dut.util.TimeFormat
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class ReportViewModel(private val c: AppContainer) : ViewModel() {
    val text = MutableStateFlow("")
    val prediction = MutableStateFlow<Prediction?>(null)
    val suggestedSeverity = MutableStateFlow<Severity?>(null)
    val busy = MutableStateFlow(false)

    init {
        @OptIn(FlowPreview::class)
        text.debounce(350).onEach { t ->
            val p = if (t.trim().length >= 12) c.incidents.suggest(t) else null
            prediction.value = p
            suggestedSeverity.value = if (t.trim().length >= 12) c.incidents.suggestSeverity(t, p?.category) else null
        }.launchIn(viewModelScope)
    }

    fun submit(user: UserEntity, r: NewReport, done: (Long?, String?) -> Unit) {
        c.incidents.validate(r)?.let { return done(null, it) }
        viewModelScope.launch {
            busy.value = true
            val id = runCatching { c.incidents.submit(user, r) }
            busy.value = false
            done(id.getOrNull(), id.exceptionOrNull()?.message)
        }
    }
}

@Composable
fun ReportScreen(nav: NavHostController) {
    val vm = appViewModel { ReportViewModel(it) }
    val user = LocalUser.current
    val context = LocalContext.current
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val prediction by vm.prediction.collectAsStateWithLifecycle()
    val suggestedSeverity by vm.suggestedSeverity.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<IncidentCategory?>(null) }
    var categoryTouched by rememberSaveable { mutableStateOf(false) }
    var severity by rememberSaveable { mutableStateOf<Severity?>(null) }
    var severityTouched by rememberSaveable { mutableStateOf(false) }
    var campus by rememberSaveable { mutableStateOf<String?>(user.campus) }
    var where by rememberSaveable { mutableStateOf("") }
    var anonymous by rememberSaveable { mutableStateOf(false) }
    var useLocation by rememberSaveable { mutableStateOf(true) }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCamera by rememberSaveable { mutableStateOf<String?>(null) }
    var fix by remember { mutableStateOf<LocationFix?>(null) }
    var submittedId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(useLocation) {
        if (useLocation) {
            fix = c.location.current()
            fix?.let { f -> Campuses.containing(LatLng(f.latitude, f.longitude))?.let { campus = it.name } }
        }
    }
    // Apply the AI suggestion until the user picks a value themselves.
    LaunchedEffect(prediction) { if (!categoryTouched) prediction?.let { if (it.confidence >= 0.35f) category = it.category } }
    LaunchedEffect(suggestedSeverity) { if (!severityTouched) suggestedSeverity?.let { severity = it } }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { photo = Evidence.importUri(context, uri) }
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photo = pendingCamera
        pendingCamera = null
    }

    submittedId?.let { id ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Report sent") },
            text = { Text("Security has your report (#$id). You'll get a notification when it's updated, and you can message Security about it.") },
            confirmButton = { TextButton(onClick = { submittedId = null; nav.navigate(Routes.incident(id)) { popUpTo(Routes.REPORT) { inclusive = false } } }) { Text("View report") } },
            dismissButton = { TextButton(onClick = { submittedId = null; nav.navigateTab(Routes.HOME) }) { Text("Done") } },
        )
    }

    ScreenScaffold(
        title = "Report an incident",
        onBack = if (nav.previousBackStackEntry != null && nav.previousBackStackEntry?.destination?.route != Routes.HOME) ({ nav.popBackStack() }) else null,
        snackbar = snackbar,
        actions = { IconButton(onClick = { nav.navigate(Routes.MY_REPORTS) }) { Icon(Icons.Filled.History, "My reports") } },
    ) { padding ->
        ScrollBody(padding) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("In danger right now? Don't type — use SOS.", Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { nav.navigate(Routes.PANIC) }) { Text("SOS", fontWeight = FontWeight.Bold) }
                }
            }
            OutlinedTextField(title, { title = it.take(80); vm.text.value = "$title. $description" }, label = { Text("What happened? (short title)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                description, { description = it.take(1500); vm.text.value = "$title. $it" },
                label = { Text("Describe it") },
                placeholder = { Text("Who, what, when — e.g. \"A man snatched my phone at the main gate and ran towards the taxi rank\"") },
                minLines = 4, modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("${description.length}/1500") },
            )

            prediction?.let { p -> AiSuggestion(p, suggestedSeverity) }

            Dropdown("Category", category, IncidentCategory.entries, { it.label }, { category = it; categoryTouched = true }, Modifier.fillMaxWidth())
            Text("How serious is it?", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Severity.entries) { s ->
                    AppChip(selected = severity == s, onClick = { severity = s; severityTouched = true }, label = { Text(s.label) }, leadingIcon = { Dot(s.color()) })
                }
            }
            Dropdown("Campus", campus, Campuses.names, { it }, { campus = it }, Modifier.fillMaxWidth())
            OutlinedTextField(where, { where = it.take(120) }, label = { Text("Exact place (building, room, landmark)") }, leadingIcon = { Icon(Icons.Filled.Place, null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SwitchRow("Attach my GPS location", if (fix != null) "Location found" + (fix?.accuracyMeters?.let { " (±${it.toInt()} m)" } ?: "") else if (useLocation) "Looking for your location…" else "Off", Icons.Filled.MyLocation, useLocation) { useLocation = it }
            SwitchRow("Report anonymously", "Security won't see your name. They can still reply to you in the app.", Icons.Filled.Inbox, anonymous) { anonymous = it }

            Text("Photo evidence (optional)", style = MaterialTheme.typography.labelLarge)
            val image = rememberImage(photo)
            if (image != null) {
                Box {
                    Image(image, "Attached photo", Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                    IconButton(onClick = { photo = null }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) { Icon(Icons.Filled.Close, "Remove photo", Modifier.padding(4.dp)) }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        val file = Evidence.newFile(context)
                        pendingCamera = file.absolutePath
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
                        runCatching { takePhoto.launch(uri) }
                    }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.AddAPhoto, null); HSpace(6.dp); Text("Camera") }
                    OutlinedButton(onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Image, null); HSpace(6.dp); Text("Gallery")
                    }
                }
            }

            Button(
                onClick = {
                    vm.submit(
                        user,
                        NewReport(
                            category = category ?: IncidentCategory.OTHER,
                            severity = severity ?: Severity.ADVISORY,
                            title = title, description = description, campus = campus.orEmpty(), locationDetail = where,
                            latitude = if (useLocation) fix?.latitude else null, longitude = if (useLocation) fix?.longitude else null,
                            photoPath = photo, anonymous = anonymous,
                        ),
                    ) { id, error ->
                        if (id != null) {
                            submittedId = id
                            title = ""; description = ""; where = ""; photo = null; vm.text.value = ""; categoryTouched = false; severityTouched = false; category = null; severity = null
                        } else {
                            scope.launch { snackbar.showSnackbar(error ?: "Couldn't send the report") }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Send report to Security") }
            VSpace(16.dp)
        }
    }
}

@Composable
private fun AiSuggestion(p: Prediction, severity: Severity?) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                HSpace(6.dp)
                Text("AI suggestion", style = MaterialTheme.typography.labelLarge)
            }
            VSpace(4.dp)
            Text(
                "Looks like ${p.category.label.lowercase()} (${(p.confidence * 100).toInt()}% sure)" + (severity?.let { ", severity ${it.label.lowercase()}" } ?: "") + ". We've filled these in — change them if they're wrong.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (p.ranked.size > 1 && p.confidence < 0.6f) {
                Text("Also possible: " + p.ranked.drop(1).take(2).joinToString { "${it.first.label} ${(it.second * 100).toInt()}%" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String?, icon: androidx.compose.ui.graphics.vector.ImageVector?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant); HSpace(12.dp) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onChange)
    }
}

@Composable
fun MyReportsScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val reports by c.incidents.forUser(user.id).collectAsStateWithLifecycle(emptyList())
    ScreenScaffold("My reports", onBack = { nav.popBackStack() }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (reports.isEmpty()) item { EmptyState(Icons.Filled.Inbox, "No reports yet", "Reports you send to Security appear here with their progress.") }
            items(reports, key = { it.id }) { r ->
                AppCard(onClick = { nav.navigate(Routes.incident(r.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(r.category.icon(), r.severity.color())
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${r.id} · ${r.campus} · ${TimeFormat.relative(r.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(r.status)
                    }
                }
            }
        }
    }
}

@Composable
fun IncidentDetailScreen(nav: NavHostController, id: Long) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val item by c.incidents.withReporter(id).collectAsStateWithLifecycle(null)
    val updates by c.incidents.updates(id).collectAsStateWithLifecycle(emptyList())
    val officer = user.role == Role.SECURITY
    var note by rememberSaveable { mutableStateOf("") }

    ScreenScaffold("Report #$id", onBack = { nav.popBackStack() }) { padding ->
        val data = item ?: return@ScreenScaffold
        val inc = data.incident
        if (!officer && inc.reporterId != user.id) {
            EmptyState(Icons.Filled.Inbox, "Not available", "You can only see your own reports.", Modifier.padding(padding))
            return@ScreenScaffold
        }
        ScrollBody(padding) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(inc.category.icon(), inc.severity.color(), 52.dp)
                HSpace(12.dp)
                Column(Modifier.weight(1f)) {
                    Text(inc.title, style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { StatusPill(inc.status); SeverityPill(inc.severity); if (inc.fromPanic) Pill("SOS", MaterialTheme.colorScheme.error) }
                }
            }
            Text(inc.description, style = MaterialTheme.typography.bodyLarge)
            AppCard {
                Detail("Category", inc.category.label)
                inc.aiCategory?.let { Detail("AI classification", "${it.label} (${((inc.aiConfidence ?: 0f) * 100).toInt()}%)") }
                Detail("Campus", inc.campus)
                if (inc.locationDetail.isNotBlank()) Detail("Place", inc.locationDetail)
                Detail("Reported", TimeFormat.dateTime(inc.createdAt))
                if (officer) Detail("Reporter", if (inc.anonymous) "Anonymous" else "${data.reporterName} · ${data.reporterPhone}")
                else if (inc.anonymous) Detail("Reporter", "Anonymous (hidden from Security)")
            }
            val image = rememberImage(inc.photoPath)
            if (image != null) Image(image, "Photo evidence", Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
            if (inc.latitude != null && inc.longitude != null) {
                OsmMap(listOf(MapPin(inc.latitude, inc.longitude, inc.title, inc.locationDetail, inc.severity.color())), inc.latitude, inc.longitude, 16.0,
                    Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)))
            }

            if (officer) {
                SectionTitle("Update status")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IncidentStatus.entries.filter { it != IncidentStatus.SUBMITTED }) { s ->
                        AppChip(selected = inc.status == s, onClick = {
                            scope.launch { c.incidents.changeStatus(user, inc, s, note); note = "" }
                        }, label = { Text(s.label) }, leadingIcon = { Dot(s.color()) })
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text(if (inc.anonymous) "Note for the reporter (they see it; you don't see who they are)" else "Note for the reporter (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { scope.launch { c.incidents.addNote(user, inc, note); note = "" } }, enabled = note.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Add note") }
                    if (!inc.anonymous) {
                        OutlinedButton(onClick = { dial(context, data.reporterPhone) }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Call, null); HSpace(4.dp); Text("Call") }
                    }
                    if (!inc.anonymous) {
                        OutlinedButton(onClick = { nav.navigate(Routes.chatThread(inc.reporterId)) }, modifier = Modifier.weight(1f)) { Icon(Icons.AutoMirrored.Filled.Chat, null); HSpace(4.dp); Text("Chat") }
                    }
                }
            } else {
                OutlinedButton(onClick = { nav.navigate(Routes.CHAT) { launchSingleTop = true } }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null); HSpace(6.dp); Text("Message Security about this")
                }
            }

            SectionTitle("Timeline")
            updates.forEachIndexed { i, u ->
                Row {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(20.dp)) {
                        Dot(u.update.status.color(), 12.dp)
                        if (i < updates.lastIndex) Box(Modifier.padding(top = 2.dp).width(2.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                    HSpace(10.dp)
                    Column(Modifier.padding(bottom = 12.dp)) {
                        Text(u.update.status.label + " · " + TimeFormat.dateTime(u.update.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(u.update.note, style = MaterialTheme.typography.bodyMedium)
                        val by = when {
                            u.authorRole == Role.SECURITY -> u.authorName ?: "Security"
                            inc.anonymous && officer -> "Reporter"
                            else -> u.authorName
                        }
                        by?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            VSpace(16.dp)
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, Modifier.width(130.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
