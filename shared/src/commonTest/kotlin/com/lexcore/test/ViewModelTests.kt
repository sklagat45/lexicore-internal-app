package com.lexcore.test

import app.cash.turbine.test
import com.lexcore.data.remote.api.*
import com.lexcore.domain.model.*
import com.lexcore.domain.repository.*
import com.lexcore.presentation.viewmodel.*
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.*
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.*

// ─── Test fixtures ────────────────────────────────────────────────────────────

object Fixtures {
    val now = Clock.System.now()

    val user = User(
        id           = "user-1",
        firmId       = "firm-1",
        email        = "lawyer@lexcore.io",
        firstName    = "Sarah",
        lastName     = "Omondi",
        fullName     = "Sarah Omondi",
        role         = UserRole.SENIOR_LAWYER,
        practiceAreas = listOf("CORPORATE", "LITIGATION"),
        mfaEnabled   = true,
        isActive     = true,
        createdAt    = now
    )

    val authTokens = AuthTokens(
        accessToken  = "eyJhbGciOiJSUzI1NiJ9.test",
        refreshToken = "refresh-token-abc",
        expiresIn    = 900,
        user         = user,
        mfaRequired  = false
    )

    val case1 = Case(
        id            = "case-1",
        firmId        = "firm-1",
        clientId      = "client-1",
        caseNumber    = "CORP-2025-0001",
        title         = "Omondi v. Acme Corp — Shareholder Dispute",
        practiceArea  = PracticeArea.CORPORATE,
        stage         = CaseStage.ACTIVE,
        priority      = CasePriority.HIGH,
        legalHold     = false,
        opposingParty = "Acme Corp Ltd",
        assignments   = listOf(
            CaseAssignment("a-1", "user-1", AssignmentRole.LEAD_ATTORNEY, now, true)
        ),
        createdAt     = now,
        updatedAt     = now
    )

    val case2 = Case(
        id           = "case-2",
        firmId       = "firm-1",
        clientId     = "client-2",
        caseNumber   = "LIT-2025-0002",
        title        = "Employment Dispute — Wanjiku v. TechCo",
        practiceArea = PracticeArea.EMPLOYMENT,
        stage        = CaseStage.DISCOVERY,
        priority     = CasePriority.URGENT,
        legalHold    = true,
        assignments  = emptyList(),
        createdAt    = now,
        updatedAt    = now
    )

    val task1 = CaseTask(
        id         = "task-1",
        caseId     = "case-1",
        title      = "Draft shareholder agreement",
        status     = TaskStatus.IN_PROGRESS,
        priority   = CasePriority.HIGH,
        assignedTo = "user-1",
        createdAt  = now,
        updatedAt  = now
    )

    val message1 = Message(
        id        = "msg-1",
        caseId    = "case-1",
        channelId = "chan-1",
        senderId  = "user-1",
        channel   = MessageChannel.CLIENT_FACING,
        content   = "Documents received and reviewed.",
        createdAt = now
    )
}

// ─── Mock repositories ────────────────────────────────────────────────────────

class MockAuthRepository : AuthRepository {
    var loginResult: Result<AuthTokens> = Result.success(Fixtures.authTokens)
    var logoutCalled = false
    private val _user = MutableStateFlow<User?>(null)

    override fun observeCurrentUser(): Flow<User?> = _user
    override suspend fun getCurrentUser(): User?   = _user.value
    override suspend fun isAuthenticated(): Boolean = _user.value != null

    override suspend fun login(email: String, password: String, mfaCode: String?): Result<AuthTokens> {
        loginResult.onSuccess { _user.value = it.user }
        return loginResult
    }

    override suspend fun refreshToken(refreshToken: String) = loginResult
    override suspend fun logout() { logoutCalled = true; _user.value = null }
    override suspend fun changePassword(current: String, new: String) = Result.success(Unit)
    override suspend fun forgotPassword(email: String) = Result.success(Unit)
    override suspend fun setupMfa() = Result.success(MfaSetup("secret","qr://", listOf("backup1")))
    override suspend fun enableMfa(totpCode: String) = Result.success(Unit)
}

class MockCaseRepository : CaseRepository {
    private val _cases = MutableStateFlow<List<Case>>(listOf(Fixtures.case1, Fixtures.case2))
    private val _tasks = MutableStateFlow<List<CaseTask>>(listOf(Fixtures.task1))
    var syncCalled = false
    var lastTransitionStage: CaseStage? = null

