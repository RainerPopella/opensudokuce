/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2026 by Open Sudoku authors.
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

import io.github.opensudokuce.R
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.HintHighlight
import io.github.opensudokuce.game.SudokuBoard

/** Strategy: Dynamic Forcing Chain
 *
 * Generic fallback strategy when no pattern-based strategy is found.
 * Tests candidate moves from pencil marks and searches for an assumption that leads to an
 * impossible situation (meaning another cell cannot be filled without breaking Sudoku rules).
 * Among all such candidates, the one that produces an impossible cell with the fewest forced steps
 * is chosen. The candidate is then eliminated from the target cell's primary pencil marks.
 */
class NextStepDynamicForcingChain(
    private val stringResolver: StringResolver,
    private val board: SudokuBoard,
    private val hintLevel: HintLevels
) : NextStep(stringResolver) {

    data class ForcedStep(
        val rowIndex: Int,
        val colIndex: Int,
        val value: Int,
        val gridAddress: String,
        val idx: Int
    )

    internal class DynamicForcingChainResult(
        val targetCell: Cell,
        val targetCandidate: Int,
        val forcedSteps: List<ForcedStep>,
        val emptyCell: Cell,
        val otherCellsCandidateCount: Int,
        val startingCellCandidateCount: Int,
        val usedCellsArea: Int
    ) {
        val stepCount: Int get() = forcedSteps.size

        fun isBetterThan(other: DynamicForcingChainResult): Boolean {
            if (this.stepCount != other.stepCount) {
                return this.stepCount < other.stepCount
            }
            if (this.otherCellsCandidateCount != other.otherCellsCandidateCount) {
                return this.otherCellsCandidateCount < other.otherCellsCandidateCount
            }
            if (this.startingCellCandidateCount != other.startingCellCandidateCount) {
                return this.startingCellCandidateCount < other.startingCellCandidateCount
            }
            if (this.usedCellsArea != other.usedCellsArea) {
                return this.usedCellsArea < other.usedCellsArea
            }
            return false
        }

        companion object {
            fun create(
                board: SudokuBoard,
                targetCell: Cell,
                targetCandidate: Int,
                forcedSteps: List<ForcedStep>,
                emptyCell: Cell
            ): DynamicForcingChainResult {
                val otherCells = (forcedSteps.map { board.getCell(it.rowIndex, it.colIndex) } + emptyCell).distinct()
                val otherCandidates = otherCells.sumOf { it.primaryMarks.marksValues.size }
                val startingCandidates = targetCell.primaryMarks.marksValues.size

                val allUsedCells = (listOf(targetCell) + otherCells).distinct()
                val minRow = allUsedCells.minOf { it.rowIndex }
                val maxRow = allUsedCells.maxOf { it.rowIndex }
                val minCol = allUsedCells.minOf { it.columnIndex }
                val maxCol = allUsedCells.maxOf { it.columnIndex }
                val area = (maxRow - minRow + 1) * (maxCol - minCol + 1)

                return DynamicForcingChainResult(
                    targetCell = targetCell,
                    targetCandidate = targetCandidate,
                    forcedSteps = forcedSteps,
                    emptyCell = emptyCell,
                    otherCellsCandidateCount = otherCandidates,
                    startingCellCandidateCount = startingCandidates,
                    usedCellsArea = area
                )
            }
        }
    }

    // Precomputed peers for every cell index (0..80)
    private val peers: Array<IntArray> = Array(81) { idx ->
        val r = idx / 9
        val c = idx % 9
        val bR = (r / 3) * 3
        val bC = (c / 3) * 3
        val peerList = mutableListOf<Int>()
        for (i in 0..8) {
            val rIdx = r * 9 + i
            if (rIdx != idx && rIdx !in peerList) peerList.add(rIdx)
            val cIdx = i * 9 + c
            if (cIdx != idx && cIdx !in peerList) peerList.add(cIdx)
        }
        for (dr in 0..2) {
            for (dc in 0..2) {
                val bIdx = (bR + dr) * 9 + (bC + dc)
                if (bIdx != idx && bIdx !in peerList) peerList.add(bIdx)
            }
        }
        peerList.toIntArray()
    }

    // 27 houses: 9 rows, 9 cols, 9 boxes
    private val houses: Array<IntArray> = Array(27) { hIdx ->
        when {
            hIdx < 9 -> {
                IntArray(9) { c -> hIdx * 9 + c }
            }
            hIdx < 18 -> {
                val c = hIdx - 9
                IntArray(9) { r -> r * 9 + c }
            }
            else -> {
                val b = hIdx - 18
                val bR = (b / 3) * 3
                val bC = (b % 3) * 3
                val arr = IntArray(9)
                var count = 0
                for (dr in 0..2) {
                    for (dc in 0..2) {
                        arr[count++] = (bR + dr) * 9 + (bC + dc)
                    }
                }
                arr
            }
        }
    }

    override fun search(): Boolean {
        return checkForDynamicForcingChain()
    }

    private fun findForcingChainForHypothesis(
        startIdx: Int,
        startDigit: Int,
        maxDepth: Int,
        initialValues: IntArray,
        initialCandidates: IntArray
    ): Pair<List<ForcedStep>, Int>? {
        // Step 0: Apply hypothesis
        val values0 = initialValues.copyOf()
        val candidates0 = initialCandidates.copyOf()

        values0[startIdx] = startDigit
        candidates0[startIdx] = 0
        val startMask = (1 shl startDigit).inv()
        for (peerIdx in peers[startIdx]) {
            if (values0[peerIdx] == 0) {
                candidates0[peerIdx] = candidates0[peerIdx] and startMask
            }
        }

        // Check if directly at depth 0 (after hypothesis), some cell has 0 candidates
        for (idx in 0..80) {
            if (values0[idx] == 0 && initialCandidates[idx] != 0 && candidates0[idx] == 0) {
                return Pair(emptyList(), idx)
            }
        }

        if (maxDepth <= 0) return null

        // BFS to find the shortest sequence of forced moves resulting in an impossible cell
        data class BFSNode(
            val steps: List<ForcedStep>,
            val values: IntArray,
            val candidates: IntArray,
            val placedIndices: Set<Int>
        )

        val queue = ArrayDeque<BFSNode>()
        queue.add(BFSNode(emptyList(), values0, candidates0, setOf(startIdx)))
        val visitedSets = mutableSetOf<Set<Int>>()
        visitedSets.add(setOf(startIdx))

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current.steps.size >= maxDepth) continue

            // Find all forced moves (singles)
            val forcedMoves = mutableListOf<ForcedStep>()
            for (idx in 0..80) {
                if (current.values[idx] == 0 && current.candidates[idx].countOneBits() == 1) {
                    val digit = current.candidates[idx].countTrailingZeroBits()
                    val r = idx / 9
                    val c = idx % 9
                    forcedMoves.add(ForcedStep(r, c, digit, board.getCell(r, c).gridAddress, idx))
                }
            }

            // If no naked singles, check for hidden singles in houses
            if (forcedMoves.isEmpty()) {
                for (house in houses) {
                    for (digit in 1..9) {
                        val digitMask = 1 shl digit
                        var count = 0
                        var targetIdx = -1
                        var alreadyPlaced = false
                        for (idx in house) {
                            if (current.values[idx] == digit) {
                                alreadyPlaced = true
                                break
                            }
                            if (current.values[idx] == 0 && (current.candidates[idx] and digitMask) != 0) {
                                count++
                                targetIdx = idx
                            }
                        }
                        if (!alreadyPlaced && count == 1 && targetIdx != -1) {
                            val r = targetIdx / 9
                            val c = targetIdx % 9
                            val step = ForcedStep(r, c, digit, board.getCell(r, c).gridAddress, targetIdx)
                            if (forcedMoves.none { it.idx == targetIdx }) {
                                forcedMoves.add(step)
                            }
                        }
                    }
                }
            }

            for (move in forcedMoves) {
                val nextPlaced = current.placedIndices + move.idx
                if (nextPlaced in visitedSets) continue
                visitedSets.add(nextPlaced)

                val newValues = current.values.copyOf()
                val newCandidates = current.candidates.copyOf()

                newValues[move.idx] = move.value
                newCandidates[move.idx] = 0
                val mask = (1 shl move.value).inv()
                for (peerIdx in peers[move.idx]) {
                    if (newValues[peerIdx] == 0) {
                        newCandidates[peerIdx] = newCandidates[peerIdx] and mask
                    }
                }

                val newSteps = current.steps + move

                // Check if any unsolved cell now has 0 candidates
                var emptyIdx = -1
                for (idx in 0..80) {
                    if (newValues[idx] == 0 && initialCandidates[idx] != 0 && newCandidates[idx] == 0) {
                        emptyIdx = idx
                        break
                    }
                }

                if (emptyIdx != -1) {
                    return Pair(newSteps, emptyIdx)
                }

                if (newSteps.size < maxDepth) {
                    queue.add(BFSNode(newSteps, newValues, newCandidates, nextPlaced))
                }
            }
        }

        return null
    }

    private fun checkForDynamicForcingChain(): Boolean {
        // Collect all unsolved cells with primary pencil marks
        val candidatesList = mutableListOf<Pair<Cell, Int>>()
        for (row in board.cells) {
            for (cell in row) {
                if (cell.value == 0 && cell.primaryMarks.marksValues.isNotEmpty()) {
                    for (candidate in cell.primaryMarks.marksValues.sorted()) {
                        candidatesList.add(cell to candidate)
                    }
                }
            }
        }
        if (candidatesList.isEmpty()) return false

        // Precompute board state bitmasks
        val initialValues = IntArray(81)
        val initialCandidates = IntArray(81)
        for (r in 0..8) {
            for (c in 0..8) {
                val cell = board.getCell(r, c)
                val idx = r * 9 + c
                initialValues[idx] = cell.value
                if (cell.value == 0) {
                    var mask = 0
                    for (mark in cell.primaryMarks.marksValues) {
                        if (mark in 1..9) {
                            mask = mask or (1 shl mark)
                        }
                    }
                    initialCandidates[idx] = mask
                }
            }
        }

        var bestResult: DynamicForcingChainResult? = null
        var minSteps = Int.MAX_VALUE
        val defaultMaxDepth = 10

        for ((cell, candidate) in candidatesList) {
            val startIdx = cell.rowIndex * 9 + cell.columnIndex
            val currentMaxDepth = minOf(defaultMaxDepth, minSteps)
            val found = findForcingChainForHypothesis(
                startIdx,
                candidate,
                currentMaxDepth,
                initialValues,
                initialCandidates
            )

            if (found != null) {
                val (steps, emptyCellIdx) = found
                val emptyCell = board.getCell(emptyCellIdx / 9, emptyCellIdx % 9)
                val candidateResult = DynamicForcingChainResult.create(
                    board,
                    cell,
                    candidate,
                    steps,
                    emptyCell
                )
                if (bestResult == null || candidateResult.isBetterThan(bestResult)) {
                    bestResult = candidateResult
                    minSteps = candidateResult.stepCount
                }
            }
        }

        if (bestResult == null) return false

        val targetCell = bestResult.targetCell
        val targetCandidate = bestResult.targetCandidate
        val steps = bestResult.forcedSteps
        val emptyCell = bestResult.emptyCell

        nextStepState = NextStepStates.STEP_FOUND
        nextStepStrategyId = StrategyIds.DYNAMIC_FORCING_CHAIN
        nextStepStrategyName = nextStepStrategyId.getStrategyName(stringResolver)

        nextStepActionRemoveCandidates[targetCandidate] = mutableListOf(targetCell)

        val chainCells = (listOf(targetCell) + steps.map { board.getCell(it.rowIndex, it.colIndex) }).distinct()
        val causeCells = (chainCells + emptyCell).distinct()
        val regionCells = chainCells

        val candidateMap = mutableMapOf<Pair<Int, Int>, Set<Int>>()
        candidateMap[targetCell.rowIndex to targetCell.columnIndex] = setOf(targetCandidate)
        for (step in steps) {
            candidateMap[step.rowIndex to step.colIndex] = setOf(step.value)
        }

        val orderedChainLinks = (chainCells + emptyCell).map { it.rowIndex to it.columnIndex }
        val errorCells = listOf(emptyCell.rowIndex to emptyCell.columnIndex)

        val hypothesisText = stringResolver.getString(
            R.string.hint_strategy_dynamic_forcing_chain_hypothesis,
            "[${targetCell.gridAddress}]",
            "{$targetCandidate}"
        )

        val forcedMovesText = when {
            steps.size == 1 -> {
                val step = steps.first()
                stringResolver.getString(
                    R.string.hint_strategy_dynamic_forcing_chain_forced_move,
                    "[${step.gridAddress}] = {${step.value}}"
                )
            }
            steps.size > 1 -> {
                val chainText = steps.joinToString(" ➔ ") { "[${it.gridAddress}] = {${it.value}}" }
                stringResolver.getString(
                    R.string.hint_strategy_dynamic_forcing_chain_forced_moves,
                    chainText
                )
            }
            else -> ""
        }

        val impossibleCellText = stringResolver.getString(
            R.string.hint_strategy_dynamic_forcing_chain_impossible_cell,
            "[${emptyCell.gridAddress}]"
        )

        when (hintLevel) {
            HintLevels.LEVEL1 -> {
                nextStepText = nextStepStrategyName
            }
            HintLevels.LEVEL2 -> {
                nextStepText = nextStepStrategyName + "\n" + hypothesisText
            }
            HintLevels.LEVEL3 -> {
                var text = nextStepStrategyName + "\n" + hypothesisText
                if (forcedMovesText.isNotEmpty()) {
                    text += "\n" + forcedMovesText
                }
                text += "\n" + impossibleCellText
                nextStepText = text
                cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.CAUSE] = causeCells.map { it.rowIndex to it.columnIndex }
                candidatesToHighlight = candidateMap
                chainLinks = orderedChainLinks
                errorHighlightCells = errorCells
            }
            HintLevels.LEVEL4 -> {
                var text = nextStepStrategyName + "\n" + hypothesisText
                if (forcedMovesText.isNotEmpty()) {
                    text += "\n" + forcedMovesText
                }
                text += "\n" + impossibleCellText
                text += "\n" + getNextStepActionRemoveCandidatesAsText()
                nextStepText = text
                cellsToHighlight[HintHighlight.REGION] = regionCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.CAUSE] = causeCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.TARGET] = listOf(targetCell).map { it.rowIndex to it.columnIndex }
                candidatesToHighlight = candidateMap
                chainLinks = orderedChainLinks
                errorHighlightCells = errorCells
            }
        }

        return true
    }
}
