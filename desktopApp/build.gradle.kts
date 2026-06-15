import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(compose.desktop.currentOs)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.koin.compose)
                implementation(libs.koin.compose.viewmodel)
                implementation(libs.ktor.client.cio)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.lexcore.desktop.DesktopAppKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName    = "LexCore"
            packageVersion = "1.0.0"
            description    = "LexCore Law Firm Management System"
            copyright      = "© 2025 LexCore. All rights reserved."
            vendor         = "LexCore"

            macOS {
                bundleID      = "io.lexcore.desktop"
                appStore      = false
                iconFile.set(project.file("icons/AppIcon.icns"))
            }
            windows {
                iconFile.set(project.file("icons/AppIcon.ico"))
                menuGroup   = "LexCore"
                shortcut    = true
                perUserInstall = true
            }
            linux {
                iconFile.set(project.file("icons/AppIcon.png"))
                menuGroup   = "Office"
            }
        }

        buildTypes.release.proguard {
            obfuscate.set(false)
            configurationFiles.from(project.file("proguard-rules.pro"))
        }
    }
}
