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

package io.github.opensudokuce.ui.common

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import kotlin.math.ceil

/** How small a text may get, as a part of its size with the font of the system. It is never smaller than with the ordinary font. */
private const val MIN_TEXT_SCALE = 0.7f
private const val TEXT_SCALE_STEP = 0.05f

internal fun TextStyle.scaled(scale: Float) = if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

internal fun smallestTextScale(fontScale: Float) = maxOf(MIN_TEXT_SCALE, 1f / fontScale)

/** The largest scale, not below [smallest], with which [text] fits in [width] without broken words, or null if there is none. */
internal fun TextMeasurer.fittingScale(
    text: String,
    style: TextStyle,
    width: Int,
    density: Density,
    maxLines: Int = Int.MAX_VALUE,
    smallest: Float = smallestTextScale(density.fontScale)
): Float? {
    return generateSequence(1f) { it - TEXT_SCALE_STEP }.takeWhile { it >= smallest }.firstOrNull { scale ->
        val layout = measure(text, style.scaled(scale), constraints = Constraints(maxWidth = width.coerceAtLeast(0)), density = density)
        layout.lineCount <= maxLines && ceil(layout.multiParagraph.minIntrinsicWidth) <= width
    }
}
