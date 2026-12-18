package com.safecampus.dut.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.AlertSource
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.PanicStatus
import com.safecampus.dut.data.model.Role
import com.safecampus.dut.data.model.Severity

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val studentNumber: String,
    val phone: String,
    val role: Role,
    val campus: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long,
)

@Entity(
    tableName = "alerts",
    indices = [Index("createdAt"), Index("createdByUserId")],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["createdByUserId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class AlertEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val category: AlertCategory,
    val severity: Severity,
    /** Campus name, or null when the alert is for every campus. */
    val campus: String?,
    val latitude: Double?,
    val longitude: Double?,
    val radiusMeters: Int,
    val createdAt: Long,
    val expiresAt: Long?,
    val source: AlertSource,
    val createdByUserId: Long?,
    val isRead: Boolean = false,
)

@Entity(
    tableName = "incidents",
    indices = [Index("reporterId"), Index("status"), Index("createdAt"), Index("assignedOfficerId")],
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["reporterId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["assignedOfficerId"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class IncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reporterId: Long,
    val anonymous: Boolean,
    val category: IncidentCategory,
    val severity: Severity,
    val title: String,
    val description: String,
    val campus: String,
    val locationDetail: String,
    val latitude: Double?,
    val longitude: Double?,
    val photoPath: String?,
    val status: IncidentStatus,
    /** What the on-device classifier suggested, and how sure it was (0..1). */
    val aiCategory: IncidentCategory?,
    val aiConfidence: Float?,
    val fromPanic: Boolean = false,
    val assignedOfficerId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "incident_updates",
    indices = [Index("incidentId"), Index("authorId")],
    foreignKeys = [
        ForeignKey(entity = IncidentEntity::class, parentColumns = ["id"], childColumns = ["incidentId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["authorId"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class IncidentUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val incidentId: Long,
    val authorId: Long?,
    val status: IncidentStatus,
    val note: String,
    val createdAt: Long,
)

/**
 * One message in a user's conversation with campus security. Every student or staff member has one thread
 * ([threadUserId] = their id); officers read and answer all threads.
 */
@Entity(
    tableName = "messages",
    indices = [Index("threadUserId"), Index("senderId")],
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["threadUserId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["senderId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadUserId: Long,
    val senderId: Long,
    val body: String,
    val createdAt: Long,
    val isRead: Boolean = false,
)

@Entity(
    tableName = "panic_events",
    indices = [Index("userId"), Index("status"), Index("incidentId")],
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = IncidentEntity::class, parentColumns = ["id"], childColumns = ["incidentId"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class PanicEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
    val campus: String?,
    val status: PanicStatus,
    val contactsNotified: Int,
    val incidentId: Long?,
    val acknowledgedBy: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "emergency_contacts",
    indices = [Index("userId")],
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val phone: String,
    val relationship: String,
    val notifyOnPanic: Boolean = true,
)

/** An incident with the reporter's name and phone, for officers. */
data class IncidentWithReporter(
    @Embedded val incident: IncidentEntity,
    val reporterName: String,
    val reporterPhone: String,
)

data class IncidentUpdateWithAuthor(
    @Embedded val update: IncidentUpdateEntity,
    val authorName: String?,
    val authorRole: Role?,
)

data class PanicWithUser(
    @Embedded val event: PanicEventEntity,
    val userName: String,
    val userPhone: String,
)

data class MessageWithSender(
    @Embedded val message: MessageEntity,
    val senderName: String,
    val senderRole: Role,
)

data class ConversationSummary(
    val userId: Long,
    val name: String,
    val campus: String,
    val lastBody: String,
    val lastAt: Long,
    val unread: Int,
)
