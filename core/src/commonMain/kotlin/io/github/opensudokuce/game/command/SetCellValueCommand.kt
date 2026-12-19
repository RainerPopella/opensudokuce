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
    private var oldPrimaryMarks: CellMarks = CellMarks.EMPTY
    private var oldSecondaryMarks: CellMarks = CellMarks.EMPTY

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
        oldPrimaryMarks.serialize(data)
        oldSecondaryMarks.serialize(data)
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        value = data.nextToken().toInt()
        oldValue = data.nextToken().toInt()
        val next = data.peekToken()
        if (next != null && next.isNotEmpty() && !next.startsWith("c")) {
            oldPrimaryMarks = CellMarks.deserialize(data.nextToken())
            val next2 = data.peekToken()
            if (next2 != null && next2.isNotEmpty() && !next2.startsWith("c")) {
                oldSecondaryMarks = CellMarks.deserialize(data.nextToken())
            }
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
        cell.primaryMarks = oldPrimaryMarks
        cell.secondaryMarks = oldSecondaryMarks
        return cell
    }
}
