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

/** Sizes of the board and of the square keypad buttons in a large window. */
internal data class LargeBoardLayout(val boardSize: Dp, val buttonSize: Dp)

/** Limits of the button size as a part of the board. The board gives up some space, so that the buttons are bigger than its cells. */
internal const val MIN_BUTTON_TO_BOARD = 1f / 8f
internal const val MAX_BUTTON_TO_BOARD = 1f / 7f

/** Width of a keypad with buttons of the given size: five columns with their gaps and side padding. */
internal fun keypadWidth(buttonSize: Dp): Dp = buttonSize * 5 + 32.dp

/** Height of the three keypad rows with their gaps and padding. */
internal fun keypadHeight(buttonSize: Dp): Dp = buttonSize * 3 + KEYPAD_ROW_GAPS

private val KEYPAD_ROW_GAPS = 14.dp

/** Smallest space between the board and the keypad beside it. */
private val PANE_GAP = 24.dp

/**
 * Board above the keypad. [width] and [height] are the space for both of them. With [hintGap] the Hint button takes a sixth column,
 * that far from the keypad.
 */
internal fun resolveLargePortraitLayout(width: Dp, height: Dp, hintGap: Dp?): LargeBoardLayout {
    val spaceForSquares = height - KEYPAD_ROW_GAPS
    val boardSize = minOf(width, spaceForSquares / (1f + 3f * MIN_BUTTON_TO_BOARD))
    val widthLimit = if (hintGap != null) (width - keypadWidth(0.dp) - hintGap) / 6f else (width - keypadWidth(0.dp)) / 5f
    return LargeBoardLayout(boardSize, minOf(boardSize * MAX_BUTTON_TO_BOARD, (spaceForSquares - boardSize) / 3f, widthLimit))
}

/** Board to the left of the keypad. [heightAboveKeypad] is taken by the Hint button in the keypad pane. */
internal fun resolveLargeLandscapeLayout(width: Dp, height: Dp, heightAboveKeypad: Dp): LargeBoardLayout {
    val spaceForSquares = width - keypadWidth(0.dp) - PANE_GAP
    val boardSize = minOf(height, spaceForSquares / (1f + 5f * MIN_BUTTON_TO_BOARD))
    return LargeBoardLayout(
        boardSize,
        minOf(boardSize * MAX_BUTTON_TO_BOARD, (spaceForSquares - boardSize) / 5f, (height - heightAboveKeypad - KEYPAD_ROW_GAPS) / 3f)
    )
}
