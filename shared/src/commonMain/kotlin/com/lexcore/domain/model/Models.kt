package com.lexcore.domain.model

import kotlinx.datetime.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ─── Enumerations (mirror com.lexcore.shared.domain.*) ───────────────────────

@Serializable
enum class UserRole {
    @SerialName("FIRM_ADMIN")      FIRM_ADMIN,
    @SerialName("SENIOR_LAWYER")   SENIOR_LAWYER,
    @SerialName("ASSOCIATE_LAWYER") ASSOCIATE_LAWYER,
    @SerialName("PARALEGAL")       PARALEGAL,
    @SerialName("RECEPTIONIST")    RECEPTIONIST,
    @SerialName("CLIENT")          CLIENT
}

@Serializable
enum class PracticeArea {
    @SerialName("CORPORATE")             CORPORATE,
    @SerialName("LITIGATION")            LITIGATION,
    @SerialName("FAMILY")                FAMILY,
    @SerialName("CRIMINAL")              CRIMINAL,
    @SerialName("REAL_ESTATE")           REAL_ESTATE,
    @SerialName("INTELLECTUAL_PROPERTY") INTELLECTUAL_PROPERTY,
    @SerialName("EMPLOYMENT")            EMPLOYMENT,
    @SerialName("IMMIGRATION")           IMMIGRATION,
    @SerialName("TAX")                   TAX,
    @SerialName("BANKRUPTCY")            BANKRUPTCY,
    @SerialName("PERSONAL_INJURY")       PERSONAL_INJURY,
    @SerialName("ESTATE_PLANNING")       ESTATE_PLANNING,
    @SerialName("ENVIRONMENTAL")         ENVIRONMENTAL,
    @SerialName("HEALTHCARE")            HEALTHCARE,
    @SerialName("OTHER")                 OTHER
}

@Serializable
enum class CaseStage {
    @SerialName("INTAKE")     INTAKE,
    @SerialName("ACTIVE")     ACTIVE,
    @SerialName("DISCOVERY")  DISCOVERY,
    @SerialName("HEARING")    HEARING,
    @SerialName("JUDGMENT")   JUDGMENT,
    @SerialName("CLOSED")     CLOSED;

    fun allowedTransitions(): Set<CaseStage> = when (this) {
        INTAKE    -> setOf(ACTIVE, CLOSED)
        ACTIVE    -> setOf(DISCOVERY, CLOSED)
        DISCOVERY -> setOf(HEARING, ACTIVE, CLOSED)
        HEARING   -> setOf(JUDGMENT, ACTIVE, CLOSED)
        JUDGMENT  -> setOf(CLOSED)
        CLOSED    -> setOf(ACTIVE)
    }
    fun canTransitionTo(next: CaseStage): Boolean = next in allowedTransitions()
}

@Serializable
enum class CasePriority {
    @SerialName("LOW")    LOW,
    @SerialName("MEDIUM") MEDIUM,
    @SerialName("HIGH")   HIGH,
    @SerialName("URGENT") URGENT
}

@Serializable
enum class TaskStatus {
    @SerialName("TODO")        TODO,
    @SerialName("IN_PROGRESS") IN_PROGRESS,
    @SerialName("BLOCKED")     BLOCKED,
    @SerialName("DONE")        DONE
}

@Serializable
enum class AssignmentRole {
    @SerialName("LEAD_ATTORNEY")     LEAD_ATTORNEY,
    @SerialName("CO_COUNSEL")        CO_COUNSEL,
    @SerialName("PARALEGAL_ASSIGNED") PARALEGAL_ASSIGNED,
    @SerialName("ASSOCIATE")         ASSOCIATE
}

@Serializable
enum class MessageChannel {
    @SerialName("CLIENT_FACING") CLIENT_FACING,
    @SerialName("INTERNAL")      INTERNAL
}

@Serializable
enum class AppointmentStatus {
    @SerialName("PENDING")    PENDING,
    @SerialName("CONFIRMED")  CONFIRMED,
    @SerialName("COMPLETED")  COMPLETED,
    @SerialName("CANCELLED")  CANCELLED,
    @SerialName("NO_SHOW")    NO_SHOW
}

@Serializable
enum class DeadlineType {
    @SerialName("STATUTE_OF_LIMITATIONS") STATUTE_OF_LIMITATIONS,
    @SerialName("FILING_DEADLINE")        FILING_DEADLINE,
    @SerialName("DISCOVERY_CUTOFF")       DISCOVERY_CUTOFF,
    @SerialName("HEARING_DATE")           HEARING_DATE,
    @SerialName("TRIAL_DATE")             TRIAL_DATE,
    @SerialName("RESPONSE_DUE")           RESPONSE_DUE,
    @SerialName("APPEAL_DEADLINE")        APPEAL_DEADLINE,
    @SerialName("CUSTOM")                 CUSTOM
}

