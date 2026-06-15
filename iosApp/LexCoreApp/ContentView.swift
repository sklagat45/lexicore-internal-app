// iosApp/LexCoreApp/ContentView.swift

import SwiftUI
import LexCoreShared

// ─── Root content view ────────────────────────────────────────────────────────

struct ContentView: View {
    @StateObject private var authVM = AuthViewModelWrapper()

    var body: some View {
        Group {
            if authVM.isAuthenticated {
                MainTabView(authVM: authVM)
            } else if authVM.mfaRequired {
                MfaView(authVM: authVM)
            } else {
                LoginView(authVM: authVM)
            }
        }
        .animation(.easeInOut, value: authVM.isAuthenticated)
    }
}

// ─── ViewModel bridge: KMP → SwiftUI ObservableObject ────────────────────────

@MainActor
class AuthViewModelWrapper: ObservableObject {
    private let vm: AuthViewModel

    @Published var isAuthenticated: Bool = false
    @Published var mfaRequired:     Bool = false
    @Published var isLoading:        Bool = false
    @Published var error:            String? = nil

    init() {
        vm = AuthViewModel(repo: DIHelper.shared.authRepository)
        // Collect StateFlow via KMP NativeCoroutines or manual polling
        observeState()
    }

    private func observeState() {
        Task {
            for await state in vm.state {
                self.isAuthenticated = state.isAuthenticated
                self.mfaRequired     = state.mfaRequired
                self.isLoading       = state.isLoading
                self.error           = state.error
            }
        }
    }

    func login(email: String, password: String) {
        vm.onEvent(event: AuthEvent.Login(email: email, password: password, mfaCode: nil))
    }

    func verifyMfa(code: String) {
        vm.onEvent(event: AuthEvent.VerifyMfa(code: code))
    }

    func logout() {
        vm.onEvent(event: AuthEvent.Logout())
    }
}

// ─── Login view ───────────────────────────────────────────────────────────────

struct LoginView: View {
    @ObservedObject var authVM: AuthViewModelWrapper
    @State private var email    = ""
    @State private var password = ""
    @State private var showPassword = false

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color("Navy900"), Color("Navy700")],
                startPoint: .top, endPoint: .bottom
            )
            .ignoresSafeArea()

            VStack(spacing: 0) {
                Spacer()

                // Logo
                VStack(spacing: 8) {
                    Image(systemName: "scalemass.fill")
                        .font(.system(size: 48))
                        .foregroundColor(Color("Gold500"))
                    Text("LexCore")
                        .font(.largeTitle.bold())
                        .foregroundColor(.white)
                    Text("Law Firm Management")
                        .font(.subheadline)
                        .foregroundColor(.white.opacity(0.6))
                }
                .padding(.bottom, 40)

                // Login card
                VStack(alignment: .leading, spacing: 16) {
                    Text("Sign in to your account")
                        .font(.headline)
                        .foregroundColor(Color("Navy900"))

                    // Email
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Email").font(.caption).foregroundColor(.secondary)
                        HStack {
                            Image(systemName: "envelope")
                                .foregroundColor(.secondary)
                            TextField("you@firm.com", text: $email)
                                .keyboardType(.emailAddress)
                                .autocapitalization(.none)
                                .autocorrectionDisabled()
                        }
                        .padding()
                        .background(Color(.systemGray6))
                        .cornerRadius(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color(.systemGray4), lineWidth: 0.5))
                    }

                    // Password
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Password").font(.caption).foregroundColor(.secondary)
                        HStack {
                            Image(systemName: "lock")
                                .foregroundColor(.secondary)
                            if showPassword {
                                TextField("Password", text: $password)
                            } else {
                                SecureField("Password", text: $password)
                            }
                            Button(action: { showPassword.toggle() }) {
                                Image(systemName: showPassword ? "eye.slash" : "eye")
                                    .foregroundColor(.secondary)
                            }
                        }
                        .padding()
                        .background(Color(.systemGray6))
                        .cornerRadius(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color(.systemGray4), lineWidth: 0.5))
                    }

                    // Error
                    if let error = authVM.error {
                        HStack {
                            Image(systemName: "exclamationmark.circle.fill")
                            Text(error).font(.caption)
                        }
                        .foregroundColor(.red)
                        .padding(10)
                        .background(Color.red.opacity(0.1))
                        .cornerRadius(8)
                    }

                    // Sign in button
                    Button(action: { authVM.login(email: email, password: password) }) {
                        HStack {
                            if authVM.isLoading {
                                ProgressView().tint(.white)
                            } else {
                                Text("Sign In").fontWeight(.semibold)
                            }
                        }
                        .frame(maxWidth: .infinity)
                        .padding()
                        .background(
                            email.isEmpty || password.isEmpty || authVM.isLoading
                                ? Color.gray : Color("Navy800")
                        )
                        .foregroundColor(.white)
                        .cornerRadius(10)
                    }
                    .disabled(email.isEmpty || password.isEmpty || authVM.isLoading)
                }
                .padding(24)
                .background(Color(.systemBackground))
                .cornerRadius(20)
                .shadow(radius: 10)
                .padding(.horizontal, 24)

                Spacer()
            }
        }
    }
}

// ─── MFA view ─────────────────────────────────────────────────────────────────

struct MfaView: View {
    @ObservedObject var authVM: AuthViewModelWrapper
    @State private var code = ""

    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                Image(systemName: "shield.checkered")
                    .font(.system(size: 60))
                    .foregroundColor(Color("Navy800"))
                Text("Two-Factor Authentication")
                    .font(.title2.bold())
                Text("Enter the 6-digit code from your authenticator app")
                    .font(.subheadline).foregroundColor(.secondary)
                    .multilineTextAlignment(.center)

