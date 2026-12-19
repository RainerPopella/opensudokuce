/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2025-2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.ui.game

import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.ui.control.SudokuEditMode

/** Where a board tap goes once the cell tap safety zone is applied. */
sealed interface TapTarget {
    data class Cell(val row: Int, val col: Int) : TapTarget
    data object Ignore : TapTarget
}

/**
 * Applies the cell tap safety zone to a board tap at ([xInCell], [yInCell]) (fractions 0..1 of the tapped cell).
 *
 * Only "Insert on tap" is guarded. The margin runs along every border with another cell (never along the outer board
 * edge). Guarded taps in the margin are taps on clue cells (they arm a digit) and taps on editable cells with a digit
 * or Erase armed; a tap that only selects an editable cell is never ignored.
 * - [TapSafetyZoneMode.DEAD_ZONE]: guarded taps in the margin are ignored.
 * - [TapSafetyZoneMode.SMART_ZONE]: in value entry, the digit still goes into the tapped cell when it is empty and has
 *   the digit as a primary pencil mark; otherwise, unless the tap is in a corner (two margins), into the neighbour across
 *   the nearest border when that one is empty, editable and has the digit as a primary pencil mark. Every other guarded
 *   tap in the margin is ignored.
 */
fun resolveTapTarget(
    board: SudokuBoard,
    row: Int,
    col: Int,
    xInCell: Float,
    yInCell: Float,
    inputMethod: InputMethodMode,
    editMode: SudokuEditMode,
    armedDigit: Int,
    isEraseArmed: Boolean,
    zone: TapSafetyZone,
    zoneMode: TapSafetyZoneMode,
): TapTarget {
    val tapped = TapTarget.Cell(row, col)
    val edge = zone.edgeFraction
    if (edge <= 0f || inputMethod != InputMethodMode.INSERT_ON_TAP || board.isEditMode) return tapped

    val cell = board.getCell(row, col)
    val isDigitArmed = armedDigit in 1..9
    if (cell.isEditable && !isDigitArmed && !isEraseArmed) return tapped

    // Margins hit, as (row step, column step) towards the neighbour across that border
    val margins = buildList {
        if (xInCell < edge && col > 0) add(0 to -1)
        if (xInCell > 1f - edge && col < 8) add(0 to 1)
        if (yInCell < edge && row > 0) add(-1 to 0)
        if (yInCell > 1f - edge && row < 8) add(1 to 0)
    }
    if (margins.isEmpty()) return tapped
    if (zoneMode != TapSafetyZoneMode.SMART_ZONE || editMode != SudokuEditMode.VALUE || !isDigitArmed) return TapTarget.Ignore

    fun canTake(r: Int, c: Int): Boolean {
        val target = board.getCell(r, c)
        return target.isEditable && target.value == 0 && target.primaryMarks.hasNumber(armedDigit)
    }
    if (canTake(row, col)) return tapped
    if (margins.size == 1) {
        val (rowStep, colStep) = margins.single()
        if (canTake(row + rowStep, col + colStep)) return TapTarget.Cell(row + rowStep, col + colStep)
    }
    return TapTarget.Ignore
}
