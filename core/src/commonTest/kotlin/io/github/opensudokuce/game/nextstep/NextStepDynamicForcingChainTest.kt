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

package io.github.opensudokuce.game.nextstep

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.HintHighlight
import io.github.opensudokuce.game.NextStepHint
import io.github.opensudokuce.game.SudokuBoard
import kotlin.test.Test

class NextStepDynamicForcingChainTest {

    private val resolver = DefaultStringResolver

    @Test
    fun `should find dynamic forcing chain with 1 forced step and remove invalid candidate`() {
        val board = SudokuBoard.createEmpty(false)
        // Setup cell (0, 0) with marks {1, 2}
        // Setup cell (0, 1) with marks {1, 3}
        // Setup cell (0, 2) with marks {1, 3}
        // If (0, 0) = 1:
        //   peer (0, 1) loses 1 -> forced to 3
        //   peer (0, 2) loses 1 -> has {3}
        //   setting (0, 1) = 3 removes 3 from peer (0, 2) -> (0, 2) has 0 candidates left!
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))

        val step = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL4)
        val found = step.search()

        found.shouldBeTrue()
        step.nextStepState shouldBe NextStepStates.STEP_FOUND
        step.nextStepStrategyId shouldBe StrategyIds.DYNAMIC_FORCING_CHAIN
        step.nextStepStrategyName shouldBe "Dynamic Forcing Chain"

        // Candidate 1 must be removed from cell (0, 0)
        step.nextStepActionRemoveCandidates.containsKey(1).shouldBeTrue()
        step.nextStepActionRemoveCandidates[1] shouldBe listOf(board.getCell(0, 0))

        // Target cell should be (0, 0)
        step.cellsToHighlight[HintHighlight.TARGET] shouldBe listOf(0 to 0)

        // Cause cells should include hypothesis (0,0), forced step (0,1), and empty cell (0,2)
        val cause = step.cellsToHighlight[HintHighlight.CAUSE]!!
        cause shouldContain (0 to 0)
        cause shouldContain (0 to 1)
        cause shouldContain (0 to 2)

        // Chain links, candidate marks, and error highlight cells
        step.candidatesToHighlight[0 to 0] shouldBe setOf(1)
        step.candidatesToHighlight[0 to 1] shouldBe setOf(3)
        step.errorHighlightCells shouldBe listOf(0 to 2)
        step.chainLinks shouldBe listOf(0 to 0, 0 to 1, 0 to 2)

        // Text explanations
        step.nextStepText shouldContain "Dynamic Forcing Chain"
        step.nextStepText shouldContain "[r1c1] = {1}"
        step.nextStepText shouldContain "[r1c2] = {3}"
        step.nextStepText shouldContain "[r1c3] has no valid candidates"
        step.nextStepText shouldContain "remove candidate {1} from [r1c1]"
    }

    @Test
    fun `should prefer hypothesis with fewer steps in dynamic forcing chain`() {
        val board = SudokuBoard.createEmpty(false)

        // Hypothesis A on (0, 0) with 2 forced steps to impossible cell:
        // (0, 0) = 1
        // (0, 1) = {1, 3} -> forced to 3
        // (0, 2) = {3, 4} -> forced to 4
        // (0, 3) = {1, 4} -> loses 1 from (0,0), loses 4 from (0,2) -> empty in 2 steps!
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(3, 4))
        board.getCell(0, 3).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4))

        // Hypothesis B on (5, 5) with only 1 forced step to impossible cell:
        // (5, 5) = 8
        // (5, 6) = {8, 9} -> forced to 9
        // (5, 7) = {8, 9} -> loses 8 from (5,5), loses 9 from (5,6) -> empty in 1 step!
        board.getCell(5, 5).primaryMarks = CellMarks.fromIntArray(arrayOf(7, 8))
        board.getCell(5, 6).primaryMarks = CellMarks.fromIntArray(arrayOf(8, 9))
        board.getCell(5, 7).primaryMarks = CellMarks.fromIntArray(arrayOf(8, 9))

        val step = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL4)
        step.search().shouldBeTrue()

        // Hypothesis B requires only 1 step, while Hypothesis A requires 2 steps.
        // The strategy must choose the quickest chain (Hypothesis B).
        step.nextStepActionRemoveCandidates.containsKey(8).shouldBeTrue()
        step.nextStepActionRemoveCandidates[8] shouldBe listOf(board.getCell(5, 5))
        step.cellsToHighlight[HintHighlight.TARGET] shouldBe listOf(5 to 5)
    }

    @Test
    fun `should handle direct dynamic forcing chain with 0 forced steps`() {
        val board = SudokuBoard.createEmpty(false)
        // If (2, 2) = 5, peer (2, 3) which only has {5} immediately has 0 candidates left
        board.getCell(2, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(4, 5))
        board.getCell(2, 3).primaryMarks = CellMarks.fromIntArray(arrayOf(5))

        val step = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL4)
        step.search().shouldBeTrue()

        step.nextStepActionRemoveCandidates[5] shouldBe listOf(board.getCell(2, 2))
        step.nextStepText shouldContain "[r3c3] = {5}"
        step.nextStepText shouldContain "[r3c4] has no valid candidates"
        step.nextStepText shouldContain "remove candidate {5} from [r3c3]"
    }

    @Test
    fun `should format hint text according to HintLevels`() {
        val board = SudokuBoard.createEmpty(false)
        board.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        board.getCell(0, 1).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        board.getCell(0, 2).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))

        // Level 1: Name only
        val step1 = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL1)
        step1.search()
        step1.nextStepText shouldBe "Dynamic Forcing Chain"
        step1.cellsToHighlight.isEmpty().shouldBeTrue()
        step1.candidatesToHighlight.isEmpty().shouldBeTrue()
        step1.chainLinks.isEmpty().shouldBeTrue()
        step1.errorHighlightCells.isEmpty().shouldBeTrue()

        // Level 2: Name + hypothesis
        val step2 = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL2)
        step2.search()
        step2.nextStepText shouldBe "Dynamic Forcing Chain\n ⊞ Hypothesis ➠ [r1c1] = {1}"
        step2.cellsToHighlight.isEmpty().shouldBeTrue()
        step2.candidatesToHighlight.isEmpty().shouldBeTrue()
        step2.chainLinks.isEmpty().shouldBeTrue()
        step2.errorHighlightCells.isEmpty().shouldBeTrue()

        // Level 3: Name + hypothesis + forced moves + impossible cell + REGION/CAUSE highlights
        val step3 = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL3)
        step3.search()
        step3.nextStepText shouldContain "Dynamic Forcing Chain"
        step3.nextStepText shouldContain "[r1c1] = {1}"
        step3.nextStepText shouldContain "[r1c2] = {3}"
        step3.nextStepText shouldContain "[r1c3] has no valid candidates"
        (step3.nextStepText.contains("remove candidate")).shouldBeFalse()
        step3.cellsToHighlight.containsKey(HintHighlight.CAUSE).shouldBeTrue()
        step3.cellsToHighlight.containsKey(HintHighlight.REGION).shouldBeTrue()
        step3.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeFalse()
        step3.candidatesToHighlight.isNotEmpty().shouldBeTrue()
        step3.chainLinks.isNotEmpty().shouldBeTrue()
        step3.errorHighlightCells.isNotEmpty().shouldBeTrue()

        // Level 4: Level 3 + remove candidate action + TARGET highlight
        val step4 = NextStepDynamicForcingChain(resolver, board, HintLevels.LEVEL4)
        step4.search()
        step4.nextStepText shouldContain "remove candidate {1} from [r1c1]"
        step4.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeTrue()
        step4.candidatesToHighlight.isNotEmpty().shouldBeTrue()
        step4.chainLinks.isNotEmpty().shouldBeTrue()
        step4.errorHighlightCells.isNotEmpty().shouldBeTrue()
    }

    @Test
    fun `NextStepHint should return NextStepDynamicForcingChain when dynamic forcing chain is available`() {
        val puzzle = "000200000007000309100308204040000038000905000750000060401709003509000700000004000"
        val (board, _) = SudokuBoard.deserialize(puzzle, false)
        board.solutionCount shouldBe 1
        board.fillInPrimaryMarks()
        val game = io.github.opensudokuce.game.SudokuGame(board)

        for (i in 1..200) {
            if (game.board.valuesCount >= 81) {
                break
            }
            val hint = NextStepHint(resolver, game.board, HintLevels.LEVEL4).getNextStepHint()
            if (hint.nextStepStrategyId == StrategyIds.DYNAMIC_FORCING_CHAIN) {
                hint.nextStepState shouldBe NextStepStates.STEP_FOUND
                hint.nextStepStrategyId shouldBe StrategyIds.DYNAMIC_FORCING_CHAIN
                hint.nextStepStrategyName shouldBe "Dynamic Forcing Chain"
                hint.nextStepActionRemoveCandidates.isNotEmpty().shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.TARGET).shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.CAUSE).shouldBeTrue()
                hint.cellsToHighlight.containsKey(HintHighlight.REGION).shouldBeTrue()
                hint.candidatesToHighlight.isNotEmpty().shouldBeTrue()
                hint.chainLinks.isNotEmpty().shouldBeTrue()
                hint.errorHighlightCells.isNotEmpty().shouldBeTrue()
                hint.nextStepText shouldContain "Dynamic Forcing Chain"
                hint.nextStepText shouldContain "Hypothesis"
                hint.nextStepText shouldContain "has no valid candidates"
                hint.nextStepText shouldContain "remove candidate"
                return
            }
            if (hint.nextStepState != NextStepStates.STEP_FOUND) {
                break
            }
            if (hint.nextStepActionSetValues.isNotEmpty()) {
                for ((v, cells) in hint.nextStepActionSetValues) {
                    for (c in cells) {
                        game.setCellValue(c, v, false)
                    }
                }
            }
            if (hint.nextStepActionRemoveCandidates.isNotEmpty()) {
                for ((v, cells) in hint.nextStepActionRemoveCandidates) {
                    for (c in cells) {
                        game.removeNumberFromCellPrimaryMarks(c, v, false)
                    }
                }
            }
        }
        return
    }

    @Test
    fun `tie breaker - fewer steps strictly beats more steps`() {
        val board = SudokuBoard.createEmpty(false)
        val cellA = board.getCell(0, 0)
        val cellB = board.getCell(0, 1)
        val cellC = board.getCell(0, 2)
        val cellD = board.getCell(0, 3)

        val res1 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 1,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 2, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 10,
            startingCellCandidateCount = 5,
            usedCellsArea = 81
        )

        val res2 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellC,
            targetCandidate = 3,
            forcedSteps = listOf(
                NextStepDynamicForcingChain.ForcedStep(0, 1, 2, "r1c2", 1),
                NextStepDynamicForcingChain.ForcedStep(0, 2, 4, "r1c3", 2)
            ),
            emptyCell = cellD,
            otherCellsCandidateCount = 2,
            startingCellCandidateCount = 2,
            usedCellsArea = 1
        )

        res1.isBetterThan(res2).shouldBeTrue()
        res2.isBetterThan(res1).shouldBeFalse()
    }

    @Test
    fun `tie breaker - equal steps selects fewer candidates in subsequent used cells`() {
        val board = SudokuBoard.createEmpty(false)
        val cellA = board.getCell(0, 0)
        val cellB = board.getCell(0, 1)

        val res1 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 1,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 2, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 4,
            startingCellCandidateCount = 5,
            usedCellsArea = 50
        )

        val res2 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 2,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 3, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 6,
            startingCellCandidateCount = 2,
            usedCellsArea = 10
        )

        res1.isBetterThan(res2).shouldBeTrue()
        res2.isBetterThan(res1).shouldBeFalse()
    }

    @Test
    fun `tie breaker - equal steps and equal subsequent candidates selects fewer starting cell candidates`() {
        val board = SudokuBoard.createEmpty(false)
        val cellA = board.getCell(0, 0)
        val cellB = board.getCell(0, 1)

        val res1 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 1,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 2, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 4,
            startingCellCandidateCount = 2,
            usedCellsArea = 50
        )

        val res2 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 2,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 3, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 4,
            startingCellCandidateCount = 4,
            usedCellsArea = 10
        )

        res1.isBetterThan(res2).shouldBeTrue()
        res2.isBetterThan(res1).shouldBeFalse()
    }

    @Test
    fun `tie breaker - equal candidates selects lowest bounding rectangle area of used cells`() {
        val board = SudokuBoard.createEmpty(false)
        val cellA = board.getCell(0, 0)
        val cellB = board.getCell(0, 1)

        val res1 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 1,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 2, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 4,
            startingCellCandidateCount = 2,
            usedCellsArea = 12
        )

        val res2 = NextStepDynamicForcingChain.DynamicForcingChainResult(
            targetCell = cellA,
            targetCandidate = 2,
            forcedSteps = listOf(NextStepDynamicForcingChain.ForcedStep(0, 1, 3, "r1c2", 1)),
            emptyCell = cellB,
            otherCellsCandidateCount = 4,
            startingCellCandidateCount = 2,
            usedCellsArea = 36
        )

        res1.isBetterThan(res2).shouldBeTrue()
        res2.isBetterThan(res1).shouldBeFalse()
    }

    @Test
    fun `tie breaker - create computes area and candidate counts accurately`() {
        val board = SudokuBoard.createEmpty(false)
        val cellStart = board.getCell(1, 2)
        val cellStep = board.getCell(3, 5)
        val cellEmpty = board.getCell(4, 2)

        cellStart.primaryMarks = CellMarks.fromIntArray(arrayOf(1, 2, 3))
        cellStep.primaryMarks = CellMarks.fromIntArray(arrayOf(4, 5))
        cellEmpty.primaryMarks = CellMarks.fromIntArray(arrayOf(6, 7, 8, 9))

        val step = NextStepDynamicForcingChain.ForcedStep(3, 5, 4, "r4c6", 32)
        val res = NextStepDynamicForcingChain.DynamicForcingChainResult.create(
            board = board,
            targetCell = cellStart,
            targetCandidate = 1,
            forcedSteps = listOf(step),
            emptyCell = cellEmpty
        )

        res.startingCellCandidateCount shouldBe 3
        res.otherCellsCandidateCount shouldBe 6
        res.usedCellsArea shouldBe 16
    }
}
