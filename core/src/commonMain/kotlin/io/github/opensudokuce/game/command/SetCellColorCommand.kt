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

/** Gives [target] the background color [color]; 0 removes it. The text form does not contain the previous color. */
class SetCellColorCommand(target: Cell, private var color: Int) : AbstractSingleCellCommand(target) {
    private var previousColor = 0

    internal constructor() : this(target = Cell(), color = 0)

    override fun execute() {
        previousColor = cell.color
        cell.color = color
    }

    override fun undo(): Cell = cell.also { it.color = previousColor }

    override fun serialize(data: StringBuilder) {
        super.serialize(data)
        data.append("$color|")
    }

    override fun deserialize(data: StringTokenizer, dataVersion: Int) {
        super.deserialize(data, dataVersion)
        color = data.nextToken().toInt()
    }
}
