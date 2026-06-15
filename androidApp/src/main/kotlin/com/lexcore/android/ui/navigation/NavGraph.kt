package com.lexcore.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.*
import androidx.navigation.compose.*
import com.lexcore.android.ui.screens.auth.LoginScreen
import com.lexcore.android.ui.screens.auth.MfaScreen
import com.lexcore.android.ui.screens.cases.CaseDetailScreen
import com.lexcore.android.ui.screens.cases.CaseListScreen
import com.lexcore.android.ui.screens.cases.CreateCaseScreen
import com.lexcore.android.ui.screens.chat.ChatScreen
import com.lexcore.android.ui.screens.appointments.AppointmentsScreen
import com.lexcore.android.ui.screens.appointments.BookAppointmentScreen
import com.lexcore.android.ui.screens.clients.ClientDetailScreen
import com.lexcore.android.ui.screens.clients.ClientListScreen
import com.lexcore.android.ui.screens.clients.CreateClientScreen
import com.lexcore.android.ui.screens.documents.DocumentsScreen
import com.lexcore.android.ui.screens.video.VideoRoomScreen
import com.lexcore.android.ui.screens.settings.SettingsScreen

// ─── Route definitions ────────────────────────────────────────────────────────

object Routes {
    // Auth
    const val LOGIN        = "login"
    const val MFA          = "mfa"

    // Main tabs
    const val CASES        = "cases"
    const val CLIENTS      = "clients"
    const val APPOINTMENTS = "appointments"
    const val SETTINGS     = "settings"

    // Detail screens
    const val CASE_DETAIL     = "cases/{caseId}"
    const val CASE_CHAT       = "cases/{caseId}/chat"
    const val CASE_DOCUMENTS  = "cases/{caseId}/documents"
    const val CREATE_CASE     = "cases/create"
    const val CLIENT_DETAIL   = "clients/{clientId}"
    const val CREATE_CLIENT   = "clients/create"
    const val BOOK_APPOINTMENT = "appointments/book"
    const val VIDEO_ROOM       = "video/{roomId}"

    // Helpers
    fun caseDetail(id: String)    = "cases/$id"
    fun caseChat(id: String)      = "cases/$id/chat"
    fun caseDocs(id: String)      = "cases/$id/documents"
    fun clientDetail(id: String)  = "clients/$id"
    fun videoRoom(roomId: String) = "video/$roomId"
}

// ─── Root nav graph ───────────────────────────────────────────────────────────

@Composable
fun LexCoreNavGraph(
    navController: NavHostController,
    isAuthenticated: Boolean,
    startDestination: String = if (isAuthenticated) Routes.CASES else Routes.LOGIN
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // ── Auth ──────────────────────────────────────────────────────────────
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.CASES) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onMfaRequired = { navController.navigate(Routes.MFA) }
            )
        }

        composable(Routes.MFA) {
            MfaScreen(
                onVerified = {
                    navController.navigate(Routes.CASES) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Cases ─────────────────────────────────────────────────────────────
        composable(Routes.CASES) {
            CaseListScreen(
                onCaseClick    = { caseId -> navController.navigate(Routes.caseDetail(caseId)) },
                onCreateCase   = { navController.navigate(Routes.CREATE_CASE) },
                onNavToClients = { navController.navigate(Routes.CLIENTS) },
                onNavToAppts   = { navController.navigate(Routes.APPOINTMENTS) },
                onNavToSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.CREATE_CASE) {
            CreateCaseScreen(
                onCreated = { caseId ->
                    navController.navigate(Routes.caseDetail(caseId)) {
                        popUpTo(Routes.CREATE_CASE) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.CASE_DETAIL,
            arguments = listOf(navArgument("caseId") { type = NavType.StringType })
        ) { backStack ->
            val caseId = backStack.arguments?.getString("caseId") ?: return@composable
            CaseDetailScreen(
                caseId       = caseId,
                onBack       = { navController.popBackStack() },
                onOpenChat   = { navController.navigate(Routes.caseChat(caseId)) },
                onOpenDocs   = { navController.navigate(Routes.caseDocs(caseId)) },
                onStartVideo = { roomId -> navController.navigate(Routes.videoRoom(roomId)) }
            )
        }

        composable(
            route = Routes.CASE_CHAT,
            arguments = listOf(navArgument("caseId") { type = NavType.StringType })
        ) { backStack ->
            val caseId = backStack.arguments?.getString("caseId") ?: return@composable
            ChatScreen(caseId = caseId, onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.CASE_DOCUMENTS,
            arguments = listOf(navArgument("caseId") { type = NavType.StringType })
        ) { backStack ->
            val caseId = backStack.arguments?.getString("caseId") ?: return@composable
            DocumentsScreen(caseId = caseId, onBack = { navController.popBackStack() })
        }

        // ── Clients ───────────────────────────────────────────────────────────
        composable(Routes.CLIENTS) {
            ClientListScreen(
                onClientClick  = { clientId -> navController.navigate(Routes.clientDetail(clientId)) },
                onCreateClient = { navController.navigate(Routes.CREATE_CLIENT) },
                onBack         = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATE_CLIENT) {
            CreateClientScreen(
                onCreated = { navController.popBackStack() },
                onBack    = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.CLIENT_DETAIL,
            arguments = listOf(navArgument("clientId") { type = NavType.StringType })
        ) { backStack ->
            val clientId = backStack.arguments?.getString("clientId") ?: return@composable
            ClientDetailScreen(clientId = clientId, onBack = { navController.popBackStack() })
        }

        // ── Appointments ──────────────────────────────────────────────────────
        composable(Routes.APPOINTMENTS) {
            AppointmentsScreen(
                onBookAppointment = { navController.navigate(Routes.BOOK_APPOINTMENT) },
                onBack            = { navController.popBackStack() }
            )
        }

        composable(Routes.BOOK_APPOINTMENT) {
            BookAppointmentScreen(
                onBooked = { navController.popBackStack() },
                onBack   = { navController.popBackStack() }
            )
        }

        // ── Video ─────────────────────────────────────────────────────────────
        composable(
            route = Routes.VIDEO_ROOM,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
        ) { backStack ->
            val roomId = backStack.arguments?.getString("roomId") ?: return@composable
            VideoRoomScreen(roomId = roomId, onLeave = { navController.popBackStack() })
        }

        // ── Settings ──────────────────────────────────────────────────────────
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onLogout = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
