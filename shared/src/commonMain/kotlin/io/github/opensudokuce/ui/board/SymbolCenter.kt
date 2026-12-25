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

package io.github.opensudokuce.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Font size used for measuring, in pixels. */
private const val MEASURED_FONT_SIZE = 100f

internal const val ORDINARY_DIGITS = "123456789"

/** How far the middle of the visible symbols lies above the baseline of the text, as a part of the font size. */
internal class SymbolCenter(private val heightAboveBaseline: Float) {
    /**
     * Where to draw [layout], so that its symbol is centered at [center]. Vertically the visible shape counts and not the line box, because
     * the space that a font leaves above and below its digits can be uneven.
     */
    fun topLeft(layout: TextLayoutResult, center: Offset, density: Density): Offset {
        val fontSize = with(density) { layout.layoutInput.style.fontSize.toPx() }
        return Offset(center.x - layout.size.width / 2f, center.y - layout.firstBaseline + heightAboveBaseline * fontSize)
    }

    /** Moves a text of one line and the given [fontSize] vertically, so that its symbol is in the middle of the space the text takes. */
    fun center(fontSize: TextUnit): Modifier = Modifier.layout { measurable, constraints ->
        val text = measurable.measure(constraints)
        val baseline = text[FirstBaseline]
        val shift = if (baseline == AlignmentLine.Unspecified) 0f else text.height / 2f - baseline + heightAboveBaseline * fontSize.toPx()
        layout(text.width, text.height) { text.place(0, shift.roundToInt()) }
    }
}

/**
 * Finds the middle of the nine [symbols] in the font of [style]. They share one middle, so that symbols of different heights stay on
 * a common baseline.
 */
internal fun measureSymbolCenter(
    textMeasurer: TextMeasurer,
    symbols: String,
    density: Density,
    style: TextStyle = TextStyle.Default
): SymbolCenter {
    val fontSize = with(density) { (MEASURED_FONT_SIZE / 1.sp.toPx()).sp }
    val layout = textMeasurer.measure(
        text = (1..9).joinToString("") { formatSudokuDigit(it, symbols) },
        style = style.copy(fontSize = fontSize, color = Color.Black),
        softWrap = false,
        maxLines = 1
    )
    val image = ImageBitmap(maxOf(1, layout.size.width), maxOf(1, layout.size.height))
    TextPainter.paint(Canvas(image), layout)
    val pixels = image.toPixelMap()
    val visibleRows = (0 until pixels.height).filter { y -> (0 until pixels.width).any { x -> pixels[x, y].alpha > 0.5f } }
    val middle = if (visibleRows.isEmpty()) layout.size.height / 2f else (visibleRows.first() + visibleRows.last() + 1) / 2f
    val measuredFontSize = with(density) { fontSize.toPx() }
    return SymbolCenter((layout.firstBaseline - middle) / measuredFontSize)
}

@Composable
internal fun rememberSymbolCenter(textMeasurer: TextMeasurer, symbols: String): SymbolCenter {
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    return remember(symbols, density, fontFamilyResolver) { measureSymbolCenter(textMeasurer, symbols, density) }
}
