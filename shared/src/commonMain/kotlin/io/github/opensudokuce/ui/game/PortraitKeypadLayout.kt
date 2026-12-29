/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.ui.game

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** Size of the square keypad buttons in portrait and where the Hint button goes. */
internal data class PortraitKeypadLayout(val buttonSize: Dp, val isHintAbove: Boolean) {
    /** Side of the board, which gets the space left by the header and the keypad. */
    fun boardSize(screenWidth: Dp, screenHeight: Dp): Dp =
        minOf(screenWidth, screenHeight - HEADER_AND_SPACING - keypadHeight(buttonSize) - if (isHintAbove) HINT_ROW_HEIGHT else 0.dp)

    /** How high the header may be without making the board smaller than the width of the screen. */
    fun heightForHeader(screenWidth: Dp, screenHeight: Dp): Dp = screenHeight - screenWidth - BOARD_PADDING - buttonSize * 3 -
        KEYPAD_VERTICAL_GAPS - if (isHintAbove) HINT_ROW_HEIGHT else 0.dp
}

/** Above and below the board together. */
private val BOARD_PADDING = 4.dp
private val MIN_BUTTON_SIZE = 36.dp
private val MAX_BUTTON_SIZE = 72.dp
private val KEYPAD_HORIZONTAL_GAPS = 32.dp
private val KEYPAD_VERTICAL_GAPS = 16.dp
private val HEADER_AND_SPACING = 58.dp

/** The tallest Hint row (44.dp) with its padding and the gap below it. */
private val HINT_ROW_HEIGHT = 52.dp

/**
 * On a screen tall enough for the board, full-width keypad and a Hint row, the Hint button goes above the keypad.
 * Otherwise it takes a sixth column to the left of the keypad, [hintGap] apart, which makes all buttons narrower.
 * In a large window it is always there, and the sizes come from [resolveLargePortraitLayout].
 */
internal fun resolvePortraitKeypadLayout(
    screenWidth: Dp,
    screenHeight: Dp,
    availableWidth: Dp,
    showHints: Boolean,
    hintGap: Dp,
    isLargeWindow: Boolean = false
): PortraitKeypadLayout {
    if (isLargeWindow) {
        val layout = resolveLargePortraitLayout(screenWidth, screenHeight - HEADER_AND_SPACING, hintGap.takeIf { showHints })
        return PortraitKeypadLayout(layout.buttonSize, isHintAbove = false)
    }
    // The board is a square as wide as the screen.
    val keypadHeight = screenHeight - screenWidth - HEADER_AND_SPACING - KEYPAD_VERTICAL_GAPS
    val fullWidthButtonSize = minOf((availableWidth - KEYPAD_HORIZONTAL_GAPS) / 5f, MAX_BUTTON_SIZE)
    val isHintAbove = showHints && fullWidthButtonSize * 3 + HINT_ROW_HEIGHT <= keypadHeight
    val widthLimit = if (showHints && !isHintAbove) {
        (availableWidth - KEYPAD_HORIZONTAL_GAPS - hintGap) / 6f
    } else {
        fullWidthButtonSize
    }
    return PortraitKeypadLayout(
        buttonSize = minOf(widthLimit, keypadHeight / 3f, MAX_BUTTON_SIZE).coerceAtLeast(MIN_BUTTON_SIZE),
        isHintAbove = isHintAbove
    )
}