                TextField("000000", text: $code)
                    .keyboardType(.numberPad)
                    .font(.largeTitle.monospacedDigit())
                    .multilineTextAlignment(.center)
                    .padding()
                    .background(Color(.systemGray6))
                    .cornerRadius(12)
                    .onChange(of: code) { newValue in
                        if newValue.count > 6 { code = String(newValue.prefix(6)) }
                    }

                Button(action: { authVM.verifyMfa(code: code) }) {
                    Text("Verify")
                        .frame(maxWidth: .infinity)
                        .padding()
                        .background(code.count == 6 ? Color("Navy800") : Color.gray)
                        .foregroundColor(.white)
                        .cornerRadius(10)
                        .fontWeight(.semibold)
                }
                .disabled(code.count != 6 || authVM.isLoading)
            }
            .padding()
        }
    }
}

// ─── Main tab view (post-login) ───────────────────────────────────────────────

struct MainTabView: View {
    @ObservedObject var authVM: AuthViewModelWrapper

    var body: some View {
        TabView {
            CasesView()
                .tabItem {
                    Label("Cases", systemImage: "folder.fill")
                }

            ClientsView()
                .tabItem {
                    Label("Clients", systemImage: "person.2.fill")
                }

            AppointmentsView()
                .tabItem {
                    Label("Calendar", systemImage: "calendar")
                }

            SettingsView(authVM: authVM)
                .tabItem {
                    Label("Settings", systemImage: "gear")
                }
        }
        .accentColor(Color("Gold500"))
    }
}

// ─── Cases view ───────────────────────────────────────────────────────────────

struct CasesView: View {
    @StateObject private var vm = CaseListViewModelWrapper()

    var body: some View {
        NavigationStack {
            Group {
                if vm.isLoading {
                    ProgressView("Loading cases…")
                } else if vm.cases.isEmpty {
                    ContentUnavailableView(
                        "No Cases",
                        systemImage: "folder.badge.questionmark",
                        description: Text("Create your first case to get started")
                    )
                } else {
                    List(vm.cases, id: \.id) { case_ in
                        NavigationLink(destination: CaseDetailView(caseId: case_.id)) {
                            CaseRowView(case_: case_)
                        }
                    }
                    .refreshable { await vm.refresh() }
                }
            }
            .navigationTitle("Cases")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(action: {}) {
                        Image(systemName: "plus")
                    }
                }
            }
        }
    }
}

struct CaseRowView: View {
    let case_: CaseModel

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(case_.caseNumber)
                    .font(.caption.monospaced())
                    .foregroundColor(.secondary)
                Spacer()
                StageBadgeView(stage: case_.stage.name)
            }
            Text(case_.title)
                .font(.headline)
                .lineLimit(2)
            Text(case_.practiceArea.name.replacingOccurrences(of: "_", with: " "))
                .font(.caption)
                .foregroundColor(.secondary)
        }
        .padding(.vertical, 4)
    }
}

struct StageBadgeView: View {
    let stage: String

    var badgeColor: Color {
        switch stage {
        case "ACTIVE":    return .blue
        case "DISCOVERY": return .orange
        case "HEARING":   return .purple
        case "JUDGMENT":  return Color("Gold500")
        case "CLOSED":    return .green
        default:          return .gray
        }
    }

    var body: some View {
        Text(stage)
            .font(.caption2.bold())
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(badgeColor.opacity(0.15))
            .foregroundColor(badgeColor)
            .cornerRadius(8)
    }
}

struct CaseDetailView: View {
    let caseId: String
    var body: some View {
        Text("Case detail: \(caseId)")
            .navigationTitle("Case Detail")
    }
}

// ─── Clients, Appointments, Settings stubs ────────────────────────────────────

struct ClientsView: View {
    var body: some View {
        NavigationStack {
            ContentUnavailableView("Clients", systemImage: "person.2.fill",
                description: Text("Client list loads from the KMP repository"))
                .navigationTitle("Clients")
        }
    }
}

struct AppointmentsView: View {
    var body: some View {
        NavigationStack {
            ContentUnavailableView("Appointments", systemImage: "calendar",
                description: Text("Upcoming appointments from the API"))
                .navigationTitle("Appointments")
        }
    }
}

struct SettingsView: View {
    @ObservedObject var authVM: AuthViewModelWrapper

    var body: some View {
        NavigationStack {
            List {
                Section("Account") {
                    Label("Profile", systemImage: "person.circle")
                    Label("Change Password", systemImage: "lock.rotation")
                    Label("Two-Factor Auth", systemImage: "shield.checkered")
                }
                Section {
                    Button(role: .destructive, action: { authVM.logout() }) {
                        Label("Sign out", systemImage: "rectangle.portrait.and.arrow.right")
                    }
                }
            }
            .navigationTitle("Settings")
        }
    }
}

// ─── CaseListViewModel wrapper ────────────────────────────────────────────────

@MainActor
class CaseListViewModelWrapper: ObservableObject {
    @Published var cases:     [CaseModel] = []
    @Published var isLoading: Bool        = true

    // In production: inject via Koin, collect StateFlow
    init() {
        Task { try await Task.sleep(nanoseconds: 1_000_000_000); isLoading = false }
    }

    func refresh() async {
        isLoading = true
        try? await Task.sleep(nanoseconds: 500_000_000)
        isLoading = false
    }
}

// Placeholder model for Swift (actual type comes from LexCoreShared)
struct CaseModel: Identifiable {
    let id, caseNumber, title: String
    let stage: (name: String), practiceArea: (name: String)
}
