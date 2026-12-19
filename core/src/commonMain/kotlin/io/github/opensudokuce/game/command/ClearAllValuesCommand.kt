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

class ClearAllValuesCommand : AbstractCellCommand() {
    private var valuesBeforeCommandEntries: MutableList<ValueEntry> = ArrayList()

    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        data.append(valuesBeforeCommandEntries.size).append("|")
        for (entry in valuesBeforeCommandEntries) {
            data.append(entry.rowIndex).append("|")
            data.append(entry.colIndex).append("|")
            data.append(entry.value).append("|")
        }
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        val size = data.nextToken().toInt()
        repeat(size) {
            val row = data.nextToken().toInt()
            val col = data.nextToken().toInt()
            val value = data.nextToken().toInt()
            valuesBeforeCommandEntries.add(ValueEntry(row, col, value))
        }
    }

    override fun execute() {
        val cells = cells
        valuesBeforeCommandEntries.clear()
        cells.cells.forEachIndexed { rowIndex, row ->
            row.forEachIndexed { colIndex, cell ->
                if (cell.isEditable && cell.value != 0) {
                    valuesBeforeCommandEntries.add(ValueEntry(rowIndex, colIndex, cell.value))
                    cell.value = 0
                }
            }
        }
    }

    override fun undo(): Cell? {
        val cells = cells
        for (entry in valuesBeforeCommandEntries) {
            cells.getCell(entry.rowIndex, entry.colIndex).value = entry.value
        }
        return valuesBeforeCommandEntries.lastOrNull()?.let { cells.getCell(it.rowIndex, it.colIndex) }
    }

    private class ValueEntry(var rowIndex: Int, var colIndex: Int, var value: Int)
}
