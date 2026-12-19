package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.Manifest
import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.safecampus.dut.AppContainer
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.PanicStatus
import com.safecampus.dut.panic.EmergencySignals
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.appViewModel
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.theme.Safe
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.ui.theme.SosRedDark
import com.safecampus.dut.util.Geo
import com.safecampus.dut.util.LatLng
import com.safecampus.dut.util.TimeFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface PanicPhase {
    data class Countdown(val seconds: Int) : PanicPhase
    data object Sending : PanicPhase
    data class Active(val eventId: Long) : PanicPhase
    data object Cancelled : PanicPhase
}

class PanicViewModel(private val c: AppContainer) : ViewModel() {
    val phase = MutableStateFlow<PanicPhase?>(null)
    val siren = MutableStateFlow(false)
    val strobe = MutableStateFlow(false)
    private val signals = EmergencySignals(c.app)
    private var countdown: Job? = null

    fun start(user: UserEntity) {
        if (phase.value != null) return
        viewModelScope.launch {
            val existing = c.panic.activeFor(user.id).first()
            if (existing != null) {
                phase.value = PanicPhase.Active(existing.id)
                return@launch
            }
            countdown = launch {
                for (s in COUNTDOWN downTo 1) {
                    phase.value = PanicPhase.Countdown(s)
                    signals.vibrate()
                    delay(1000)
                }
                send(user)
            }
        }
    }

    fun sendNow(user: UserEntity) {
        countdown?.cancel()
        viewModelScope.launch { send(user) }
    }

    private suspend fun send(user: UserEntity) {
        phase.value = PanicPhase.Sending
        val settings = c.settings.current()
        val fix = c.location.current(5_000)
        val event = c.panic.trigger(user, fix, settings.textContactsOnPanic, c.sms)
        phase.value = PanicPhase.Active(event.id)
        if (settings.sirenOnPanic) toggleSiren(true)
    }

    fun cancelCountdown() {
        countdown?.cancel()
        phase.value = PanicPhase.Cancelled
    }

    fun markSafe(eventId: Long, user: UserEntity) = viewModelScope.launch {
        c.panic.cancel(eventId, user)
        signals.stopAll(); siren.value = false; strobe.value = false
        phase.value = PanicPhase.Cancelled
    }

    fun toggleSiren(on: Boolean = !siren.value) {
        if (on) signals.startSiren() else signals.stopSiren()
        siren.value = on
    }

    fun toggleStrobe() {
        if (strobe.value) signals.stopStrobe() else signals.startStrobe()
        strobe.value = !strobe.value
    }

    override fun onCleared() {
        signals.stopAll()
    }

    companion object {
        const val COUNTDOWN = 3
    }
}

