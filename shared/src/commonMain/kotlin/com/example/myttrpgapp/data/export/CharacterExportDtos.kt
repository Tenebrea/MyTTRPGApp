package com.example.myttrpgapp.data.export

import kotlinx.serialization.Serializable

@Serializable
data class CharacterExportDto(
    val schemaVersion: Int,
    val id: Int,
    val name: String,
    val description: String,
    val promise: Int,
    val hasPortrait: Boolean,
    val status: List<StatusExportDto>,
    val themes: List<ThemeExportDto>,
    val fellowshipTheme: ThemeExportDto,
    val storyTags: List<TagExportDto>,
    val backpackTags: List<TagExportDto>,
    val quintessence: List<QuintessenceExportDto>,
    val relationships: List<RelationshipExportDto>,
)

@Serializable
data class StatusExportDto(
    val id: Int,
    val name: String,
    val tagState: String,
    val markedValues: List<Int>,
)

@Serializable
data class TagExportDto(
    val id: Int,
    val name: String,
    val tagState: String,
    val tagCategory: String,
)

@Serializable
data class ThemeExportDto(
    val id: Int,
    val name: TagExportDto,
    val group: String,
    val might: String,
    val description: String,
    val quest: String,
    val powerTags: List<TagExportDto>,
    val weaknessTags: List<TagExportDto>,
    val milestoneCount: Int,
    val improveCount: Int,
    val abandonCount: Int,
    val specialImprovements: List<SpecialImprovementExportDto>,
)

@Serializable
data class SpecialImprovementExportDto(
    val id: Int,
    val name: String,
    val description: String,
)

@Serializable
data class QuintessenceExportDto(
    val id: Int,
    val name: String,
    val description: String,
    val effect: String,
)

@Serializable
data class RelationshipExportDto(
    val targetId: Int,
    val targetName: String,
    val tag: TagExportDto,
)
