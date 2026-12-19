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
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.StringTokenizer

abstract class AbstractMultiMarksCommand : AbstractCellCommand() {
    protected var primaryMarksBeforeCommandEntries: MutableList<MarksEntry> = ArrayList()
    protected var secondaryMarksBeforeCommandEntries: MutableList<MarksEntry> = ArrayList()
    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        data.append(primaryMarksBeforeCommandEntries.size).append("|")
        for (marksEntry in primaryMarksBeforeCommandEntries) {
            data.append(marksEntry.rowIndex).append("|")
            data.append(marksEntry.colIndex).append("|")
            marksEntry.marks.serialize(data)
        }
        data.append(secondaryMarksBeforeCommandEntries.size).append("|")
        for (marksEntry in secondaryMarksBeforeCommandEntries) {
            data.append(marksEntry.rowIndex).append("|")
            data.append(marksEntry.colIndex).append("|")
            marksEntry.marks.serialize(data)
        }
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        var marksSize = data.nextToken().toInt()
        repeat(marksSize) {
            val row = data.nextToken().toInt()
            val col = data.nextToken().toInt()
            primaryMarksBeforeCommandEntries.add(MarksEntry(row, col, CellMarks.deserialize(data.nextToken())))
        }

        // There are no tokens for secondary marks if deserializing data from before double marks existed.
        if (dataVersion < SudokuBoard.DATA_VERSION_4 || !data.hasMoreTokens()) {
            return
        }
        marksSize = data.nextToken().toInt()
        repeat(marksSize) {
            val row = data.nextToken().toInt()
            val col = data.nextToken().toInt()
            secondaryMarksBeforeCommandEntries.add(MarksEntry(row, col, CellMarks.deserialize(data.nextToken())))
        }
    }

    override fun undo(): Cell? {
        for (marksEntry in primaryMarksBeforeCommandEntries) {
            cells.getCell(marksEntry.rowIndex, marksEntry.colIndex).primaryMarks = marksEntry.marks
        }
        for (marksEntry in secondaryMarksBeforeCommandEntries) {
            cells.getCell(marksEntry.rowIndex, marksEntry.colIndex).secondaryMarks = marksEntry.marks
        }
        return null
    }

    /**
     * Runs [change] and records the previous marks of only those cells whose marks it changed,
     * so that [undo] can restore them. Primary and secondary marks are recorded separately.
     */
    protected fun recordMarksChanges(change: () -> Unit) {
        primaryMarksBeforeCommandEntries.clear()
        secondaryMarksBeforeCommandEntries.clear()
        val primaryBefore = cells.cells.map { row -> row.map { it.primaryMarks } }
        val secondaryBefore = cells.cells.map { row -> row.map { it.secondaryMarks } }
        change()
        cells.cells.forEachIndexed { rowIndex, row ->
            row.forEachIndexed { colIndex, cell ->
                val oldPrimaryMarks = primaryBefore[rowIndex][colIndex]
                if (cell.primaryMarks != oldPrimaryMarks) {
                    primaryMarksBeforeCommandEntries.add(MarksEntry(rowIndex, colIndex, oldPrimaryMarks))
                }
                val oldSecondaryMarks = secondaryBefore[rowIndex][colIndex]
                if (cell.secondaryMarks != oldSecondaryMarks) {
                    secondaryMarksBeforeCommandEntries.add(MarksEntry(rowIndex, colIndex, oldSecondaryMarks))
                }
            }
        }
    }

    /** True if the saved marks list every cell of the board, as histories saved before issue #260 do. */
    internal fun recordsAllCells(): Boolean {
        val cellCount = cells.cells.sumOf { it.size }
        return primaryMarksBeforeCommandEntries.size == cellCount || secondaryMarksBeforeCommandEntries.size == cellCount
    }

    /**
     * Drops saved marks equal to the current marks of their cell. Call it only while [cells] holds the board
     * as it was right after this command: restoring such an entry on undo changes nothing.
     */
    internal fun dropUnchangedEntries() {
        primaryMarksBeforeCommandEntries.removeAll { cells.getCell(it.rowIndex, it.colIndex).primaryMarks == it.marks }
        secondaryMarksBeforeCommandEntries.removeAll { cells.getCell(it.rowIndex, it.colIndex).secondaryMarks == it.marks }
    }

    protected class MarksEntry(var rowIndex: Int, var colIndex: Int, var marks: CellMarks)
}
