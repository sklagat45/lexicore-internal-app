package com.lexcore.util

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import org.koin.core.context.GlobalContext
import kotlin.coroutines.CoroutineContext

// ─── Android Activity Provider to decouple shared module from androidApp ─────

object AndroidActivityProvider {
    var currentActivity: Activity? = null
}

// ─── Secure Storage — Android Keystore + EncryptedSharedPreferences ──────────

actual class SecureStorage {
    private val context: Context get() = GlobalContext.get().get()

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "lexcore_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    actual suspend fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    actual suspend fun getString(key: String): String? = prefs.getString(key, null)

    actual suspend fun deleteKey(key: String) {
        prefs.edit().remove(key).apply()
    }

    actual suspend fun clear() {
        prefs.edit().clear().apply()
    }
}

// ─── Push Notifications — Firebase Cloud Messaging ───────────────────────────

actual class PushNotificationProvider {
    actual fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        // On Android 13+ POST_NOTIFICATIONS permission needed.
        // Handled by accompanist-permissions in the UI layer.
        onResult(true)
    }

    actual fun registerToken(onToken: (token: String) -> Unit) {
        com.google.firebase.messaging.FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> onToken(token) }
            .addOnFailureListener { onToken("") }
    }

    actual fun handleNotification(data: Map<String, String>) {
        // Routed from LexCoreFirebaseMessagingService.onMessageReceived
        // Deep-link to the relevant case / message / appointment
    }
}

// ─── Biometric Auth — BiometricPrompt ────────────────────────────────────────

actual class BiometricAuth {
    private val context: Context get() = GlobalContext.get().get()

    actual fun isAvailable(): Boolean {
        val bm = BiometricManager.from(context)
        return bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    actual fun authenticate(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (reason: String) -> Unit
    ) {
        val activity = AndroidActivityProvider.currentActivity as? FragmentActivity ?: run {
            onFailure("No foreground activity")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
                override fun onAuthenticationError(code: Int, msg: CharSequence) = onFailure(msg.toString())
                override fun onAuthenticationFailed() = onFailure("Authentication failed")
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}

// ─── Platform dispatcher ──────────────────────────────────────────────────────

actual val mainDispatcher: CoroutineContext = Dispatchers.Main

// ─── Platform info ────────────────────────────────────────────────────────────

actual object Platform {
    actual val name: String    = "Android"
    actual val version: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    actual val isDebug: Boolean by lazy {
        try {
            val context = org.koin.core.context.GlobalContext.get().get<android.content.Context>()
            (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        } catch (e: Exception) {
            false
        }
    }
}
