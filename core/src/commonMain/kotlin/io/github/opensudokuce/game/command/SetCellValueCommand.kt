/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2023 by original authors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.opensudokuce.game.command

import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.StringTokenizer

class SetCellValueCommand : AbstractSingleCellCommand {
    private var value = 0
    private var oldValue = 0

    /** The marks the cell had before, or null if the text form does not tell them: then the command did not change them. */
    private var oldPrimaryMarks: CellMarks? = null
    private var oldSecondaryMarks: CellMarks? = null

    /** A value shown as a mistake keeps the cell's pencil marks, so they are there again once it is erased. */
    private var isKeepingMarks = false

    constructor(cell: Cell, value: Int, isKeepingMarks: Boolean = false) : super(cell) {
        this.value = value
        this.isKeepingMarks = isKeepingMarks
    }

    internal constructor()

    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        data.append(value).append("|")
        data.append(oldValue).append("|")
        oldPrimaryMarks?.serialize(data)
        oldSecondaryMarks?.serialize(data)
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        value = data.nextToken().toInt()
        oldValue = data.nextToken().toInt()
        val marksCount = countMarksTokens(data)
        if (marksCount > 0) oldPrimaryMarks = CellMarks.deserialize(data.nextToken())
        if (marksCount > 1) oldSecondaryMarks = CellMarks.deserialize(data.nextToken())
    }

    /**
     * The old marks (primary, then secondary) are optional. They are followed by the next command or the end of the text,
     * which tells them from the numbers that the original Open Sudoku writes after the last move: branches and moves to redo.
     */
    private fun countMarksTokens(data: StringTokenizer): Int {
        val next = data.peekTokens(3).takeWhile { it.isNotEmpty() }
        val nextCommand = next.indexOfFirst { it.startsWith("c") }
        return when {
            nextCommand >= 0 -> nextCommand
            next.size < 3 -> next.size
            else -> 0
        }
    }

    override fun execute() {
        oldValue = cell.value
        oldPrimaryMarks = cell.primaryMarks
        oldSecondaryMarks = cell.secondaryMarks
        if (value > 0 && !isKeepingMarks) {
            cell.primaryMarks = CellMarks.EMPTY
            cell.secondaryMarks = CellMarks.EMPTY
        }
        cell.value = value
    }

    override fun undo(): Cell {
        cell.value = oldValue
        oldPrimaryMarks?.let { cell.primaryMarks = it }
        oldSecondaryMarks?.let { cell.secondaryMarks = it }
        return cell
    }
}
