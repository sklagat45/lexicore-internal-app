package com.lexcore.android.ui.screens.cases

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexcore.android.ui.components.*
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.*
import com.lexcore.presentation.viewmodel.*
import kotlinx.datetime.*
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

// ─── Case List Screen ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseListScreen(
    onCaseClick: (String) -> Unit,
    onCreateCase: () -> Unit,
    onNavToClients: () -> Unit,
    onNavToAppts: () -> Unit,
    onNavToSettings: () -> Unit,
    vm: CaseListViewModel = koinInject<CaseListViewModel>()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var searchActive by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Gavel, null, Modifier.size(22.dp), tint = LexCoreColors.Gold500)
                            Spacer(Modifier.width(8.dp))
                            Text("LexCore", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { searchActive = !searchActive }) {
                            Icon(Icons.Filled.Search, "Search", tint = Color.White)
                        }
                        IconButton(onClick = onNavToSettings) {
                            Icon(Icons.Filled.Settings, "Settings", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = LexCoreColors.Navy900)
                )
                // Search bar
                AnimatedVisibility(visible = searchActive) {
                    SearchBar(
                        query = state.searchQuery,
                        onQueryChange = { vm.onEvent(CaseListEvent.Search(it)) },
                        onSearch = {},
                        active = false,
                        onActiveChange = {},
                        placeholder = { Text("Search cases…") },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {}
                }
                // Filter chips
                CaseFilterChips(
                    selectedStage    = state.filterStage,
                    selectedPriority = state.filterPriority,
                    onStageFilter    = { vm.onEvent(CaseListEvent.FilterStage(it)) },
                    onPriorityFilter = { vm.onEvent(CaseListEvent.FilterPriority(it)) }
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateCase,
                icon    = { Icon(Icons.Filled.Add, "New case") },
                text    = { Text("New Case") },
                containerColor = LexCoreColors.Navy800,
                contentColor   = Color.White
            )
        },
        bottomBar = {
            NavigationBar(containerColor = LexCoreColors.Navy900) {
                NavigationBarItem(
                    selected = true,
                    onClick  = {},
                    icon     = { Icon(Icons.Filled.Folder, null) },
                    label    = { Text("Cases") },
                    colors   = NavigationBarItemDefaults.colors(
                        selectedIconColor       = LexCoreColors.Gold500,
                        selectedTextColor       = LexCoreColors.Gold500,
                        unselectedIconColor     = Color.White.copy(0.6f),
                        unselectedTextColor     = Color.White.copy(0.6f),
                        indicatorColor          = LexCoreColors.Navy700
                    )
                )
                NavigationBarItem(
                    selected = false, onClick = onNavToClients,
                    icon = { Icon(Icons.Outlined.People, null) },
                    label = { Text("Clients") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = Color.White.copy(0.6f),
                        unselectedTextColor = Color.White.copy(0.6f),
                        indicatorColor      = LexCoreColors.Navy700
                    )
                )
                NavigationBarItem(
                    selected = false, onClick = onNavToAppts,
                    icon = { Icon(Icons.Outlined.CalendarMonth, null) },
                    label = { Text("Calendar") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = Color.White.copy(0.6f),
                        unselectedTextColor = Color.White.copy(0.6f),
                        indicatorColor      = LexCoreColors.Navy700
                    )
                )
            }
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        when {
            state.isLoading -> LoadingScreen()
            state.filteredCases.isEmpty() -> EmptyState(
                icon     = Icons.Outlined.FolderOff,
                title    = "No cases found",
                subtitle = if (state.searchQuery.isNotBlank()) "Try a different search term" else "Create your first case to get started",
                action   = { Button(onClick = onCreateCase) { Text("Create case") } }
            )
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Summary header
                    item {
                        CaseSummaryHeader(cases = state.filteredCases)
                    }
                    items(state.filteredCases, key = { it.id }) { case ->
                        CaseCard(case = case, onClick = { onCaseClick(case.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseSummaryHeader(cases: List<Case>) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val active = cases.count { it.stage != CaseStage.CLOSED }
        val urgent = cases.count { it.priority == CasePriority.URGENT }
        SummaryChip("$active Active", LexCoreColors.Navy100, LexCoreColors.Navy800, Modifier.weight(1f))
        SummaryChip("$urgent Urgent", LexCoreColors.ErrorBg, LexCoreColors.Error, Modifier.weight(1f))
        SummaryChip("${cases.size} Total", LexCoreColors.Gray200, LexCoreColors.Gray700, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryChip(label: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Text(label, color = fg, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
    }
}

@Composable
private fun CaseFilterChips(
    selectedStage: CaseStage?,
    selectedPriority: CasePriority?,
    onStageFilter: (CaseStage?) -> Unit,
    onPriorityFilter: (CasePriority?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedStage == null && selectedPriority == null,
                onClick  = { onStageFilter(null); onPriorityFilter(null) },
                label    = { Text("All") }
            )
        }
        items(CaseStage.values().toList()) { stage ->
            FilterChip(
                selected = selectedStage == stage,
                onClick  = { onStageFilter(if (selectedStage == stage) null else stage) },
                label    = { Text(stage.name) }
            )
        }
        items(CasePriority.values().toList()) { priority ->
            FilterChip(
                selected = selectedPriority == priority,
                onClick  = { onPriorityFilter(if (selectedPriority == priority) null else priority) },
                label    = { Text(priority.name) }
            )
        }
    }
}

@Composable
fun CaseCard(case: Case, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            // Header row
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Priority indicator
                PriorityDot(case.priority)
                Spacer(Modifier.width(8.dp))
                Text(
                    case.caseNumber,
                    style = MaterialTheme.typography.labelSmall,
                    color = LexCoreColors.Gray500,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                StageBadge(case.stage)
                if (case.legalHold) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Filled.Lock, "Legal hold",
                        Modifier.size(14.dp), tint = LexCoreColors.Warning)
                }
            }
            Spacer(Modifier.height(8.dp))

            // Title
            Text(
                case.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = LexCoreColors.Navy900
            )

            // Practice area + opposing party
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = LexCoreColors.Navy50,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        case.practiceArea.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = LexCoreColors.Navy700,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                case.opposingParty?.let { party ->
                    Spacer(Modifier.width(8.dp))
                    Text("vs $party", style = MaterialTheme.typography.bodySmall,
                        color = LexCoreColors.Gray500, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Assignments count
            if (case.assignments.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Divider(color = LexCoreColors.Gray100)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.People, null, Modifier.size(14.dp), tint = LexCoreColors.Gray500)
                    Spacer(Modifier.width(4.dp))
                    Text("${case.assignments.size} assigned",
                        style = MaterialTheme.typography.labelSmall,
                        color = LexCoreColors.Gray500)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Filled.ChevronRight, null, Modifier.size(16.dp), tint = LexCoreColors.Gray500)
                }
            }
        }
    }
}

