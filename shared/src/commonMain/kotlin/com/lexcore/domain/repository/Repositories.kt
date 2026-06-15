package com.lexcore.domain.repository

import com.lexcore.domain.model.*
import kotlinx.coroutines.flow.Flow

// ─── Auth Repository ──────────────────────────────────────────────────────────

interface AuthRepository {
    suspend fun login(email: String, password: String, mfaCode: String? = null): Result<AuthTokens>
    suspend fun refreshToken(refreshToken: String): Result<AuthTokens>
    suspend fun logout()
    suspend fun changePassword(current: String, new: String): Result<Unit>
    suspend fun forgotPassword(email: String): Result<Unit>
    suspend fun setupMfa(): Result<MfaSetup>
    suspend fun enableMfa(totpCode: String): Result<Unit>
    fun observeCurrentUser(): Flow<User?>
    suspend fun getCurrentUser(): User?
    suspend fun isAuthenticated(): Boolean
}

data class MfaSetup(val secret: String, val qrCodeUri: String, val backupCodes: List<String>)

// ─── Case Repository ──────────────────────────────────────────────────────────

interface CaseRepository {
    fun observeCases(firmId: String): Flow<List<Case>>
    suspend fun getCases(cursor: String? = null, limit: Int = 20): Result<CursorPage<Case>>
    suspend fun getCaseById(id: String): Result<Case>
    suspend fun createCase(request: CreateCaseRequest): Result<Case>
    suspend fun updateCase(id: String, request: UpdateCaseRequest): Result<Case>
    suspend fun transitionStage(id: String, toStage: CaseStage, reason: String? = null): Result<Case>
    suspend fun assignLawyer(caseId: String, lawyerId: String, role: AssignmentRole): Result<Case>
    suspend fun setLegalHold(id: String, hold: Boolean, reason: String): Result<Case>
    suspend fun syncCases(): Result<Unit>

    // Tasks
    fun observeTasks(caseId: String): Flow<List<CaseTask>>
    suspend fun createTask(caseId: String, request: CreateTaskRequest): Result<CaseTask>
    suspend fun updateTask(caseId: String, taskId: String, request: UpdateTaskRequest): Result<CaseTask>

    // Notes
    suspend fun getNotes(caseId: String): Result<List<CaseNote>>
    suspend fun createNote(caseId: String, content: String, isInternal: Boolean): Result<CaseNote>

    // Deadlines
    fun observeDeadlines(caseId: String): Flow<List<CaseDeadline>>
    suspend fun createDeadline(caseId: String, request: CreateDeadlineRequest): Result<CaseDeadline>
}

data class CreateCaseRequest(
    val clientId: String,
    val title: String,
    val description: String? = null,
    val practiceArea: PracticeArea,
    val priority: CasePriority = CasePriority.MEDIUM,
    val jurisdiction: String? = null,
    val opposingParty: String? = null,
    val courtCaseNumber: String? = null
)

data class UpdateCaseRequest(
    val title: String? = null,
    val description: String? = null,
    val priority: CasePriority? = null,
    val jurisdiction: String? = null,
    val opposingParty: String? = null,
    val courtCaseNumber: String? = null
)

data class CreateTaskRequest(
    val title: String,
    val description: String? = null,
    val assignedTo: String? = null,
    val priority: CasePriority = CasePriority.MEDIUM,
    val dueAt: String? = null,
    val labels: List<String> = emptyList()
)

data class UpdateTaskRequest(
    val title: String? = null,
    val status: TaskStatus? = null,
    val priority: CasePriority? = null,
    val assignedTo: String? = null,
    val dueAt: String? = null
)

data class CreateDeadlineRequest(
    val title: String,
    val description: String? = null,
    val dueAt: String,
    val deadlineType: DeadlineType
)

// ─── Client Repository ────────────────────────────────────────────────────────

interface ClientRepository {
    fun observeClients(): Flow<List<Client>>
    suspend fun getClients(cursor: String? = null, limit: Int = 20): Result<CursorPage<Client>>
    suspend fun getClientById(id: String): Result<Client>
    suspend fun createClient(request: CreateClientRequest): Result<Client>
    suspend fun updateClient(id: String, request: UpdateClientRequest): Result<Client>
    suspend fun syncClients(): Result<Unit>
}

data class CreateClientRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String? = null,
    val address: String? = null,
    val preferredLanguage: String = "en",
    val gdprConsent: Boolean = false
)

data class UpdateClientRequest(
    val firstName: String? = null,
    val lastName: String? = null,
    val phone: String? = null,
    val address: String? = null
)

// ─── Appointment Repository ───────────────────────────────────────────────────

interface AppointmentRepository {
    fun observeAppointments(): Flow<List<Appointment>>
    suspend fun getAppointments(cursor: String? = null): Result<CursorPage<Appointment>>
    suspend fun getAppointmentById(id: String): Result<Appointment>
    suspend fun bookAppointment(request: BookAppointmentRequest): Result<Appointment>
    suspend fun cancelAppointment(id: String, reason: String): Result<Appointment>
    suspend fun getLawyerAvailability(lawyerId: String, date: String): Result<List<TimeSlot>>
    suspend fun syncAppointments(): Result<Unit>
}

data class BookAppointmentRequest(
    val lawyerId: String,
    val caseId: String? = null,
    val title: String,
    val description: String? = null,
    val startsAt: String,
    val durationMinutes: Int = 60,
    val location: String? = "video",
    val opposingParty: String? = null,
    val practiceArea: String? = null
)

// ─── Chat Repository ──────────────────────────────────────────────────────────

interface ChatRepository {
    fun observeMessages(channelId: String): Flow<List<Message>>
    suspend fun getMessages(channelId: String, cursor: String? = null): Result<CursorPage<Message>>
    suspend fun sendMessage(channelId: String, content: String, replyToId: String? = null): Result<Message>
    suspend fun retractMessage(messageId: String): Result<Unit>
    suspend fun getChannelsForCase(caseId: String): Result<List<ChatChannel>>
    fun connectWebSocket(firmId: String)
    fun disconnectWebSocket()
}

// ─── Document Repository ──────────────────────────────────────────────────────

interface DocumentRepository {
    fun observeDocuments(caseId: String): Flow<List<Document>>
    suspend fun getDocuments(caseId: String): Result<List<Document>>
    suspend fun getPresignedDownloadUrl(documentId: String): Result<PresignedUrl>
    suspend fun deleteDocument(id: String): Result<Unit>
}