    override fun observeCases(firmId: String): Flow<List<Case>>     = _cases
    override fun observeTasks(caseId: String): Flow<List<CaseTask>> = _tasks
    override fun observeDeadlines(caseId: String): Flow<List<CaseDeadline>> = MutableStateFlow(emptyList())

    override suspend fun getCases(cursor: String?, limit: Int) =
        Result.success(CursorPage(_cases.value, null, false))

    override suspend fun getCaseById(id: String) =
        _cases.value.find { it.id == id }
            ?.let { Result.success(it) }
            ?: Result.failure(Exception("Not found"))

    override suspend fun createCase(request: CreateCaseRequest): Result<Case> {
        val new = Fixtures.case1.copy(id = "case-new", title = request.title)
        _cases.value = _cases.value + new
        return Result.success(new)
    }

    override suspend fun updateCase(id: String, request: UpdateCaseRequest): Result<Case> {
        val updated = _cases.value.find { it.id == id }
            ?.copy(title = request.title ?: "")
            ?: return Result.failure(Exception("Not found"))
        _cases.value = _cases.value.map { if (it.id == id) updated else it }
        return Result.success(updated)
    }

    override suspend fun transitionStage(id: String, toStage: CaseStage, reason: String?): Result<Case> {
        lastTransitionStage = toStage
        val updated = _cases.value.find { it.id == id }
            ?.copy(stage = toStage)
            ?: return Result.failure(Exception("Not found"))
        _cases.value = _cases.value.map { if (it.id == id) updated else it }
        return Result.success(updated)
    }

    override suspend fun assignLawyer(caseId: String, lawyerId: String, role: AssignmentRole) =
        Result.success(Fixtures.case1)

    override suspend fun setLegalHold(id: String, hold: Boolean, reason: String) =
        Result.success(Fixtures.case1.copy(legalHold = hold))

    override suspend fun syncCases() = run { syncCalled = true; Result.success(Unit) }

    override suspend fun createTask(caseId: String, request: CreateTaskRequest): Result<CaseTask> {
        val t = Fixtures.task1.copy(id = "task-new", title = request.title)
        _tasks.value = _tasks.value + t
        return Result.success(t)
    }

    override suspend fun updateTask(caseId: String, taskId: String, request: UpdateTaskRequest): Result<CaseTask> {
        val updated = _tasks.value.find { it.id == taskId }
            ?.copy(status = request.status ?: TaskStatus.TODO)
            ?: return Result.failure(Exception("Not found"))
        _tasks.value = _tasks.value.map { if (it.id == taskId) updated else it }
        return Result.success(updated)
    }

    override suspend fun getNotes(caseId: String) = Result.success(emptyList<CaseNote>())
    override suspend fun createNote(caseId: String, content: String, isInternal: Boolean) =
        Result.success(CaseNote("note-1", caseId, "user-1", content, isInternal, null, Fixtures.now))
    override suspend fun createDeadline(caseId: String, request: CreateDeadlineRequest) =
        Result.failure<CaseDeadline>(NotImplementedError())
}

class MockChatRepository : ChatRepository {
    private val _messages = MutableStateFlow<List<Message>>(listOf(Fixtures.message1))
    var lastSentContent: String? = null
    var retractedMessageId: String? = null

    override fun observeMessages(channelId: String): Flow<List<Message>> = _messages
    override suspend fun getMessages(channelId: String, cursor: String?) =
        Result.success(CursorPage(_messages.value, null, false))

    override suspend fun sendMessage(channelId: String, content: String, replyToId: String?): Result<Message> {
        lastSentContent = content
        val msg = Fixtures.message1.copy(id = "msg-new", content = content)
        _messages.value = _messages.value + msg
        return Result.success(msg)
    }

    override suspend fun retractMessage(messageId: String): Result<Unit> {
        retractedMessageId = messageId
        return Result.success(Unit)
    }

    override suspend fun getChannelsForCase(caseId: String) =
        Result.success(listOf(
            ChatChannel("chan-1", "firm-1", caseId, MessageChannel.CLIENT_FACING, "Client", true),
            ChatChannel("chan-2", "firm-1", caseId, MessageChannel.INTERNAL, "Internal", true)
        ))

