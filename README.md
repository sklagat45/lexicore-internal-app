# LexCore KMM — Kotlin Multiplatform Mobile

Complete mobile and desktop application for the LexCore Law Firm Management System.  
Targets **Android**, **iOS**, and **Desktop (macOS / Windows / Linux)** from a single shared Kotlin codebase.

---

## Architecture

```
lexcore-kmm/
├── shared/               ← ~70% shared Kotlin code (commonMain)
│   ├── domain/           Use cases, domain models, repository interfaces
│   ├── data/
│   │   ├── remote/       Ktor HTTP client, API services, WebSocket client
│   │   ├── local/        SQLDelight schema (.sq) + offline repositories
│   │   └── repository/   Offline-first repository implementations
│   ├── presentation/     ViewModels (StateFlow, coroutines)
│   ├── di/               Koin modules (commonMain)
│   └── util/             expect/actual: SecureStorage, PushNotifications, BiometricAuth
├── androidApp/           Jetpack Compose UI + Navigation Compose
├── iosApp/               SwiftUI + KMP Swift interop bridge
├── desktopApp/           Compose Multiplatform (JVM) + sidebar shell
└── fastlane/             CI/CD automation (Fastlane)
```

### Layer rules
- **Presentation → Domain ← Data** — dependencies only flow inward
- Domain layer has zero platform imports
- ViewModels live in `commonMain`; UI is platform-native

---

## Tech stack

| Layer                | Technology                                  |
|----------------------|---------------------------------------------|
| Shared logic         | Kotlin Multiplatform 2.0                    |
| Networking           | Ktor Client 3.x (CIO engine)                |
| Local DB             | SQLDelight 2.x + SQLCipher                  |
| Dependency injection | Koin Multiplatform 4.x                      |
| Async                | Kotlin Coroutines + StateFlow               |
| Android UI           | Jetpack Compose + Material3                  |
| iOS UI               | SwiftUI (iOS 16+)                           |
| Desktop UI           | Compose Multiplatform (JVM)                 |
| Video                | LiveKit (Android / Swift / JVM SDKs)        |
| Push (Android)       | Firebase Cloud Messaging                    |
| Push (iOS)           | Apple Push Notification service (APNs)      |
| Build                | Gradle 8 (Kotlin DSL)                       |
| CI/CD                | GitHub Actions + Fastlane                   |

---

## Prerequisites

| Tool         | Version   |
|--------------|-----------|
| JDK          | 17+       |
| Android SDK  | API 35    |
| Xcode        | 16+       |
| Kotlin       | 2.0.21    |
| Gradle       | 8.9+      |

---

## Quick start

### Clone and configure
```bash
git clone https://github.com/lexcore/lexcore-kmm.git
cd lexcore-kmm

# Configure backend URL
# Edit shared/src/commonMain/kotlin/com/lexcore/data/remote/api/HttpClient.kt
# Set LexCoreConfig.baseUrl = "https://your-api.lexcore.io"
```

### Run Android
```bash
./gradlew :androidApp:installDebug
# or open in Android Studio and run the 'androidApp' configuration
```

### Run Desktop
```bash
./gradlew :desktopApp:run
```

### Build iOS XCFramework (then open Xcode)
```bash
./gradlew :shared:assembleXCFramework
# Open iosApp/LexCoreApp.xcodeproj in Xcode
# Build and run on simulator or device
```

---

## Environment variables

Set in your CI secrets or local `local.properties`:

```
LEXCORE_API_URL=https://api.lexcore.io
LEXCORE_WS_URL=wss://api.lexcore.io
KEYSTORE_FILE=path/to/release.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=...
KEY_PASSWORD=...
PLAY_STORE_JSON_KEY=...        # base64-encoded service account JSON
IOS_CERTIFICATE_P12=...        # base64-encoded p12
MATCH_PASSWORD=...
MATCH_GIT_URL=...
ASC_KEY_ID=...
ASC_ISSUER=...
ASC_PRIVATE_KEY=...
```

---

## Running tests

```bash
# All shared KMM tests (runs on JVM — no device needed)
./gradlew :shared:allTests

# Android unit tests
./gradlew :androidApp:testDebugUnitTest

# Specific test class
./gradlew :shared:testDebugUnitTest --tests "com.lexcore.test.AuthViewModelTest"
```

---

## API compatibility

This app is built to work with the **LexCore Spring Boot backend v2.0**.

All API service classes in `shared/src/commonMain/kotlin/com/lexcore/data/remote/api/ApiServices.kt`
map 1:1 to the backend routes defined in `gateway/src/main/resources/application.yml`.

| KMM Service          | Backend service       | Base path               |
|----------------------|-----------------------|-------------------------|
| `AuthApiService`     | auth-service          | `/api/v1/auth`          |
| `CaseApiService`     | case-service          | `/api/v1/cases`         |
| `ClientApiService`   | client-service        | `/api/v1/clients`       |
| `ChatApiService`     | chat-service          | `/api/v1/chat`          |
| `DocumentApiService` | document-service      | `/api/v1/documents`     |
| `VideoApiService`    | video-service         | `/api/v1/video`         |
| WebSocket client     | chat-service (STOMP)  | `/api/v1/ws/websocket`  |

---

## Deployment

### Android
```bash
bundle exec fastlane android beta      # → Play Store internal track
bundle exec fastlane android release   # → Promote to production (10% rollout)
bundle exec fastlane android rollout percentage:1.0  # → 100%
```

### iOS
```bash
bundle exec fastlane ios beta          # → TestFlight
bundle exec fastlane ios release       # → App Store review
```

### Desktop
```bash
./gradlew :desktopApp:packageDmg       # macOS .dmg
./gradlew :desktopApp:packageMsi       # Windows .msi
./gradlew :desktopApp:packageDeb       # Linux .deb
```

---

## License

Copyright © 2025 LexCore. All rights reserved.
