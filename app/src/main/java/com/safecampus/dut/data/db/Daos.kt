package com.safecampus.dut.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.PanicStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE email = :email COLLATE NOCASE LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun findById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): Flow<UserEntity?>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Query("SELECT * FROM users WHERE role = 'SECURITY'")
    suspend fun officers(): List<UserEntity>
}

@Dao
interface AlertDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alert: AlertEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(alert: AlertEntity): Long

    @Query("SELECT * FROM alerts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AlertEntity>>

    @Query("SELECT * FROM alerts WHERE id = :id")
    fun observe(id: String): Flow<AlertEntity?>

    @Query("SELECT id FROM alerts")
    suspend fun allIds(): List<String>

    @Query("UPDATE alerts SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE alerts SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE alerts SET expiresAt = :at WHERE id = :id")
    suspend fun expire(id: String, at: Long)

    @Query("SELECT COUNT(*) FROM alerts")
    suspend fun count(): Int
}

@Dao
interface IncidentDao {
    @Insert
    suspend fun insert(incident: IncidentEntity): Long

    @Insert
    suspend fun insertUpdate(update: IncidentUpdateEntity): Long

    @Query("UPDATE incidents SET status = :status, updatedAt = :at, assignedOfficerId = COALESCE(:officerId, assignedOfficerId) WHERE id = :id")
    suspend fun setStatus(id: Long, status: IncidentStatus, at: Long, officerId: Long?)

    @Transaction
    suspend fun changeStatus(id: Long, status: IncidentStatus, note: String, authorId: Long, at: Long, officerId: Long?) {
        setStatus(id, status, at, officerId)
        insertUpdate(IncidentUpdateEntity(incidentId = id, authorId = authorId, status = status, note = note, createdAt = at))
    }

    @Transaction
    suspend fun create(incident: IncidentEntity): Long {
        val id = insert(incident)
        insertUpdate(
            IncidentUpdateEntity(
                incidentId = id,
                authorId = incident.reporterId,
                status = IncidentStatus.SUBMITTED,
                note = if (incident.fromPanic) "Panic button pressed" else "Report submitted",
                createdAt = incident.createdAt,
            ),
        )
        return id
    }

    @Query("SELECT * FROM incidents WHERE reporterId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: Long): Flow<List<IncidentEntity>>

    @Query(
        """SELECT i.*, u.fullName AS reporterName, u.phone AS reporterPhone
           FROM incidents i JOIN users u ON u.id = i.reporterId
           ORDER BY CASE WHEN i.status IN ('SUBMITTED','ACKNOWLEDGED','INVESTIGATING') THEN 0 ELSE 1 END, i.createdAt DESC""",
    )
    fun observeAllWithReporter(): Flow<List<IncidentWithReporter>>

    @Query(
        """SELECT i.*, u.fullName AS reporterName, u.phone AS reporterPhone
           FROM incidents i JOIN users u ON u.id = i.reporterId WHERE i.id = :id""",
    )
    fun observeWithReporter(id: Long): Flow<IncidentWithReporter?>

    @Query("SELECT * FROM incidents")
    fun observeAll(): Flow<List<IncidentEntity>>

    @Query(
        """SELECT iu.*, u.fullName AS authorName, u.role AS authorRole
           FROM incident_updates iu LEFT JOIN users u ON u.id = iu.authorId
           WHERE iu.incidentId = :incidentId ORDER BY iu.createdAt ASC, iu.id ASC""",
    )
    fun observeUpdates(incidentId: Long): Flow<List<IncidentUpdateWithAuthor>>
}

@Dao
interface MessageDao {
    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query(
        """SELECT m.*, u.fullName AS senderName, u.role AS senderRole
           FROM messages m JOIN users u ON u.id = m.senderId
           WHERE m.threadUserId = :threadUserId ORDER BY m.createdAt ASC, m.id ASC""",
    )
    fun observeThread(threadUserId: Long): Flow<List<MessageWithSender>>

    /** Marks as read the messages in a thread that were sent by someone other than [readerId]. */
    @Query("UPDATE messages SET isRead = 1 WHERE threadUserId = :threadUserId AND senderId != :readerId")
    suspend fun markThreadRead(threadUserId: Long, readerId: Long)

    @Query(
        """SELECT u.id AS userId, u.fullName AS name, u.campus AS campus, m.body AS lastBody, m.createdAt AS lastAt,
             (SELECT COUNT(*) FROM messages x WHERE x.threadUserId = u.id AND x.senderId = u.id AND x.isRead = 0) AS unread
           FROM users u
           JOIN messages m ON m.id = (SELECT id FROM messages WHERE threadUserId = u.id ORDER BY createdAt DESC, id DESC LIMIT 1)
           ORDER BY lastAt DESC""",
    )
    fun observeConversations(): Flow<List<ConversationSummary>>

    /** Unread messages for a student: messages in their thread sent by someone else. */
    @Query("SELECT COUNT(*) FROM messages WHERE threadUserId = :userId AND senderId != :userId AND isRead = 0")
    fun observeUnreadForUser(userId: Long): Flow<Int>

    /** Unread messages for officers: messages sent by thread owners. */
    @Query("SELECT COUNT(*) FROM messages WHERE senderId = threadUserId AND isRead = 0")
    fun observeUnreadForOfficers(): Flow<Int>
}

@Dao
interface PanicDao {
    @Insert
    suspend fun insert(event: PanicEventEntity): Long

    @Query("UPDATE panic_events SET status = :status, updatedAt = :at, acknowledgedBy = COALESCE(:officerId, acknowledgedBy) WHERE id = :id")
    suspend fun setStatus(id: Long, status: PanicStatus, at: Long, officerId: Long?)

    @Query("SELECT * FROM panic_events WHERE id = :id")
    fun observe(id: Long): Flow<PanicEventEntity?>

    @Query("SELECT * FROM panic_events WHERE id = :id")
    suspend fun find(id: Long): PanicEventEntity?

    @Query(
        """SELECT p.*, u.fullName AS userName, u.phone AS userPhone FROM panic_events p JOIN users u ON u.id = p.userId
           ORDER BY CASE WHEN p.status IN ('ACTIVE','ACKNOWLEDGED') THEN 0 ELSE 1 END, p.createdAt DESC""",
    )
    fun observeAllWithUser(): Flow<List<PanicWithUser>>

    @Query("SELECT * FROM panic_events WHERE userId = :userId AND status IN ('ACTIVE','ACKNOWLEDGED') ORDER BY createdAt DESC LIMIT 1")
    fun observeActiveForUser(userId: Long): Flow<PanicEventEntity?>

    @Query("SELECT * FROM panic_events")
    fun observeAll(): Flow<List<PanicEventEntity>>
}

@Dao
interface ContactDao {
    @Insert
    suspend fun insert(contact: EmergencyContactEntity): Long

    @Update
    suspend fun update(contact: EmergencyContactEntity)

    @Delete
    suspend fun delete(contact: EmergencyContactEntity)

    @Query("SELECT * FROM emergency_contacts WHERE userId = :userId ORDER BY name")
    fun observeForUser(userId: Long): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM emergency_contacts WHERE userId = :userId AND notifyOnPanic = 1")
    suspend fun panicContacts(userId: Long): List<EmergencyContactEntity>
}
