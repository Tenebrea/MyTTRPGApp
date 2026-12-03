package com.example.myttrpgapp.presentation.common

import androidx.compose.runtime.Composable
import com.example.myttrpgapp.domain.model.campaign.CampaignStatus
import com.example.myttrpgapp.domain.model.tags.TagCategory
import com.example.myttrpgapp.domain.model.themes.Might
import kotlinx.datetime.Month
import myttrpgapp.shared.generated.resources.Res
import myttrpgapp.shared.generated.resources.campaign_status_cancelled
import myttrpgapp.shared.generated.resources.campaign_status_finished
import myttrpgapp.shared.generated.resources.campaign_status_looking_for_players
import myttrpgapp.shared.generated.resources.campaign_status_paused
import myttrpgapp.shared.generated.resources.campaign_status_started
import myttrpgapp.shared.generated.resources.default_tag_name_backpack
import myttrpgapp.shared.generated.resources.default_tag_name_power
import myttrpgapp.shared.generated.resources.default_tag_name_story
import myttrpgapp.shared.generated.resources.default_tag_name_weakness
import myttrpgapp.shared.generated.resources.might_adventure
import myttrpgapp.shared.generated.resources.might_greatness
import myttrpgapp.shared.generated.resources.might_origin
import myttrpgapp.shared.generated.resources.month_apr
import myttrpgapp.shared.generated.resources.month_aug
import myttrpgapp.shared.generated.resources.month_dec
import myttrpgapp.shared.generated.resources.month_feb
import myttrpgapp.shared.generated.resources.month_jan
import myttrpgapp.shared.generated.resources.month_jul
import myttrpgapp.shared.generated.resources.month_jun
import myttrpgapp.shared.generated.resources.month_mar
import myttrpgapp.shared.generated.resources.month_may
import myttrpgapp.shared.generated.resources.month_nov
import myttrpgapp.shared.generated.resources.month_oct
import myttrpgapp.shared.generated.resources.month_sep
import myttrpgapp.shared.generated.resources.tag_category_backpack
import myttrpgapp.shared.generated.resources.tag_category_power
import myttrpgapp.shared.generated.resources.tag_category_story
import myttrpgapp.shared.generated.resources.tag_category_weakness
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Resource-backed labels for model enums that are shown in the UI. */

val CampaignStatus.labelResource: StringResource
    get() = when (this) {
        CampaignStatus.LOOKING_FOR_PLAYERS -> Res.string.campaign_status_looking_for_players
        CampaignStatus.STARTED -> Res.string.campaign_status_started
        CampaignStatus.FINISHED -> Res.string.campaign_status_finished
        CampaignStatus.CANCELLED -> Res.string.campaign_status_cancelled
        CampaignStatus.PAUSED -> Res.string.campaign_status_paused
    }

val Might.labelResource: StringResource
    get() = when (this) {
        Might.ORIGIN -> Res.string.might_origin
        Might.ADVENTURE -> Res.string.might_adventure
        Might.GREATNESS -> Res.string.might_greatness
    }

val TagCategory.labelResource: StringResource
    get() = when (this) {
        TagCategory.POWER -> Res.string.tag_category_power
        TagCategory.WEAKNESS -> Res.string.tag_category_weakness
        TagCategory.STORY -> Res.string.tag_category_story
        TagCategory.BACKPACK -> Res.string.tag_category_backpack
    }

val Month.shortNameResource: StringResource
    get() = when (this) {
        Month.JANUARY -> Res.string.month_jan
        Month.FEBRUARY -> Res.string.month_feb
        Month.MARCH -> Res.string.month_mar
        Month.APRIL -> Res.string.month_apr
        Month.MAY -> Res.string.month_may
        Month.JUNE -> Res.string.month_jun
        Month.JULY -> Res.string.month_jul
        Month.AUGUST -> Res.string.month_aug
        Month.SEPTEMBER -> Res.string.month_sep
        Month.OCTOBER -> Res.string.month_oct
        Month.NOVEMBER -> Res.string.month_nov
        Month.DECEMBER -> Res.string.month_dec
    }

@Composable
fun campaignStatusLabel(status: CampaignStatus): String = stringResource(status.labelResource)

@Composable
fun mightLabel(might: Might): String = stringResource(might.labelResource)

@Composable
fun tagCategoryLabel(category: TagCategory): String = stringResource(category.labelResource)

@Composable
fun Month.shortName(): String = stringResource(shortNameResource)
