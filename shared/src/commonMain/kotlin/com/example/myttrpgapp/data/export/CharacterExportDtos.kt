package com.example.myttrpgapp.data.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** Top-level shape of a Foundry VTT Actor export for mist-engine-fvtt. */
@Serializable
data class FoundryActorDto(
    val name: String,
    val type: String,
    val prototypeToken: FoundryPrototypeTokenDto,
    val img: String,
    val system: JsonObject,
    val items: List<FoundryItemDto> = emptyList(),
    val effects: List<JsonObject> = emptyList(),
    val folder: String? = null,
    val flags: JsonObject = JsonObject(emptyMap()),
    val _stats: FoundryStatsDto,
    val ownership: FoundryOwnershipDto = FoundryOwnershipDto(),
)

@Serializable
data class FoundryItemDto(
    val folder: String? = null,
    val name: String,
    val type: String,
    val img: String,
    val _id: String,
    val system: JsonObject,
    val flags: JsonObject = JsonObject(emptyMap()),
    val effects: List<JsonObject> = emptyList(),
    val sort: Int = 0,
    val _stats: FoundryStatsDto,
    val ownership: FoundryOwnershipDto = FoundryOwnershipDto(),
)

@Serializable
data class FoundryStatsDto(
    val compendiumSource: String? = null,
    val duplicateSource: String? = null,
    val exportSource: FoundryExportSourceDto? = null,
    val coreVersion: String = FOUNDRY_CORE_VERSION,
    val systemId: String = FOUNDRY_SYSTEM_ID,
    val systemVersion: String = FOUNDRY_SYSTEM_VERSION,
    val createdTime: Long,
    val modifiedTime: Long,
    val lastModifiedBy: String? = null,
)

@Serializable
data class FoundryExportSourceDto(
    val worldId: String? = null,
    val uuid: String? = null,
    val coreVersion: String = FOUNDRY_CORE_VERSION,
    val systemId: String = FOUNDRY_SYSTEM_ID,
    val systemVersion: String = FOUNDRY_SYSTEM_VERSION,
)

@Serializable
data class FoundryOwnershipDto(
    val default: Int = 0,
)

@Serializable
data class FoundryPrototypeTokenDto(
    val actorLink: Boolean = true,
    val disposition: Int = 1,
    val name: String,
    val displayName: Int = 50,
    val width: Int = 1,
    val height: Int = 1,
    val texture: FoundryTokenTextureDto = FoundryTokenTextureDto(),
    val lockRotation: Boolean = false,
    val rotation: Int = 0,
    val alpha: Double = 1.0,
    val displayBars: Int = 0,
    val bar1: FoundryTokenBarDto = FoundryTokenBarDto(),
    val bar2: FoundryTokenBarDto = FoundryTokenBarDto(),
    val light: FoundryTokenLightDto = FoundryTokenLightDto(),
    val sight: FoundryTokenSightDto = FoundryTokenSightDto(),
    val detectionModes: List<JsonObject> = emptyList(),
    val occludable: FoundryTokenOccludableDto = FoundryTokenOccludableDto(),
    val ring: FoundryTokenRingDto = FoundryTokenRingDto(),
    val turnMarker: FoundryTokenTurnMarkerDto = FoundryTokenTurnMarkerDto(),
    val movementAction: String? = null,
    val flags: JsonObject = defaultTokenFlags(),
    val randomImg: Boolean = false,
    val appendNumber: Boolean = false,
    val prependAdjective: Boolean = false,
)

@Serializable
data class FoundryTokenTextureDto(
    val src: String = DEFAULT_PORTRAIT,
    val anchorX: Double = 0.5,
    val anchorY: Double = 0.5,
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    val fit: String = "contain",
    val scaleX: Double = 1.0,
    val scaleY: Double = 1.0,
    val rotation: Int = 0,
    val tint: String = "#ffffff",
    val alphaThreshold: Double = 0.75,
)

@Serializable
data class FoundryTokenBarDto(
    val attribute: String? = null,
)

@Serializable
data class FoundryTokenLightDto(
    val negative: Boolean = false,
    val priority: Int = 0,
    val alpha: Double = 0.5,
    val angle: Int = 360,
    val bright: Int = 0,
    val color: String? = null,
    val coloration: Int = 1,
    val dim: Int = 0,
    val attenuation: Double = 0.5,
    val luminosity: Double = 0.5,
    val saturation: Int = 0,
    val contrast: Int = 0,
    val shadows: Int = 0,
    val animation: FoundryTokenLightAnimationDto = FoundryTokenLightAnimationDto(),
    val darkness: FoundryTokenDarknessDto = FoundryTokenDarknessDto(),
)

@Serializable
data class FoundryTokenLightAnimationDto(
    val type: String? = null,
    val speed: Int = 5,
    val intensity: Int = 5,
    val reverse: Boolean = false,
)

@Serializable
data class FoundryTokenDarknessDto(
    val min: Int = 0,
    val max: Int = 1,
)

@Serializable
data class FoundryTokenSightDto(
    val enabled: Boolean = false,
    val range: Int = 0,
    val angle: Int = 360,
    val visionMode: String = "basic",
    val color: String? = null,
    val attenuation: Double = 0.1,
    val brightness: Int = 0,
    val saturation: Int = 0,
    val contrast: Int = 0,
)

@Serializable
data class FoundryTokenOccludableDto(
    val radius: Int = 0,
)

@Serializable
data class FoundryTokenRingDto(
    val enabled: Boolean = false,
    val colors: FoundryTokenRingColorsDto = FoundryTokenRingColorsDto(),
    val effects: Int = 0,
    val subject: FoundryTokenRingSubjectDto = FoundryTokenRingSubjectDto(),
)

@Serializable
data class FoundryTokenRingColorsDto(
    val ring: String? = null,
    val background: String? = null,
)

@Serializable
data class FoundryTokenRingSubjectDto(
    val scale: Double = 1.0,
    val texture: String? = null,
)

@Serializable
data class FoundryTokenTurnMarkerDto(
    val mode: Int = 1,
    val animation: String? = null,
    val src: String? = null,
    val disposition: Boolean = false,
)

internal const val FOUNDRY_SYSTEM_ID = "mist-engine-fvtt"
internal const val FOUNDRY_SYSTEM_VERSION = "14.5.5"
internal const val FOUNDRY_CORE_VERSION = "13.351"
internal const val DEFAULT_PORTRAIT = "icons/svg/mystery-man.svg"
internal const val THEMATIC_IMG = "systems/mist-engine-fvtt/assets/icons/item-themebook.svg"
internal const val BACKPACK_IMG = "systems/mist-engine-fvtt/assets/icons/item-backpack.svg"
internal const val QUINTESSENCE_IMG = "icons/svg/item-bag.svg"

private fun defaultTokenFlags(): JsonObject = buildJsonObject {
    putJsonObject("wall-height") {
        put("tokenHeight", 0)
    }
}
