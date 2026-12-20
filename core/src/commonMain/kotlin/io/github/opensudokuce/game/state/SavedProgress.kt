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

package io.github.opensudokuce.game.state

import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.command.CommandStack
import io.github.opensudokuce.game.definition.PuzzleBoard

/**
 * What the player did in a puzzle, in the form it is stored in.
 *
 * @property boardState a [BoardState] encoded by [BoardStateCodec], null if nothing is entered
 * @property history a [HistoryData] encoded by [HistoryCodec], null if there are no moves to undo or redo
 */
class SavedProgress(val boardState: ByteArray?, val history: ByteArray?) {
    val isEmpty: Boolean get() = boardState == null && history == null

    /** Puts the saved state on [board], which must hold the puzzle's own digits only, and returns its history. */
    fun restoreTo(board: SudokuBoard): MoveHistory = try {
        // Both are read before the board is changed, so damaged data leaves a puzzle that can be played from the start.
        val state = BoardStateCodec.decode(boardState, CELL_COUNT, DIGIT_COUNT)
        val moves = HistoryCodec.decode(history, CELL_COUNT, DIGIT_COUNT)
        state.applyTo(board)
        board.validateAllCells()
        MoveHistory(board, moves)
    } catch (_: IllegalArgumentException) {
        MoveHistory(board)
    }

    companion object {
        val EMPTY = SavedProgress(null, null)

        private val CELL_COUNT = PuzzleBoard.CLASSIC.cellCount
        private val DIGIT_COUNT = PuzzleBoard.CLASSIC.digits.length

        fun of(board: SudokuBoard, history: HistoryData): SavedProgress =
            SavedProgress(BoardStateCodec.encode(BoardState.of(board), DIGIT_COUNT), HistoryCodec.encode(history))

        /**
         * Reads the text form used by XML files. Data that cannot be read counts as a puzzle that was not played;
         * a history that cannot be read is left out.
         */
        fun fromText(cellsData: String?, commandStack: String?): SavedProgress {
            if (cellsData.isNullOrEmpty()) return EMPTY
            val hasMoves = !commandStack.isNullOrEmpty() && commandStack != "0|"
            if (!hasMoves && hasCluesOnly(cellsData)) return EMPTY
            val (board, dataVersion) = try {
                SudokuBoard.deserialize(cellsData, false)
            } catch (_: Exception) {
                return EMPTY
            }
            val history = try {
                CommandStack(board).apply { deserialize(commandStack, dataVersion) }.toHistoryData()
            } catch (_: Exception) {
                HistoryData(emptyList(), 0)
            }
            return of(board, history)
        }

        /**
         * True if [cellsData] surely holds nothing but the puzzle's own digits: 81 plain digits, or version 4 or 5 data
         * without entered values, pencil marks and colors. Does not build a board, because large imports need it for every puzzle.
         */
        internal fun hasCluesOnly(cellsData: String): Boolean {
            if (cellsData.length == CELL_COUNT) return cellsData.all { it in '0'..'9' || it == '.' }
            val contents = when {
                cellsData.startsWith("version: 4\n") -> "|0|0|"
                cellsData.startsWith("version: 5\n") -> "|0|0|0|"
                else -> return false
            }
            val cellLength = contents.length + 3 // value, contents, editable, '|'
            val start = cellsData.indexOf('\n') + 1
            if (cellsData.length != start + CELL_COUNT * cellLength) return false
            for (cell in 0..<CELL_COUNT) {
                val pos = start + cell * cellLength
                val value = cellsData[pos]
                if (value !in '0'..'9' || !cellsData.startsWith(contents, pos + 1)) return false
                if (cellsData[pos + cellLength - 2] != (if (value == '0') '1' else '0') || cellsData[pos + cellLength - 1] != '|') return false
            }
            return true
        }
    }
}
