pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "LexCoreKMM"

include(":shared")
include(":androidApp")
include(":desktopApp")
// iOS is built via Xcode — iosApp is not a Gradle module
