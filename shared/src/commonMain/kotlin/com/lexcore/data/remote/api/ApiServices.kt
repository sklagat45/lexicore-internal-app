package com.lexcore.data.remote.api

import com.lexcore.domain.model.*
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.*

// ─── Auth API  — /api/v1/auth/** (no JWT required per gateway) ───────────────

class AuthApiService(private val client: HttpClient) {

    suspend fun login(email: String, password: String, mfaCode: String? = null): ApiResult<AuthTokens> =
        client.preparePost("/api/v1/auth/login") {
            setBody(mapOf(
                "email" to email,
                "password" to password,
                "mfaCode" to mfaCode
            ))
        }.safeExecute()

    suspend fun refresh(refreshToken: String): ApiResult<AuthTokens> =
        client.preparePost("/api/v1/auth/refresh") {
            setBody(mapOf("refreshToken" to refreshToken))
        }.safeExecute()

    suspend fun logout(): ApiResult<Unit> =
        client.preparePost("/api/v1/auth/logout").safeExecute()

    suspend fun forgotPassword(email: String): ApiResult<Unit> =
        client.preparePost("/api/v1/auth/forgot-password") {
            setBody(mapOf("email" to email))
        }.safeExecute()

    suspend fun resetPassword(token: String, newPassword: String): ApiResult<Unit> =
        client.preparePost("/api/v1/auth/reset-password") {
            setBody(mapOf("token" to token, "newPassword" to newPassword))
        }.safeExecute()

    suspend fun changePassword(current: String, new: String): ApiResult<Unit> =
        client.preparePut("/api/v1/auth/me/password") {
            setBody(mapOf("currentPassword" to current, "newPassword" to new))
        }.safeExecute()

    suspend fun setupMfa(): ApiResult<MfaSetupDto> =
        client.preparePost("/api/v1/auth/mfa/setup").safeExecute()

    suspend fun enableMfa(code: String): ApiResult<Unit> =
        client.preparePost("/api/v1/auth/mfa/enable") {
            setBody(mapOf("code" to code))
        }.safeExecute()

    suspend fun verifyMfa(code: String): ApiResult<AuthTokens> =
        client.preparePost("/api/v1/auth/mfa/verify") {
            setBody(mapOf("code" to code))
        }.safeExecute()

    suspend fun getMe(): ApiResult<User> =
        client.prepareGet("/api/v1/auth/me").safeExecute()
}

@kotlinx.serialization.Serializable
data class MfaSetupDto(val secret: String, val qrCodeUri: String, val backupCodes: List<String>)

// ─── Case API — /api/v1/cases/** ──────────────────────────────────────────────

class CaseApiService(private val client: HttpClient) {

    suspend fun listCases(cursor: String? = null, limit: Int = 20): ApiResult<CursorPage<Case>> =
        client.prepareGet("/api/v1/cases") {
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }.safeExecute()

    suspend fun getCaseById(id: String): ApiResult<Case> =
        client.prepareGet("/api/v1/cases/$id").safeExecute()

    suspend fun createCase(body: Map<String, Any?>): ApiResult<Case> =
        client.preparePost("/api/v1/cases") {
            setBody(body)
        }.safeExecute()

    suspend fun updateCase(id: String, body: Map<String, Any?>): ApiResult<Case> =
        client.preparePatch("/api/v1/cases/$id") {
            setBody(body)
        }.safeExecute()

    suspend fun transitionStage(id: String, toStage: String, reason: String?): ApiResult<Case> =
        client.preparePost("/api/v1/cases/$id/stage") {
            setBody(mapOf("toStage" to toStage, "reason" to reason))
        }.safeExecute()

    suspend fun assignLawyer(caseId: String, lawyerId: String, role: String): ApiResult<Case> =
        client.preparePut("/api/v1/cases/$caseId/assign") {
            setBody(mapOf("lawyerId" to lawyerId, "role" to role))
        }.safeExecute()

    suspend fun setLegalHold(id: String, hold: Boolean, reason: String): ApiResult<Case> =
        client.preparePut("/api/v1/cases/$id/legal-hold") {
            setBody(mapOf("legalHold" to hold, "reason" to reason))
        }.safeExecute()

    // Tasks
    suspend fun getTasks(caseId: String): ApiResult<List<CaseTask>> =
        client.prepareGet("/api/v1/cases/$caseId/tasks").safeExecute()

    suspend fun createTask(caseId: String, body: Map<String, Any?>): ApiResult<CaseTask> =
        client.preparePost("/api/v1/cases/$caseId/tasks") {
            setBody(body)
        }.safeExecute()

    suspend fun updateTask(caseId: String, taskId: String, body: Map<String, Any?>): ApiResult<CaseTask> =
        client.preparePatch("/api/v1/cases/$caseId/tasks/$taskId") {
            setBody(body)
        }.safeExecute()

    // Notes
    suspend fun getNotes(caseId: String): ApiResult<List<CaseNote>> =
        client.prepareGet("/api/v1/cases/$caseId/notes").safeExecute()

    suspend fun createNote(caseId: String, content: String, isInternal: Boolean): ApiResult<CaseNote> =
        client.preparePost("/api/v1/cases/$caseId/notes") {
            setBody(mapOf("content" to content, "isInternal" to isInternal))
        }.safeExecute()

