package com.example.myttrpgapp

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.example.myhabitapp.ui.theme.TTRPGAppTheme
import com.example.myttrpgapp.navigation.NavRoutes
import com.example.myttrpgapp.presentation.common.UiLayoutCompact

@Composable
@Preview
fun App() {
    TTRPGAppTheme {
        val navController = rememberNavController()
        var currentRoute by remember { mutableStateOf(NavRoutes.CAMPAIGNS) }

        UiLayoutCompact(
            currentRoute = currentRoute,
            changeRoute = { route -> currentRoute = route },
            navController = navController
        )
    }
}
