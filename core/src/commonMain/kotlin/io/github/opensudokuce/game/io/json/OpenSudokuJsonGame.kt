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

package io.github.opensudokuce.game.io.json

import io.github.opensudokuce.game.SudokuBoard.Companion.SUDOKU_SIZE
import io.github.opensudokuce.game.state.BoardState
import io.github.opensudokuce.game.state.BoardStateCodec
import io.github.opensudokuce.game.state.CellField
import io.github.opensudokuce.game.state.HistoryAction
import io.github.opensudokuce.game.state.HistoryCheckpoint
import io.github.opensudokuce.game.state.HistoryCodec
import io.github.opensudokuce.game.state.HistoryData
import io.github.opensudokuce.game.state.HistoryRecord
import io.github.opensudokuce.game.state.MoveHistory
import io.github.opensudokuce.game.state.SavedProgress
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Reads what was played on a puzzle of [OpenSudokuJson], the object `game`. */
internal object OpenSudokuJsonGame {
    private const val CELL_COUNT = SUDOKU_SIZE * SUDOKU_SIZE
    private const val ALL_MARKS = (1 shl SUDOKU_SIZE) - 1

    fun isBoard(text: String): Boolean = text.length == CELL_COUNT && text.all { it in '0'..'9' }

    /**
     * A board that cannot be read counts as a puzzle that was not played; of a history that cannot be read, the moves
     * closest to the present are kept.
     */
    fun readProgress(givens: String, game: JsonObject): SavedProgress {
        val contents = readOrNull { readContents(givens, game) } ?: return SavedProgress.EMPTY
        val history = game.obj("history")?.let { History(givens, contents).read(it) }
        return SavedProgress(BoardStateCodec.encode(contents.toBoardState(givens), SUDOKU_SIZE), history?.let(HistoryCodec::encode))
    }

    private fun readContents(givens: String, game: JsonObject): Contents {
        val contents = Contents()
        givens.forEachIndexed { cell, digit -> contents[CellField.VALUE, cell] = digit.digitToInt() }
        game["entries"]?.let { entries ->
            val digits = (entries as? JsonPrimitive)?.content?.takeIf(::isBoard) ?: fail("Wrong entries")
            digits.forEachIndexed { cell, digit ->
                if (digit != '0' && givens[cell] == '0') contents[CellField.VALUE, cell] = digit.digitToInt()
            }
        }
        for ((name, cellContents) in game.obj("cells").orEmpty()) {
            val cell = readCell(name)
            cellContents.asObject()["marks"]?.let { contents[CellField.PRIMARY_MARKS, cell] = readMarks(it) }
            cellContents.asObject()["centerMarks"]?.let { contents[CellField.SECONDARY_MARKS, cell] = readMarks(it) }
            cellContents.asObject()["color"]?.let { contents[CellField.COLOR, cell] = readColor(it) }
        }
        return contents
    }

    /** `r1c1` to `r9c9`: row, then column. */
    private fun readCell(name: String?): Int {
        if (name == null || name.length != 4 || name[0] != 'r' || name[2] != 'c' || name[1] !in '1'..'9' || name[3] !in '1'..'9') {
            fail("Wrong cell")
        }
        return (name[1] - '1') * SUDOKU_SIZE + (name[3] - '1')
    }

    private fun readMarks(marks: JsonElement?): Int = (marks as? JsonArray ?: fail("Wrong marks")).fold(0) { bits, digit ->
        bits or (1 shl (readNumber(digit, 1..SUDOKU_SIZE) - 1))
    }

    private fun readDigit(digit: JsonElement?): Int = readNumber(digit, 0..SUDOKU_SIZE)

    private fun readColor(color: JsonElement?): Int = readNumber(color, 0..CellField.MAX_COLOR)

    private fun readNumber(number: JsonElement?, range: IntRange): Int =
        (number as? JsonPrimitive)?.intOrNull?.takeIf { it in range } ?: fail("Wrong number")

    /** All fields of all cells, in the order of [MoveHistory.snapshot]. */
    private class Contents(val snapshot: IntArray = IntArray(CellField.entries.size * CELL_COUNT)) {
        operator fun get(field: CellField, cell: Int): Int = snapshot[field.ordinal * CELL_COUNT + cell]
        operator fun set(field: CellField, cell: Int, content: Int) {
            snapshot[field.ordinal * CELL_COUNT + cell] = content
        }

        fun copy() = Contents(snapshot.copyOf())

        fun toBoardState(givens: String) = BoardState(
            CellField.entries.associateWith { field ->
                List(CELL_COUNT) { cell -> if (field == CellField.VALUE && givens[cell] != '0') 0 else this[field, cell] }
            }.filterValues { contents -> contents.any { it != 0 } }
        )
    }

    /**
     * Converts the moves of the file. A move tells what the cells held before it, but not always what they held after it.
     * So the moves played are taken back one after another, starting from the board as it is [now], and those that can be
     * redone are made on it. The app has no branches: only the way that is being played is read.
     */
    private class History(private val givens: String, private val now: Contents) {
        private var board = now
        private var boardBeforeAction = now.snapshot
        private var focusCell: Int? = null

        fun read(history: JsonObject): HistoryData {
            val played = convert { records ->
                for (move in moves(history["moves"]).asReversed()) readMove(move, records, isRedo = false)
                finishAction(records, isRedo = false)
            }.asReversed()
            val undone = convert { records ->
                // The last item is the first to be redone.
                for (group in moves(history["redo"]).asReversed()) {
                    for (move in moves(group)) readMove(move, records, isRedo = true)
                    finishAction(records, isRedo = true)
                }
            }
            return HistoryData(played + undone, played.size)
        }

