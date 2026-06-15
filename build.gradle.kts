plugins {
    // Kotlin Multiplatform
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    // Android
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    // Compose Multiplatform
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    // SQLDelight
    alias(libs.plugins.sqldelight) apply false
    // KSP (for SQLDelight code-gen)
    alias(libs.plugins.ksp) apply false
    // Google Services
    alias(libs.plugins.google.services) apply false
}
