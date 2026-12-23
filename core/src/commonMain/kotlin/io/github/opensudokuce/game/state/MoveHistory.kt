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

import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.SudokuBoard

/** Undo and redo history of the moves made on [board]. [data] must belong to the board as it is now. */
class MoveHistory(private val board: SudokuBoard, data: HistoryData = HistoryData(emptyList(), 0)) {
    private val records = data.records.toMutableList()

    /** Number of records that are applied to the board; the later ones were undone. */
    private var position = data.position

    val data: HistoryData get() = HistoryData(records.toList(), position)

    val canUndo: Boolean get() = (0..<position).any { records[it] is HistoryAction }

    val canRedo: Boolean get() = (position..<records.size).any { records[it] is HistoryAction }

    val hasCheckpoint: Boolean get() = (0..<position).any { records[it] is HistoryCheckpoint }

    /** The cell in which the player made the last action that was not undone. */
    val lastFocusCell: Cell?
        get() = (position - 1 downTo 0).firstNotNullOfOrNull { (records[it] as? HistoryAction)?.focusCell }?.let(::cellAt)

    /**
     * Runs [change] and records everything it changed on the board as one action. Undone actions can no longer be redone
     * after it, unless nothing changed. With [isUnsettled] the action waits for [settle].
     */
    fun record(focusCell: Cell? = null, isUnsettled: Boolean = false, change: () -> Unit) {
        val before = snapshot(board)
        inBatch(change)
        val changes = changesBetween(before, snapshot(board))
        if (changes.isEmpty()) return

        records.subList(position, records.size).clear()
        records.add(HistoryAction.of(focusCell?.let(::indexOf), changes, isUnsettled))
        position = records.size
    }

    /** Unsettled actions whose value is on the board now, the oldest first. Those undone or overwritten may come back. */
    internal val unsettledActions: List<HistoryAction>
        get() {
            val overwrittenCells = mutableSetOf<Int>()
            val actions = mutableListOf<HistoryAction>()
            for (i in position - 1 downTo 0) {
                val action = records[i] as? HistoryAction ?: continue
                if (action.isUnsettled && action.focusCell !in overwrittenCells) actions.add(action)
                action.changes.forEach { if (it.field == CellField.VALUE) overwrittenCells.add(it.cell) }
            }
            return actions.reversed()
        }

    internal fun focusCellOf(action: HistoryAction): Cell = cellAt(action.focusCell!!)

    /**
     * Ends the wait of an unsettled [action]. The history becomes the same as if the action had removed [removedMarks]
     * (bits of the digits for each cell) at once, so marks added or removed by the player since then stay as they are.
     */
    internal fun settle(action: HistoryAction, removedMarks: Map<Cell, Int> = emptyMap()) {
        val index = records.indexOfFirst { it === action }
        if (index < 0) return
        records[index] = HistoryAction.of(action.focusCell, action.changes)
        inBatch {
            for ((cell, digits) in removedMarks) {
                removeMarksSince(index, cell, CellField.PRIMARY_MARKS, digits)
                removeMarksSince(index, cell, CellField.SECONDARY_MARKS, digits)
            }
        }
        // Later actions that only removed the same marks are left without any change.
        for (i in records.indices.reversed()) {
            if ((records[i] as? HistoryAction)?.changes?.isEmpty() == true) {
                records.removeAt(i)
                if (i < position) position--
            }
        }
    }

    private fun removeMarksSince(index: Int, cell: Cell, field: CellField, digits: Int) {
        val cellIndex = indexOf(cell)
        fun changeIn(record: HistoryRecord) = (record as? HistoryAction)?.changes?.find { it.field == field && it.cell == cellIndex }
        fun replaceChange(i: Int, old: Int, new: Int) {
            val action = records[i] as HistoryAction
            val others = action.changes.filterNot { it.field == field && it.cell == cellIndex }
            val changes = if (old == new) others else others + CellChange(field, cellIndex, old, new)
            records[i] = HistoryAction.of(action.focusCell, changes, action.isUnsettled)
        }

        var content = field.read(cell)
        for (i in position - 1 downTo index + 1) changeIn(records[i])?.let { content = it.old }
        // Marks that were there when the action was made and that no later action has removed yet.
        var remaining = content and digits
        if (remaining == 0) return
        replaceChange(index, changeIn(records[index])?.old ?: content, content - remaining)
        for (i in index + 1..records.size) {
            if (i == position) field.write(cell, field.read(cell) - remaining)
            val change = records.getOrNull(i)?.let(::changeIn) ?: continue
            val old = change.old - remaining
            remaining = remaining and change.new
            replaceChange(i, old, change.new - remaining)
        }
    }

