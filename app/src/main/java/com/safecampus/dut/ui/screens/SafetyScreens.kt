package com.safecampus.dut.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.AppContainer
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.SafetyTips
import com.safecampus.dut.ml.AssistantAction
import com.safecampus.dut.ml.AssistantReply
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.appViewModel
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.components.ScrollBody
import com.safecampus.dut.ui.components.VSpace
import com.safecampus.dut.ui.components.guideIcon
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.ml.TextProcessing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import com.safecampus.dut.ui.LocalUser

@Composable
fun TipsScreen(nav: NavHostController) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = TextProcessing.tokens(query)
    val guides = if (q.isEmpty()) SafetyTips.guides else SafetyTips.guides.filter { g ->
        val hay = TextProcessing.tokens(g.title + " " + g.summary + " " + g.keywords.joinToString(" ") + " " + g.steps.joinToString(" "))
        q.all { t -> hay.any { it.startsWith(t) } }
    }
    ScreenScaffold("Safety & procedures", onBack = { nav.popBackStack() }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                OutlinedTextField(query, { query = it }, placeholder = { Text("Search, e.g. fire, robbed, night") }, leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                AppCard(onClick = { nav.navigate(Routes.ASSISTANT) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.SmartToy, Color(0xFF7B61FF))
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Not sure what to do?", style = MaterialTheme.typography.titleSmall)
                            Text("Ask the AI safety assistant in your own words.", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }
            items(guides, key = { it.id }) { g ->
                AppCard(onClick = { nav.navigate(Routes.guide(g.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(guideIcon(g.icon), if (g.id in setOf("lockdown", "fire", "medical")) SosRed else Info)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.titleSmall)
                            Text(g.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null)
                    }
                }
            }
            if (guides.isEmpty()) item { Text("Nothing matches \"$query\". Try the assistant.", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
fun GuideScreen(nav: NavHostController, id: String) {
    val g = SafetyTips.byId(id)
    val context = LocalContext.current
    val user = LocalUser.current
    ScreenScaffold(g?.title ?: "Guide", onBack = { nav.popBackStack() }) { padding ->
        if (g == null) return@ScreenScaffold
        ScrollBody(padding) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(guideIcon(g.icon), SosRed, 52.dp)
                HSpace(12.dp)
                Text(g.summary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            Text("What to do", style = MaterialTheme.typography.titleMedium)
            g.steps.forEachIndexed { i, step ->
                Row {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                    HSpace(12.dp)
                    Text(step, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            if (g.doNot.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Don't", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        g.doNot.forEach { d ->
                            Row { Icon(Icons.Filled.Block, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp)); HSpace(8.dp); Text(d, color = MaterialTheme.colorScheme.onErrorContainer) }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { dial(context, EmergencyNumbers.securityFor(user.campus).number) }, modifier = Modifier.weight(1f)) { Text("Call Security") }
                OutlinedButton(onClick = { nav.navigate(Routes.PANIC) }, modifier = Modifier.weight(1f)) { Text("SOS") }
            }
            VSpace(16.dp)
        }
    }
}

data class ChatLine(val fromUser: Boolean, val text: String, val reply: AssistantReply? = null)

class AssistantViewModel(private val c: AppContainer) : ViewModel() {
    val lines = MutableStateFlow(listOf(ChatLine(false, "", c.assistant.reply(""))))
    fun ask(text: String) {
        if (text.isBlank()) return
        val reply = c.assistant.reply(text)
        lines.value = lines.value + ChatLine(true, text.trim()) + ChatLine(false, reply.text, reply)
    }
}

@Composable
fun AssistantScreen(nav: NavHostController) {
    val vm = appViewModel { AssistantViewModel(it) }
    val lines by vm.lines.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val user = LocalUser.current
    var draft by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(lines.size) { list.animateScrollToItem(lines.lastIndex) }

    fun act(a: AssistantAction) = when (a) {
        AssistantAction.PANIC -> nav.navigate(Routes.PANIC)
        AssistantAction.CALL_SECURITY -> dial(context, EmergencyNumbers.securityFor(user.campus).number)
        AssistantAction.REPORT -> nav.navigate(Routes.REPORT)
        AssistantAction.SAFE_WALK -> nav.navigate(Routes.SAFE_WALK)
        AssistantAction.CHAT -> nav.navigate(Routes.CHAT)
        AssistantAction.CONTACTS -> nav.navigate(Routes.CONTACTS)
        AssistantAction.MAP -> nav.navigate(Routes.MAP)
    }

    ScreenScaffold("AI safety assistant", onBack = { nav.popBackStack() }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(lines) { _, line ->
                    val text = line.reply?.text ?: line.text
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                line.fromUser -> MaterialTheme.colorScheme.primary
                                line.reply?.urgent == true -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.widthIn(max = 310.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                if (!line.fromUser) Text("SafeCampus AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(text, color = if (line.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                line.reply?.let { r ->
                                    if (r.actions.isNotEmpty() || r.guide != null) VSpace(6.dp)
                                    r.actions.forEach { a -> AssistChip(onClick = { act(a) }, label = { Text(a.label) }) }
                                    r.guide?.let { g -> AssistChip(onClick = { nav.navigate(Routes.guide(g.id)) }, label = { Text("Full guide: ${g.title}") }) }
                                }
                            }
                        }
                    }
                }
            }
            val suggestions = listOf("What do I do in a lockdown?", "Someone stole my laptop", "I'm walking home late", "There's smoke in the building", "Important numbers")
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions) { s -> SuggestionChip(onClick = { vm.ask(s) }, label = { Text(s) }) }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it }, placeholder = { Text("Ask about staying safe") }, modifier = Modifier.weight(1f), maxLines = 3, shape = RoundedCornerShape(24.dp))
                HSpace(8.dp)
                FilledIconButton(onClick = { vm.ask(draft); draft = "" }, enabled = draft.isNotBlank()) { Icon(Icons.AutoMirrored.Filled.Send, "Ask") }
            }
            Text("Runs on your phone. Answers come from the safety guides in this app; it can't contact Security for you.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        }
    }
}
