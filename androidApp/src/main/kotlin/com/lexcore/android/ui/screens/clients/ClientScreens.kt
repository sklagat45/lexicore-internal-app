package com.lexcore.android.ui.screens.clients

import androidx.compose.foundation.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexcore.android.ui.components.*
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.Client
import com.lexcore.presentation.viewmodel.ClientListViewModel
import org.koin.compose.koinInject

// ─── Client List ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientListScreen(
    onClientClick: (String) -> Unit,
    onCreateClient: () -> Unit,
    onBack: () -> Unit,
    vm: ClientListViewModel = koinInject<ClientListViewModel>()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Column {
                LexCoreTopBar("Clients", onBack = onBack)
                SearchBar(
                    query         = state.searchQuery,
                    onQueryChange = { vm.search(it) },
                    onSearch      = {},
                    active        = false,
                    onActiveChange = {},
                    placeholder   = { Text("Search clients…") },
                    leadingIcon   = { Icon(Icons.Filled.Search, null) },
                    modifier      = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                ) {}
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClient,
                containerColor = LexCoreColors.Navy800,
                contentColor   = Color.White
            ) { Icon(Icons.Filled.PersonAdd, "Add client") }
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        when {
            state.isLoading -> LoadingScreen()
            state.filtered.isEmpty() -> EmptyState(
                icon     = Icons.Outlined.PersonOff,
                title    = "No clients found",
                subtitle = if (state.searchQuery.isNotBlank()) "Try a different search" else "Add your first client",
                action   = { Button(onClick = onCreateClient) { Text("Add client") } }
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top   = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 80.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("${state.filtered.size} clients",
                        style = MaterialTheme.typography.labelMedium,
                        color = LexCoreColors.Gray500,
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                items(state.filtered, key = { it.id }) { client ->
                    ClientCard(client = client, onClick = { onClientClick(client.id) })
                }
            }
        }
    }
}

@Composable
fun ClientCard(client: Client, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape   = RoundedCornerShape(14.dp),
        colors  = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            // Avatar initial
            Surface(
                color  = LexCoreColors.Navy800,
                shape  = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        client.fullName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(client.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(client.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = LexCoreColors.Gray500,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (client.idVerified) {
                        Surface(color = LexCoreColors.SuccessBg, shape = RoundedCornerShape(8.dp)) {
                            Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Verified, null, Modifier.size(10.dp), tint = LexCoreColors.Success)
                                Spacer(Modifier.width(3.dp))
                                Text("Verified", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Success)
                            }
                        }
                    }
                    if (client.portalAccessEnabled) {
                        Surface(color = LexCoreColors.Navy50, shape = RoundedCornerShape(8.dp)) {
                            Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Language, null, Modifier.size(10.dp), tint = LexCoreColors.Navy700)
                                Spacer(Modifier.width(3.dp))
                                Text("Portal", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Navy700)
                            }
                        }
                    }
                }
            }

            Icon(Icons.Filled.ChevronRight, null, tint = LexCoreColors.Gray500)
        }
    }
}

// ─── Client Detail ────────────────────────────────────────────────────────────

@Composable
fun ClientDetailScreen(clientId: String, onBack: () -> Unit) {
    Scaffold(
        topBar = { LexCoreTopBar("Client Profile", onBack = onBack) },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile header
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(Color.White)) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(color = LexCoreColors.Navy800, shape = CircleShape, modifier = Modifier.size(72.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("C", style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Client Name", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("client@example.com", style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {}) {
                            Icon(Icons.Filled.Phone, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call")
                        }
                        Button(onClick = {},
                            colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)) {
                            Icon(Icons.Filled.Email, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Email")
                        }
                    }
                }
            }

            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    DetailRow(Icons.Outlined.Badge,        "Client ID",    clientId)
                    DetailRow(Icons.Outlined.Language,     "Language",     "English")
                    DetailRow(Icons.Outlined.VerifiedUser, "ID Verified",  "Yes")
                    DetailRow(Icons.Outlined.LockOpen,     "Portal Access","Enabled")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = LexCoreColors.Navy600)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ─── Create Client ────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateClientScreen(onCreated: () -> Unit, onBack: () -> Unit) {
    var firstName   by remember { mutableStateOf("") }
    var lastName    by remember { mutableStateOf("") }
    var email       by remember { mutableStateOf("") }
    var phone       by remember { mutableStateOf("") }
    var address     by remember { mutableStateOf("") }
    var gdprConsent by remember { mutableStateOf(false) }
    var isCreating  by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { LexCoreTopBar("New Client", onBack = onBack) },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Personal Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = firstName, onValueChange = { firstName = it },
                            label = { Text("First name *") }, modifier = Modifier.weight(1f),
                            singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(value = lastName, onValueChange = { lastName = it },
                            label = { Text("Last name *") }, modifier = Modifier.weight(1f),
                            singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it },
                        label = { Text("Email *") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it },
                        label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it },
                        label = { Text("Address") }, modifier = Modifier.fillMaxWidth(),
                        minLines = 2, shape = RoundedCornerShape(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = gdprConsent, onCheckedChange = { gdprConsent = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Client consents to data processing (GDPR)",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                onClick = { isCreating = true /* vm.createClient(...) */ },
                enabled = firstName.isNotBlank() && lastName.isNotBlank() && email.isNotBlank() && gdprConsent && !isCreating,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
            ) {
                if (isCreating) CircularProgressIndicator(Modifier.size(20.dp), Color.White, 2.dp)
                else Text("Create Client", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
