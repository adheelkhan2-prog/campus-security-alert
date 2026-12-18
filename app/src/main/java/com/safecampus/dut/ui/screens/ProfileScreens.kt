package com.safecampus.dut.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.BuildConfig
import com.safecampus.dut.data.model.Campuses
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.repo.Settings
import com.safecampus.dut.data.repo.ThemeMode
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.Dropdown
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.SectionTitle
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.theme.Amber
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ui.theme.Navy
import com.safecampus.dut.ui.theme.Safe
import com.safecampus.dut.ui.theme.SosRed
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(nav: NavHostController) {
    val user = LocalUser.current
    val officer = user.role == Role.SECURITY
    ScreenScaffold("More") { padding ->
        ScrollBody(padding) {
            AppCard(onClick = { nav.navigate(Routes.PROFILE) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(user.fullName.split(' ').mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""), Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
                    }
                    HSpace(12.dp)
                    Column(Modifier.weight(1f)) {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                        Text("${user.role.label} · ${user.campus}", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.ChevronRight, null)
                }
            }
            if (officer) {
                MenuItem("Broadcast an alert", "Send a push alert to students and staff", Icons.Filled.Campaign, SosRed) { nav.navigate(Routes.BROADCAST) }
                MenuItem("SOS requests", "Active and past panic alerts", Icons.Filled.Sos, SosRed) { nav.navigate(Routes.CONSOLE_SOS) }
            } else {
                MenuItem("Panic button", "Get help immediately", Icons.Filled.Sos, SosRed) { nav.navigate(Routes.PANIC) }
                MenuItem("My reports", "Track what you've reported", Icons.AutoMirrored.Filled.ReceiptLong, Amber) { nav.navigate(Routes.MY_REPORTS) }
                MenuItem("Safe Walk", "Timed check-in when walking alone", Icons.AutoMirrored.Filled.DirectionsWalk, Info) { nav.navigate(Routes.SAFE_WALK) }
            }
            MenuItem("Campus safety map", "Alerts and reports near you", Icons.Filled.Map, Safe) { nav.navigate(Routes.MAP) }
            MenuItem("Emergency contacts & numbers", "Who to call, who we text on SOS", Icons.Filled.Contacts, SosRed) { nav.navigate(Routes.CONTACTS) }
            MenuItem("Safety tips & procedures", "Lockdown, fire, medical and more", Icons.AutoMirrored.Filled.MenuBook, Navy) { nav.navigate(Routes.TIPS) }
            MenuItem("AI safety assistant", "Ask what to do, in your own words", Icons.Filled.SmartToy, Color(0xFF7B61FF)) { nav.navigate(Routes.ASSISTANT) }
            MenuItem("Settings & profile", "Notifications, theme, password", Icons.Filled.Person, Info) { nav.navigate(Routes.PROFILE) }
            MenuItem("About SafeCampus", "Version, privacy and credits", Icons.Filled.Info, Navy) { nav.navigate(Routes.ABOUT) }
        }
    }
}

@Composable
private fun MenuItem(title: String, subtitle: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint)
            HSpace(12.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
    }
}

