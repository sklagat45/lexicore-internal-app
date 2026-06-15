import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    android {
        namespace = "com.lexcore.shared"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    val xcf = XCFramework("LexCoreShared")
    listOf(
        iosX64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "LexCoreShared"
            xcf.add(this)
            isStatic = true
            // Export types needed by Swift
            export(libs.decompose)
            export(libs.koin.core)
        }
    }

    jvm("desktop")

    sourceSets {
        // ─── Common ───────────────────────────────────────────────────────────
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)

            // Kotlin
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // Ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.json)

            // SQLDelight
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)

            // Koin
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Decompose Navigation
            implementation(libs.decompose)
            implementation(libs.decompose.extensions.compose)

            // Settings
            implementation(libs.settings.core)
            implementation(libs.settings.coroutines)

            // UUID
            implementation(libs.uuid)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.koin.test)
            implementation(libs.turbine)
            implementation(libs.kotest.assertions)
            implementation(libs.ktor.client.mock)
        }

        // ─── Android ──────────────────────────────────────────────────────────
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.cio)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.koin.android)
            implementation(libs.coil.compose)
            implementation(libs.coil.network)
            implementation(libs.androidx.biometric)
            implementation("androidx.security:security-crypto:1.1.0-alpha06")
            implementation("com.google.firebase:firebase-messaging:24.1.0")
        }

        // ─── iOS ──────────────────────────────────────────────────────────────
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
        }

        // ─── Desktop ──────────────────────────────────────────────────────────
        val desktopMain by getting {
            dependencies {
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.ktor.client.cio)
                implementation(libs.sqldelight.sqlite.driver)
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

sqldelight {
    databases {
        create("LexCoreDatabase") {
            packageName.set("com.lexcore.shared.local.db")
            dialect("app.cash.sqldelight:sqlite-3-35-dialect:2.0.2")
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/schema"))
            verifyMigrations.set(true)
        }
    }
}
