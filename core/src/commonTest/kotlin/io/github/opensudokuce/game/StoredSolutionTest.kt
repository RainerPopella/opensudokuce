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

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class StoredSolutionTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"

    private fun game(clues: String, stored: String?) = SudokuGame(SudokuBoard.fromString(clues, false)).also { it.solution = stored }

    @Test
    fun `complete solution and one without the clues are both read`() {
        val withoutClues = solution.mapIndexed { cell, digit -> if (puzzle[cell] == '0') digit else '0' }.joinToString("")
        for (stored in listOf(solution, withoutClues)) withClue(stored) {
            val game = game(puzzle, stored)
            game.board.solutionCount shouldBe 1
            game.board.hasMistakes shouldBe false
            game.solve() shouldBe 1
            game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN) shouldBe solution
        }
    }

    @Test
    fun `solution that cannot be read is calculated again`() {
        for (stored in listOf("", "123", solution.dropLast(1), "x".repeat(81))) withClue(stored) {
            val game = game(puzzle, stored)
            game.board.solutionCount shouldBe 1
            game.solve() shouldBe 1
            game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN) shouldBe solution
        }
        game("0".repeat(81), "").board.solutionCount shouldBe 2
        game("55" + "0".repeat(79), "").board.solutionCount shouldBe 0
    }

    @Test
    fun `none means no solution`() {
        game("55" + "0".repeat(79), "none").board.solutionCount shouldBe 0
    }
}
