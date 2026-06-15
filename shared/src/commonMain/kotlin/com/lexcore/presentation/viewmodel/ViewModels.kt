package com.lexcore.presentation.viewmodel

import com.lexcore.domain.model.*
import com.lexcore.domain.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// ─── Base ViewModel ───────────────────────────────────────────────────────────

abstract class BaseViewModel {
    protected val viewModelScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    open fun onCleared() = viewModelScope.cancel()
}

// ─── Auth ViewModel ───────────────────────────────────────────────────────────

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val user: User? = null,
    val mfaRequired: Boolean = false,
    val error: String? = null
)

sealed class AuthEvent {
    data class Login(val email: String, val password: String, val mfaCode: String? = null) : AuthEvent()
    data class VerifyMfa(val code: String) : AuthEvent()
    object Logout : AuthEvent()
    object ClearError : AuthEvent()
}

class AuthViewModel(private val repo: AuthRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeCurrentUser().collect { user ->
                _state.update { it.copy(user = user, isAuthenticated = user != null) }
            }
        }
    }

    fun onEvent(event: AuthEvent) = when (event) {
        is AuthEvent.Login     -> login(event.email, event.password, event.mfaCode)
        is AuthEvent.VerifyMfa -> verifyMfa(event.code)
        AuthEvent.Logout       -> logout()
        AuthEvent.ClearError   -> _state.update { it.copy(error = null) }
    }

    private fun login(email: String, password: String, mfaCode: String?) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repo.login(email, password, mfaCode).fold(
                onSuccess = { tokens ->
                    _state.update {
                        it.copy(isLoading = false, mfaRequired = tokens.mfaRequired,
                            isAuthenticated = !tokens.mfaRequired, user = if (!tokens.mfaRequired) tokens.user else null)
                    }
                },
                onFailure = { e -> _state.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    private fun verifyMfa(code: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            // MFA verify re-uses login with code
            repo.login(_state.value.user?.email ?: "", "", code).fold(
                onSuccess = { tokens -> _state.update { it.copy(isLoading = false, isAuthenticated = true, user = tokens.user, mfaRequired = false) } },
                onFailure = { e -> _state.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    private fun logout() { viewModelScope.launch { repo.logout() } }
}

// ─── Case List ViewModel ──────────────────────────────────────────────────────

data class CaseListUiState(
    val cases: List<Case> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val filterStage: CaseStage? = null,
    val filterPriority: CasePriority? = null
) {
    val filteredCases: List<Case> get() = cases
        .filter { c -> filterStage == null || c.stage == filterStage }
        .filter { c -> filterPriority == null || c.priority == filterPriority }
        .filter { c -> searchQuery.isBlank() || c.title.contains(searchQuery, true) || c.caseNumber.contains(searchQuery, true) }
}

sealed class CaseListEvent {
    object Load : CaseListEvent()
    object Refresh : CaseListEvent()
    data class Search(val query: String) : CaseListEvent()
    data class FilterStage(val stage: CaseStage?) : CaseListEvent()
    data class FilterPriority(val priority: CasePriority?) : CaseListEvent()
}

class CaseListViewModel(
    private val firmId: String,
    private val repo: CaseRepository
) : BaseViewModel() {

    private val _state = MutableStateFlow(CaseListUiState())
    val state: StateFlow<CaseListUiState> = _state.asStateFlow()

    init { onEvent(CaseListEvent.Load) }

    fun onEvent(event: CaseListEvent) = when (event) {
        CaseListEvent.Load            -> load()
        CaseListEvent.Refresh         -> refresh()
        is CaseListEvent.Search       -> _state.update { it.copy(searchQuery = event.query) }
        is CaseListEvent.FilterStage  -> _state.update { it.copy(filterStage = event.stage) }
        is CaseListEvent.FilterPriority -> _state.update { it.copy(filterPriority = event.priority) }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repo.observeCases(firmId).collect { cases ->
                _state.update { it.copy(cases = cases, isLoading = false) }
            }
        }
        viewModelScope.launch { repo.syncCases() }
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            repo.syncCases()
            _state.update { it.copy(isRefreshing = false) }
        }
    }
}

// ─── Case Detail ViewModel ────────────────────────────────────────────────────

data class CaseDetailUiState(
    val case: Case? = null,
    val tasks: List<CaseTask> = emptyList(),
    val notes: List<CaseNote> = emptyList(),
    val deadlines: List<CaseDeadline> = emptyList(),
    val isLoading: Boolean = false,
    val isTransitioning: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

sealed class CaseDetailEvent {
    data class Load(val caseId: String) : CaseDetailEvent()
    data class TransitionStage(val to: CaseStage, val reason: String? = null) : CaseDetailEvent()
    data class CreateTask(val title: String, val priority: CasePriority, val assignedTo: String?, val dueAt: String?) : CaseDetailEvent()
    data class UpdateTaskStatus(val taskId: String, val status: TaskStatus) : CaseDetailEvent()
    data class AddNote(val content: String, val isInternal: Boolean) : CaseDetailEvent()
    object ClearMessages : CaseDetailEvent()
}

class CaseDetailViewModel(private val repo: CaseRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(CaseDetailUiState())
    val state: StateFlow<CaseDetailUiState> = _state.asStateFlow()

    fun onEvent(event: CaseDetailEvent) = when (event) {
        is CaseDetailEvent.Load            -> load(event.caseId)
        is CaseDetailEvent.TransitionStage -> transition(event.to, event.reason)
        is CaseDetailEvent.CreateTask      -> createTask(event.title, event.priority, event.assignedTo, event.dueAt)
        is CaseDetailEvent.UpdateTaskStatus -> updateTask(event.taskId, event.status)
        is CaseDetailEvent.AddNote         -> addNote(event.content, event.isInternal)
        CaseDetailEvent.ClearMessages      -> _state.update { it.copy(error = null, successMessage = null) }
    }

    private fun load(caseId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            launch {
                repo.getCaseById(caseId).fold(
                    onSuccess = { case -> _state.update { it.copy(case = case, isLoading = false) } },
                    onFailure = { e -> _state.update { it.copy(isLoading = false, error = e.message) } }
                )
            }
            launch { repo.observeTasks(caseId).collect { tasks -> _state.update { it.copy(tasks = tasks) } } }
            launch { repo.observeDeadlines(caseId).collect { dl -> _state.update { it.copy(deadlines = dl) } } }
            launch {
                repo.getNotes(caseId).fold(
                    onSuccess = { notes -> _state.update { it.copy(notes = notes) } },
                    onFailure = { /* non-critical */ }
                )
            }
        }
    }

    private fun transition(to: CaseStage, reason: String?) {
        val caseId = _state.value.case?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(isTransitioning = true) }
            repo.transitionStage(caseId, to, reason).fold(
                onSuccess = { updated -> _state.update { it.copy(case = updated, isTransitioning = false, successMessage = "Stage updated to ${updated.stage.name}") } },
                onFailure = { e -> _state.update { it.copy(isTransitioning = false, error = e.message) } }
            )
        }
    }

    private fun createTask(title: String, priority: CasePriority, assignedTo: String?, dueAt: String?) {
        val caseId = _state.value.case?.id ?: return
        viewModelScope.launch {
            repo.createTask(caseId, CreateTaskRequest(title, priority = priority, assignedTo = assignedTo, dueAt = dueAt))
        }
    }

    private fun updateTask(taskId: String, status: TaskStatus) {
        val caseId = _state.value.case?.id ?: return
        viewModelScope.launch {
            repo.updateTask(caseId, taskId, UpdateTaskRequest(status = status))
        }
    }

    private fun addNote(content: String, isInternal: Boolean) {
        val caseId = _state.value.case?.id ?: return
        viewModelScope.launch {
            repo.createNote(caseId, content, isInternal).fold(
                onSuccess = { note -> _state.update { it.copy(notes = it.notes + note, successMessage = "Note added") } },
                onFailure = { e -> _state.update { it.copy(error = e.message) } }
            )
        }
    }
}

