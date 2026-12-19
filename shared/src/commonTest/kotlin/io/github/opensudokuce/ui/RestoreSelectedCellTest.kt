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

package io.github.opensudokuce.ui

import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.isDecember
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.game.SudokuGameState
import kotlin.test.Test

class RestoreSelectedCellTest {
    private val settings = GameSettingsRepository(MapSettings())
    private val game = SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false))

    private fun restoredCell(puzzleId: Long): Pair<Int, Int> {
        val gameState = SudokuGameState(game)
        restoreSelectedCell(gameState, puzzleId, settings)
        return gameState.selectedRow to gameState.selectedCol
    }

    private fun leaveWithSelectedCell(puzzleId: Long, row: Int, column: Int) {
        settings.lastGamePuzzleId = puzzleId
        settings.lastGameSelectedRow = row
        settings.lastGameSelectedColumn = column
    }

    @Test
    fun `the puzzle played last opens with the cell it was left with`() {
        game.setCellValue(game.board.getCell(0, 2), 4, isManual = true)
        leaveWithSelectedCell(7L, 4, 5)
        restoredCell(7L) shouldBe (4 to 5)
    }

    @Test
    fun `another started puzzle opens with the cell of its last move`() {
        game.setCellValue(game.board.getCell(0, 2), 4, isManual = true)
        leaveWithSelectedCell(8L, 4, 5)
        restoredCell(7L) shouldBe (0 to 2)
    }

    @Test
    fun `a new puzzle opens with no cell selected`() {
        leaveWithSelectedCell(8L, 4, 5)
        restoredCell(7L) shouldBe (-1 to -1)
    }

    @Test
    fun `a solved puzzle opens with no cell selected`() {
        SudokuGameState(game).solvePuzzle()
        leaveWithSelectedCell(7L, 4, 5)
        restoredCell(7L) shouldBe (-1 to -1)
    }

    @Test
    fun `the challenge is offered in December only`() {
        isDecember("2026-12-01_00-00-00") shouldBe true
        isDecember("2026-11-12_12-12-12") shouldBe false
    }
}
