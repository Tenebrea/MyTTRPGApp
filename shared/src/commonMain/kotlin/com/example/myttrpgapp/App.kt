package com.example.myttrpgapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.di.AppGraph
import com.example.myttrpgapp.navigation.NavRoutes
import com.example.myttrpgapp.presentation.auth.AuthController
import com.example.myttrpgapp.presentation.auth.AuthRoute
import com.example.myttrpgapp.presentation.common.UiLayoutCompact
import kotlinx.coroutines.launch

@Composable
fun App() {
    TTRPGAppTheme {
        val scope = rememberCoroutineScope()
        val authRepository = remember { AppGraph.authRepository }
        val authController = remember { AuthController(authRepository, scope) }
        val currentUser by authRepository.authState.collectAsState()

        if (currentUser == null) {
            AuthRoute(
                state = authController.state,
                onEvent = authController::onEvent,
            )
        } else {
            val navController = rememberNavController()
            var currentRoute by remember { mutableStateOf(NavRoutes.CAMPAIGNS) }

            UiLayoutCompact(
                currentRoute = currentRoute,
                changeRoute = { route -> currentRoute = route },
                navController = navController,
                onLogout = { scope.launch { authRepository.logout() } },
            )
        }
    }
}
