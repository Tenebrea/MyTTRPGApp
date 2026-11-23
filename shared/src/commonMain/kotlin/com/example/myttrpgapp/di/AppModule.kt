package com.example.myttrpgapp.di

import com.example.myttrpgapp.data.auth.FirebaseAuthRepository
import com.example.myttrpgapp.data.auth.GoogleSignInProvider
import com.example.myttrpgapp.data.auth.RememberedAccountStore
import com.example.myttrpgapp.data.auth.createGoogleSignInProvider
import com.example.myttrpgapp.data.auth.createRememberedAccountStore
import com.example.myttrpgapp.data.export.CharacterExportRepositoryImpl
import com.example.myttrpgapp.data.firebase.FirebaseClientConfig
import com.example.myttrpgapp.data.firebase.firebaseClientConfig
import com.example.myttrpgapp.data.mapper.IdRegistry
import com.example.myttrpgapp.data.remote.DataConnectClient
import com.example.myttrpgapp.data.remote.DataConnectGateway
import com.example.myttrpgapp.data.remote.createHttpClient
import com.example.myttrpgapp.data.repository.CampaignRepositoryImpl
import com.example.myttrpgapp.data.repository.CharacterRepositoryImpl
import com.example.myttrpgapp.data.repository.UserRepositoryImpl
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
    single<UserRepository> { UserRepositoryImpl(get(), get(), get(), get()) }
    single<CharacterRepository> { CharacterRepositoryImpl(get(), get(), get()) }
    single<CharacterExportRepository> { CharacterExportRepositoryImpl(get()) }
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
    startKoin { modules(appModule) }
}
