package com.safecampus.dut.data.repo

import com.safecampus.dut.data.db.MessageDao
import com.safecampus.dut.data.db.MessageEntity
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.notify.Notifier

class ChatRepository(
    private val dao: MessageDao,
    private val notifier: Notifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun thread(threadUserId: Long) = dao.observeThread(threadUserId)
    fun conversations() = dao.observeConversations()
    fun unreadFor(user: UserEntity) =
        if (user.role == Role.SECURITY) dao.observeUnreadForOfficers() else dao.observeUnreadForUser(user.id)

    suspend fun markRead(threadUserId: Long, reader: UserEntity) = dao.markThreadRead(threadUserId, reader.id)

    suspend fun send(sender: UserEntity, threadUserId: Long, body: String) {
        val text = body.trim()
        if (text.isEmpty()) return
        dao.insert(MessageEntity(threadUserId = threadUserId, senderId = sender.id, body = text.take(2000), createdAt = clock()))
        if (sender.role == Role.SECURITY) notifier.securityReplied(threadUserId, text) else notifier.newMessageForOfficers(sender.fullName, text, threadUserId)
    }

    companion object {
        val quickMessages = listOf(
            "I feel unsafe and need help",
            "Please send an escort",
            "There's a suspicious person near me",
            "I need a security officer to call me",
        )
    }
}