// ─── Chat ViewModel ───────────────────────────────────────────────────────────

data class ChatUiState(
    val channels: List<ChatChannel> = emptyList(),
    val selectedChannelId: String? = null,
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val draftText: String = "",
    val isConnected: Boolean = false,
    val error: String? = null
)

sealed class ChatEvent {
    data class LoadCase(val caseId: String) : ChatEvent()
    data class SelectChannel(val channelId: String) : ChatEvent()
    data class UpdateDraft(val text: String) : ChatEvent()
    object SendMessage : ChatEvent()
    data class RetractMessage(val messageId: String) : ChatEvent()
}

class ChatViewModel(private val repo: ChatRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    fun onEvent(event: ChatEvent) = when (event) {
        is ChatEvent.LoadCase       -> loadCase(event.caseId)
        is ChatEvent.SelectChannel  -> selectChannel(event.channelId)
        is ChatEvent.UpdateDraft    -> _state.update { it.copy(draftText = event.text) }
        ChatEvent.SendMessage       -> sendMessage()
        is ChatEvent.RetractMessage -> retract(event.messageId)
    }

    private fun loadCase(caseId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repo.getChannelsForCase(caseId).fold(
                onSuccess = { channels ->
                    _state.update { it.copy(channels = channels, isLoading = false) }
                    channels.firstOrNull()?.let { selectChannel(it.id) }
                },
                onFailure = { e -> _state.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    private fun selectChannel(channelId: String) {
        _state.update { it.copy(selectedChannelId = channelId, messages = emptyList()) }
        viewModelScope.launch {
            repo.observeMessages(channelId).collect { msgs ->
                _state.update { it.copy(messages = msgs) }
            }
        }
    }

    private fun sendMessage() {
        val channelId = _state.value.selectedChannelId ?: return
        val text = _state.value.draftText.trim()
        if (text.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isSending = true, draftText = "") }
            repo.sendMessage(channelId, text).fold(
                onSuccess = { _state.update { it.copy(isSending = false) } },
                onFailure = { e -> _state.update { it.copy(isSending = false, error = e.message, draftText = text) } }
            )
        }
    }

    private fun retract(messageId: String) {
        viewModelScope.launch { repo.retractMessage(messageId) }
    }
}

// ─── Client List ViewModel ────────────────────────────────────────────────────

data class ClientListUiState(
    val clients: List<Client> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val error: String? = null
) {
    val filtered: List<Client> get() = if (searchQuery.isBlank()) clients else
        clients.filter { it.fullName.contains(searchQuery, true) || it.email.contains(searchQuery, true) }
}

class ClientListViewModel(private val repo: ClientRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(ClientListUiState())
    val state: StateFlow<ClientListUiState> = _state.asStateFlow()

    init { load() }

    fun search(query: String) = _state.update { it.copy(searchQuery = query) }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            repo.syncClients()
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repo.observeClients().collect { clients ->
                _state.update { it.copy(clients = clients, isLoading = false) }
            }
        }
        viewModelScope.launch { repo.syncClients() }
    }
}

// ─── Appointments ViewModel ───────────────────────────────────────────────────

data class AppointmentUiState(
    val appointments: List<Appointment> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class AppointmentViewModel(private val repo: AppointmentRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(AppointmentUiState())
    val state: StateFlow<AppointmentUiState> = _state.asStateFlow()

    init { load() }

    fun refresh() { viewModelScope.launch { repo.syncAppointments() } }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repo.observeAppointments().collect { appointments ->
                _state.update { it.copy(appointments = appointments, isLoading = false) }
            }
        }
        viewModelScope.launch { repo.syncAppointments() }
    }

    fun cancel(appointmentId: String, reason: String) {
        viewModelScope.launch {
            repo.cancelAppointment(appointmentId, reason)
        }
    }
}
