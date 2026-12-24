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


package io.github.opensudokuce.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.sqrt

/** Lowest contrast of the color of the pencil marks modes with the screen and with the keypad buttons. */
internal const val MIN_MODE_COLOR_CONTRAST = 3f

/** Smallest distance in RGB at which the frames of the two pencil marks modes are easy to tell apart. */
internal const val MIN_FRAME_COLOR_DISTANCE = 0.25f

private const val LIGHTNESS_STEPS = 100

/** Color of the pencil marks modes: the main color of the theme, made stronger only if it is too pale to be seen. */
internal fun marksModeColor(scheme: SudokuColorScheme): Color {
    val accent = scheme.activeModeBackground.copy(alpha = 1f)
    if (scheme.isVisibleBehindKeys(accent)) return accent
    return scheme.nearestVisibleLightness(accent.toHsl()) ?: scheme.keypadButtonContent
}

/**
 * Color of the frame around the digits while secondary pencil marks are entered: the color of the selected cell's frame, or the text
 * color of the keypad if the former is too similar to [modeColor], which frames the digits for primary pencil marks.
 */
internal fun secondaryMarksFrameColor(scheme: SudokuColorScheme, modeColor: Color): Color {
    val selectedCellColor = scheme.cellSelectedBorder.copy(alpha = 1f)
    return if (rgbDistance(selectedCellColor, modeColor) >= MIN_FRAME_COLOR_DISTANCE) selectedCellColor else scheme.keypadButtonContent
}

internal fun rgbDistance(first: Color, second: Color): Float {
    val red = first.red - second.red
    val green = first.green - second.green
    val blue = first.blue - second.blue
    return sqrt(red * red + green * green + blue * blue)
}

private fun SudokuColorScheme.isVisibleBehindKeys(color: Color): Boolean =
    calculateContrastRatio(color, background) >= MIN_MODE_COLOR_CONTRAST &&
        calculateContrastRatio(color, keypadButtonBackground) >= MIN_MODE_COLOR_CONTRAST

/** The color of [base] with the lightness closest to its own that is visible behind the keys, or null when there is none. */
private fun SudokuColorScheme.nearestVisibleLightness(base: HSLColor): Color? {
    for (step in 0..LIGHTNESS_STEPS) {
        val shift = step / LIGHTNESS_STEPS.toFloat()
        val darker = base.shiftLightness(-shift).toColor()
        val lighter = base.shiftLightness(shift).toColor()
        val candidates = if (isDark) listOf(lighter, darker) else listOf(darker, lighter)
        candidates.firstOrNull { isVisibleBehindKeys(it) }?.let { return it }
    }
    return null
}
