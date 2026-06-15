package com.lexcore.data.remote.api

import com.lexcore.domain.model.ApiError
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.seconds

/**
 * Base URL for the Spring Cloud Gateway — the single entry point for all services.
 * Override per environment via [LexCoreConfig].
 */
object LexCoreConfig {
    var baseUrl: String = "http://localhost:8080"
    var wsBaseUrl: String = "ws://localhost:8080"
    var enableLogging: Boolean = true
}

val lexCoreJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    explicitNulls = false
}

/**
 * Creates the shared Ktor [HttpClient] with:
 * - JSON content negotiation (kotlinx.serialization)
 * - Bearer token auth with automatic refresh
 * - Retry on 5xx (3 attempts, exponential backoff)
 * - Request logging (debug builds)
 * - WebSocket support
 */
fun createHttpClient(
    tokenProvider: TokenProvider,
    engine: io.ktor.client.engine.HttpClientEngine
): HttpClient = HttpClient(engine) {

    install(ContentNegotiation) {
        json(lexCoreJson)
    }

    install(WebSockets) {
        pingInterval = 30000L
    }

    install(Auth) {
        bearer {
            loadTokens {
                val tokens = tokenProvider.loadTokens() ?: return@loadTokens null
                BearerTokens(tokens.first, tokens.second)
            }
            refreshTokens {
                val newTokens = tokenProvider.refreshTokens(oldTokens?.refreshToken ?: "")
                    ?: return@refreshTokens null
                BearerTokens(newTokens.first, newTokens.second)
            }
            sendWithoutRequest { request ->
                // Skip auth for public endpoints
                val path = request.url.encodedPath
                !path.startsWith("/api/v1/auth/")
            }
        }
    }

    install(HttpRequestRetry) {
        retryOnServerErrors(maxRetries = 3)
        exponentialDelay(base = 2.0, maxDelayMs = 10_000)
        retryOnException(maxRetries = 2, retryOnTimeout = true)
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 30_000
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 60_000
    }

    if (LexCoreConfig.enableLogging) {
        install(Logging) {
            logger = Logger.DEFAULT
            level = LogLevel.ALL
            sanitizeHeader { header -> header == HttpHeaders.Authorization }
        }
    }

    defaultRequest {
        url(LexCoreConfig.baseUrl)
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }
}

/**
 * Platform-provided token storage.
 * Implemented in androidMain/iosMain/desktopMain via expect/actual.
 */
interface TokenProvider {
    suspend fun loadTokens(): Pair<String, String>?   // access, refresh
    suspend fun refreshTokens(refreshToken: String): Pair<String, String>?
    suspend fun saveTokens(access: String, refresh: String)
    suspend fun clearTokens()
}

// ─── Safe response handling ───────────────────────────────────────────────────

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class HttpError(val status: Int, val error: ApiError?) : ApiResult<Nothing>()
    data class NetworkError(val cause: Throwable) : ApiResult<Nothing>()
}

suspend inline fun <reified T> HttpStatement.safeExecute(): ApiResult<T> =
    try {
        execute { response ->
            if (response.status.isSuccess()) {
                ApiResult.Success(response.body<T>())
            } else {
                val error = runCatching { response.body<ApiError>() }.getOrNull()
                ApiResult.HttpError(response.status.value, error)
            }
        }
    } catch (e: Exception) {
        ApiResult.NetworkError(e)
    }

fun <T> ApiResult<T>.toResult(): Result<T> = when (this) {
    is ApiResult.Success    -> Result.success(data)
    is ApiResult.HttpError  -> Result.failure(LexCoreApiException(status, error?.detail ?: error?.title ?: "API error"))
    is ApiResult.NetworkError -> Result.failure(cause)
}

class LexCoreApiException(val statusCode: Int, message: String) : Exception(message)
