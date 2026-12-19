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

import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SudokuSolverTest {

    @Test
    fun `should solve valid puzzle with unique solution`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        val (solutionCount, validSolution) = SudokuSolver.solve(board)

        solutionCount shouldBe 1
        validSolution.shouldNotBeNull()

        // (0,2) was empty, solution is 4
        val cell02 = validSolution.first { it[0] == 0 && it[1] == 2 }
        cell02[2] shouldBe 4

        // When applied to board via solutionCount
        board.solutionCount shouldBe 1
        board.getCell(0, 0).value shouldBe 5
        board.getCell(0, 2).solution shouldBe 4
    }

    @Test
    fun `should detect multiple solutions for under-constrained puzzle`() {
        // An empty board has many solutions
        val emptyBoard = SudokuBoard.createEmpty(false)

        val (solutionCount, validSolution) = SudokuSolver.solve(emptyBoard)

        solutionCount shouldBeGreaterThan 1
        validSolution.shouldNotBeNull()

        val count = SudokuSolver.countSolutions(emptyBoard, 5)
        count shouldBeGreaterThan 1
    }

    @Test
    fun `should return zero solutions for invalid contradictory puzzle`() {
        // Two 5s in the first row
        val invalidPuzzle = "550070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(invalidPuzzle, false)

        val (solutionCount, validSolution) = SudokuSolver.solve(board)

        solutionCount shouldBe 0
        validSolution.shouldBeNull()
    }
}
