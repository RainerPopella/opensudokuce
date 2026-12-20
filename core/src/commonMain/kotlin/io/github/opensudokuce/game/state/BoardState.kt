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
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard

/**
 * What can change in a cell during a game.
 *
 * @property id stored in histories: never change or reuse an ID
 */
enum class CellField(val id: Int) {
    VALUE(0) {
        override fun read(cell: Cell) = cell.value
        override fun write(cell: Cell, content: Int) {
            cell.value = content
        }
    },
    PRIMARY_MARKS(1) {
        override fun read(cell: Cell) = cell.primaryMarks.binaryValue
        override fun write(cell: Cell, content: Int) {
            cell.primaryMarks = CellMarks(content)
        }
    },
    SECONDARY_MARKS(2) {
        override fun read(cell: Cell) = cell.secondaryMarks.binaryValue
        override fun write(cell: Cell, content: Int) {
            cell.secondaryMarks = CellMarks(content)
        }
    },
    COLOR(3) {
        override fun read(cell: Cell) = cell.color
        override fun write(cell: Cell, content: Int) {
            cell.color = content
        }
    };

    /** A value or color is its number, pencil marks are one bit per digit (bit 0 = the first digit). */
    internal abstract fun read(cell: Cell): Int
    internal abstract fun write(cell: Cell, content: Int)

    /** The largest number this field can hold in a puzzle with [digitCount] digits. */
    internal fun maxContent(digitCount: Int): Int = when (this) {
        VALUE -> digitCount
        PRIMARY_MARKS, SECONDARY_MARKS -> (1 shl digitCount) - 1
        COLOR -> MAX_COLOR
    }

    companion object {
        const val MAX_COLOR = 9

        fun fromId(id: Int): CellField? = entries.find { it.id == id }
    }
}

/**
 * Everything the player entered in a puzzle of any size: the content of each field for every cell in row order.
 * Fields that are empty in all cells are left out. The puzzle's own digits are not part of it.
 */
data class BoardState(val fields: Map<CellField, List<Int>>) {
    init {
        require(fields.values.all { contents -> contents.any { it != 0 } }) { "Empty fields must be left out" }
    }

    val isEmpty: Boolean get() = fields.isEmpty()

    /** Puts the state on [board], which must hold the puzzle's own digits only. */
    fun applyTo(board: SudokuBoard) {
        val cells = board.cells.flatten()
        board.beginBatchUpdate()
        try {
            for ((field, contents) in fields) {
                require(contents.size == cells.size) { "The state is for a board of another size" }
                cells.forEachIndexed { index, cell ->
                    if (field != CellField.VALUE || cell.isEditable) field.write(cell, contents[index])
                }
            }
        } finally {
            board.endBatchUpdate()
        }
    }

    companion object {
        fun of(board: SudokuBoard): BoardState {
            val cells = board.cells.flatten()
            return BoardState(
                CellField.entries
                    .associateWith { field -> cells.map { if (field == CellField.VALUE && !it.isEditable) 0 else field.read(it) } }
                    .filterValues { contents -> contents.any { it != 0 } }
            )
        }
    }
}
