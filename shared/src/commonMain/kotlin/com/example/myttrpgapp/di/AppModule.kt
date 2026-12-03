package com.example.myttrpgapp.di

import com.example.myttrpgapp.data.auth.FirebaseAuthRepository
import com.example.myttrpgapp.data.auth.GoogleSignInProvider
import com.example.myttrpgapp.data.auth.RememberedAccountStore
import com.example.myttrpgapp.data.auth.createGoogleSignInProvider
import com.example.myttrpgapp.data.auth.createRememberedAccountStore
import com.example.myttrpgapp.data.export.CharacterExportRepositoryImpl
import com.example.myttrpgapp.data.firebase.FirebaseClientConfig
import com.example.myttrpgapp.data.firebase.firebaseClientConfig
import com.example.myttrpgapp.data.local.LocalDatabase
import com.example.myttrpgapp.data.local.LocalStore
import com.example.myttrpgapp.data.local.localDatabasePath
import com.example.myttrpgapp.data.local.snapshot.CharacterSheetCodec
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.remote.createHttpClient
import com.example.myttrpgapp.data.repository.CampaignRepositoryImpl
import com.example.myttrpgapp.data.repository.CharacterRepositoryImpl
import com.example.myttrpgapp.data.repository.UserRepositoryImpl
import com.example.myttrpgapp.data.sync.LocalChangeNotifier
import com.example.myttrpgapp.data.sync.NetworkMonitor
import com.example.myttrpgapp.data.sync.SyncClock
import com.example.myttrpgapp.data.sync.SyncCoordinator
import com.example.myttrpgapp.data.sync.SyncManager
import com.example.myttrpgapp.data.sync.SyncRequester
import com.example.myttrpgapp.data.sync.SyncScheduler
import com.example.myttrpgapp.data.sync.createNetworkMonitor
import com.example.myttrpgapp.data.sync.createSyncScheduler
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.domain.repository.CampaignRepository
import com.example.myttrpgapp.domain.repository.CharacterExportRepository
import com.example.myttrpgapp.domain.repository.CharacterRepository
import com.example.myttrpgapp.domain.repository.UserRepository
import com.example.myttrpgapp.presentation.auth.AuthViewModel
import com.example.myttrpgapp.presentation.campaigns.campaignManager.CampaignViewModel
import com.example.myttrpgapp.presentation.campaigns.campaignSearch.CampaignSearchViewModel
import com.example.myttrpgapp.presentation.characters.CharacterListViewModel
import com.example.myttrpgapp.presentation.characters.create.CharacterCreateViewModel
import com.example.myttrpgapp.presentation.characterSheet.CharacterSheetViewModel
import com.example.myttrpgapp.presentation.profile.ProfileViewModel
import kotlinx.serialization.json.Json
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Transport, mapping and repository singletons. Kept separate so it can be graph-checked. */
val dataModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    }
    single { createHttpClient(get<Json>()) }
    single<FirebaseClientConfig> { firebaseClientConfig() }
    single { IdRegistry() }
    single<GoogleSignInProvider> { createGoogleSignInProvider() }
    single<RememberedAccountStore> { createRememberedAccountStore() }

    // Offline-first cache. The local database is the source of truth for the UI;
    // network reads only feed it through SyncManager.
    single { LocalDatabase(localDatabasePath()) }
    single { LocalStore(get()) }
    single { CharacterSheetCodec(get()) }
    single { SyncClock() }
    single { LocalChangeNotifier() }
    single<NetworkMonitor> { createNetworkMonitor() }
    single<SyncScheduler> { createSyncScheduler() }

    // The token provider is resolved lazily: auth needs Data Connect for the profile
    // upsert, while Data Connect needs the auth token for every request.
    single<DataConnectClient> {
        val authRepository by lazy<AuthRepository> { get() }
        DataConnectClient(
            http = get(),
            config = get(),
            tokenProvider = { authRepository.idToken() },
        )
    }

    single<DataConnectGateway> { get<DataConnectClient>() }

    single<AuthRepository> { FirebaseAuthRepository(get(), get(), get()) }

    single {
        SyncManager(
            store = get(),
            gateway = get(),
            registry = get(),
            codec = get(),
            json = get(),
            clock = get(),
            notifier = get(),
            authRepository = get(),
        )
    }
    single { SyncCoordinator(get(), get(), get(), get()) }
    single<SyncRequester> { get<SyncCoordinator>() }

    single<UserRepository> {
        UserRepositoryImpl(
            dataConnect = get(),
            json = get(),
            store = get(),
            registry = get(),
            authRepository = get(),
            clock = get(),
            notifier = get(),
            syncRequester = get(),
        )
    }
    single<CharacterRepository> {
        CharacterRepositoryImpl(
            store = get(),
            registry = get(),
            codec = get(),
            authRepository = get(),
            clock = get(),
            notifier = get(),
            syncRequester = get(),
        )
    }
    single<CharacterExportRepository> { CharacterExportRepositoryImpl() }
    single<CampaignRepository> { CampaignRepositoryImpl(get(), get(), get()) }
}

/** Screen view models. They are lazy, so screen init side effects run only on first use. */
val viewModelModule = module {
    viewModel { AuthViewModel(get(), get()) }
    viewModel { ProfileViewModel(get(), get(), get(), get()) }
    viewModel { CharacterListViewModel(get(), get()) }
    viewModel { CharacterCreateViewModel(get()) }
    viewModel { CampaignSearchViewModel(get()) }
    viewModel { CampaignViewModel(get()) }
    viewModel { CharacterSheetViewModel(get()) }
}

val appModule = dataModule + viewModelModule

fun initKoin() {
    val app = startKoin { modules(appModule) }
    // Startup hook: watch auth, connectivity and local writes. The coordinator
    // lazily starts the first sync as soon as an authenticated owner exists.
    app.koin.get<SyncCoordinator>().start()
}