    override fun connectWebSocket(firmId: String) {}
    override fun disconnectWebSocket() {}
}

// ─── AuthViewModel tests ──────────────────────────────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockRepo: MockAuthRepository
    private lateinit var vm: AuthViewModel

    @BeforeTest
    fun setup() {
        mockRepo = MockAuthRepository()
        vm = AuthViewModel(mockRepo)
    }

    @Test
    fun `initial state is unauthenticated`() = runTest(testDispatcher) {
        vm.state.value.isAuthenticated shouldBe false
        vm.state.value.isLoading shouldBe false
        vm.state.value.error shouldBe null
    }

    @Test
    fun `successful login sets authenticated and populates user`() = runTest(testDispatcher) {
        vm.state.test {
            val initial = awaitItem()
            initial.isAuthenticated shouldBe false

            vm.onEvent(AuthEvent.Login("lawyer@lexcore.io", "password123"))

            val loading = awaitItem()
            loading.isLoading shouldBe true

            val authenticated = awaitItem()
            authenticated.isAuthenticated shouldBe true
            authenticated.user shouldNotBe null
            authenticated.user?.email shouldBe "lawyer@lexcore.io"
            authenticated.isLoading shouldBe false
        }
    }

    @Test
    fun `failed login sets error message`() = runTest(testDispatcher) {
        mockRepo.loginResult = Result.failure(Exception("Invalid credentials"))

        vm.state.test {
            awaitItem() // initial

            vm.onEvent(AuthEvent.Login("bad@email.com", "wrong"))

            awaitItem() // loading = true
            val error = awaitItem()

            error.isAuthenticated shouldBe false
            error.error shouldBe "Invalid credentials"
            error.isLoading shouldBe false
        }
    }

    @Test
    fun `MFA required flag is propagated from token response`() = runTest(testDispatcher) {
        mockRepo.loginResult = Result.success(Fixtures.authTokens.copy(mfaRequired = true))

        vm.state.test {
            awaitItem() // initial
            vm.onEvent(AuthEvent.Login("lawyer@lexcore.io", "pass"))
            awaitItem() // loading
            val mfaState = awaitItem()

            mfaState.mfaRequired shouldBe true
            mfaState.isAuthenticated shouldBe false
        }
    }

    @Test
    fun `logout clears user and authentication state`() = runTest(testDispatcher) {
        // First login
        vm.onEvent(AuthEvent.Login("lawyer@lexcore.io", "password"))

        vm.state.test {
            // Fast-forward through login states
            cancelAndIgnoreRemainingEvents()
        }

        vm.onEvent(AuthEvent.Logout)
        vm.state.value.isAuthenticated shouldBe false
        vm.state.value.user shouldBe null
        mockRepo.logoutCalled shouldBe true
    }

    @Test
    fun `clear error event removes error from state`() = runTest(testDispatcher) {
        mockRepo.loginResult = Result.failure(Exception("Network error"))
        vm.onEvent(AuthEvent.Login("a@b.com", "pw"))

        // Wait for error state
        vm.state.test {
            skipItems(2) // initial + loading
            val withError = awaitItem()
            withError.error shouldNotBe null

            vm.onEvent(AuthEvent.ClearError)
            val cleared = awaitItem()
            cleared.error shouldBe null

            cancelAndIgnoreRemainingEvents()
        }
    }
}