@Composable
fun ProfileScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by c.settings.settings.collectAsStateWithLifecycle(Settings())
    var name by rememberSaveable { mutableStateOf(user.fullName) }
    var phone by rememberSaveable { mutableStateOf(user.phone) }
    var campus by rememberSaveable { mutableStateOf(user.campus) }
    var message by remember { mutableStateOf<String?>(null) }
    var changingPassword by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    ScreenScaffold("Settings & profile", onBack = { nav.popBackStack() }) { padding ->
        ScrollBody(padding) {
            SectionTitle("Profile")
            Text("${user.email} · ${if (user.role == Role.STUDENT) "Student" else "Staff"} no. ${user.studentNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Cell number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Dropdown("Home campus", campus, Campuses.names, { it }, { campus = it }, Modifier.fillMaxWidth())
            message?.let { Text(it, color = if (it == "Saved") Safe else MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { scope.launch { message = c.auth.updateProfile(user.id, name, phone, campus) ?: "Saved" } }, modifier = Modifier.weight(1f)) { Text("Save profile") }
                OutlinedButton(onClick = { changingPassword = true }, modifier = Modifier.weight(1f)) { Text("Change password") }
            }

            HorizontalDivider()
            SectionTitle("Alerts")
            Text("Notify me about alerts within", style = MaterialTheme.typography.bodyMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(1, 2, 5, 10, 0)) { km -> FilterChip(settings.alertRadiusKm == km, { scope.launch { c.settings.setRadius(km) } }, label = { Text(if (km == 0) "All campuses" else "$km km") }) }
            }
            Text("Alerts for your home campus and campus-wide alerts always come through.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SwitchRow("Check the campus alert feed", "Every 15 minutes, even when the app is closed", Icons.Filled.Sync, settings.feedSync) { scope.launch { c.settings.setFeedSync(it) } }
            OutlinedButton(onClick = {
                val intent = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                runCatching { context.startActivity(intent) }.onFailure {
                    context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, ("package:" + context.packageName).toUri()))
                }
            }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.NotificationsActive, null); HSpace(6.dp); Text("Notification sounds & channels") }

            HorizontalDivider()
            SectionTitle("Panic button")
            SwitchRow("Shake to open SOS", "Shake your phone hard 3 times while the app is open", Icons.Filled.Vibration, settings.shakeToPanic) { scope.launch { c.settings.setShake(it) } }
            SwitchRow("Sound siren on SOS", "A loud alarm to draw attention", Icons.AutoMirrored.Filled.VolumeUp, settings.sirenOnPanic) { scope.launch { c.settings.setSiren(it) } }
            SwitchRow("Text my emergency contacts", "Sends an SMS with your location (needs SMS permission)", Icons.Filled.Sms, settings.textContactsOnPanic) { scope.launch { c.settings.setSms(it) } }

            HorizontalDivider()
            SectionTitle("Appearance")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ThemeMode.entries) { m -> FilterChip(settings.themeMode == m, { scope.launch { c.settings.setTheme(m) } }, label = { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) }) }
            }

            VSpace(8.dp)
            OutlinedButton(onClick = { confirmLogout = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = SosRed); HSpace(6.dp); Text("Sign out", color = SosRed)
            }
            VSpace(24.dp)
        }
    }

    if (changingPassword) PasswordDialog { changingPassword = false }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Sign out?") },
            text = { Text("You won't get alerts for your campus until you sign in again.") },
            confirmButton = { TextButton(onClick = { scope.launch { c.session.signOut() } }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PasswordDialog(onClose: () -> Unit) {
    val c = LocalContainer.current
    val user = LocalUser.current
    val scope = rememberCoroutineScope()
    val current = androidx.compose.foundation.text.input.rememberTextFieldState()
    val new = androidx.compose.foundation.text.input.rememberTextFieldState()
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Change password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField(current, "Current password", androidx.compose.ui.text.input.ImeAction.Next)
                PasswordField(new, "New password", androidx.compose.ui.text.input.ImeAction.Done)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { scope.launch { error = c.auth.changePassword(user.id, current.text.toString(), new.text.toString()); if (error == null) onClose() } }) { Text("Change") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
fun AboutScreen(nav: NavHostController) {
    ScreenScaffold("About", onBack = { nav.popBackStack() }) { padding ->
        ScrollBody(padding) {
            Text("SafeCampus DUT", style = MaterialTheme.typography.headlineSmall)
            Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
            Text("A campus security alert app for Durban University of Technology students and staff: real-time alerts, a panic button, incident reporting, direct contact with Campus Security, and safety procedures.", style = MaterialTheme.typography.bodyMedium)
            SectionTitle("How your data is used")
            Text("• Your account, reports and messages are stored in the app's private database on this phone (Room / SQLite).\n• Your location is only used to show nearby alerts and to send with an SOS or report you choose to send.\n• SOS texts go only to the contacts you add.\n• The AI features (report classification and the safety assistant) run entirely on your phone.", style = MaterialTheme.typography.bodyMedium)
            SectionTitle("Credits")
            Text("Maps © OpenStreetMap contributors (ODbL), via osmdroid.\nEmergency numbers: SAPS, EMS, GBV Command Centre, Higher Health and SADAG. DUT Protection Services numbers from dut.ac.za.", style = MaterialTheme.typography.bodyMedium)
            SectionTitle("Important")
            Text("In a life-threatening emergency, always call 10111 / 10177 / 112 as well. This app helps you reach help faster; it does not replace emergency services.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
