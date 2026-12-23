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

import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SolveCellTest {
    @Test
    fun `solving a cell stops the clock and keeps the time played since the last resume`() {
        val game = SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false))
        game.start()
        game.playingDuration = 90_000L
        while (game.playingDuration < 90_005L) Unit

        val cell = game.board.getCell(0, 2)
        game.solveCell(cell)
        cell.value shouldBe 4
        game.isSolverUsed shouldBe true
        val duration = game.playingDuration
        duration shouldBeGreaterThan 90_004L

        game.resume()
        game.playingDuration shouldBe duration
    }
}
