package com.lexcore.util

import kotlinx.coroutines.Dispatchers
import java.awt.SystemTray
import java.util.prefs.Preferences
import kotlin.coroutines.CoroutineContext

// ─── Secure Storage — OS credential store (JVM) ───────────────────────────────
// Production: use credentials4j (Windows Credential Manager, macOS Keychain,
// SecretService on Linux). For now: java.util.prefs.Preferences (dev fallback).

actual class SecureStorage {
    private val prefs = Preferences.userRoot().node("com/lexcore/secure")

    actual suspend fun putString(key: String, value: String) {
        // In production replace with credentials4j for OS-level security
        prefs.put(key, value)
        prefs.flush()
    }

    actual suspend fun getString(key: String): String? =
        prefs.get(key, null)

    actual suspend fun deleteKey(key: String) {
        prefs.remove(key)
        prefs.flush()
    }

    actual suspend fun clear() {
        prefs.clear()
        prefs.flush()
    }
}

// ─── Push Notifications — OS Desktop Notifications ───────────────────────────

actual class PushNotificationProvider {
    actual fun requestPermission(onResult: (Boolean) -> Unit) {
        // Desktop: check if SystemTray is supported
        onResult(SystemTray.isSupported())
    }

    actual fun registerToken(onToken: (String) -> Unit) {
        // Desktop receives notifications via WebSocket long-poll from
        // the notification service — no push token needed
        onToken("")
    }

    actual fun handleNotification(data: Map<String, String>) {
        if (!SystemTray.isSupported()) return
        // Show OS notification via TrayIcon.displayMessage
        val tray = SystemTray.getSystemTray()
        val trayIcon = tray.trayIcons.firstOrNull() ?: return
        trayIcon.displayMessage(
            data["title"] ?: "LexCore",
            data["body"] ?: "",
            java.awt.TrayIcon.MessageType.INFO
        )
    }
}

// ─── Biometric Auth — No-op on Desktop ───────────────────────────────────────

actual class BiometricAuth {
    actual fun isAvailable(): Boolean = false

    actual fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) = onFailure("Biometric authentication not available on Desktop")
}

// ─── Platform dispatcher ──────────────────────────────────────────────────────

actual val mainDispatcher: CoroutineContext = Dispatchers.Main

// ─── Platform info ────────────────────────────────────────────────────────────

actual object Platform {
    actual val name: String    = "Desktop"
    actual val version: String = "${System.getProperty("os.name")} ${System.getProperty("os.version")}"
    actual val isDebug: Boolean = System.getProperty("app.debug") == "true"
}
