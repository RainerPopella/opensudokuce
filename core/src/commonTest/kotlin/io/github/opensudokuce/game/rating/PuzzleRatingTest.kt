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

package io.github.opensudokuce.game.rating

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import kotlin.test.Test

class PuzzleRatingTest {

    // Valid unique solution puzzle
    private val validPuzzle = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

    // Contradictory board (two 5s in first row)
    private val noSolutionPuzzle = "552006000160900004049803620400000800083201590001000002097305240200009056000100970"

    // Empty board (many solutions)
    private val multipleSolutionsPuzzle = "0".repeat(81)

    @Test
    fun testValidPuzzleRating() {
        val (board, _) = SudokuBoard.deserialize(validPuzzle, false)
        val game = SudokuGame(board)
        val rating = PuzzleRating(game)

        val resultState = rating.startRatingOriginal()
        resultState shouldBe RatingResultState.RATING_FINISHED

        (rating.getRatingLevel() in 1..4) shouldBe true
        (rating.getRatingValue() >= 0) shouldBe true
        (rating.getStrategyUsedMap().isNotEmpty()) shouldBe true

        val table = rating.buildStrategyUsedTable()
        (table.isNotEmpty()) shouldBe true

        val text = rating.getRatingText()
        text shouldContain "Level:"
        text shouldContain "Rating:"
    }

    @Test
    fun testPuzzleWithNoSolution() {
        val (board, _) = SudokuBoard.deserialize(noSolutionPuzzle, false)
        val game = SudokuGame(board)
        val rating = PuzzleRating(game)

        val resultState = rating.startRatingOriginal()
        resultState shouldBe RatingResultState.PROBLEM_FOUND
        rating.getProblemText() shouldContain "no solution"
    }

    @Test
    fun testPuzzleWithMultipleSolutions() {
        val (board, _) = SudokuBoard.deserialize(multipleSolutionsPuzzle, false)
        val game = SudokuGame(board)
        val rating = PuzzleRating(game)

        val resultState = rating.startRatingOriginal()
        resultState shouldBe RatingResultState.PROBLEM_FOUND
        rating.getProblemText() shouldContain "multiple solutions"
    }

    @Test
    fun testRatingVersion() {
        io.github.opensudokuce.game.nextstep.StrategyIds.RATING_VERSION shouldBe 2
    }
}
