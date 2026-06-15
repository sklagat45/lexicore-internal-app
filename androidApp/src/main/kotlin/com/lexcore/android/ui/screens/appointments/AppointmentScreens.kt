package com.lexcore.android.ui.screens.appointments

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
import com.lexcore.domain.model.*
import com.lexcore.presentation.viewmodel.*
import kotlinx.datetime.*
import org.koin.compose.koinInject

// ─── Appointments Screen ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    onBookAppointment: () -> Unit,
    onBack: () -> Unit,
    vm: AppointmentViewModel = koinInject<AppointmentViewModel>()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { LexCoreTopBar("Appointments", onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onBookAppointment,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Book Appointment") },
                containerColor = LexCoreColors.Navy800,
                contentColor = Color.White
            )
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        when {
            state.isLoading -> LoadingScreen()
            state.appointments.isEmpty() -> EmptyState(
                icon = Icons.Outlined.CalendarMonth,
                title = "No appointments",
                subtitle = "Book a consultation to get started",
                action = { Button(onClick = onBookAppointment) { Text("Book now") } }
            )
            else -> {
                val now = Clock.System.now()
                val upcoming = state.appointments.filter { it.startsAt > now && it.status != AppointmentStatus.CANCELLED }
                val past     = state.appointments.filter { it.startsAt <= now || it.status == AppointmentStatus.COMPLETED }

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = padding.calculateTopPadding() + 12.dp,
                        bottom = padding.calculateBottomPadding() + 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (upcoming.isNotEmpty()) {
                        item {
                            SectionHeader("Upcoming", upcoming.size)
                        }
                        items(upcoming, key = { it.id }) { appt ->
                            AppointmentCard(
                                appointment = appt,
                                onCancel = { vm.cancel(appt.id, "Cancelled by user") }
                            )
                        }
                    }
                    if (past.isNotEmpty()) {
                        item { SectionHeader("Past", past.size) }
                        items(past, key = { it.id }) { appt ->
                            AppointmentCard(appointment = appt, onCancel = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold, color = LexCoreColors.Navy900)
        Spacer(Modifier.width(8.dp))
        Surface(color = LexCoreColors.Navy100, shape = RoundedCornerShape(10.dp)) {
            Text("$count", style = MaterialTheme.typography.labelSmall,
                color = LexCoreColors.Navy800,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
        }
    }
}

@Composable
fun AppointmentCard(appointment: Appointment, onCancel: (() -> Unit)?) {
    val dt = appointment.startsAt.toLocalDateTime(TimeZone.currentSystemDefault())
    val isPast = appointment.startsAt <= Clock.System.now()

    Card(
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp)) {
            // Date badge
            Surface(
                color = if (isPast) LexCoreColors.Gray100 else LexCoreColors.Navy800,
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        dt.month.name.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPast) LexCoreColors.Gray500 else Color.White.copy(0.7f)
                    )
                    Text(
                        dt.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isPast) LexCoreColors.Gray700 else Color.White
                    )
                    Text(
                        "${dt.hour.toString().padStart(2,'0')}:${dt.minute.toString().padStart(2,'0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPast) LexCoreColors.Gray500 else LexCoreColors.Gold500
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(appointment.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, Modifier.size(12.dp), tint = LexCoreColors.Gray500)
                    Spacer(Modifier.width(3.dp))
                    Text("${appointment.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
                }
                Spacer(Modifier.height(8.dp))

                // Status chip
                val (statusBg, statusFg) = when (appointment.status) {
                    AppointmentStatus.CONFIRMED  -> LexCoreColors.SuccessBg to LexCoreColors.Success
                    AppointmentStatus.PENDING    -> LexCoreColors.WarningBg to LexCoreColors.Warning
                    AppointmentStatus.COMPLETED  -> LexCoreColors.Gray100   to LexCoreColors.Gray700
                    AppointmentStatus.CANCELLED  -> LexCoreColors.ErrorBg   to LexCoreColors.Error
                    AppointmentStatus.NO_SHOW    -> LexCoreColors.ErrorBg   to LexCoreColors.Error
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                        Text(appointment.status.name, style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                    if (appointment.videoRoomId != null) {
                        Surface(color = LexCoreColors.Navy100, shape = RoundedCornerShape(8.dp)) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.VideoCall, null, Modifier.size(10.dp), tint = LexCoreColors.Navy700)
                                Spacer(Modifier.width(3.dp))
                                Text("Video", style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Navy700)
                            }
                        }
                    }
                }

                if (onCancel != null && !isPast) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = onCancel,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Cancel appointment", style = MaterialTheme.typography.labelSmall,
                            color = LexCoreColors.Error)
                    }
                }
            }
        }
    }
}

// ─── Book Appointment Screen ──────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookAppointmentScreen(onBooked: () -> Unit, onBack: () -> Unit, vm: AppointmentViewModel = koinInject<AppointmentViewModel>()) {
    var title       by remember { mutableStateOf("") }
    var lawyerId    by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var duration    by remember { mutableIntStateOf(60) }

    Scaffold(
        topBar = { LexCoreTopBar("Book Appointment", onBack = onBack) },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Appointment Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = title, onValueChange = { title = it },
                        label = { Text("Title *") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = lawyerId, onValueChange = { lawyerId = it },
                        label = { Text("Lawyer ID *") }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = description, onValueChange = { description = it },
                        label = { Text("Description") }, modifier = Modifier.fillMaxWidth(),
                        minLines = 3, shape = RoundedCornerShape(10.dp))

                    // Duration selector
                    Column {
                        Text("Duration", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 60, 90, 120).forEach { d ->
                                FilterChip(
                                    selected = duration == d,
                                    onClick  = { duration = d },
                                    label    = { Text("${d}min") }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { /* vm.bookAppointment(...); onBooked() */ },
                enabled = title.isNotBlank() && lawyerId.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
            ) { Text("Confirm Booking", fontWeight = FontWeight.SemiBold) }
        }
    }
}
