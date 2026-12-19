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

package io.github.opensudokuce.game

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import kotlin.test.Test

class PlatformTimeTest {

    @Test
    fun `formatDateTime should return non empty formatted string for valid timestamp`() {
        val millis = 1700000000000L
        val formatted = formatDateTime(millis)
        formatted.shouldNotBeEmpty()
    }

    @Test
    fun `SudokuGame should calculate givens and inputted cells correctly`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)
        val game = SudokuGame(board)

        game.givensCount shouldBe 30
        game.inputtedCellsCount shouldBe 0

        val cell = board.getCell(0, 2)
        game.setCellValue(cell, 4, false)
        game.inputtedCellsCount shouldBe 1
    }
}