// ─── CaseListViewModel tests ──────────────────────────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
class CaseListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockRepo: MockCaseRepository
    private lateinit var vm: CaseListViewModel

    @BeforeTest
    fun setup() {
        mockRepo = MockCaseRepository()
        vm = CaseListViewModel("firm-1", mockRepo)
    }

    @Test
    fun `loads cases on init and emits from repository`() = runTest(testDispatcher) {
        vm.state.test {
            val state = awaitItem()
            state.cases.size shouldBe 2
            state.cases[0].id shouldBe "case-1"
            state.cases[1].id shouldBe "case-2"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `search query filters cases by title`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.Search("Omondi"))
        vm.state.value.filteredCases.size shouldBe 1
        vm.state.value.filteredCases[0].id shouldBe "case-1"
    }

    @Test
    fun `search query filters cases by case number`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.Search("LIT-2025"))
        vm.state.value.filteredCases.size shouldBe 1
        vm.state.value.filteredCases[0].id shouldBe "case-2"
    }

    @Test
    fun `filter by stage returns correct subset`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.FilterStage(CaseStage.ACTIVE))
        val filtered = vm.state.value.filteredCases
        filtered.size shouldBe 1
        filtered[0].stage shouldBe CaseStage.ACTIVE
    }

    @Test
    fun `filter by priority returns correct subset`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.FilterPriority(CasePriority.URGENT))
        val filtered = vm.state.value.filteredCases
        filtered.size shouldBe 1
        filtered[0].priority shouldBe CasePriority.URGENT
    }

    @Test
    fun `clearing filter returns all cases`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.FilterStage(CaseStage.ACTIVE))
        vm.onEvent(CaseListEvent.FilterStage(null))
        vm.state.value.filteredCases.size shouldBe 2
    }

    @Test
    fun `refresh triggers sync`() = runTest(testDispatcher) {
        vm.onEvent(CaseListEvent.Refresh)
        mockRepo.syncCalled shouldBe true
    }
}

// ─── CaseDetailViewModel tests ────────────────────────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
class CaseDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockRepo: MockCaseRepository
    private lateinit var vm: CaseDetailViewModel

    @BeforeTest
    fun setup() {
        mockRepo = MockCaseRepository()
        vm = CaseDetailViewModel(mockRepo)
    }

    @Test
    fun `load populates case state`() = runTest(testDispatcher) {
        vm.onEvent(CaseDetailEvent.Load("case-1"))

        vm.state.test {
            val state = awaitItem()
            withClue("Case should be loaded") {
                state.case shouldNotBe null
                state.case?.id shouldBe "case-1"
                state.case?.title shouldBe Fixtures.case1.title
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `stage transition updates case stage`() = runTest(testDispatcher) {
        vm.onEvent(CaseDetailEvent.Load("case-1"))

        vm.state.test {
            awaitItem() // loaded

            vm.onEvent(CaseDetailEvent.TransitionStage(CaseStage.DISCOVERY))

            val updated = awaitItem()
            updated.case?.stage shouldBe CaseStage.DISCOVERY
            updated.successMessage shouldNotBe null
            mockRepo.lastTransitionStage shouldBe CaseStage.DISCOVERY

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `create task adds to task list`() = runTest(testDispatcher) {
        vm.onEvent(CaseDetailEvent.Load("case-1"))

        val initialCount = mockRepo.observeTasks("case-1")

        vm.onEvent(CaseDetailEvent.CreateTask(
            title = "File motion for summary judgment",
            priority = CasePriority.HIGH,
            assignedTo = "user-1",
            dueAt = "2025-06-01T00:00:00Z"
        ))

        vm.state.test {
            val state = awaitItem()
            state.tasks.any { it.title == "File motion for summary judgment" } shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `update task status marks task done`() = runTest(testDispatcher) {
        vm.onEvent(CaseDetailEvent.Load("case-1"))

        vm.state.test {
            awaitItem()

            vm.onEvent(CaseDetailEvent.UpdateTaskStatus("task-1", TaskStatus.DONE))

            val updated = awaitItem()
            updated.tasks.find { it.id == "task-1" }?.status shouldBe TaskStatus.DONE

            cancelAndIgnoreRemainingEvents()
        }
    }
}

// ─── ChatViewModel tests ──────────────────────────────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockRepo: MockChatRepository
    private lateinit var vm: ChatViewModel

    @BeforeTest
    fun setup() {
        mockRepo = MockChatRepository()
        vm = ChatViewModel(mockRepo)
    }

    @Test
    fun `load case fetches channels and selects first`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.LoadCase("case-1"))

        vm.state.test {
            val state = awaitItem()
            state.channels.size shouldBe 2
            state.selectedChannelId shouldBe "chan-1"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `update draft changes draft text`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.UpdateDraft("Hello from the test"))
        vm.state.value.draftText shouldBe "Hello from the test"
    }

    @Test
    fun `send message clears draft and delivers to repo`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.LoadCase("case-1"))
        vm.onEvent(ChatEvent.UpdateDraft("Test message content"))

        vm.state.test {
            awaitItem()
            vm.onEvent(ChatEvent.SendMessage)

            val sent = awaitItem()
            sent.draftText shouldBe ""
            mockRepo.lastSentContent shouldBe "Test message content"
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `send empty draft does nothing`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.UpdateDraft(""))
        vm.onEvent(ChatEvent.SendMessage)
        mockRepo.lastSentContent shouldBe null
    }

    @Test
    fun `retract message calls repository`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.RetractMessage("msg-1"))
        mockRepo.retractedMessageId shouldBe "msg-1"
    }

    @Test
    fun `select channel updates selectedChannelId`() = runTest(testDispatcher) {
        vm.onEvent(ChatEvent.LoadCase("case-1"))
        vm.onEvent(ChatEvent.SelectChannel("chan-2"))
        vm.state.value.selectedChannelId shouldBe "chan-2"
    }
}

