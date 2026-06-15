// iosApp/LexCoreApp/App.swift
// Swift entry point — consumes KMP shared module via LexCoreShared.xcframework

import SwiftUI
import LexCoreShared

@main
struct LexCoreApp: App {

    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    init() {
        // Initialise Koin with iOS-specific module
        KoinInitKt.doInitKoin()
        // Configure base URL for the environment
        LexCoreConfig.shared.baseUrl    = "https://api.lexcore.io"
        LexCoreConfig.shared.wsBaseUrl  = "wss://api.lexcore.io"
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .accentColor(Color("NavyAccent"))
        }
    }
}

// ─── AppDelegate ──────────────────────────────────────────────────────────────

class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        // Register for remote notifications
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    // APNs token received — register with LexCore notification service
    func application(_ application: UIApplication,
                     didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        let token = deviceToken.map { String(format: "%02.2hhx", $0) }.joined()
        // Register token via NotificationApiService
        print("[APNs] Token: \(token)")
    }

    func application(_ application: UIApplication,
                     didFailToRegisterForRemoteNotificationsWithError error: Error) {
        print("[APNs] Failed to register: \(error.localizedDescription)")
    }
}

extension AppDelegate: UNUserNotificationCenterDelegate {
    // Handle foreground notifications
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        return [.banner, .sound, .badge]
    }

    // Handle notification tap — deep link into the app
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        let userInfo = response.notification.request.content.userInfo
        if let caseId = userInfo["caseId"] as? String {
            // Post deep-link notification to SwiftUI navigation
            NotificationCenter.default.post(
                name: .lexcoreDeepLink,
                object: nil,
                userInfo: ["caseId": caseId]
            )
        }
    }
}

extension Notification.Name {
    static let lexcoreDeepLink = Notification.Name("lexcoreDeepLink")
}