// ─── Case Detail Screen ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    caseId: String,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenDocs: () -> Unit,
    onStartVideo: (String) -> Unit,
    vm: CaseDetailViewModel = koinInject<CaseDetailViewModel>()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(caseId) { vm.onEvent(CaseDetailEvent.Load(caseId)) }

    state.successMessage?.let { msg ->
        LaunchedEffect(msg) { vm.onEvent(CaseDetailEvent.ClearMessages) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.case?.caseNumber ?: "Loading…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold, color = Color.White
                        )
                        state.case?.let {
                            Text(it.stage.name, style = MaterialTheme.typography.labelSmall,
                                color = LexCoreColors.Gold500)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenChat) {
                        Icon(Icons.Outlined.Chat, "Chat", tint = Color.White)
                    }
                    IconButton(onClick = onOpenDocs) {
                        Icon(Icons.Outlined.FolderOpen, "Documents", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LexCoreColors.Navy900)
            )
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        when {
            state.isLoading -> LoadingScreen()
            state.case == null -> EmptyState(Icons.Outlined.ErrorOutline, "Case not found", "", action = { Button(onClick = onBack) { Text("Go back") } })
            else -> {
                val case = state.case!!
                var selectedTab by remember { mutableIntStateOf(0) }

                Column(Modifier.fillMaxSize().padding(padding)) {
                    // Case header card
                    CaseHeaderCard(case = case)

                    // Action buttons
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onOpenChat, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Chat, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chat")
                        }
                        Button(
                            onClick = { /* create video room then navigate */ },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                        ) {
                            Icon(Icons.Filled.VideoCall, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Video")
                        }
                    }

                    // Tabs
                    val tabs = listOf("Tasks", "Notes", "Deadlines", "Assignments")
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor   = Color.White,
                        contentColor     = LexCoreColors.Navy800,
                        edgePadding      = 16.dp
                    ) {
                        tabs.forEachIndexed { i, title ->
                            Tab(
                                selected = selectedTab == i,
                                onClick  = { selectedTab = i },
                                text     = { Text(title) }
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> TasksTab(tasks = state.tasks, onStatusChange = { id, status ->
                            vm.onEvent(CaseDetailEvent.UpdateTaskStatus(id, status))
                        })
                        1 -> NotesTab(notes = state.notes)
                        2 -> DeadlinesTab(deadlines = state.deadlines)
                        3 -> AssignmentsTab(assignments = case.assignments)
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseHeaderCard(case: Case) {
    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(case.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StageBadge(case.stage)
                Surface(color = LexCoreColors.Navy50, shape = RoundedCornerShape(12.dp)) {
                    Text(case.practiceArea.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = LexCoreColors.Navy700,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                if (case.legalHold) {
                    Surface(color = LexCoreColors.WarningBg, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, null, Modifier.size(10.dp), tint = LexCoreColors.Warning)
                            Spacer(Modifier.width(3.dp))
                            Text("Legal Hold", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Warning)
                        }
                    }
                }
            }
            case.description?.let { desc ->
                Spacer(Modifier.height(8.dp))
                Text(desc, style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
            }
            case.opposingParty?.let {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Gavel, null, Modifier.size(14.dp), tint = LexCoreColors.Gray500)
                    Spacer(Modifier.width(4.dp))
                    Text("vs $it", style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray700)
                }
            }
        }
    }
}

@Composable
private fun TasksTab(tasks: List<CaseTask>, onStatusChange: (String, TaskStatus) -> Unit) {
    if (tasks.isEmpty()) {
        EmptyState(Icons.Outlined.CheckCircle, "No tasks", "Add tasks to track work on this case")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskItem(task = task, onStatusChange = { status -> onStatusChange(task.id, status) })
        }
    }
}

@Composable
private fun TaskItem(task: CaseTask, onStatusChange: (TaskStatus) -> Unit) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.status == TaskStatus.DONE,
                onCheckedChange = { checked ->
                    onStatusChange(if (checked) TaskStatus.DONE else TaskStatus.TODO)
                },
                colors = CheckboxDefaults.colors(
                    checkedColor   = LexCoreColors.Success,
                    checkmarkColor = Color.White
                )
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (task.status == TaskStatus.DONE) LexCoreColors.Gray500 else LexCoreColors.Navy900)
                task.dueAt?.let { due ->
                    Text("Due: ${due.toLocalDateTime(TimeZone.currentSystemDefault()).date}",
                        style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
                }
            }
            PriorityDot(task.priority)
        }
    }
}

