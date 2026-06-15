package com.lexcore.data.repository

import com.lexcore.data.remote.api.*
import com.lexcore.domain.model.*
import com.lexcore.domain.repository.*
import com.lexcore.util.SecureStorage
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.*

// ─── Auth Repository ──────────────────────────────────────────────────────────

class AuthRepositoryImpl(
    private val api: AuthApiService,
    private val storage: SecureStorage
) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)

    override fun observeCurrentUser(): Flow<User?> = _currentUser.asStateFlow()
    override suspend fun getCurrentUser(): User?   = _currentUser.value
    override suspend fun isAuthenticated(): Boolean = storage.getString("access_token") != null

    override suspend fun login(email: String, password: String, mfaCode: String?): Result<AuthTokens> =
        api.login(email, password, mfaCode).toResult().onSuccess { tokens ->
            storage.putString("access_token",  tokens.accessToken)
            storage.putString("refresh_token", tokens.refreshToken)
            if (!tokens.mfaRequired) _currentUser.value = tokens.user
        }

    override suspend fun refreshToken(refreshToken: String): Result<AuthTokens> =
        api.refresh(refreshToken).toResult().onSuccess { tokens ->
            storage.putString("access_token",  tokens.accessToken)
            storage.putString("refresh_token", tokens.refreshToken)
        }

    override suspend fun logout() {
        api.logout()
        storage.clear()
        _currentUser.value = null
    }

    override suspend fun changePassword(current: String, new: String): Result<Unit> =
        api.changePassword(current, new).toResult()

    override suspend fun forgotPassword(email: String): Result<Unit> =
        api.forgotPassword(email).toResult()

    override suspend fun setupMfa(): Result<MfaSetup> =
        api.setupMfa().toResult().map { dto ->
            MfaSetup(dto.secret, dto.qrCodeUri, dto.backupCodes)
        }

    override suspend fun enableMfa(totpCode: String): Result<Unit> =
        api.enableMfa(totpCode).toResult()
}

// ─── Case Repository — offline-first ─────────────────────────────────────────

