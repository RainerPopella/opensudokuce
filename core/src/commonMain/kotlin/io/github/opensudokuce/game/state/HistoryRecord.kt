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

/** One changed field of one cell. [cell] is `row * width + column`; [old] and [new] are contents as in [CellField]. */
data class CellChange(val field: CellField, val cell: Int, val old: Int, val new: Int)

sealed interface HistoryRecord

/** A place the player marked to come back to. */
data object HistoryCheckpoint : HistoryRecord

/**
 * Everything that one action of the player changed. It holds old and new contents, so undo and redo only copy them
 * and never run game rules again.
 *
 * @property focusCell the cell the action was made in, or null for an action on the whole board
 * @property changes sorted by field and cell, at most one for each field of a cell
 * @property isUnsettled a value was entered in [focusCell], but it was not checked for a mistake yet and removed no pencil marks,
 * see [MoveHistory.settle]
 */
@ConsistentCopyVisibility
data class HistoryAction private constructor(
    val focusCell: Int?,
    val changes: List<CellChange>,
    val isUnsettled: Boolean
) : HistoryRecord {

    companion object {
        fun of(focusCell: Int?, changes: List<CellChange>, isUnsettled: Boolean = false): HistoryAction {
            require(!isUnsettled || focusCell != null) { "An unsettled action without a cell" }
            val sorted = changes.sortedWith(compareBy({ it.field.id }, { it.cell }))
            require(sorted.zipWithNext().none { (a, b) -> a.field == b.field && a.cell == b.cell }) { "Repeated change of a cell" }
            return HistoryAction(focusCell, sorted, isUnsettled)
        }
    }
}
