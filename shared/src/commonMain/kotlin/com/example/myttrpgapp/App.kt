package com.example.myttrpgapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.rememberNavController
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.domain.repository.AuthRepository
import com.example.myttrpgapp.navigation.AppNavHost
import com.example.myttrpgapp.navigation.AuthScreen
import com.example.myttrpgapp.navigation.CampaignSearchScreen
import org.koin.compose.koinInject

@Composable
fun App() {
    TTRPGAppTheme {
        val authRepository = koinInject<AuthRepository>()
        val currentUser by authRepository.authState.collectAsState()
        val signedIn = currentUser != null
        val navController = rememberNavController()
        val startDestination = if (signedIn) CampaignSearchScreen else AuthScreen

        AppNavHost(
            navController = navController,
            startDestination = startDestination,
            signedIn = signedIn,
        )
    }
}
