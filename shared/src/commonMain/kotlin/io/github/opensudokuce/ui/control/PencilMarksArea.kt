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


package io.github.opensudokuce.ui.control

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.SudokuColorScheme

/** Whether [this] is one of the two modes that enter pencil marks and have an area behind the digits. */
internal val SudokuEditMode.isPencilMarks: Boolean
    get() = this == SudokuEditMode.CORNER_NOTE || this == SudokuEditMode.CENTER_NOTE

/** Background of the button that chooses [editMode] while it is active, and of the digits selected in this mode. */
internal fun SudokuColorScheme.modeColor(editMode: SudokuEditMode): Color = if (editMode.isPencilMarks) marksMode else activeModeBackground

/**
 * Tinted area with a frame, drawn behind the digits within the given bounds; nothing in the modes that do not enter pencil marks.
 *
 * The frame of secondary pencil marks has its own color inside a thin outline in the mode color, because the former may be as light as
 * the screen.
 */
internal fun DrawScope.drawMarksArea(
    colors: SudokuColorScheme,
    editMode: SudokuEditMode,
    topLeft: Offset = Offset.Zero,
    size: Size = this.size
) {
    if (!editMode.isPencilMarks) return
    val frame = 2.5.dp

    fun drawFrame(color: Color, inset: Dp, width: Dp, tint: Color = Color.Transparent) {
        val shift = (inset + width / 2).toPx()
        val frameTopLeft = topLeft + Offset(shift, shift)
        val frameSize = Size(size.width - shift * 2, size.height - shift * 2)
        val radius = CornerRadius(12.dp.toPx() - shift)
        drawRoundRect(tint, frameTopLeft, frameSize, radius)
        drawRoundRect(color, frameTopLeft, frameSize, radius, style = Stroke(width.toPx()))
    }

    val tint = colors.marksMode.copy(alpha = 0.25f)
    if (editMode == SudokuEditMode.CORNER_NOTE) {
        drawFrame(colors.marksMode, inset = 0.dp, width = frame, tint = tint)
    } else {
        drawFrame(colors.marksMode, inset = 0.dp, width = 1.dp, tint = tint)
        drawFrame(colors.secondaryMarksFrame, inset = 1.dp, width = frame)
    }
}