        private fun moves(moves: JsonElement?): List<JsonElement> = moves?.asArray().orEmpty()

        private fun convert(read: (MutableList<HistoryRecord>) -> Unit): List<HistoryRecord> {
            board = now.copy()
            boardBeforeAction = now.snapshot
            focusCell = null
            val records = mutableListOf<HistoryRecord>()
            // The records made before a damaged move are correct.
            readOrNull { read(records) }
            return records
        }

        private fun readMove(json: JsonElement, records: MutableList<HistoryRecord>, isRedo: Boolean) {
            val move = json.asObject()
            when (val name = move.string("do")) {
                "begin" -> finishAction(records, isRedo)
                "checkpoint" -> {
                    finishAction(records, isRedo)
                    if (records.lastOrNull() !is HistoryCheckpoint) records += HistoryCheckpoint
                }
                else -> {
                    val cell = move["cell"]?.let { readCell(it.asText()) }
                    if (isRedo) redo(name, move, cell) else undo(name, move, cell)
                    if (focusCell == null || isRedo) focusCell = cell ?: focusCell
                }
            }
        }

        private fun finishAction(records: MutableList<HistoryRecord>, isRedo: Boolean) {
            val after = board.snapshot
            val changes = if (isRedo) MoveHistory.changesBetween(boardBeforeAction, after) else MoveHistory.changesBetween(after, boardBeforeAction)
            if (changes.isNotEmpty()) records += HistoryAction.of(focusCell, changes)
            boardBeforeAction = after.copyOf()
            focusCell = null
        }

        private fun undo(name: String?, move: JsonObject, cell: Int?) {
            when (name) {
                "value", "valueRemovingMarks" -> board[CellField.VALUE, editable(cell)] = readDigit(move["was"])
                "marks" -> board[CellField.PRIMARY_MARKS, cell ?: fail("No cell")] = readMarks(move["was"])
                "centerMarks" -> board[CellField.SECONDARY_MARKS, cell ?: fail("No cell")] = readMarks(move["was"])
                "color" -> board[CellField.COLOR, cell ?: fail("No cell")] = move["was"]?.let(::readColor) ?: 0
                "fillMarks", "fillAllMarks", "clearAllMarks", "clearMarks", "clearCenterMarks", "clearColors" -> {}
                else -> fail("Unknown move")
            }
            forEachCellBefore(move) { field, changedCell, before -> board[field, changedCell] = before }
        }

        private fun redo(name: String?, move: JsonObject, cell: Int?) {
            when (name) {
                "value" -> board[CellField.VALUE, editable(cell)] = readDigit(move["value"])
                "valueRemovingMarks" -> {
                    val value = readDigit(move["value"])
                    board[CellField.VALUE, editable(cell)] = value
                    val removed = if (value == 0) 0 else 1 shl (value - 1)
                    forEachCellBefore(move) { field, changedCell, before -> board[field, changedCell] = before and removed.inv() }
                }
                "marks" -> board[CellField.PRIMARY_MARKS, cell ?: fail("No cell")] = readMarks(move["marks"])
                "centerMarks" -> board[CellField.SECONDARY_MARKS, cell ?: fail("No cell")] = readMarks(move["marks"])
                "color" -> board[CellField.COLOR, cell ?: fail("No cell")] = readColor(move["color"])
                "fillMarks" -> forEachCellBefore(move) { field, changedCell, _ -> board[field, changedCell] = candidates(changedCell) }
                "fillAllMarks" -> forEachCellBefore(move) { field, changedCell, _ -> board[field, changedCell] = ALL_MARKS }
                "clearAllMarks", "clearMarks", "clearCenterMarks", "clearColors" ->
                    forEachCellBefore(move) { field, changedCell, _ -> board[field, changedCell] = 0 }
                else -> fail("Unknown move")
            }
        }

        private fun editable(cell: Int?): Int = cell?.takeIf { givens[it] == '0' } ?: fail("Not a cell of the player")

        /** The cells that a move changed besides its own one, with what they held before. */
        private inline fun forEachCellBefore(move: JsonObject, action: (field: CellField, cell: Int, before: Int) -> Unit) {
            for ((name, marks) in move.obj("marksWere").orEmpty()) action(CellField.PRIMARY_MARKS, readCell(name), readMarks(marks))
            for ((name, marks) in move.obj("centerMarksWere").orEmpty()) action(CellField.SECONDARY_MARKS, readCell(name), readMarks(marks))
            for ((name, color) in move.obj("colorsWere").orEmpty()) action(CellField.COLOR, readCell(name), readColor(color))
        }

        /** Digits that are not in the row, column or box of [cell] yet. */
        private fun candidates(cell: Int): Int {
            var used = 0
            for (other in 0..<CELL_COUNT) {
                val isSameRow = other / SUDOKU_SIZE == cell / SUDOKU_SIZE
                val isSameColumn = other % SUDOKU_SIZE == cell % SUDOKU_SIZE
                val isSameBox = other / 27 == cell / 27 && other % SUDOKU_SIZE / 3 == cell % SUDOKU_SIZE / 3
                val value = board[CellField.VALUE, other]
                if (value > 0 && (isSameRow || isSameColumn || isSameBox)) used = used or (1 shl (value - 1))
            }
            return ALL_MARKS and used.inv()
        }
    }
}
