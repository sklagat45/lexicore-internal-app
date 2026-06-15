package com.lexcore.android.ui.screens.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexcore.android.ui.components.LexCoreTopBar
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.presentation.viewmodel.AuthEvent
import com.lexcore.presentation.viewmodel.AuthViewModel
import org.koin.compose.koinInject

@Composable
fun SettingsScreen(onLogout: () -> Unit, onBack: () -> Unit, vm: AuthViewModel = koinInject<AuthViewModel>()) {
    var darkMode      by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(true) }
    var biometric     by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { LexCoreTopBar("Settings", onBack = onBack) },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile card
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = LexCoreColors.Navy800, shape = CircleShape, modifier = Modifier.size(56.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("L", style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Lawyer Name", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("lawyer@lexcore.io", style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
                        Spacer(Modifier.height(4.dp))
                        Surface(color = LexCoreColors.Navy100, shape = RoundedCornerShape(8.dp)) {
                            Text("SENIOR LAWYER", style = MaterialTheme.typography.labelSmall,
                                color = LexCoreColors.Navy800,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
            }

            SettingsSection(title = "Preferences") {
                SettingsToggle(
                    icon = Icons.Filled.DarkMode, label = "Dark mode",
                    subtitle = "Use dark theme", checked = darkMode,
                    onCheckedChange = { darkMode = it }
                )
                SettingsDivider()
                SettingsToggle(
                    icon = Icons.Filled.Notifications, label = "Push notifications",
                    subtitle = "Receive case and message alerts", checked = notifications,
                    onCheckedChange = { notifications = it }
                )
                SettingsDivider()
                SettingsToggle(
                    icon = Icons.Filled.Fingerprint, label = "Biometric unlock",
                    subtitle = "Use fingerprint or face ID to unlock", checked = biometric,
                    onCheckedChange = { biometric = it }
                )
            }

            SettingsSection(title = "Security") {
                SettingsRow(icon = Icons.Outlined.Lock,    label = "Change password",   subtitle = "Update your login password") {}
                SettingsDivider()
                SettingsRow(icon = Icons.Outlined.Shield,  label = "Two-factor authentication", subtitle = "Manage your MFA settings") {}
                SettingsDivider()
                SettingsRow(icon = Icons.Outlined.History, label = "Active sessions",   subtitle = "View and revoke sessions") {}
            }

            SettingsSection(title = "About") {
                SettingsRow(icon = Icons.Outlined.Info,       label = "App version",    subtitle = "1.0.0 (Build 1)") {}
                SettingsDivider()
                SettingsRow(icon = Icons.Outlined.Policy,     label = "Privacy policy", subtitle = "View our data practices") {}
                SettingsDivider()
                SettingsRow(icon = Icons.Outlined.Description, label = "Terms of service", subtitle = "Legal terms and conditions") {}
            }

            // Logout
            Card(shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LexCoreColors.ErrorBg)) {
                Row(
                    Modifier.fillMaxWidth().clickable { showLogoutDialog = true }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = LexCoreColors.Error)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Sign out", style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold, color = LexCoreColors.Error)
                        Text("You will be returned to the login screen",
                            style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Error.copy(0.7f))
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon    = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = LexCoreColors.Error) },
            title   = { Text("Sign out?") },
            text    = { Text("You'll need to sign in again to access LexCore.") },
            confirmButton = {
                Button(
                    onClick = { vm.onEvent(AuthEvent.Logout); onLogout() },
                    colors  = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Error)
                ) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = LexCoreColors.Gray500,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(Color.White)) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsToggle(
    icon: ImageVector, label: String, subtitle: String,
    checked: Boolean, onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(color = LexCoreColors.Navy50, shape = RoundedCornerShape(8.dp)) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(18.dp), tint = LexCoreColors.Navy700)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White,
                checkedTrackColor = LexCoreColors.Navy800))
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, label: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(color = LexCoreColors.Navy50, shape = RoundedCornerShape(8.dp)) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(18.dp), tint = LexCoreColors.Navy700)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = LexCoreColors.Gray500)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = LexCoreColors.Gray500)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(Modifier.padding(start = 66.dp), color = LexCoreColors.Gray100)
}
