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
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SquareScreenLayoutTest {
    private fun layout(width: Dp, height: Dp, isLarge: Boolean = false, ordinary: Dp = minOf(height, width / 2f)) =
        resolveSquareScreenLayout(width, height, showHints = true, isLargeWindow = isLarge, ordinaryBoardSize = ordinary)

    @Test
    fun squarePhonesGetABiggerBoard() {
        for (size in listOf(344.dp, 395.dp, 464.dp)) {
            val square = layout(size, size - 90.dp).shouldNotBeNull()
            square.boardSize shouldBeGreaterThan size / 2f * 1.15f
            square.buttonSize shouldBeGreaterThanOrEqualTo 32.dp
        }
    }

    @Test
    fun boardAndKeypadFit() {
        for (isLarge in listOf(false, true)) {
            for (width in 320..1000 step 20) for (height in 220..1000 step 20) {
                val square = layout(width.dp, height.dp, isLarge, ordinary = 0.dp) ?: continue
                val button = square.buttonSize
                square.boardSize shouldBeLessThanOrEqualTo height.dp
                square.boardSize + 8.dp + narrowKeypadWidth(button) shouldBeLessThanOrEqualTo width.dp + 0.1.dp
                button * 5 + 24.dp + hintButtonHeight(button) + hintKeypadGap(button) + 4.dp shouldBeLessThanOrEqualTo height.dp + 0.1.dp
            }
        }
    }

    @Test
    fun wideKeypadStaysWithoutABiggerBoard() {
        layout(800.dp, 300.dp) shouldBe null
        layout(344.dp, 640.dp, ordinary = 344.dp) shouldBe null
        // The ordinary layout has as big a board.
        layout(344.dp, 400.dp, ordinary = 260.dp) shouldBe null
        // Too low for five rows of buttons.
        layout(280.dp, 220.dp) shouldBe null
    }
}