@Composable
private fun NotesTab(notes: List<CaseNote>) {
    if (notes.isEmpty()) {
        EmptyState(Icons.Outlined.Note, "No notes", "Case notes will appear here")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(notes, key = { it.id }) { note ->
            NoteCard(note)
        }
    }
}

@Composable
private fun NoteCard(note: CaseNote) {
    Card(shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (note.isInternal) LexCoreColors.WarningBg else Color.White
        ), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.isInternal) {
                    Icon(Icons.Filled.LockPerson, null, Modifier.size(12.dp), tint = LexCoreColors.Warning)
                    Spacer(Modifier.width(4.dp))
                    Text("Internal", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Warning)
                } else {
                    Text("Shared with client", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Success)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(note.content, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DeadlinesTab(deadlines: List<CaseDeadline>) {
    if (deadlines.isEmpty()) {
        EmptyState(Icons.Outlined.Event, "No deadlines", "Court deadlines will appear here")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(deadlines, key = { it.id }) { dl ->
            DeadlineCard(dl)
        }
    }
}

@Composable
private fun DeadlineCard(deadline: CaseDeadline) {
    val isPast = deadline.dueAt < Clock.System.now()
    Card(shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPast && deadline.completedAt == null) LexCoreColors.ErrorBg else Color.White
        ), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Event, null, Modifier.size(20.dp),
                tint = if (isPast && deadline.completedAt == null) LexCoreColors.Error else LexCoreColors.Navy600)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(deadline.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(deadline.deadlineType.name.replace("_", " "),
                    style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
                Text(deadline.dueAt.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPast && deadline.completedAt == null) LexCoreColors.Error else LexCoreColors.Gray700)
            }
            if (deadline.completedAt != null) {
                Icon(Icons.Filled.CheckCircle, null, Modifier.size(20.dp), tint = LexCoreColors.Success)
            }
        }
    }
}

