/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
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
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.HintHighlight

/** Strategy: SDC - Sue De Coq
 * Search for an SDC Type 1 or Type 2.
 */
class NextStepSDC(
    private val stringResolver: StringResolver,
    private val board: SudokuBoard,
    private val hintLevel: HintLevels ): NextStep(stringResolver) {

    override fun search(): Boolean {
        return checkForSDC()
    }

    // enum for a loop over rol and col
    enum class LineTypes {
        LineRow,
        LineCol
    }

    /** sdcData
     *  structure to keep the data of a sdc
     */
    private data class SDCData(var strategy: StrategyIds = StrategyIds.NONE) {

        var lineCell = Cell()
            //get() = field
            set(value) {
                field = value
                this.biValueCandidates = (lineCell.primaryMarks.marksValues +
                    blockCell.primaryMarks.marksValues).sorted()
            }

        var blockCell = Cell()
            //get() = field
            set(value) {
                field = value
                this.biValueCandidates = (lineCell.primaryMarks.marksValues +
                    blockCell.primaryMarks.marksValues).sorted()
            }

        // will be set by setting lineCell or blockCell
        var biValueCandidates = listOf<Int>()

        // common cells in line and block, no solved, with 2..5 candidates
        var lineBlockCells = listOf<Cell>()

        var lineType: LineTypes = LineTypes.LineRow

        var subSetCells = listOf<Cell>()

        // only for type 2
        var subSetExtraCandidate: Int = 0
    }

    /** checkForSDC()
     *
     * - SDC = Sue de Coq = Two-Sector Disjoint Subsets
     *
     * 		- one bi-value cell in a line
     * 		- one bi-value cell in a block
     * 		- subset cells
     * 			- type 1 -> two cells
     * 			- type 2 -> three cells
     *
     *
     * Message:
     *
     *  "SDC - Sue de Coq - Type 1 (N4)"
     *  " ⊞ Line cell ➠ [ r7c2 ] ➠ {5,7}"
     *  " ⊞ Block cell ➠ [ r8c6 ] ➠ {1,3}"
     *  " ⊞ Subset cells ➠ [ r7c4,r7c5 ]"
     * 	" ✎ remove candidate {3} from [ r9c4,r9c5,r9c6 ]"
     *
     *  "SDC - Sue de Coq - Type 2 (N5)"
     *
     */
    private fun checkForSDC(): Boolean {

        // search all bi-value cells
        val biValueCells = getBoardBiValueCells(board)

        // find first bi-value cell in row or column => lineCell
        forLineCell@ for (lineCell in biValueCells) {
            // use in line type ROW and COL
            forLineType@ for (lineType in LineTypes.entries) {
                // find second bi-value in block => blockCell
                forBlockCell@ for (blockCell in biValueCells) {

                    // fill SDC data
                    val sdc = SDCData()
                    sdc.lineCell = lineCell
                    sdc.blockCell = blockCell
                    sdc.lineType = lineType

                    // find the 2 or 3 cells in the line and check count of candidates
                    if (!findLineBlockCells(sdc)) continue@forBlockCell

                    // three cells -> check type 2 before check for type 1
                    if (sdc.lineBlockCells.size == 3) {
                        if (checkForSDCType2(sdc)) {
                            buildMessageSDC(sdc)
                            return true
                        }
                    }

                    // two or three cells -> check for type 1
                    if (checkForSDCType1(sdc)) {
                        buildMessageSDC(sdc)
                        return true
                    }

                }// forBlockCell@
            }// forLineType@
        }// forLineCell@

        // no SDC found
        return false
    }


    /** checkForSDCType1()
     */
    private fun checkForSDCType1(sdc: SDCData): Boolean {

        // find possible subset cells
        val possibleSubSetCells = mutableListOf<Cell>()
        forMarkValueCheck@ for (cell in sdc.lineBlockCells) {
            // only 2 up 4 candidates are allowed
            if (cell.primaryMarks.marksValues.size <= 4) {
                // only candidates of the bi-value cells are allowed
                for (markValue in cell.primaryMarks.marksValues) {
                    if (markValue !in sdc.biValueCandidates) continue@forMarkValueCheck
                }
                possibleSubSetCells.add(cell)
            }
        }
        if (possibleSubSetCells.size < 2) return false

        // in case of 3 cells build combinations of 2 cells
        val subSetCellsCombinations = combinations(possibleSubSetCells,2)

        // check each pair of cells for possible actions
        forCombination@ for (subSetCellsCombination in subSetCellsCombinations) {

            // check that all candidates are in the subset
            val subSetCandidates = (subSetCellsCombination[0].primaryMarks.marksValues +
                subSetCellsCombination[1].primaryMarks.marksValues).toSet().toList()
            if (!subSetCandidates.containsAll(sdc.biValueCandidates)) continue@forCombination

            // get action cells for row/col
            var possibleActionCells = if (sdc.lineType == LineTypes.LineRow) {
                board.getHousesRows()[sdc.lineCell.rowIndex].cells.toList()
            } else {
                board.getHousesColumns()[sdc.lineCell.columnIndex].cells.toList()
            }
            forX@ for (cell in possibleActionCells) {
                if (cell.value != 0) continue@forX
                if (cell in subSetCellsCombination) continue@forX
                if (cell == sdc.lineCell) continue@forX
                for (candidate in sdc.lineCell.primaryMarks.marksValues) {
                    if (cell.primaryMarks.hasNumber(candidate)) {
                        nextStepActionRemoveCandidatesAddCell(candidate,cell)
                    }
                }
            }

            // get action cells for block
            possibleActionCells = board.getHousesSectors()[sdc.blockCell.sectorIndex].cells.toList()
            forX@ for (cell in possibleActionCells) {
                if (cell.value != 0) continue@forX
                if (cell in subSetCellsCombination) continue@forX
                if (cell == sdc.blockCell) continue@forX
                for (candidate in sdc.blockCell.primaryMarks.marksValues) {
                    if (cell.primaryMarks.hasNumber(candidate)) {
                        nextStepActionRemoveCandidatesAddCell(candidate,cell)
                    }
                }
            }

            // action found?
            if (nextStepActionRemoveCandidates.isNotEmpty()) {
                sdc.subSetCells = subSetCellsCombination
                sdc.strategy = StrategyIds.SUE_DE_COQ_TYPE_1
                return true
            }

        }// forCombination@
        return false
    }


    /** checkForSDCType2()
     */
    private fun checkForSDCType2(sdc: SDCData): Boolean {

        // build list with different candidates in subset
        val subSetCandidates = (sdc.lineBlockCells[0].primaryMarks.marksValues +
            sdc.lineBlockCells[1].primaryMarks.marksValues +
            sdc.lineBlockCells[2].primaryMarks.marksValues).toSet().toList()

        // subset should contain 5 different candidates = 2 * bi-value + 1 * extra
        if (subSetCandidates.size != 5) return false

        // subset should contain values of bi-value cells
        if (!subSetCandidates.containsAll(sdc.biValueCandidates)) return false

        // get subset extra candidate
        val subSetExtraCandidate = subSetCandidates.filter { it !in sdc.biValueCandidates }.toList().first()

        // get action cells for row/col
        var possibleActionCells = if (sdc.lineType == LineTypes.LineRow) {
            board.getHousesRows()[sdc.lineCell.rowIndex].cells.toList()
        } else {
            board.getHousesColumns()[sdc.lineCell.columnIndex].cells.toList()
        }
        forX@ for (cell in possibleActionCells) {
            if (cell.value != 0) continue@forX
            if (cell in sdc.lineBlockCells) continue@forX
            if (cell == sdc.lineCell) continue@forX
            for (candidate in sdc.lineCell.primaryMarks.marksValues) {
                if (cell.primaryMarks.hasNumber(candidate)) {
                    nextStepActionRemoveCandidatesAddCell(candidate,cell)
                }
            }
            if (cell.primaryMarks.hasNumber(subSetExtraCandidate)) {
                nextStepActionRemoveCandidatesAddCell(subSetExtraCandidate,cell)
            }
        }

        // get action cells for block
        possibleActionCells = board.getHousesSectors()[sdc.blockCell.sectorIndex].cells.toList()
        forX@ for (cell in possibleActionCells) {
            if (cell.value != 0) continue@forX
            if (cell in sdc.lineBlockCells) continue@forX
            if (cell == sdc.blockCell) continue@forX
            for (candidate in sdc.blockCell.primaryMarks.marksValues) {
                if (cell.primaryMarks.hasNumber(candidate)) {
                    nextStepActionRemoveCandidatesAddCell(candidate,cell)
                }
            }
            if (cell.primaryMarks.hasNumber(subSetExtraCandidate)) {
                nextStepActionRemoveCandidatesAddCell(subSetExtraCandidate,cell)
            }
        }

        // action found?
        if (nextStepActionRemoveCandidates.isNotEmpty()) {
            sdc.subSetExtraCandidate = subSetExtraCandidate
            sdc.subSetCells = sdc.lineBlockCells
            sdc.strategy = StrategyIds.SUE_DE_COQ_TYPE_2
            return true
        }

        return false
    }


    /** findLineBlockCells()
     */
    private fun findLineBlockCells(sdc: SDCData): Boolean {

        // not the same cells
        if (sdc.lineCell == sdc.blockCell) return false

        // not in the same block
        if (sdc.lineCell.sectorIndex == sdc.blockCell.sectorIndex) return false

        // not in the same row/column
        if (sdc.lineType == LineTypes.LineRow) {
            if (sdc.lineCell.rowIndex == sdc.blockCell.rowIndex) return false
        } else {
            if (sdc.lineCell.columnIndex == sdc.blockCell.columnIndex) return false
        }

        // not the same candidates
        for (candidate in sdc.lineCell.primaryMarks.marksValues) {
            if (sdc.blockCell.primaryMarks.hasNumber(candidate)) return false
        }

        // must be in the same block line
        if (sdc.lineType == LineTypes.LineRow) {
            val sectorIndexLine = sdc.lineCell.sectorIndex / 3
            val sectorIndexBlock = sdc.blockCell.sectorIndex / 3
            if (sectorIndexLine != sectorIndexBlock) return false
        } else {
            val sectorIndexLine = sdc.lineCell.sectorIndex % 3
            val sectorIndexBlock = sdc.blockCell.sectorIndex % 3
            if (sectorIndexLine != sectorIndexBlock) return false
        }

        // collect possible cells
        val possibleCells = mutableListOf<Cell>()
        if (sdc.lineType == LineTypes.LineRow) {
            val rowX = sdc.lineCell.rowIndex
            val col1 = (sdc.blockCell.sectorIndex % 3) * 3
            possibleCells.add(board.getCell(rowX,col1))
            possibleCells.add(board.getCell(rowX,col1+1))
            possibleCells.add(board.getCell(rowX,col1+2))
        } else {
            val colX = sdc.lineCell.columnIndex
            val row1 = (sdc.blockCell.sectorIndex / 3) * 3
            possibleCells.add(board.getCell(row1,colX))
            possibleCells.add(board.getCell(row1+1,colX))
            possibleCells.add(board.getCell(row1+2,colX))
        }

        // remove ready cells and cells with the wrong count of candidates
        val lineBlockCells = mutableListOf<Cell>()
        for (cell in possibleCells) {
            if (cell.value == 0
                && cell.primaryMarks.marksValues.size >= 2
                && cell.primaryMarks.marksValues.size <= 5) lineBlockCells.add(cell)
        }
        if (lineBlockCells.size < 2) return false

        // found cells
        sdc.lineBlockCells = lineBlockCells.toList()
        return true
    }


    /** buildMessageForSDC()
     */
    private fun buildMessageSDC(sdc: SDCData) {

        nextStepState = NextStepStates.STEP_FOUND
        nextStepStrategyId = sdc.strategy
        nextStepStrategyName = nextStepStrategyId.getStrategyName(stringResolver)

        var regionCells = mutableListOf<Cell>()
        if (sdc.lineType == LineTypes.LineRow) {
            regionCells.addAll(sdc.lineCell.row!!.cells)
        } else {
            regionCells.addAll(sdc.lineCell.column!!.cells)
        }
        regionCells.addAll(sdc.blockCell.sector!!.cells)
        regionCells = regionCells.toSet().toList() as MutableList

        val actionCells = nextStepActionRemoveCandidates.values.flatten().toSet().toList()

        var causeCells = mutableListOf<Cell>()
        causeCells.add(sdc.lineCell)
        causeCells.add(sdc.blockCell)
        causeCells.addAll(sdc.subSetCells)
        causeCells = causeCells.toSet().toList() as MutableList

        when (hintLevel) {
            HintLevels.LEVEL1 -> {
                nextStepText = nextStepStrategyName
            }

            HintLevels.LEVEL2 -> {
                nextStepText = nextStepStrategyName
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_line,
                    formatCellMarks(sdc.lineCell)
                )
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_block,
                    formatCellMarks(sdc.blockCell)
                )
            }

            HintLevels.LEVEL3 -> {
                nextStepText = nextStepStrategyName
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_line,
                    "[${sdc.lineCell.gridAddress}] ➠ ${formatCellMarks(sdc.lineCell)}"
                )
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_block,
                    "[${sdc.blockCell.gridAddress}] ➠ ${formatCellMarks(sdc.blockCell)}"
                )
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_subset,
                    getCellsGridAddress(sdc.subSetCells)
                )
                if (sdc.strategy == StrategyIds.SUE_DE_COQ_TYPE_2) {
                    nextStepText += "\n" + stringResolver.getString(
                        R.string.hint_strategy_sue_de_coq_extra_candidate,
                        "{${sdc.subSetExtraCandidate}}"
                    )
                }
                cellsToHighlight[HintHighlight.REGION] =
                    regionCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.CAUSE] =
                    causeCells.map { it.rowIndex to it.columnIndex }
            }

            HintLevels.LEVEL4 -> {
                nextStepText = nextStepStrategyName
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_line,
                    "[${sdc.lineCell.gridAddress}] ➠ ${formatCellMarks(sdc.lineCell)}"
                )
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_block,
                    "[${sdc.blockCell.gridAddress}] ➠ ${formatCellMarks(sdc.blockCell)}"
                )
                nextStepText += "\n" + stringResolver.getString(
                    R.string.hint_strategy_sue_de_coq_subset,
                    getCellsGridAddress(sdc.subSetCells)
                )
                if (sdc.strategy == StrategyIds.SUE_DE_COQ_TYPE_2) {
                    nextStepText += "\n" + stringResolver.getString(
                        R.string.hint_strategy_sue_de_coq_extra_candidate,
                        "{${sdc.subSetExtraCandidate}}"
                    )
                }
                nextStepText += "\n" + getNextStepActionRemoveCandidatesAsText()
                cellsToHighlight[HintHighlight.REGION] =
                    regionCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.CAUSE] =
                    causeCells.map { it.rowIndex to it.columnIndex }
                cellsToHighlight[HintHighlight.TARGET] =
                    actionCells.map { it.rowIndex to it.columnIndex }
            }
        }
    }
}