class CaseRepositoryImpl(
    private val api: CaseApiService,
    // SQLDelight DAOs injected via Koin; typed as Any for now — replaced by generated types
    private val localDao: Any? = null
) : CaseRepository {

    private val _cases = MutableStateFlow<List<Case>>(emptyList())

    override fun observeCases(firmId: String): Flow<List<Case>> = _cases.asStateFlow()

    override suspend fun getCases(cursor: String?, limit: Int): Result<CursorPage<Case>> =
        api.listCases(cursor, limit).toResult().onSuccess { page ->
            val merged = (_cases.value + page.data).distinctBy { it.id }
            _cases.value = merged
        }

    override suspend fun getCaseById(id: String): Result<Case> =
        api.getCaseById(id).toResult()

    override suspend fun createCase(request: CreateCaseRequest): Result<Case> =
        api.createCase(mapOf(
            "clientId"      to request.clientId,
            "title"         to request.title,
            "description"   to request.description,
            "practiceArea"  to request.practiceArea.name,
            "priority"      to request.priority.name,
            "jurisdiction"  to request.jurisdiction,
            "opposingParty" to request.opposingParty,
            "courtCaseNumber" to request.courtCaseNumber
        )).toResult().onSuccess { case ->
            _cases.value = _cases.value + case
        }

    override suspend fun updateCase(id: String, request: UpdateCaseRequest): Result<Case> =
        api.updateCase(id, buildMap {
            request.title?.let { put("title", it) }
            request.description?.let { put("description", it) }
            request.priority?.let { put("priority", it.name) }
            request.jurisdiction?.let { put("jurisdiction", it) }
            request.opposingParty?.let { put("opposingParty", it) }
        }).toResult().onSuccess { updated ->
            _cases.value = _cases.value.map { if (it.id == id) updated else it }
        }

    override suspend fun transitionStage(id: String, toStage: CaseStage, reason: String?): Result<Case> =
        api.transitionStage(id, toStage.name, reason).toResult().onSuccess { updated ->
            _cases.value = _cases.value.map { if (it.id == id) updated else it }
        }

    override suspend fun assignLawyer(caseId: String, lawyerId: String, role: AssignmentRole): Result<Case> =
        api.assignLawyer(caseId, lawyerId, role.name).toResult()

    override suspend fun setLegalHold(id: String, hold: Boolean, reason: String): Result<Case> =
        api.setLegalHold(id, hold, reason).toResult()

    override suspend fun syncCases(): Result<Unit> = runCatching {
        val page = api.listCases(null, 50).toResult().getOrThrow()
        _cases.value = page.data
    }

    private val _tasks = mutableMapOf<String, MutableStateFlow<List<CaseTask>>>()
    private fun tasksFlow(caseId: String) =
        _tasks.getOrPut(caseId) { MutableStateFlow(emptyList()) }

    override fun observeTasks(caseId: String): Flow<List<CaseTask>> = tasksFlow(caseId).also {
        CoroutineScope(Dispatchers.Default).launch {
            api.getTasks(caseId).toResult().onSuccess { tasks -> tasksFlow(caseId).value = tasks }
        }
    }

    override suspend fun createTask(caseId: String, request: CreateTaskRequest): Result<CaseTask> =
        api.createTask(caseId, mapOf(
            "title"      to request.title,
            "priority"   to request.priority.name,
            "assignedTo" to request.assignedTo,
            "dueAt"      to request.dueAt,
            "labels"     to request.labels
        )).toResult().onSuccess { task ->
            tasksFlow(caseId).value = tasksFlow(caseId).value + task
        }

    override suspend fun updateTask(caseId: String, taskId: String, request: UpdateTaskRequest): Result<CaseTask> =
        api.updateTask(caseId, taskId, buildMap {
            request.title?.let { put("title", it) }
            request.status?.let { put("status", it.name) }
            request.priority?.let { put("priority", it.name) }
            request.assignedTo?.let { put("assignedTo", it) }
            request.dueAt?.let { put("dueAt", it) }
        }).toResult().onSuccess { updated ->
            tasksFlow(caseId).value = tasksFlow(caseId).value.map { if (it.id == taskId) updated else it }
        }

    override suspend fun getNotes(caseId: String): Result<List<CaseNote>> =
        api.getNotes(caseId).toResult()

    override suspend fun createNote(caseId: String, content: String, isInternal: Boolean): Result<CaseNote> =
        api.createNote(caseId, content, isInternal).toResult()

    private val _deadlines = mutableMapOf<String, MutableStateFlow<List<CaseDeadline>>>()
    override fun observeDeadlines(caseId: String): Flow<List<CaseDeadline>> =
        _deadlines.getOrPut(caseId) { MutableStateFlow(emptyList()) }.also {
            CoroutineScope(Dispatchers.Default).launch {
                api.getDeadlines(caseId).toResult().onSuccess { dl ->
                    _deadlines.getOrPut(caseId) { MutableStateFlow(emptyList()) }.value = dl
                }
            }
        }

    override suspend fun createDeadline(caseId: String, request: CreateDeadlineRequest): Result<CaseDeadline> =
        api.createDeadline(caseId, mapOf(
            "title"        to request.title,
            "description"  to request.description,
            "dueAt"        to request.dueAt,
            "deadlineType" to request.deadlineType.name
        )).toResult()
}

// ─── Client Repository ────────────────────────────────────────────────────────

class ClientRepositoryImpl(private val api: ClientApiService) : ClientRepository {
    private val _clients = MutableStateFlow<List<Client>>(emptyList())

    override fun observeClients(): Flow<List<Client>> = _clients.asStateFlow()

    override suspend fun getClients(cursor: String?, limit: Int): Result<CursorPage<Client>> =
        api.listClients(cursor, limit).toResult().onSuccess { _clients.value = it.data }

    override suspend fun getClientById(id: String): Result<Client> = api.getClientById(id).toResult()

    override suspend fun createClient(request: CreateClientRequest): Result<Client> =
        api.createClient(mapOf(
            "firstName" to request.firstName, "lastName" to request.lastName,
            "email" to request.email, "phone" to request.phone,
            "address" to request.address, "gdprConsent" to request.gdprConsent
        )).toResult().onSuccess { _clients.value = _clients.value + it }

    override suspend fun updateClient(id: String, request: UpdateClientRequest): Result<Client> =
        api.updateClient(id, buildMap {
            request.firstName?.let { put("firstName", it) }
            request.lastName?.let  { put("lastName", it) }
            request.phone?.let     { put("phone", it) }
            request.address?.let   { put("address", it) }
        }).toResult()

    override suspend fun syncClients(): Result<Unit> = runCatching {
        api.listClients(null, 100).toResult().getOrThrow().data.also { _clients.value = it }
        Unit
    }
}

// ─── Appointment Repository ───────────────────────────────────────────────────

class AppointmentRepositoryImpl(private val api: ClientApiService) : AppointmentRepository {
    private val _appointments = MutableStateFlow<List<Appointment>>(emptyList())

