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

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStepStates
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StringResolver
import kotlin.test.Test

class NextStepHintTest {

    private val testResolver = StringResolver { resId, formatArgs ->
        "resId:$resId[${formatArgs.joinToString(",")}]"
    }

    @Test
    fun `should detect wrong values as first hint`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        // Set a wrong value in cell (0,2): solution is 4, set to 1
        val cell02 = board.getCell(0, 2)
        cell02.value = 1

        val hint = NextStepHint(testResolver, board, HintLevels.LEVEL4).getNextStepHint()
        hint.nextStepState shouldBe NextStepStates.PROBLEM_FOUND
        hint.nextStepStrategyId shouldBe StrategyIds.WRONG_VALUES
        hint.nextStepText.isNotEmpty().shouldBeTrue()
        hint.cellsToHighlight.isNotEmpty().shouldBeTrue()
    }

    @Test
    fun `should find solving strategy on board with valid candidates`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)
        board.solutionCount shouldBe 1
        board.fillInPrimaryMarks()

        val hint = NextStepHint(testResolver, board, HintLevels.LEVEL4).getNextStepHint()
        hint.nextStepState shouldBe NextStepStates.STEP_FOUND
        (hint.nextStepStrategyId != StrategyIds.NONE).shouldBeTrue()
        (hint.nextStepStrategyId != StrategyIds.NO_NEXT_STEP_FOUND).shouldBeTrue()
        hint.nextStepText.isNotEmpty().shouldBeTrue()
    }
}
