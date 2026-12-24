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

/** Removes all values entered by the player and keeps the clues. */
class ClearAllValuesCommand : ClearNumbersCommand() {
    override fun isClearable(cell: Cell): Boolean = cell.isEditable

    override fun getNumber(cell: Cell): Int = cell.value

    override fun setNumber(cell: Cell, number: Int) {
        cell.value = number
    }

    override fun undo(): Cell? {
        super.undo()
        return lastClearedCell
    }
}
