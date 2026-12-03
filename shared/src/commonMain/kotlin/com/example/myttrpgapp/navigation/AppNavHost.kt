package com.example.myttrpgapp.navigation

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.example.myttrpgapp.presentation.auth.AuthRoute
import com.example.myttrpgapp.presentation.auth.AuthViewModel
import com.example.myttrpgapp.presentation.campaigns.campaignManager.CampaignScreen
import com.example.myttrpgapp.presentation.campaigns.campaignManager.CampaignViewModel
import com.example.myttrpgapp.presentation.campaigns.campaignSearch.CampaignSearchListRoute
import com.example.myttrpgapp.presentation.campaigns.campaignSearch.CampaignSearchViewModel
import com.example.myttrpgapp.presentation.characters.CharacterListRoute
import com.example.myttrpgapp.presentation.characters.CharacterListViewModel
import com.example.myttrpgapp.presentation.characters.create.CharacterCreateRoute
import com.example.myttrpgapp.presentation.characters.create.CharacterCreateViewModel
import com.example.myttrpgapp.presentation.characterSheet.CharacterSheetViewModel
import com.example.myttrpgapp.presentation.characterSheet.EditCharacterRoute
import com.example.myttrpgapp.presentation.characterSheet.PlayCharacterRoute
import com.example.myttrpgapp.presentation.common.AuthEffect
import com.example.myttrpgapp.presentation.common.CampaignEffect
import com.example.myttrpgapp.presentation.common.CampaignSearchEffect
import com.example.myttrpgapp.presentation.common.CharacterCreateEffect
import com.example.myttrpgapp.presentation.common.CharacterListEffect
import com.example.myttrpgapp.presentation.common.CharacterSheetEffect
import com.example.myttrpgapp.presentation.common.ProfileEffect
import com.example.myttrpgapp.presentation.profile.ProfileRoute
import com.example.myttrpgapp.presentation.profile.ProfileViewModel
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val topLevelDestinations = listOf(
    NavRoutes.CAMPAIGNS to CampaignSearchScreen,
    NavRoutes.CHARACTERS to CharacterListScreen,
    NavRoutes.PROFILE to ProfileScreen,
)

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Any,
    signedIn: Boolean,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val selectedTab = when {
        destination?.hasRoute<CampaignSearchScreen>() == true -> NavRoutes.CAMPAIGNS
        destination?.hasRoute<CharacterListScreen>() == true ||
            destination?.hasRoute<CharacterDetailScreen>() == true -> NavRoutes.CHARACTERS

        destination?.hasRoute<ProfileScreen>() == true -> NavRoutes.PROFILE
        else -> null
    }
    val showBottomBar = selectedTab != null

    // Auth transitions are driven from here, inside the host, because navigation
    // before `NavHost` installs its graph throws "You must call setGraph()".
    // Keying on `signedIn` only means normal navigation between app screens is untouched.
    LaunchedEffect(signedIn) {
        // `currentBackStackEntryFlow` replays the entry created by `NavHost`, so this
        // waits for the graph to be installed instead of reading it too early.
        val entry = navController.currentBackStackEntryFlow.first()
        val onAuthScreen = entry.destination.hasRoute<AuthScreen>()
        val shouldRedirect = if (signedIn) onAuthScreen else !onAuthScreen
        if (!shouldRedirect) return@LaunchedEffect

        navController.navigate(if (signedIn) CampaignSearchScreen else AuthScreen) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    topLevelDestinations.forEach { (tab, rootRoute) ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = {
                                when {
                                    // Switching tabs always opens the tab root and drops the
                                    // previous stack, so a deeper screen (character sheet) is
                                    // never resurrected by a later visit.
                                    tab != selectedTab -> navController.navigate(rootRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                    }

                                    // Already on the tab root: nothing to do, keep its state.
                                    destination?.isTabRoot(rootRoute) == true -> Unit

                                    // A deeper screen of this tab is open (e.g. the character
                                    // sheet): pop back to the tab root without saving it.
                                    navController.popBackStack(rootRoute, inclusive = false) -> Unit

                                    // The tab root is not in the back stack at all, which
                                    // happens when the sheet was opened from Profile.
                                    else -> navController.navigate(rootRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.icon),
                                    contentDescription = stringResource(tab.label),
                                    modifier = Modifier.padding(vertical = 4.dp).size(24.dp),
                                )
                            },
                            label = { Text(stringResource(tab.label)) },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(contentPadding),
        ) {
            composable<AuthScreen> {
                val viewModel = koinViewModel<AuthViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        if (effect is AuthEffect.NavigateToApp) {
                            navController.navigate(CampaignSearchScreen) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                }
                AuthRoute(state = state, onEvent = viewModel::onEvent)
            }

            composable<CampaignSearchScreen> {
                val viewModel = koinViewModel<CampaignSearchViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is CampaignSearchEffect.NavigateToCampaign ->
                                navController.navigate(CampaignDetailScreen(effect.campaignId))
                            is CampaignSearchEffect.ShowMessage -> Unit
                        }
                    }
                }
                CampaignSearchListRoute(
                    uiState = state,
                    onEvent = viewModel::onEvent,
                    onCampaignClick = { navController.navigate(CampaignDetailScreen(it.id)) },
                )
            }

            composable<CharacterListScreen> {
                val viewModel = koinViewModel<CharacterListViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is CharacterListEffect.NavigateToCharacter ->
                                navController.navigate(CharacterDetailScreen(effect.characterId))
                            CharacterListEffect.NavigateToCreateCharacter ->
                                navController.navigate(CharacterCreateScreen)
                            is CharacterListEffect.ShowMessage -> Unit
                        }
                    }
                }
                CharacterListRoute(
                    uiState = state,
                    onEvent = viewModel::onEvent,
                    onCardClick = { navController.navigate(CharacterDetailScreen(it.id)) },
                )
            }

            composable<CharacterCreateScreen> {
                val viewModel = koinViewModel<CharacterCreateViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is CharacterCreateEffect.NavigateToCharacter ->
                                navController.navigate(CharacterDetailScreen(effect.characterId)) {
                                    popUpTo<CharacterCreateScreen> { inclusive = true }
                                }
                            CharacterCreateEffect.NavigateBack -> navController.popBackStack()
                            is CharacterCreateEffect.ShowMessage -> Unit
                        }
                    }
                }
                CharacterCreateRoute(uiState = state, onEvent = viewModel::onEvent)
            }

            composable<ProfileScreen> {
                val viewModel = koinViewModel<ProfileViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is ProfileEffect.NavigateToCampaign ->
                                navController.navigate(CampaignDetailScreen(effect.campaignId))
                            is ProfileEffect.NavigateToCharacter ->
                                navController.navigate(CharacterDetailScreen(effect.characterId))
                            ProfileEffect.Logout -> navController.navigate(AuthScreen) {
                                popUpTo(0) { inclusive = true }
                            }
                            is ProfileEffect.ShowMessage -> Unit
                        }
                    }
                }
                ProfileRoute(uiState = state, onEvent = viewModel::onEvent)
            }

            composable<CampaignDetailScreen> { backStackEntry ->
                val campaignId = backStackEntry.toRoute<CampaignDetailScreen>().campaignId
                val viewModel = koinViewModel<CampaignViewModel>()
                val state by viewModel.state.collectAsState()
                LaunchedEffect(campaignId) { viewModel.load(campaignId) }
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        if (effect is CampaignEffect.NavigateBack) navController.popBackStack()
                    }
                }
                CampaignScreen(uiState = state, onEvent = viewModel::onEvent)
            }

            composable<CharacterDetailScreen> { backStackEntry ->
                val characterId = backStackEntry.toRoute<CharacterDetailScreen>().characterId
                val viewModel = koinViewModel<CharacterSheetViewModel>()
                val state by viewModel.state.collectAsState()
                var editing by remember { mutableStateOf(false) }
                LaunchedEffect(characterId) { viewModel.load(characterId) }
                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            CharacterSheetEffect.NavigateBack -> navController.popBackStack()
                            is CharacterSheetEffect.ShowMessage -> Unit
                        }
                    }
                }
                if (editing) {
                    EditCharacterRoute(
                        uiState = state,
                        onEvent = viewModel::onEvent,
                        onFinishEditingClick = { editing = false },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                } else {
                    PlayCharacterRoute(
                        uiState = state,
                        onEvent = viewModel::onEvent,
                        onEditCLick = { editing = true },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

/** True when [this] is the root screen of the tab identified by [route]. */
private fun NavDestination?.isTabRoot(route: Any): Boolean = when (route) {
    is CampaignSearchScreen -> this?.hasRoute<CampaignSearchScreen>() == true
    is CharacterListScreen -> this?.hasRoute<CharacterListScreen>() == true
    is ProfileScreen -> this?.hasRoute<ProfileScreen>() == true
    else -> false
}
