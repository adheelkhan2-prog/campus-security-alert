package com.safecampus.dut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.Dropdown
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.util.TimeFormat
import com.safecampus.dut.work.SafeWalkScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SafeWalkScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val walk by c.settings.safeWalk.collectAsStateWithLifecycle(null)
    val contacts by c.contacts.forUser(user.id).collectAsStateWithLifecycle(emptyList())
    var destination by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(15) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(walk) { while (walk != null) { now = System.currentTimeMillis(); delay(1000) } }

    ScreenScaffold("Safe Walk", onBack = { nav.popBackStack() }) { padding ->
        ScrollBody(padding) {
            val w = walk
            if (w == null) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.AutoMirrored.Filled.DirectionsWalk, Info)
                        Text("  Walking alone? Tell us where you're going. If you don't check in on time, we ask if you're OK — and if you don't answer in 2 minutes, an SOS is sent to Security and your contacts.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(destination, { destination = it }, label = { Text("Where are you going?") }, placeholder = { Text("e.g. Res B, taxi rank, City Campus") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Dropdown("Or pick a campus", null as String?, com.safecampus.dut.data.model.Campuses.names, { it }, { destination = it }, Modifier.fillMaxWidth())
                Text("How long should it take?", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(5, 10, 15, 20, 30, 45, 60)) { m -> FilterChip(minutes == m, { minutes = m }, label = { Text("$m min") }) }
                }
                if (contacts.none { it.notifyOnPanic }) {
                    Text("Tip: add an emergency contact so someone you trust is texted if you don't check in.", style = MaterialTheme.typography.bodySmall, color = SosRed)
                    OutlinedButton(onClick = { nav.navigate(Routes.CONTACTS) }) { Text("Add emergency contact") }
                }
                Button(onClick = { scope.launch { SafeWalkScheduler.start(context, destination, minutes) } }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Start Safe Walk") }
            } else {
                val total = (w.dueAt - w.startedAt).coerceAtLeast(1)
                val left = (w.dueAt - now).coerceAtLeast(0)
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    VSpace(12.dp)
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { left.toFloat() / total }, modifier = Modifier.size(200.dp), strokeWidth = 10.dp, color = if (left < 60_000) SosRed else Info)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("%d:%02d".format(left / 60_000, (left / 1000) % 60), fontSize = 44.sp, fontWeight = FontWeight.Bold)
                            Text("until check-in", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    VSpace(12.dp)
                    Text("Walking to ${w.destination}", style = MaterialTheme.typography.titleLarge)
                    Text("Started ${TimeFormat.time(w.startedAt)} · due ${TimeFormat.time(w.dueAt)}", style = MaterialTheme.typography.bodyMedium)
                }
                Button(onClick = { scope.launch { SafeWalkScheduler.finish(context) } }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("I've arrived safely") }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { scope.launch { SafeWalkScheduler.extend(context, 5) } }, modifier = Modifier.weight(1f)) { Text("+5 min") }
                    OutlinedButton(onClick = { scope.launch { SafeWalkScheduler.extend(context, 10) } }, modifier = Modifier.weight(1f)) { Text("+10 min") }
                }
                OutlinedButton(onClick = { nav.navigate(Routes.PANIC) }, modifier = Modifier.fillMaxWidth()) { Text("I need help now (SOS)", color = SosRed) }
            }
        }
    }
}
