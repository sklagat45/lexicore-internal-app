package com.lexcore.di

import com.lexcore.data.remote.api.*
import com.lexcore.data.repository.*
import com.lexcore.domain.repository.*
import com.lexcore.presentation.viewmodel.*
import com.lexcore.util.SecureStorage
import io.ktor.client.engine.*
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// ─── Shared / Common module ───────────────────────────────────────────────────

fun sharedModule(engine: HttpClientEngine) = module {

    // Token provider (platform-specific impl injected via platform module)
    single { SecureStorage() }
    single<TokenProvider> { SecureStorageTokenProvider(get()) }

    // HTTP client — single instance, all services share one connection pool
    single { createHttpClient(get(), engine) }

    // WebSocket client
    single { ChatWebSocketClient(get(), get()) }

    // API services (one per backend microservice)
    single { AuthApiService(get()) }
    single { CaseApiService(get()) }
    single { ClientApiService(get()) }
    single { ChatApiService(get()) }
    single { DocumentApiService(get()) }
    single { VideoApiService(get()) }

    // Repositories (offline-first implementations)
    singleOf(::AuthRepositoryImpl)    .bind<AuthRepository>()
    singleOf(::CaseRepositoryImpl)    .bind<CaseRepository>()
    singleOf(::ClientRepositoryImpl)  .bind<ClientRepository>()
    singleOf(::AppointmentRepositoryImpl).bind<AppointmentRepository>()
    singleOf(::ChatRepositoryImpl)    .bind<ChatRepository>()
    singleOf(::DocumentRepositoryImpl).bind<DocumentRepository>()

    // ViewModels — factory scope (new instance per screen)
    factory { AuthViewModel(get()) }
    factory { (firmId: String) -> CaseListViewModel(firmId, get()) }
    factory { CaseDetailViewModel(get()) }
    factory { ChatViewModel(get()) }
    factory { ClientListViewModel(get()) }
    factory { AppointmentViewModel(get()) }
}

// ─── Token provider backed by SecureStorage ───────────────────────────────────

class SecureStorageTokenProvider(private val storage: SecureStorage) : TokenProvider {
    override suspend fun loadTokens(): Pair<String, String>? {
        val access  = storage.getString("access_token")  ?: return null
        val refresh = storage.getString("refresh_token") ?: return null
        return Pair(access, refresh)
    }

    override suspend fun refreshTokens(refreshToken: String): Pair<String, String>? {
        // Handled by Ktor Auth plugin — this is a fallback
        return null
    }

    override suspend fun saveTokens(access: String, refresh: String) {
        storage.putString("access_token", access)
        storage.putString("refresh_token", refresh)
    }

    override suspend fun clearTokens() {
        storage.deleteKey("access_token")
        storage.deleteKey("refresh_token")
    }
}
