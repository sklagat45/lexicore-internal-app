package com.lexcore.android

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.lexcore.android.ui.LexCoreApp
import com.lexcore.android.ui.theme.LexCoreTheme
import com.lexcore.di.sharedModule
import io.ktor.client.engine.cio.*
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

// ─── Application ──────────────────────────────────────────────────────────────

class LexCoreApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Track foreground activity for biometric auth
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity)  { 
                currentActivity = a 
                com.lexcore.util.AndroidActivityProvider.currentActivity = a
            }
            override fun onActivityStopped(a: Activity)  { 
                if (currentActivity == a) {
                    currentActivity = null
                    com.lexcore.util.AndroidActivityProvider.currentActivity = null
                }
            }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityResumed(a: Activity)  = Unit
            override fun onActivityPaused(a: Activity)   = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })

        // Koin DI
        startKoin {
            androidContext(this@LexCoreApp)
            modules(
                sharedModule(CIO.create()),
                androidModule
            )
        }
    }

    companion object {
        lateinit var instance: LexCoreApp
            private set
        var currentActivity: Activity? = null
    }
}

// Android-specific Koin module (WorkManager sync, FCM service binding)
val androidModule = module {
    single { SyncManager(get()) }
}

// ─── MainActivity ─────────────────────────────────────────────────────────────

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            LexCoreTheme {
                LexCoreApp()
            }
        }
    }
}
