package com.lexcore.android.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.presentation.viewmodel.AuthEvent
import com.lexcore.presentation.viewmodel.AuthViewModel
import org.koin.compose.koinInject

// ─── Login Screen ─────────────────────────────────────────────────────────────

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onMfaRequired:  () -> Unit,
    vm: AuthViewModel = koinInject()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isAuthenticated, state.mfaRequired) {
        when {
            state.isAuthenticated -> onLoginSuccess()
            state.mfaRequired     -> onMfaRequired()
        }
    }

    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pwVisible by remember { mutableStateOf(false) }
    var forgotDialog by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(LexCoreColors.Navy900, LexCoreColors.Navy700))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo / Brand
            Spacer(Modifier.height(32.dp))
            Icon(
                imageVector = Icons.Filled.Gavel,
                contentDescription = "LexCore",
                modifier = Modifier.size(56.dp),
                tint = LexCoreColors.Gold500
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "LexCore",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                "Law Firm Management",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(48.dp))

            // Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(24.dp)) {
                    Text(
                        "Sign in to your account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LexCoreColors.Navy900
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Welcome back",
                        style = MaterialTheme.typography.bodySmall,
                        color = LexCoreColors.Gray500
                    )
                    Spacer(Modifier.height(24.dp))

                    // Email
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        leadingIcon = { Icon(Icons.Outlined.Email, null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(Modifier.height(16.dp))

                    // Password
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                        trailingIcon = {
                            IconButton(onClick = { pwVisible = !pwVisible }) {
                                Icon(
                                    if (pwVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            vm.onEvent(AuthEvent.Login(email, password))
                        }),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Forgot password
                    TextButton(
                        onClick = { forgotDialog = true },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Forgot password?", color = LexCoreColors.Navy600)
                    }

                    // Error
                    AnimatedVisibility(visible = state.error != null) {
                        Surface(
                            color = LexCoreColors.ErrorBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                state.error ?: "",
                                color = LexCoreColors.Error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Sign in button
                    Button(
                        onClick = { vm.onEvent(AuthEvent.Login(email, password)) },
                        enabled = email.isNotBlank() && password.isNotBlank() && !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Sign In", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Forgot password dialog
    if (forgotDialog) {
        var fpEmail by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { forgotDialog = false },
            title = { Text("Reset password") },
            text = {
                Column {
                    Text("Enter your email to receive a reset link.")
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fpEmail, onValueChange = { fpEmail = it },
                        label = { Text("Email") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.onEvent(AuthEvent.Login(fpEmail, ""))
                    forgotDialog = false
                }) { Text("Send reset link") }
            },
            dismissButton = {
                TextButton(onClick = { forgotDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// ─── MFA Screen ───────────────────────────────────────────────────────────────

@Composable
fun MfaScreen(
    onVerified: () -> Unit,
    onBack:     () -> Unit,
    vm: AuthViewModel = koinInject()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onVerified()
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(LexCoreColors.Navy900, LexCoreColors.Navy700)))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.Shield, null, Modifier.size(56.dp), tint = LexCoreColors.Gold500)
            Spacer(Modifier.height(16.dp))
            Text("Two-Factor Authentication", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text("Enter the 6-digit code from your authenticator app",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(0.7f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(
                        value = code, onValueChange = { if (it.length <= 6) code = it },
                        label = { Text("6-digit code") },
                        leadingIcon = { Icon(Icons.Filled.Pin, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { vm.onEvent(AuthEvent.VerifyMfa(code)) },
                        enabled = code.length == 6 && !state.isLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LexCoreColors.Navy800)
                    ) {
                        if (state.isLoading) CircularProgressIndicator(Modifier.size(20.dp), Color.White, 2.dp)
                        else Text("Verify", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onBack) { Text("Back to login") }
                }
            }
        }
    }
}
