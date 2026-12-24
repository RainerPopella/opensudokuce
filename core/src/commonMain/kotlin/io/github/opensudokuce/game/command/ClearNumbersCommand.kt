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

package io.github.opensudokuce.game.command

import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.StringTokenizer

/**
 * Sets one number of each cell (such as its value or its color) to 0 on the whole board.
 *
 * The text form lists the cells that were changed: their count, then row, column and previous number of each one.
 */
abstract class ClearNumbersCommand : AbstractCellCommand() {
    private val clearedCells = mutableListOf<ClearedCell>()

    protected abstract fun getNumber(cell: Cell): Int

    protected abstract fun setNumber(cell: Cell, number: Int)

    protected open fun isClearable(cell: Cell): Boolean = true

    protected val lastClearedCell: Cell?
        get() = clearedCells.lastOrNull()?.let { cells.getCell(it.row, it.column) }

    override fun execute() {
        val toClear = cells.cells.flatten().filter { isClearable(it) && getNumber(it) != 0 }
        clearedCells.clear()
        toClear.mapTo(clearedCells) { ClearedCell(it.rowIndex, it.columnIndex, getNumber(it)) }
        toClear.forEach { setNumber(it, 0) }
    }

    override fun undo(): Cell? {
        clearedCells.forEach { (row, column, number) -> setNumber(cells.getCell(row, column), number) }
        return null
    }

    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        val numbers = clearedCells.flatMap { listOf(it.row, it.column, it.number) }
        (listOf(clearedCells.size) + numbers).joinTo(data, separator = "|", postfix = "|")
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        fun nextNumber() = data.nextToken().toInt()
        clearedCells += List(nextNumber()) { ClearedCell(nextNumber(), nextNumber(), nextNumber()) }
    }

    private data class ClearedCell(val row: Int, val column: Int, val number: Int)
}
