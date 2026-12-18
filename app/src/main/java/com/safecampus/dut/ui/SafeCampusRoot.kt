package com.safecampus.dut.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.NavigationBarItemDefaults
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.safecampus.dut.AppContainer
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.repo.Settings
import com.safecampus.dut.ui.components.FullScreenCenter
import com.safecampus.dut.ui.screens.AboutScreen
import com.safecampus.dut.ui.screens.AlertDetailScreen
import com.safecampus.dut.ui.screens.AlertsScreen
import com.safecampus.dut.ui.screens.AssistantScreen
import com.safecampus.dut.ui.screens.BroadcastScreen
import com.safecampus.dut.ui.screens.ChatListScreen
import com.safecampus.dut.ui.screens.ChatThreadScreen
import com.safecampus.dut.ui.screens.ConsoleIncidentsScreen
import com.safecampus.dut.ui.screens.ConsoleScreen
import com.safecampus.dut.ui.screens.ContactsScreen
import com.safecampus.dut.ui.screens.GuideScreen
import com.safecampus.dut.ui.screens.HomeScreen
import com.safecampus.dut.ui.screens.IncidentDetailScreen
import com.safecampus.dut.ui.screens.LoginScreen
import com.safecampus.dut.ui.screens.MapScreen
import com.safecampus.dut.ui.screens.MoreScreen
import com.safecampus.dut.ui.screens.MyReportsScreen
import com.safecampus.dut.ui.screens.PanicScreen
import com.safecampus.dut.ui.screens.ProfileScreen
import com.safecampus.dut.ui.screens.RegisterScreen
import com.safecampus.dut.ui.screens.ReportScreen
import com.safecampus.dut.ui.screens.SafeWalkScreen
import com.safecampus.dut.ui.screens.SosListScreen
import com.safecampus.dut.ui.screens.TipsScreen
import com.safecampus.dut.ui.theme.SafeCampusTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val user: UserEntity) : SessionState
}

@Composable
fun SafeCampusRoot(container: AppContainer, pendingRoute: MutableStateFlow<String?>) {
    val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())
    val sessionFlow = remember(container) { container.session.user.map { if (it == null) SessionState.SignedOut else SessionState.SignedIn(it) } }
    val session by sessionFlow.collectAsStateWithLifecycle(SessionState.Loading)

    SafeCampusTheme(settings.themeMode) {
        CompositionLocalProvider(LocalContainer provides container) {
            when (val s = session) {
                SessionState.Loading -> FullScreenCenter { CircularProgressIndicator() }
                SessionState.SignedOut -> AuthNav()
                is SessionState.SignedIn -> CompositionLocalProvider(LocalUser provides s.user) {
                    MainNav(s.user, pendingRoute)
                }
            }
        }
    }
}

@Composable
private fun AuthNav() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) { LoginScreen(onRegister = { nav.navigate(Routes.REGISTER) }) }
        composable(Routes.REGISTER) { RegisterScreen(onBack = { nav.popBackStack() }) }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val studentTabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.ALERTS, "Alerts", Icons.Filled.NotificationsActive),
    Tab(Routes.REPORT, "Report", Icons.Filled.EditNote),
    Tab(Routes.CHAT, "Security", Icons.AutoMirrored.Filled.Chat),
    Tab(Routes.MORE, "More", Icons.Filled.Menu),
)

private val officerTabs = listOf(
    Tab(Routes.CONSOLE, "Console", Icons.Filled.Dashboard),
    Tab(Routes.CONSOLE_INCIDENTS, "Reports", Icons.AutoMirrored.Filled.Assignment),
    Tab(Routes.ALERTS, "Alerts", Icons.Filled.NotificationsActive),
    Tab(Routes.CHAT, "Chats", Icons.AutoMirrored.Filled.Chat),
    Tab(Routes.MORE, "More", Icons.Filled.Menu),
)

