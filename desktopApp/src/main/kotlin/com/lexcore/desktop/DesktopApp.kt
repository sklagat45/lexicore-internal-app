package com.lexcore.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.android.ui.theme.LexCoreTheme
import com.lexcore.android.ui.theme.LexCoreTypography
import com.lexcore.di.sharedModule
import com.lexcore.domain.model.*
import com.lexcore.presentation.viewmodel.*
import io.ktor.client.engine.cio.*
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.module

// ─── Desktop entry point ──────────────────────────────────────────────────────

fun main() = application {
    val windowState = rememberWindowState(
        width  = 1280.dp,
        height = 800.dp,
        position = WindowPosition(Alignment.Center)
    )

    Window(
        onCloseRequest = ::exitApplication,
        state  = windowState,
        title  = "LexCore — Law Firm Management",
        icon   = null
    ) {
        KoinApplication(application = {
            modules(sharedModule(CIO.create()), desktopModule)
        }) {
            LexCoreTheme(darkTheme = false) {
                LexCoreDesktopApp()
            }
        }
    }
}

val desktopModule = module { /* desktop-specific bindings */ }

// ─── Desktop shell ────────────────────────────────────────────────────────────

@Composable
fun LexCoreDesktopApp() {
    val authVm: AuthViewModel = koinViewModel()
    val authState by authVm.state.collectAsState()

    if (!authState.isAuthenticated) {
        DesktopLoginScreen(authVm)
    } else {
        DesktopMainShell(authVm)
    }
}

// ─── Desktop Login ────────────────────────────────────────────────────────────

@Composable
fun DesktopLoginScreen(vm: AuthViewModel) {
    val state by vm.state.collectAsState()
    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape  = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(8.dp),
            modifier = Modifier.width(420.dp)
        ) {
            Column(Modifier.padding(40.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Gavel, null, Modifier.size(32.dp), tint = LexCoreColors.Gold500)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("LexCore", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = LexCoreColors.Navy900)
                        Text("Desktop", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
                    }
                }
                Spacer(Modifier.height(32.dp))
                Text("Sign in", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(value = email, onValueChange = { email = it },
                    label = { Text("Email") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, shape = RoundedCornerShape(10.dp))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = password, onValueChange = { password = it },
                    label = { Text("Password") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, shape = RoundedCornerShape(10.dp))
                Spacer(Modifier.height(24.dp))
                state.error?.let {
                    Surface(color = LexCoreColors.ErrorBg, shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        Text(it, color = LexCoreColors.Error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Button(
                    onClick = { vm.onEvent(AuthEvent.Login(email, password)) },
                    enabled = email.isNotBlank() && password.isNotBlank() && !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                ) {
                    if (state.isLoading) CircularProgressIndicator(Modifier.size(18.dp), Color.White, 2.dp)
                    else Text("Sign in", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ─── Desktop main shell — sidebar + content ───────────────────────────────────

sealed class DesktopScreen {
    object Cases        : DesktopScreen()
    object Clients      : DesktopScreen()
    object Appointments : DesktopScreen()
    object Documents    : DesktopScreen()
    object Settings     : DesktopScreen()
}

@Composable
fun DesktopMainShell(authVm: AuthViewModel) {
    var screen by remember { mutableStateOf<DesktopScreen>(DesktopScreen.Cases) }

    Row(Modifier.fillMaxSize()) {
        // ── Sidebar ──────────────────────────────────────────────────────────
        Surface(
            color = LexCoreColors.Navy900,
            modifier = Modifier.width(240.dp).fillMaxHeight()
        ) {
            Column(Modifier.fillMaxSize().padding(vertical = 16.dp)) {
                // Logo
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Gavel, null, Modifier.size(24.dp), tint = LexCoreColors.Gold500)
                    Spacer(Modifier.width(10.dp))
                    Text("LexCore", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = Color.White)
                }
                Divider(color = Color.White.copy(0.08f), modifier = Modifier.padding(vertical = 8.dp))

                val items = listOf(
                    Triple(Icons.Filled.Folder,       "Cases",        DesktopScreen.Cases),
                    Triple(Icons.Filled.People,       "Clients",      DesktopScreen.Clients),
                    Triple(Icons.Filled.CalendarMonth,"Appointments", DesktopScreen.Appointments),
                    Triple(Icons.Filled.FolderOpen,   "Documents",    DesktopScreen.Documents),
                )
                items.forEach { (icon, label, dest) ->
                    SidebarItem(
                        icon     = icon,
                        label    = label,
                        selected = screen == dest,
                        onClick  = { screen = dest }
                    )
                }

                Spacer(Modifier.weight(1f))

                Divider(color = Color.White.copy(0.08f), modifier = Modifier.padding(vertical = 8.dp))
                SidebarItem(Icons.Outlined.Settings, "Settings", screen == DesktopScreen.Settings) {
                    screen = DesktopScreen.Settings
                }
                SidebarItem(Icons.Filled.Logout, "Sign out", false) {
                    authVm.onEvent(AuthEvent.Logout)
                }
            }
        }

        // ── Main content ─────────────────────────────────────────────────────
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (screen) {
                DesktopScreen.Cases        -> DesktopCasesPane()
                DesktopScreen.Clients      -> DesktopClientsPane()
                DesktopScreen.Appointments -> DesktopAppointmentsPane()
                DesktopScreen.Documents    -> DesktopDocumentsPane()
                DesktopScreen.Settings     -> DesktopSettingsPane()
            }
        }
    }
}

@Composable
private fun SidebarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String, selected: Boolean, onClick: () -> Unit
) {
    val bg    = if (selected) LexCoreColors.Navy700 else Color.Transparent
    val tint  = if (selected) LexCoreColors.Gold500  else Color.White.copy(0.65f)
    val textC = if (selected) Color.White            else Color.White.copy(0.65f)

    Surface(color = bg, shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, Modifier.size(18.dp), tint = tint)
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = textC)
        }
    }
}

// ─── Desktop content panes ────────────────────────────────────────────────────

@Composable
fun DesktopCasesPane() {
    val vm: CaseListViewModel = koinViewModel()
    val state by vm.state.collectAsState()

    Column(Modifier.fillMaxSize()) {
        // Header
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Cases", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("${state.filteredCases.size} active matters",
                        style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
                }
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { vm.onEvent(CaseListEvent.Search(it)) },
                    placeholder   = { Text("Search cases…") },
                    leadingIcon   = { Icon(Icons.Filled.Search, null) },
                    modifier      = Modifier.width(280.dp),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp)
                )
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = { /* open create case dialog */ },
                    colors  = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Case")
                }
            }
        }

        // Cases table
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LexCoreColors.Navy800)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Table header
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        TableHeader("Case #",       0.12f)
                        TableHeader("Title",        0.30f)
                        TableHeader("Client",       0.18f)
                        TableHeader("Practice Area",0.18f)
                        TableHeader("Stage",        0.12f)
                        TableHeader("Priority",     0.10f)
                    }
                    Divider()
                }
                items(state.filteredCases, key = { it.id }) { case ->
                    DesktopCaseRow(case)
                    Divider(color = LexCoreColors.Gray100)
                }
            }
        }
    }
}