    // Deadlines
    suspend fun getDeadlines(caseId: String): ApiResult<List<CaseDeadline>> =
        client.prepareGet("/api/v1/cases/$caseId/deadlines").safeExecute()

    suspend fun createDeadline(caseId: String, body: Map<String, Any?>): ApiResult<CaseDeadline> =
        client.preparePost("/api/v1/cases/$caseId/deadlines") {
            setBody(body)
        }.safeExecute()
}

// ─── Client API — /api/v1/clients/** ─────────────────────────────────────────

class ClientApiService(private val client: HttpClient) {

    suspend fun listClients(cursor: String? = null, limit: Int = 20): ApiResult<CursorPage<Client>> =
        client.prepareGet("/api/v1/clients") {
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }.safeExecute()

    suspend fun getClientById(id: String): ApiResult<Client> =
        client.prepareGet("/api/v1/clients/$id").safeExecute()

    suspend fun createClient(body: Map<String, Any?>): ApiResult<Client> =
        client.preparePost("/api/v1/clients") {
            setBody(body)
        }.safeExecute()

    suspend fun updateClient(id: String, body: Map<String, Any?>): ApiResult<Client> =
        client.preparePatch("/api/v1/clients/$id") {
            setBody(body)
        }.safeExecute()

    // Appointments — /api/v1/appointments/**
    suspend fun listAppointments(cursor: String? = null): ApiResult<CursorPage<Appointment>> =
        client.prepareGet("/api/v1/appointments") {
            cursor?.let { parameter("cursor", it) }
        }.safeExecute()

    suspend fun getAppointmentById(id: String): ApiResult<Appointment> =
        client.prepareGet("/api/v1/appointments/$id").safeExecute()

    suspend fun bookAppointment(body: Map<String, Any?>): ApiResult<Appointment> =
        client.preparePost("/api/v1/appointments") {
            setBody(body)
        }.safeExecute()

    suspend fun cancelAppointment(id: String, reason: String): ApiResult<Appointment> =
        client.preparePost("/api/v1/appointments/$id/cancel") {
            setBody(mapOf("cancelledReason" to reason))
        }.safeExecute()

    suspend fun getLawyerAvailability(lawyerId: String, date: String): ApiResult<LawyerAvailabilityDto> =
        client.prepareGet("/api/v1/clients/lawyers/$lawyerId/availability") {
            parameter("date", date)
        }.safeExecute()
}

@kotlinx.serialization.Serializable
data class LawyerAvailabilityDto(
    val lawyerId: String,
    val date: String,
    val slots: List<TimeSlot>
)

// ─── Chat API — /api/v1/chat/** ───────────────────────────────────────────────

class ChatApiService(private val client: HttpClient) {

    suspend fun getChannelsForCase(caseId: String): ApiResult<List<ChatChannel>> =
        client.prepareGet("/api/v1/chat/channels") {
            parameter("caseId", caseId)
        }.safeExecute()

    suspend fun getMessages(channelId: String, cursor: String? = null, limit: Int = 50): ApiResult<CursorPage<Message>> =
        client.prepareGet("/api/v1/chat/channels/$channelId/messages") {
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }.safeExecute()

    suspend fun sendMessage(channelId: String, content: String, replyToId: String? = null): ApiResult<Message> =
        client.preparePost("/api/v1/chat/messages") {
            setBody(mapOf(
                "channelId" to channelId,
                "content" to content,
                "replyToId" to replyToId
            ))
        }.safeExecute()

    suspend fun retractMessage(messageId: String): ApiResult<Unit> =
        client.prepareDelete("/api/v1/chat/messages/$messageId").safeExecute()
}

// ─── Document API — /api/v1/documents/** ─────────────────────────────────────

class DocumentApiService(private val client: HttpClient) {

    suspend fun getDocuments(caseId: String): ApiResult<List<Document>> =
        client.prepareGet("/api/v1/documents") {
            parameter("caseId", caseId)
        }.safeExecute()

    suspend fun getPresignedUrl(documentId: String): ApiResult<PresignedUrl> =
        client.prepareGet("/api/v1/documents/$documentId/presigned-url").safeExecute()

    suspend fun deleteDocument(id: String): ApiResult<Unit> =
        client.prepareDelete("/api/v1/documents/$id").safeExecute()
}

// ─── Video API — /api/v1/video/** ────────────────────────────────────────────

class VideoApiService(private val client: HttpClient) {

    suspend fun createRoom(caseId: String): ApiResult<VideoRoomDto> =
        client.preparePost("/api/v1/video/rooms") {
            setBody(mapOf("caseId" to caseId))
        }.safeExecute()

    suspend fun getJoinToken(roomId: String): ApiResult<VideoTokenDto> =
        client.prepareGet("/api/v1/video/rooms/$roomId/token").safeExecute()

    suspend fun endRoom(roomId: String): ApiResult<Unit> =
        client.prepareDelete("/api/v1/video/rooms/$roomId").safeExecute()
}

@kotlinx.serialization.Serializable
data class VideoRoomDto(val roomId: String, val hostToken: String, val joinUrl: String)

@kotlinx.serialization.Serializable
data class VideoTokenDto(val token: String, val roomId: String, val serverUrl: String)