@Composable
private fun AssignmentsTab(assignments: List<CaseAssignment>) {
    if (assignments.isEmpty()) {
        EmptyState(Icons.Outlined.PersonOff, "No assignments", "Assign lawyers and paralegals to this case")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(assignments, key = { it.id }) { a ->
            Card(shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountCircle, null, Modifier.size(36.dp), tint = LexCoreColors.Navy500)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(a.userId, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(a.role.name.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
                    }
                    Spacer(Modifier.weight(1f))
                    if (a.conflictCheckPassed) {
                        Icon(Icons.Filled.Verified, null, Modifier.size(16.dp), tint = LexCoreColors.Success)
                    }
                }
            }
        }
    }
}

// ─── Create Case Screen ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCaseScreen(
    onCreated: (String) -> Unit,
    onBack: () -> Unit,
    vm: CaseDetailViewModel = koinInject<CaseDetailViewModel>()
) {
    var title       by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var clientId    by remember { mutableStateOf("") }
    var area        by remember { mutableStateOf(PracticeArea.CORPORATE) }
    var priority    by remember { mutableStateOf(CasePriority.MEDIUM) }
    var opposing    by remember { mutableStateOf("") }
    var areaExpanded by remember { mutableStateOf(false) }
    var isCreating  by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { LexCoreTopBar("New Case", onBack = onBack) },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Case Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = title, onValueChange = { title = it },
                        label = { Text("Case title *") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = description, onValueChange = { description = it },
                        label = { Text("Description") }, modifier = Modifier.fillMaxWidth(),
                        minLines = 3, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = clientId, onValueChange = { clientId = it },
                        label = { Text("Client ID *") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = opposing, onValueChange = { opposing = it },
                        label = { Text("Opposing party") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))

                    // Practice area dropdown
                    ExposedDropdownMenuBox(expanded = areaExpanded, onExpandedChange = { areaExpanded = it }) {
                        OutlinedTextField(
                            value = area.name.replace("_", " "), onValueChange = {},
                            label = { Text("Practice area") }, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(areaExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(10.dp)
                        )
                        ExposedDropdownMenu(expanded = areaExpanded, onDismissRequest = { areaExpanded = false }) {
                            PracticeArea.values().forEach { pa ->
                                DropdownMenuItem(
                                    text = { Text(pa.name.replace("_", " ")) },
                                    onClick = { area = pa; areaExpanded = false }
                                )
                            }
                        }
                    }

                    // Priority
                    Column {
                        Text("Priority", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CasePriority.values().forEach { p ->
                                FilterChip(
                                    selected = priority == p,
                                    onClick  = { priority = p },
                                    label    = { Text(p.name) }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    isCreating = true
                    // In production: vm.onEvent(CaseDetailEvent.CreateCase(...))
                },
                enabled = title.isNotBlank() && clientId.isNotBlank() && !isCreating,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
            ) {
                if (isCreating) CircularProgressIndicator(Modifier.size(20.dp), Color.White, 2.dp)
                else Text("Create Case", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