@Composable
private fun TableHeader(text: String, fraction: Float) {
    Text(text, modifier = Modifier.fillMaxWidth(fraction),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold, color = LexCoreColors.Gray500)
}

@Composable
private fun DesktopCaseRow(case: Case) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(case.caseNumber, Modifier.fillMaxWidth(0.12f),
            style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray700)
        Text(case.title, Modifier.fillMaxWidth(0.30f),
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
            maxLines = 1)
        Text(case.clientId, Modifier.fillMaxWidth(0.18f),
            style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray700)
        Text(case.practiceArea.name.replace("_"," "), Modifier.fillMaxWidth(0.18f),
            style = MaterialTheme.typography.bodySmall)
        Box(Modifier.fillMaxWidth(0.12f)) {
            val (bg, fg) = when (case.stage) {
                CaseStage.ACTIVE    -> LexCoreColors.Navy100  to LexCoreColors.Navy800
                CaseStage.DISCOVERY -> LexCoreColors.WarningBg to LexCoreColors.Warning
                CaseStage.HEARING   -> Color(0xFFEDE9FE)       to Color(0xFF5B21B6)
                CaseStage.CLOSED    -> LexCoreColors.SuccessBg to LexCoreColors.Success
                else                -> LexCoreColors.Gray100   to LexCoreColors.Gray700
            }
            Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                Text(case.stage.name, color = fg,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
        }
        Box(Modifier.fillMaxWidth()) {
            val color = when (case.priority) {
                CasePriority.URGENT -> LexCoreColors.Error
                CasePriority.HIGH   -> LexCoreColors.Warning
                CasePriority.MEDIUM -> LexCoreColors.Navy600
                CasePriority.LOW    -> LexCoreColors.Gray500
            }
            Text(case.priority.name, color = color,
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable fun DesktopClientsPane() {
    Box(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Clients", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable fun DesktopAppointmentsPane() {
    Box(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Appointments", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable fun DesktopDocumentsPane() {
    Box(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Documents", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable fun DesktopSettingsPane() {
    Box(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}