// ─── Domain model tests ───────────────────────────────────────────────────────

class CaseStageTransitionTest {

    @Test
    fun `INTAKE can transition to ACTIVE or CLOSED`() {
        CaseStage.INTAKE.canTransitionTo(CaseStage.ACTIVE)  shouldBe true
        CaseStage.INTAKE.canTransitionTo(CaseStage.CLOSED)  shouldBe true
        CaseStage.INTAKE.canTransitionTo(CaseStage.HEARING) shouldBe false
    }

    @Test
    fun `ACTIVE can transition to DISCOVERY or CLOSED`() {
        CaseStage.ACTIVE.canTransitionTo(CaseStage.DISCOVERY) shouldBe true
        CaseStage.ACTIVE.canTransitionTo(CaseStage.CLOSED)    shouldBe true
        CaseStage.ACTIVE.canTransitionTo(CaseStage.INTAKE)    shouldBe false
    }

    @Test
    fun `JUDGMENT can only transition to CLOSED`() {
        CaseStage.JUDGMENT.canTransitionTo(CaseStage.CLOSED)    shouldBe true
        CaseStage.JUDGMENT.canTransitionTo(CaseStage.HEARING)   shouldBe false
        CaseStage.JUDGMENT.canTransitionTo(CaseStage.DISCOVERY) shouldBe false
    }

    @Test
    fun `CLOSED can reopen to ACTIVE`() {
        CaseStage.CLOSED.canTransitionTo(CaseStage.ACTIVE) shouldBe true
        CaseStage.CLOSED.canTransitionTo(CaseStage.INTAKE) shouldBe false
    }

    @Test
    fun `allowedTransitions returns non-empty sets for all stages`() {
        CaseStage.values().forEach { stage ->
            withClue("$stage should have at least one allowed transition") {
                stage.allowedTransitions().shouldNotBeEmpty()
            }
        }
    }
}

// ─── API mock test ────────────────────────────────────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
class CaseApiServiceTest {

    private fun buildMockClient(handler: MockRequestHandler): HttpClient =
        HttpClient(MockEngine(handler)) {
            install(ContentNegotiation) { json(lexCoreJson) }
        }

    @Test
    fun `listCases returns parsed page on 200`() = runTest {
        val page = CursorPage(data = listOf(Fixtures.case1), nextCursor = null, hasMore = false)
        val json = Json.encodeToString(page)

        val client = buildMockClient { _ ->
            respond(json, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val api = CaseApiService(client)
        val result = api.listCases()

        result as ApiResult.Success
        result.data.data.size shouldBe 1
        result.data.data[0].id shouldBe "case-1"
    }

    @Test
    fun `listCases returns HttpError on 401`() = runTest {
        val client = buildMockClient { _ ->
            respond(
                """{"type":"about:blank","title":"Unauthorized","status":401}""",
                HttpStatusCode.Unauthorized,
                headersOf(HttpHeaders.ContentType, "application/problem+json")
            )
        }
        val api = CaseApiService(client)
        val result = api.listCases()

        result as ApiResult.HttpError
        result.status shouldBe 401
    }

    @Test
    fun `getCaseById returns specific case`() = runTest {
        val client = buildMockClient { _ ->
            respond(
                Json.encodeToString(Fixtures.case1),
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val api = CaseApiService(client)
        val result = api.getCaseById("case-1")

        result as ApiResult.Success
        result.data.caseNumber shouldBe "CORP-2025-0001"
    }
}
