package com.safecampus.dut.panic

import com.safecampus.dut.data.db.UserDao
import com.safecampus.dut.data.db.UserEntity
import com.safecampus.dut.data.repo.SettingsStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Who is signed in. The user id is kept in DataStore, so the session survives app restarts. */
class SessionManager(private val users: UserDao, private val settings: SettingsStore) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val user: Flow<UserEntity?> = settings.userId.flatMapLatest { id -> if (id == null) flowOf(null) else users.observe(id) }

    suspend fun current(): UserEntity? = settings.userId.first()?.let { users.findById(it) }
    suspend fun signIn(user: UserEntity) = settings.setUser(user.id)
    suspend fun signOut() = settings.setUser(null)
}
