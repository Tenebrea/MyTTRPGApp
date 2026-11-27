package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeGridTest {

    @Test
    fun playSheetUsesSingleColumnBelowExpanded() {
        assertEquals(1, themeColumns(maxWidth = 360.dp, maxColumns = 2, minItemWidth = 420.dp))
        assertEquals(1, themeColumns(maxWidth = 600.dp, maxColumns = 2, minItemWidth = 420.dp))
        assertEquals(1, themeColumns(maxWidth = 839.dp, maxColumns = 2, minItemWidth = 420.dp))
    }

    @Test
    fun playSheetUsesTwoColumnsOnExpanded() {
        assertEquals(2, themeColumns(maxWidth = 840.dp, maxColumns = 2, minItemWidth = 420.dp))
        assertEquals(2, themeColumns(maxWidth = 1600.dp, maxColumns = 2, minItemWidth = 420.dp))
    }

    @Test
    fun editSheetCapsAtFourColumns() {
        assertEquals(1, themeColumns(maxWidth = 360.dp, maxColumns = 4))
        assertEquals(2, themeColumns(maxWidth = 560.dp, maxColumns = 4))
        assertEquals(3, themeColumns(maxWidth = 840.dp, maxColumns = 4))
        assertEquals(4, themeColumns(maxWidth = 1120.dp, maxColumns = 4))
        assertEquals(4, themeColumns(maxWidth = 2000.dp, maxColumns = 4))
    }

    @Test
    fun nonPositiveWidthStillProducesOneColumn() {
        assertEquals(1, themeColumns(maxWidth = 0.dp, maxColumns = 4))
        assertEquals(1, themeColumns(maxWidth = (-100).dp, maxColumns = 4))
    }
}
