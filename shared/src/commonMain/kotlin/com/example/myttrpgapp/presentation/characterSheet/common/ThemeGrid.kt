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

/**
 * Width of a single theme card inside a row of [columns] cards.
 *
 * The width is shared evenly, but never grows past [maxItemWidth]. That keeps a
 * lone card in a row (for example the last odd theme) at its normal size instead
 * of stretching across the whole window.
 */
internal fun themeItemWidth(
    maxWidth: Dp,
    columns: Int,
    spacing: Dp,
    maxItemWidth: Dp,
): Dp {
    if (columns <= 0) return maxItemWidth
    val available = (maxWidth - spacing * (columns - 1)).coerceAtLeast(0.dp)
    return (available / columns).coerceAtMost(maxItemWidth)
}
