package com.safecampus.dut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.data.db.EmergencyContactEntity
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.SectionTitle
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.SosRed
import kotlinx.coroutines.launch

fun formatNumber(n: String) = when {
    n.length == 10 && n.startsWith("0800") -> "${n.take(4)} ${n.substring(4, 7)} ${n.drop(7)}"
    n.length == 10 -> "${n.take(3)} ${n.substring(3, 6)} ${n.drop(6)}"
    else -> n
}

@Composable
fun ContactsScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val contacts by c.contacts.forUser(user.id).collectAsStateWithLifecycle(emptyList())
    var editing by remember { mutableStateOf<EmergencyContactEntity?>(null) }

    ScreenScaffold("Emergency contacts", onBack = { nav.popBackStack() }) { padding ->
        ScrollBody(padding) {
            SectionTitle("Call for help")
            EmergencyNumbers.all.forEach { n ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Call, if (n.primary) SosRed else Info)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(n.name, style = MaterialTheme.typography.titleSmall)
                            Text(formatNumber(n.number) + " · " + n.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalIconButton(onClick = { dial(context, n.number) }) { Icon(Icons.Filled.Call, "Call ${n.name}") }
                    }
                }
            }

            SectionTitle("My emergency contacts") {
                TextButton(onClick = { editing = EmergencyContactEntity(userId = user.id, name = "", phone = "", relationship = "") }) {
                    Icon(Icons.Filled.Add, null); Text("Add")
                }
            }
            Text("These people get a text with your location when you press SOS.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (contacts.isEmpty()) {
                OutlinedButton(onClick = { editing = EmergencyContactEntity(userId = user.id, name = "", phone = "", relationship = "") }, modifier = Modifier.fillMaxWidth()) { Text("Add your first contact") }
            }
            contacts.forEach { ct ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Person, Info)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(ct.name, style = MaterialTheme.typography.titleSmall)
                            Text(listOf(ct.relationship, formatNumber(ct.phone)).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            if (ct.notifyOnPanic) Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Sms, null, Modifier.size(14.dp), tint = SosRed)
                                Text(" Texted on SOS", style = MaterialTheme.typography.labelSmall, color = SosRed)
                            }
                        }
                        IconButton(onClick = { dial(context, ct.phone) }) { Icon(Icons.Filled.Call, "Call") }
                        IconButton(onClick = { editing = ct }) { Icon(Icons.Filled.Edit, "Edit") }
                    }
                }
            }
        }
    }
    editing?.let { ContactDialog(it) { editing = null } }
}

@Composable
private fun ContactDialog(initial: EmergencyContactEntity, onClose: () -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var rel by remember { mutableStateOf(initial.relationship) }
    var notify by remember { mutableStateOf(initial.notifyOnPanic) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (initial.id == 0L) "Add contact" else "Edit contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Cell number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                OutlinedTextField(rel, { rel = it }, label = { Text("Relationship (e.g. Mother, Roommate)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(notify, { notify = it }); Text("Text this person when I press SOS") }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    error = c.contacts.save(initial.copy(name = name, phone = phone, relationship = rel, notifyOnPanic = notify))
                    if (error == null) onClose()
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial.id != 0L) TextButton(onClick = { scope.launch { c.contacts.delete(initial); onClose() } }) {
                    Icon(Icons.Filled.Delete, null); Text("Delete")
                }
                TextButton(onClick = onClose) { Text("Cancel") }
            }
        },
    )
}
