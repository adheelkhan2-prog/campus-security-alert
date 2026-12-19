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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.repo.ChatRepository
import com.safecampus.dut.ui.LocalContainer
import com.safecampus.dut.ui.LocalUser
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.components.AppCard
import com.safecampus.dut.ui.components.EmptyState
import com.safecampus.dut.ui.components.HSpace
import com.safecampus.dut.ui.components.IconBadge
import com.safecampus.dut.ui.components.ScreenScaffold
import com.safecampus.dut.ui.dial
import com.safecampus.dut.ui.theme.Info
import com.safecampus.dut.util.TimeFormat
import kotlinx.coroutines.launch

/** Officers: every conversation, most recent first. */
@Composable
fun ChatListScreen(nav: NavHostController) {
    val c = LocalContainer.current
    val conversations by c.chat.conversations().collectAsStateWithLifecycle(emptyList())
    ScreenScaffold("Messages") { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (conversations.isEmpty()) item { EmptyState(Icons.Filled.Forum, "No messages", "Messages from students and staff appear here.") }
            items(conversations, key = { it.userId }) { conv ->
                AppCard(onClick = { nav.navigate(Routes.chatThread(conv.userId)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Filled.Forum, Info)
                        HSpace(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(conv.name, style = MaterialTheme.typography.titleSmall)
                            Text(conv.lastBody, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(conv.campus + " · " + TimeFormat.relative(conv.lastAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (conv.unread > 0) Badge { Text("${conv.unread}") }
                    }
                }
            }
        }
    }
}

/** A conversation with Campus Security. Students see their own thread; officers can open anyone's. */
@Composable
fun ChatThreadScreen(nav: NavHostController, threadUserId: Long, showBack: Boolean) {
    val c = LocalContainer.current
    val me = LocalUser.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages by c.chat.thread(threadUserId).collectAsStateWithLifecycle(emptyList())
    val other by produceState<String?>(null, threadUserId) { value = c.db.users().findById(threadUserId)?.fullName }
    var draft by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val officer = me.role == Role.SECURITY

    LaunchedEffect(messages.size) {
        c.chat.markRead(threadUserId, me)
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.lastIndex + if (officer) 0 else 1) // students have a header item
    }

    fun send(text: String, clearDraft: Boolean = true) = scope.launch { c.chat.send(me, threadUserId, text); if (clearDraft) draft = "" }

    ScreenScaffold(
        title = if (officer) other ?: "Conversation" else "Campus Security",
        onBack = if (showBack) ({ nav.popBackStack() }) else null,
        actions = {
            IconButton(onClick = {
                if (officer) scope.launch { c.db.users().findById(threadUserId)?.let { dial(context, it.phone) } }
                else dial(context, EmergencyNumbers.securityFor(me.campus).number)
            }) { Icon(Icons.Filled.Call, "Call") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!officer) item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SupportAgent, null)
                            HSpace(10.dp)
                            Text("Message the Protection Services control room. For emergencies, press SOS or call — don't wait for a reply.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                items(messages, key = { it.message.id }) { m ->
                    val mine = m.message.senderId == me.id
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp),
                            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.widthIn(max = 300.dp),
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                if (!mine) Text(if (m.senderRole == Role.SECURITY) m.senderName + " · Security" else m.senderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(m.message.body, color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                Text(TimeFormat.dateTime(m.message.createdAt), style = MaterialTheme.typography.labelSmall, color = (if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
            val quick = if (officer) listOf("We're on our way", "Please stay where you are", "Can you share your exact location?", "Call us on 031 373 2181") else ChatRepository.quickMessages
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quick) { q -> AssistChip(onClick = { send(q, clearDraft = false) }, label = { Text(q) }) }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it }, placeholder = { Text("Type a message") }, modifier = Modifier.weight(1f), maxLines = 4, shape = RoundedCornerShape(24.dp))
                HSpace(8.dp)
                FilledIconButton(onClick = { send(draft) }, enabled = draft.isNotBlank()) { Icon(Icons.AutoMirrored.Filled.Send, "Send") }
            }
        }
    }
}
