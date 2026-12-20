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
import io.github.opensudokuce.game.StringTokenizer

abstract class AbstractSingleCellCommand : AbstractCellCommand {
    private var cellRow = 0
    private var cellColumn = 0

    constructor(cell: Cell) {
        cellRow = cell.rowIndex
        cellColumn = cell.columnIndex
    }

    internal constructor()

    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        data.append(cellRow).append("|")
        data.append(cellColumn).append("|")
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        cellRow = data.nextToken().toInt()
        cellColumn = data.nextToken().toInt()
    }

    val cell: Cell
        get() = cells.getCell(cellRow, cellColumn)

    override val focusCell: Cell get() = cell
}
