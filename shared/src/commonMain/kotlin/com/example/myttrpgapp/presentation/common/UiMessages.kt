package com.example.myttrpgapp.presentation.common

import com.example.myttrpgapp.domain.error.AppException
import com.example.myttrpgapp.domain.model.tags.TagCategory
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.character_error_not_found
import myttrpgapp.shared.generated.resources.default_tag_name_backpack
import myttrpgapp.shared.generated.resources.default_tag_name_power
import myttrpgapp.shared.generated.resources.default_tag_name_story
import myttrpgapp.shared.generated.resources.default_tag_name_weakness
import myttrpgapp.shared.generated.resources.error_invalid_data
import myttrpgapp.shared.generated.resources.error_network
import myttrpgapp.shared.generated.resources.error_not_found
import myttrpgapp.shared.generated.resources.error_server
import myttrpgapp.shared.generated.resources.error_session_expired
import org.jetbrains.compose.resources.getString

/** Localized, user-facing text for domain failures and generated defaults. */

suspend fun AppException.localizedUserMessage(): String = when (this) {
    is AppException.Unauthorized -> getString(Res.string.error_session_expired)
    is AppException.Network -> getString(Res.string.error_network)
    is AppException.NotFound -> getString(Res.string.error_not_found)
    is AppException.Validation -> getString(Res.string.error_invalid_data)
    is AppException.Server -> getString(Res.string.error_server)
}

/** Localized default name for a freshly created tag of [category]. */
suspend fun defaultTagName(category: TagCategory): String = getString(
    when (category) {
        TagCategory.POWER -> Res.string.default_tag_name_power
        TagCategory.WEAKNESS -> Res.string.default_tag_name_weakness
        TagCategory.STORY -> Res.string.default_tag_name_story
        TagCategory.BACKPACK -> Res.string.default_tag_name_backpack
    },
)

/** Localized "character not found" text used by the sheet loader. */
suspend fun characterNotFoundMessage(): String = getString(Res.string.character_error_not_found)