@Composable
private fun MainNav(user: UserEntity, pendingRoute: MutableStateFlow<String?>) {
    val container = LocalContainer.current
    val nav = rememberNavController()
    val officer = user.role == Role.SECURITY
    val tabs = if (officer) officerTabs else studentTabs
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val unreadAlertsFlow = remember(container) { container.alerts.alerts.map { list -> list.count { !it.isRead } } }
    val unreadAlerts by unreadAlertsFlow.collectAsStateWithLifecycle(0)
    val unreadChatFlow = remember(user.id, user.role) { container.chat.unreadFor(user) }
    val unreadChat by unreadChatFlow.collectAsStateWithLifecycle(0)
    val route by pendingRoute.collectAsStateWithLifecycle()

    AskPermissionsOnce()

    LaunchedEffect(route) {
        val r = route ?: return@LaunchedEffect
        pendingRoute.value = null
        val target = if (r == Routes.CHAT && officer) Routes.CHAT else r
        runCatching { nav.navigate(target) { launchSingleTop = true } }
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == current }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = { nav.navigateTab(tab.route) },
                            icon = {
                                val badge = when (tab.route) {
                                    Routes.ALERTS -> unreadAlerts
                                    Routes.CHAT -> unreadChat
                                    else -> 0
                                }
                                BadgedBox(badge = { if (badge > 0) Badge { Text(if (badge > 9) "9+" else "$badge") } }) { Icon(tab.icon, null) }
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = if (officer) Routes.CONSOLE else Routes.HOME, modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable(Routes.HOME) { HomeScreen(nav) }
            composable(Routes.CONSOLE) { ConsoleScreen(nav) }
            composable(Routes.CONSOLE_INCIDENTS) { ConsoleIncidentsScreen(nav) }
            composable(Routes.CONSOLE_SOS) { SosListScreen(nav) }
            composable(Routes.BROADCAST) { BroadcastScreen(nav) }
            composable(Routes.ALERTS) { AlertsScreen(nav) }
            composable(Routes.ALERT, listOf(navArgument("id") { type = NavType.StringType })) { AlertDetailScreen(nav, it.arguments?.getString("id").orEmpty()) }
            composable(Routes.REPORT) { ReportScreen(nav) }
            composable(Routes.MY_REPORTS) { MyReportsScreen(nav) }
            composable(Routes.INCIDENT, listOf(navArgument("id") { type = NavType.LongType })) { IncidentDetailScreen(nav, it.arguments?.getLong("id") ?: 0) }
            composable(Routes.CHAT) { if (officer) ChatListScreen(nav) else ChatThreadScreen(nav, user.id, showBack = false) }
            composable(Routes.CHAT_THREAD, listOf(navArgument("userId") { type = NavType.LongType })) { ChatThreadScreen(nav, it.arguments?.getLong("userId") ?: user.id, showBack = true) }
            composable(Routes.MORE) { MoreScreen(nav) }
            composable(Routes.MAP) { MapScreen(nav) }
            composable(Routes.TIPS) { TipsScreen(nav) }
            composable(Routes.GUIDE, listOf(navArgument("id") { type = NavType.StringType })) { GuideScreen(nav, it.arguments?.getString("id").orEmpty()) }
            composable(Routes.ASSISTANT) { AssistantScreen(nav) }
            composable(Routes.CONTACTS) { ContactsScreen(nav) }
            composable(Routes.SAFE_WALK) { SafeWalkScreen(nav) }
            composable(Routes.PROFILE) { ProfileScreen(nav) }
            composable(Routes.PANIC) { PanicScreen(nav) }
            composable(Routes.ABOUT) { AboutScreen(nav) }
        }
    }
}

fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Asks once per sign-in for the permissions the safety features need: notifications and location. */
@Composable
private fun AskPermissionsOnce() {
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    LaunchedEffect(Unit) {
        if (asked) return@LaunchedEffect
        asked = true
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        launcher.launch(perms.toTypedArray())
    }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Shield, null, tint = tint, modifier = Modifier.size(56.dp))
    }
}
