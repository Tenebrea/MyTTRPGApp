package com.example.myttrpgapp.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.campaigns
import myttrpgapp.shared.generated.resources.character_sheet_dark_theme
import myttrpgapp.shared.generated.resources.character_sheet_light_theme
import myttrpgapp.shared.generated.resources.profile
import org.jetbrains.compose.resources.DrawableResource

enum class NavRoutes {
    CAMPAIGNS,
    CHARACTERS,
    PROFILE;

    val icon: DrawableResource
        @Composable
        get() = when (this) {
            CAMPAIGNS -> Res.drawable.campaigns
            CHARACTERS -> if (isSystemInDarkTheme()) Res.drawable.character_sheet_dark_theme else Res.drawable.character_sheet_light_theme
            PROFILE -> Res.drawable.profile
        }
}