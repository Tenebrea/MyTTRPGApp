package com.example.myttrpgapp.presentation.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myttrpgapp.navigation.NavRoutes
import com.example.myttrpgapp.presentation.campaigns.campaignSearch.CampaignSearchRoute
import com.example.myttrpgapp.presentation.campaigns.campaignSearch.CampaignSearchUiState
import com.example.myttrpgapp.presentation.characters.CharacterListRoute
import com.example.myttrpgapp.presentation.characters.CharacterListUiState
import com.example.myttrpgapp.presentation.profile.ProfileEvent
import com.example.myttrpgapp.presentation.profile.ProfileRoute
import com.example.myttrpgapp.presentation.profile.ProfileUiState
import org.jetbrains.compose.resources.painterResource

@Composable
fun UiLayoutCompact(
    modifier: Modifier = Modifier,
    currentRoute: NavRoutes = NavRoutes.CAMPAIGNS,
    changeRoute: (NavRoutes) -> Unit = {},
    navController: NavHostController = rememberNavController(),
    onLogout: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                NavRoutes.entries.forEach { route ->
                    NavigationBarItem(
                        selected = currentRoute == route,
                        onClick = {
                            if (currentRoute != route) {
                                changeRoute(route)
                                navController.navigate(route.name) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(route.icon),
                                contentDescription = route.name,
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .size(24.dp)
                            )
                        },
                        label = {
                            Text(
                                text = route.name.lowercase().replaceFirstChar { it.titlecase() }
                            )
                        },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.CAMPAIGNS.name,
            modifier = Modifier.padding(contentPadding)
        ) {
            composable(route = NavRoutes.CAMPAIGNS.name) {
                CampaignSearchRoute(
                    uiState = CampaignSearchUiState(),
                    onEvent = {},
                    onCampaignClick = {}
                )
            }

            composable(route = NavRoutes.CHARACTERS.name) {
                CharacterListRoute(
                    uiState = CharacterListUiState(),
                    onEvent = {},
                    onCardClick = {}
                )
            }

            composable(route = NavRoutes.PROFILE.name) {
                ProfileRoute(
                    uiState = ProfileUiState(),
                    onEvent = { event ->
                        if (event is ProfileEvent.OnLogoutClick) {
                            onLogout()
                        }
                    }
                )
            }
        }
    }
}