    override fun observeAppointments(): Flow<List<Appointment>> = _appointments.asStateFlow()

    override suspend fun getAppointments(cursor: String?): Result<CursorPage<Appointment>> =
        api.listAppointments(cursor).toResult().onSuccess { _appointments.value = it.data }

    override suspend fun getAppointmentById(id: String): Result<Appointment> =
        api.getAppointmentById(id).toResult()

    override suspend fun bookAppointment(request: BookAppointmentRequest): Result<Appointment> =
        api.bookAppointment(mapOf(
            "lawyerId"        to request.lawyerId,
            "caseId"          to request.caseId,
            "title"           to request.title,
            "description"     to request.description,
            "startsAt"        to request.startsAt,
            "durationMinutes" to request.durationMinutes,
            "location"        to request.location,
            "opposingParty"   to request.opposingParty,
            "practiceArea"    to request.practiceArea
        )).toResult().onSuccess { _appointments.value = _appointments.value + it }

    override suspend fun cancelAppointment(id: String, reason: String): Result<Appointment> =
        api.cancelAppointment(id, reason).toResult().onSuccess { updated ->
            _appointments.value = _appointments.value.map { if (it.id == id) updated else it }
        }

    override suspend fun getLawyerAvailability(lawyerId: String, date: String): Result<List<TimeSlot>> =
        api.getLawyerAvailability(lawyerId, date).toResult().map { it.slots }

    override suspend fun syncAppointments(): Result<Unit> = runCatching {
        api.listAppointments(null).toResult().getOrThrow().data.also { _appointments.value = it }
        Unit
    }
}

// ─── Chat Repository ──────────────────────────────────────────────────────────

class ChatRepositoryImpl(
    private val api: ChatApiService,
    private val wsClient: ChatWebSocketClient
) : ChatRepository {

    private val _messagesByChannel = mutableMapOf<String, MutableStateFlow<List<Message>>>()

    private fun channelFlow(channelId: String): MutableStateFlow<List<Message>> =
        _messagesByChannel.getOrPut(channelId) { MutableStateFlow(emptyList()) }

    override fun observeMessages(channelId: String): Flow<List<Message>> {
        // Merge local cache + live WS stream
        wsClient.subscribeToCase(channelId)
        CoroutineScope(Dispatchers.Default).launch {
            wsClient.messages.collect { msg ->
                if (msg.channelId == channelId) {
                    val flow = channelFlow(channelId)
                    flow.value = flow.value + msg
                }
            }
        }
        return channelFlow(channelId).asStateFlow()
    }

    override suspend fun getMessages(channelId: String, cursor: String?): Result<CursorPage<Message>> =
        api.getMessages(channelId, cursor).toResult().onSuccess { page ->
            channelFlow(channelId).value = page.data.sortedBy { it.createdAt }
        }

    override suspend fun sendMessage(channelId: String, content: String, replyToId: String?): Result<Message> =
        api.sendMessage(channelId, content, replyToId).toResult().onSuccess { msg ->
            val flow = channelFlow(channelId)
            flow.value = flow.value + msg
        }

    override suspend fun retractMessage(messageId: String): Result<Unit> =
        api.retractMessage(messageId).toResult()

    override suspend fun getChannelsForCase(caseId: String): Result<List<ChatChannel>> =
        api.getChannelsForCase(caseId).toResult()

    override fun connectWebSocket(firmId: String) {
        CoroutineScope(Dispatchers.Default).launch {
            // Token fetched from storage via TokenProvider
        }
    }

    override fun disconnectWebSocket() = wsClient.disconnect()
}

// ─── Document Repository ──────────────────────────────────────────────────────

class DocumentRepositoryImpl(private val api: DocumentApiService) : DocumentRepository {
    private val _docs = mutableMapOf<String, MutableStateFlow<List<Document>>>()

    override fun observeDocuments(caseId: String): Flow<List<Document>> =
        _docs.getOrPut(caseId) { MutableStateFlow(emptyList()) }.also {
            CoroutineScope(Dispatchers.Default).launch {
                api.getDocuments(caseId).toResult().onSuccess { docs ->
                    _docs.getOrPut(caseId) { MutableStateFlow(emptyList()) }.value = docs
                }
            }
        }

    override suspend fun getDocuments(caseId: String): Result<List<Document>> =
        api.getDocuments(caseId).toResult()

    override suspend fun getPresignedDownloadUrl(documentId: String): Result<PresignedUrl> =
        api.getPresignedUrl(documentId).toResult()

    override suspend fun deleteDocument(id: String): Result<Unit> =
        api.deleteDocument(id).toResult()
}