@Composable
fun PanicScreen(nav: NavHostController) {
    val vm = appViewModel { PanicViewModel(it) }
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val phase by vm.phase.collectAsStateWithLifecycle()
    val siren by vm.siren.collectAsStateWithLifecycle()
    val strobe by vm.strobe.collectAsStateWithLifecycle()
    var confirmSafe by remember { mutableStateOf(false) }
    val security = EmergencyNumbers.securityFor(user.campus)
    val contacts by c.contacts.forUser(user.id).collectAsStateWithLifecycle(emptyList())

    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.start(user) }
    LaunchedEffect(Unit) {
        val wantsSms = c.settings.current().textContactsOnPanic
        if (wantsSms && !c.sms.hasPermission() && vm.phase.value == null) smsPermission.launch(Manifest.permission.SEND_SMS) else vm.start(user)
    }
    LaunchedEffect(phase) { if (phase == PanicPhase.Cancelled) nav.popBackStack() }
    BackHandler(enabled = phase is PanicPhase.Countdown) { vm.cancelCountdown() }

    Box(Modifier.fillMaxSize().background(if (phase is PanicPhase.Active) MaterialTheme.colorScheme.background else SosRedDark)) {
        when (val p = phase) {
            null, PanicPhase.Cancelled -> Unit
            is PanicPhase.Countdown -> Countdown(p.seconds, onCancel = vm::cancelCountdown, onSendNow = { vm.sendNow(user) })
            PanicPhase.Sending -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = Color.White)
                VSpace(16.dp)
                Text("Alerting Campus Security…", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
            is PanicPhase.Active -> {
                val event by c.panic.observe(p.eventId).collectAsStateWithLifecycle(null)
                val e = event
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val acknowledged = e?.status == PanicStatus.ACKNOWLEDGED
                    val pulse = rememberInfiniteTransition(label = "sos")
                    val scale by pulse.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "scale")
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(120.dp).scale(scale).clip(CircleShape).background((if (acknowledged) Safe else SosRed).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(if (acknowledged) Icons.Filled.LocalPolice else Icons.Filled.CheckCircle, null, tint = if (acknowledged) Safe else SosRed, modifier = Modifier.size(56.dp))
                        }
                    }
                    Text(if (acknowledged) "Security is responding" else "SOS sent — help is being alerted", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(
                        if (acknowledged) "An officer has seen your SOS and is on the way. Stay where it's safe and keep your phone with you."
                        else "Campus Security has your alert and location. Get somewhere safe if you can. Call if you are able to talk.",
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth(),
                    )
                    if (e != null) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocationOn, null, tint = SosRed); HSpace(8.dp)
                                    Text(
                                        if (e.latitude != null && e.longitude != null) (e.campus ?: "Location shared") + (e.accuracyMeters?.let { " · ±${it.toInt()} m" } ?: "") else "Location unavailable — tell Security where you are",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                Text("Sent ${TimeFormat.time(e.createdAt)} · ${if (e.contactsNotified > 0) "${e.contactsNotified} contact(s) texted" else "no contacts texted"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Button(onClick = { dial(context, security.number) }, colors = ButtonDefaults.buttonColors(containerColor = SosRed), modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Icon(Icons.Filled.Call, null); HSpace(8.dp); Text("Call Campus Security")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { dial(context, "10111") }, modifier = Modifier.weight(1f).height(52.dp)) { Text("SAPS 10111") }
                        OutlinedButton(onClick = { dial(context, "10177") }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Ambulance 10177") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToggleTile("Siren", Icons.AutoMirrored.Filled.VolumeUp, siren, Modifier.weight(1f)) { vm.toggleSiren() }
                        ToggleTile("Flash", Icons.Filled.FlashlightOn, strobe, Modifier.weight(1f)) { vm.toggleStrobe() }
                        ToggleTile("Text contacts", Icons.Filled.Sms, false, Modifier.weight(1f)) {
                            if (e != null) {
                                val link = if (e.latitude != null && e.longitude != null) " My location: " + Geo.mapsLink(LatLng(e.latitude, e.longitude)) else ""
                                val body = "SOS from ${user.fullName}: I need help.$link"
                                val to = contacts.filter { it.notifyOnPanic }.ifEmpty { contacts }.joinToString(";") { it.phone }
                                runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, "smsto:$to".toUri()).putExtra("sms_body", body).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                    }
                    VSpace(8.dp)
                    OutlinedButton(onClick = { confirmSafe = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("I'm safe — cancel SOS") }
                    TextButton(onClick = { nav.popBackStack() }, modifier = Modifier.fillMaxWidth()) { Text("Keep SOS active and go back") }
                }
                if (confirmSafe) {
                    AlertDialog(
                        onDismissRequest = { confirmSafe = false },
                        title = { Text("Cancel your SOS?") },
                        text = { Text("Security will be told you're safe. Only do this if you are no longer in danger.") },
                        confirmButton = { TextButton(onClick = { confirmSafe = false; vm.markSafe(p.eventId, user) }) { Text("I'm safe") } },
                        dismissButton = { TextButton(onClick = { confirmSafe = false }) { Text("Keep active") } },
                    )
                }
            }
        }
    }
}

@Composable
private fun Countdown(seconds: Int, onCancel: () -> Unit, onSendNow: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            VSpace(24.dp)
            Text("Sending SOS in", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
        Box(Modifier.size(200.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Text("$seconds", color = Color.White, fontSize = 96.sp, fontWeight = FontWeight.Black)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Security gets your name, phone and GPS location. Your emergency contacts get a text.", color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
            Button(onClick = onSendNow, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SosRedDark), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Send now", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) { Text("Cancel") }
        }
    }
}

@Composable
private fun ToggleTile(label: String, icon: ImageVector, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), color = if (on) SosRed else MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(vertical = 14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (on) Color.White else MaterialTheme.colorScheme.onSurface)
            VSpace(4.dp)
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else MaterialTheme.colorScheme.onSurface)
        }
    }
}
