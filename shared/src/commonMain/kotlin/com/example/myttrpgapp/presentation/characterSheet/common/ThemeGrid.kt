package com.example.myttrpgapp.presentation.characterSheet.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Number of theme cards that fit in one row.
 *
 * [maxColumns] caps the count (2 in the play sheet, 4 in the edit sheet) and
 * [minItemWidth] keeps every card readable on narrow windows.
 */
internal fun themeColumns(
    maxWidth: Dp,
    maxColumns: Int,
    minItemWidth: Dp = 280.dp,
): Int {
    if (maxWidth <= 0.dp) return 1
    return (maxWidth / minItemWidth).toInt().coerceIn(1, maxColumns)
}