    /** Takes back the last action. Returns the cell it was made in, if there is one. */
    fun undo(): Cell? {
        if (!canUndo) return null
        while (records[position - 1] is HistoryCheckpoint) position--
        return stepBack()
    }

    /** Makes the last undone action again. Returns the cell it was made in, if there is one. */
    fun redo(): Cell? {
        if (!canRedo) return null
        while (records[position] is HistoryCheckpoint) position++
        val action = records[position++] as HistoryAction
        while (records.getOrNull(position) is HistoryCheckpoint) position++
        return apply(action) { it.new }
    }

    /** Marks the current state, unless it is marked already. */
    fun setCheckpoint() {
        if (records.getOrNull(position - 1) is HistoryCheckpoint) return
        records.add(position++, HistoryCheckpoint)
    }

    /**
     * Undoes the actions made after the last checkpoint, or all of them if there is none. If no action was made
     * after it, goes back to the checkpoint before. The only checkpoint is then just removed, and all actions stay.
     */
    fun undoToCheckpoint() {
        if (position == 0) return
        if (records[position - 1] is HistoryCheckpoint && records.indexOf(HistoryCheckpoint) == position - 1) {
            records.removeAt(--position)
            return
        }
        inBatch {
            do {
                stepBack()
            } while (position > 0 && records[position - 1] !is HistoryCheckpoint)
        }
        board.validateAllCells()
    }

    /** Undoes actions until no value on the board is wrong. */
    fun undoToSolvableState() {
        require(board.solutionCount == 1) { "This puzzle has ${board.solutionCount} solutions" }
        inBatch {
            while (canUndo && board.hasMistakes) undo()
        }
        board.validateAllCells()
    }

    fun clear() {
        records.clear()
        position = 0
    }

    private fun stepBack(): Cell? = when (val record = records[--position]) {
        is HistoryAction -> apply(record) { it.old }
        is HistoryCheckpoint -> null
    }

    private fun apply(action: HistoryAction, content: (CellChange) -> Int): Cell? {
        inBatch {
            for (change in action.changes) {
                val cell = cellAt(change.cell)
                change.field.write(cell, content(change))
                if (change.field == CellField.VALUE && board.isEditMode) cell.isEditable = cell.value == 0
            }
        }
        board.validateAllCells()
        val cell = action.focusCell ?: action.changes.lastOrNull { it.field == CellField.VALUE }?.cell
        return cell?.let(::cellAt)
    }

    private inline fun inBatch(change: () -> Unit) {
        board.beginBatchUpdate()
        try {
            change()
        } finally {
            board.endBatchUpdate()
        }
    }

    private fun indexOf(cell: Cell): Int = cell.rowIndex * board.cells[0].size + cell.columnIndex

    private fun cellAt(index: Int): Cell = board.cells[0].size.let { width -> board.getCell(index / width, index % width) }

    internal companion object {
        /** Contents of all fields of all cells, one field after another. */
        fun snapshot(board: SudokuBoard): IntArray {
            val cells = board.cells.flatten()
            return IntArray(CellField.entries.size * cells.size) { i -> CellField.entries[i / cells.size].read(cells[i % cells.size]) }
        }

        fun changesBetween(before: IntArray, after: IntArray): List<CellChange> {
            val cellCount = before.size / CellField.entries.size
            return before.indices.filter { before[it] != after[it] }.map { i ->
                CellChange(CellField.entries[i / cellCount], i % cellCount, before[i], after[i])
            }
        }
    }
}
