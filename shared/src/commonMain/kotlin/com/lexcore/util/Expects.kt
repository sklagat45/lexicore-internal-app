package com.lexcore.util

import kotlin.coroutines.CoroutineContext

// ─── Secure Storage (expect) ──────────────────────────────────────────────────
// Android: EncryptedSharedPreferences backed by Android Keystore
// iOS:     iOS Keychain via Security framework
// Desktop: OS credential store (Keychain/Credential Manager/libsecret)

expect class SecureStorage() {
    suspend fun putString(key: String, value: String)
    suspend fun getString(key: String): String?
    suspend fun deleteKey(key: String)
    suspend fun clear()
}

// ─── Push Notifications (expect) ─────────────────────────────────────────────
// Android: Firebase Cloud Messaging (FCM)
// iOS:     Apple Push Notification service (APNs)
// Desktop: OS notification (java.awt.SystemTray / NSUserNotificationCenter)

expect class PushNotificationProvider() {
    fun requestPermission(onResult: (granted: Boolean) -> Unit)
    fun registerToken(onToken: (token: String) -> Unit)
    fun handleNotification(data: Map<String, String>)
}

// ─── Biometric Auth (expect) ──────────────────────────────────────────────────
// Android: BiometricPrompt
// iOS:     LocalAuthentication (Face ID / Touch ID)
// Desktop: No-op (password used instead)

expect class BiometricAuth() {
    fun isAvailable(): Boolean
    fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (reason: String) -> Unit
    )
}

// ─── Platform Dispatcher ──────────────────────────────────────────────────────

expect val mainDispatcher: CoroutineContext

// ─── Platform Info ────────────────────────────────────────────────────────────

expect object Platform {
    val name: String        // "Android", "iOS", "Desktop"
    val version: String     // OS version string
    val isDebug: Boolean
}
