package com.lexcore.util

import kotlinx.coroutines.Dispatchers
import platform.Foundation.*
import platform.Security.*
import platform.UIKit.*
import platform.LocalAuthentication.*
import kotlin.coroutines.CoroutineContext

// ─── Secure Storage — iOS Keychain ───────────────────────────────────────────

actual class SecureStorage {
    private val service = "com.lexcore.app"

    actual suspend fun putString(key: String, value: String) {
        val data = value.encodeToByteArray()
        val nsData = NSData.dataWithBytes(data.refTo(0), data.size.toULong())

        // Delete existing item first (update pattern)
        val deleteQuery = mapOf<Any?, Any>(
            kSecClass       to kSecClassGenericPassword,
            kSecAttrService to service,
            kSecAttrAccount to key
        )
        SecItemDelete(deleteQuery as CFDictionaryRef)

        val addQuery = mapOf<Any?, Any>(
            kSecClass            to kSecClassGenericPassword,
            kSecAttrService      to service,
            kSecAttrAccount      to key,
            kSecValueData        to nsData,
            kSecAttrAccessible   to kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        )
        SecItemAdd(addQuery as CFDictionaryRef, null)
    }

    actual suspend fun getString(key: String): String? {
        val query = mapOf<Any?, Any>(
            kSecClass       to kSecClassGenericPassword,
            kSecAttrService to service,
            kSecAttrAccount to key,
            kSecReturnData  to true,
            kSecMatchLimit  to kSecMatchLimitOne
        )
        val result = CFDictionaryCreateMutable(null, 0, null, null)
        val status = SecItemCopyMatching(query as CFDictionaryRef, result as CFTypeRefVar)
        if (status != errSecSuccess) return null
        val data = result as? NSData ?: return null
        return NSString.create(data, NSUTF8StringEncoding) as? String
    }

    actual suspend fun deleteKey(key: String) {
        val query = mapOf<Any?, Any>(
            kSecClass       to kSecClassGenericPassword,
            kSecAttrService to service,
            kSecAttrAccount to key
        )
        SecItemDelete(query as CFDictionaryRef)
    }

    actual suspend fun clear() {
        val query = mapOf<Any?, Any>(
            kSecClass       to kSecClassGenericPassword,
            kSecAttrService to service
        )
        SecItemDelete(query as CFDictionaryRef)
    }
}

// ─── Push Notifications — APNs ───────────────────────────────────────────────

actual class PushNotificationProvider {
    actual fun requestPermission(onResult: (Boolean) -> Unit) {
        val center = platform.UserNotifications.UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            platform.UserNotifications.UNAuthorizationOptionAlert or
            platform.UserNotifications.UNAuthorizationOptionSound or
            platform.UserNotifications.UNAuthorizationOptionBadge
        ) { granted, _ -> onResult(granted) }
    }

    actual fun registerToken(onToken: (String) -> Unit) {
        // Token delivered via AppDelegate.application(_:didRegisterForRemoteNotificationsWithDeviceToken:)
        // The AppDelegate should call LexCoreApp.shared.onPushToken(token)
        // This is bridged through the iOS AppDelegate.
    }

    actual fun handleNotification(data: Map<String, String>) {
        // Route to the appropriate screen via the iOS coordinator
    }
}

// ─── Biometric Auth — Face ID / Touch ID ─────────────────────────────────────

actual class BiometricAuth {
    actual fun isAvailable(): Boolean {
        val context = LAContext()
        var error: NSError? = null
        return context.canEvaluatePolicy(LAPolicyDeviceOwnerAuthenticationWithBiometrics, error = error.ptr)
    }

    actual fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val context = LAContext()
        context.evaluatePolicy(
            LAPolicyDeviceOwnerAuthenticationWithBiometrics,
            localizedReason = title
        ) { success, error ->
            if (success) onSuccess()
            else onFailure(error?.localizedDescription ?: "Biometric auth failed")
        }
    }
}

// ─── Platform dispatcher ──────────────────────────────────────────────────────

actual val mainDispatcher: CoroutineContext = Dispatchers.Main

// ─── Platform info ────────────────────────────────────────────────────────────

actual object Platform {
    actual val name: String    = "iOS"
    actual val version: String = "iOS ${UIDevice.currentDevice.systemVersion}"
    actual val isDebug: Boolean = NSBundle.mainBundle.objectForInfoDictionaryKey("DEBUG") != null
}
