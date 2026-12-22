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
import androidx.compose.ui.unit.dp

/** Smallest button size at which the narrow keypad is used, and the one it aims for. */
private val MIN_BUTTON_SIZE = 32.dp
private val COMFORTABLE_BUTTON_SIZE = 36.dp
private val MAX_BUTTON_SIZE = 68.dp

private const val COLUMNS = 3
private const val ROWS = 5
private val HORIZONTAL_GAPS = 22.dp
private val VERTICAL_GAPS = 24.dp

/** Smallest space between the board and the keypad beside it. */
private val PHONE_PANE_GAP = 8.dp
private val LARGE_PANE_GAP = 24.dp

/** Width of the narrow keypad (3x5) with buttons of the given size. */
internal fun narrowKeypadWidth(buttonSize: Dp): Dp = buttonSize * COLUMNS + HORIZONTAL_GAPS

/** Height of the Hint button above a keypad with buttons of the given size. */
internal fun hintButtonHeight(buttonSize: Dp): Dp = when {
    buttonSize < 45.dp -> 32.dp
    buttonSize >= 60.dp -> 44.dp
    else -> 38.dp
}

/** Gap between the Hint button and the keypad below it. */
internal fun hintKeypadGap(buttonSize: Dp): Dp = if (buttonSize < 45.dp) 2.dp else 4.dp

private fun hintRowHeight(buttonSize: Dp): Dp = hintButtonHeight(buttonSize) + 4.dp + hintKeypadGap(buttonSize)

/**
 * Board with the narrow keypad to the right of it, for a nearly square window. [width] and [height] are the space for both of them.
 *
 * Null when the buttons would be too small, or when the board would not be bigger than [ordinaryBoardSize], which it has with the wide
 * keypad.
 */
internal fun resolveSquareScreenLayout(
    width: Dp,
    height: Dp,
    showHints: Boolean,
    isLargeWindow: Boolean,
    ordinaryBoardSize: Dp
): LargeBoardLayout? {
    val spaceForSquares = width - HORIZONTAL_GAPS - if (isLargeWindow) LARGE_PANE_GAP else PHONE_PANE_GAP
    val boardSize = minOf(
        height,
        spaceForSquares / (1f + COLUMNS * MIN_BUTTON_TO_BOARD),
        spaceForSquares - COMFORTABLE_BUTTON_SIZE * COLUMNS
    )
    val widthLimit = minOf((spaceForSquares - boardSize) / COLUMNS, if (isLargeWindow) boardSize * MAX_BUTTON_TO_BOARD else MAX_BUTTON_SIZE)
    val heightLimit = (height - VERTICAL_GAPS - if (showHints) hintRowHeight(widthLimit) else 0.dp) / ROWS
    val buttonSize = minOf(widthLimit, heightLimit)
    return LargeBoardLayout(boardSize, buttonSize).takeIf { buttonSize >= MIN_BUTTON_SIZE && boardSize > ordinaryBoardSize }
}