// ─── Auth ─────────────────────────────────────────────────────────────────────

@Serializable
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val user: User,
    val mfaRequired: Boolean = false
)

@Serializable
data class User(
    val id: String,
    val firmId: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val role: UserRole,
    val practiceAreas: List<String>,
    val mfaEnabled: Boolean,
    val isActive: Boolean,
    val lastLoginAt: Instant? = null,
    val createdAt: Instant
)

@Serializable
data class Firm(
    val id: String,
    val name: String,
    val subscriptionTier: String,
    val dataRegion: String,
    val isActive: Boolean,
    val createdAt: Instant
)

// ─── Cases ────────────────────────────────────────────────────────────────────

@Serializable
data class Case(
    val id: String,
    val firmId: String,
    val clientId: String,
    val caseNumber: String,
    val title: String,
    val description: String? = null,
    val practiceArea: PracticeArea,
    val stage: CaseStage,
    val priority: CasePriority,
    val legalHold: Boolean,
    val jurisdiction: String? = null,
    val opposingParty: String? = null,
    val courtCaseNumber: String? = null,
    val estimatedValue: Long? = null,
    val closedAt: Instant? = null,
    val assignments: List<CaseAssignment> = emptyList(),
    val createdAt: Instant,
    val updatedAt: Instant
)

@Serializable
data class CaseAssignment(
    val id: String,
    val userId: String,
    val role: AssignmentRole,
    val assignedAt: Instant,
    val conflictCheckPassed: Boolean
)

@Serializable
data class CaseTask(
    val id: String,
    val caseId: String,
    val title: String,
    val description: String? = null,
    val assignedTo: String? = null,
    val status: TaskStatus,
    val priority: CasePriority,
    val dueAt: Instant? = null,
    val completedAt: Instant? = null,
    val labels: List<String> = emptyList(),
    val createdAt: Instant,
    val updatedAt: Instant
)

@Serializable
data class CaseNote(
    val id: String,
    val caseId: String,
    val authorId: String,
    val content: String,
    val isInternal: Boolean,
    val pinnedAt: Instant? = null,
    val createdAt: Instant
)

@Serializable
data class CaseDeadline(
    val id: String,
    val caseId: String,
    val title: String,
    val description: String? = null,
    val dueAt: Instant,
    val deadlineType: DeadlineType,
    val completedAt: Instant? = null,
    val parentDeadlineId: String? = null,
    val createdAt: Instant
)

// ─── Clients & Appointments ───────────────────────────────────────────────────

@Serializable
data class Client(
    val id: String,
    val firmId: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val email: String,
    val phone: String? = null,
    val address: String? = null,
    val idVerified: Boolean,
    val portalAccessEnabled: Boolean,
    val preferredLanguage: String,
    val gdprConsentAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

@Serializable
data class Appointment(
    val id: String,
    val firmId: String,
    val lawyerId: String,
    val clientId: String,
    val caseId: String? = null,
    val title: String,
    val description: String? = null,
    val startsAt: Instant,
    val durationMinutes: Int,
    val status: AppointmentStatus,
    val videoRoomId: String? = null,
    val conflictCheckPassed: Boolean,
    val consultationFeeAmount: Long? = null,
    val location: String? = null,
    val cancelledAt: Instant? = null,
    val cancelledReason: String? = null,
    val createdAt: Instant
)

@Serializable
data class TimeSlot(
    val startsAt: Instant,
    val endsAt: Instant,
    val available: Boolean
)

// ─── Chat ─────────────────────────────────────────────────────────────────────

@Serializable
data class ChatChannel(
    val id: String,
    val firmId: String,
    val caseId: String,
    val channel: MessageChannel,
    val name: String,
    val isActive: Boolean
)

@Serializable
data class Message(
    val id: String,
    val caseId: String,
    val channelId: String,
    val senderId: String,
    val channel: MessageChannel,
    val content: String? = null,        // null when retracted
    val mimeType: String = "text/plain",
    val replyToId: String? = null,
    val isRetracted: Boolean = false,
    val createdAt: Instant
)

// ─── Documents ────────────────────────────────────────────────────────────────

@Serializable
data class Document(
    val id: String,
    val caseId: String,
    val firmId: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val version: Int,
    val legalHold: Boolean,
    val uploadedBy: String,
    val deletedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

@Serializable
data class PresignedUrl(
    val url: String,
    val expiresAt: Instant
)

// ─── Pagination ───────────────────────────────────────────────────────────────

@Serializable
data class CursorPage<T>(
    val data: List<T>,
    val nextCursor: String? = null,
    val hasMore: Boolean
)

// ─── API error ────────────────────────────────────────────────────────────────

@Serializable
data class ApiError(
    val type: String,
    val title: String,
    val status: Int,
    val detail: String? = null,
    val instance: String? = null
)
