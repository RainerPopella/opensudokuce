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

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** How much of the marks color stays in the softer shade for secondary pencil marks. */
private const val SECONDARY_MARKS_STRENGTH = 0.65f

/** How much of the color of selected keys is in their background. */
private const val SELECTED_KEY_TINT = 0.28f

/** A softer shade of [textMark] for secondary pencil marks, blended with [cellBackground]. */
fun secondaryMarksColor(textMark: Color, cellBackground: Color): Color =
    textMark.copy(alpha = textMark.alpha * SECONDARY_MARKS_STRENGTH).compositeOver(cellBackground)

@Immutable
data class SudokuColorScheme(
    val background: Color,
    val surface: Color,
    val cellBackground: Color,
    val cellEvenBoxBackground: Color,
    val cellGivenBackground: Color,
    /** 45% opaque in the built-in themes, so the cell's other colors show through. */
    val cellTouchedBackground: Color,
    val cellHighlightedBackground: Color,
    val cellInvalidBackground: Color,
    val cellSelectedBorder: Color,
    val gridLine: Color,
    val sectorLine: Color,
    val textValue: Color,
    val textGivenValue: Color,
    val textTouched: Color,
    val textHighlighted: Color,
    val textInvalid: Color,
    val textMark: Color,
    val textMarkHighlighted: Color,
    /** Secondary pencil marks on an ordinary cell background; see `resolveCellColors` for the other cells. */
    val textSecondaryMark: Color = secondaryMarksColor(textMark, cellBackground),
    val keypadButtonBackground: Color,
    val keypadButtonContent: Color,
    val activeModeBackground: Color,
    val pencilMarksBackground: Color = activeModeBackground,
    val isDark: Boolean,
    /** Whether the board shades every other box with the even box colors. */
    val isEvenBoxShaded: Boolean = false,
    val textMarkTouched: Color = textMark,
    val textEvenBoxValue: Color = textValue,
    val textEvenBoxMark: Color = textMark,
    val textEvenBoxGivenValue: Color = textGivenValue,
    val cellEvenBoxGivenBackground: Color = cellGivenBackground,
    /** Keys of the keypad and the pop-up dial and the Hint button. The other buttons of the app use [keypadButtonBackground]. */
    val keypadBackground: Color = keypadButtonBackground,
    val keypadText: Color = keypadButtonContent,
    /** The user's own color of selected keys, or null for one made from [activeModeBackground]. */
    val keypadSelected: Color? = null
) {
    val uiText: Color get() = keypadButtonContent
    val uiTextSecondary: Color get() = keypadButtonContent.copy(alpha = 0.7f)

    /** Frame of selected keys on the keypad and in the pop-up dial, and of the area behind the digits while primary pencil marks are entered. */
    val selectedKey: Color by lazy { keypadSelected ?: selectedKeyColor(this) }

    /** The key color with a light tint of [selectedKey]. */
    val selectedKeyBackground: Color by lazy { selectedKey.copy(alpha = SELECTED_KEY_TINT).compositeOver(keypadBackground) }

    /** The text color of the keys, or black or white if that one is hard to read on [selectedKeyBackground]. */
    val selectedKeyContent: Color by lazy {
        keypadText.takeIf { calculateContrastRatio(it, selectedKeyBackground) >= MIN_TEXT_CONTRAST } ?: getContrastingContentColor(selectedKeyBackground)
    }

    /** Frame around the digits while secondary pencil marks are entered; the frame for primary ones has the color [selectedKey]. */
    val secondaryMarksFrame: Color by lazy { secondaryMarksFrameColor(this, selectedKey) }
}

val LightSudokuColors = SudokuColorScheme(
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFFFFFFF),
    cellGivenBackground = Color(0xFFD1FDF9),
    cellTouchedBackground = Color(0x734BAFA6),
    cellHighlightedBackground = Color(0xFF4EBDB3),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFE2F700),
    gridLine = Color(0xFF009587),
    sectorLine = Color(0xFF009587),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF416D85),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFF410002),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFF44A89D),
    pencilMarksBackground = Color(0xFF44A89D),
    isDark = false
)

val AmoledSudokuColors = SudokuColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF111111),
    cellGivenBackground = Color(0xFF003848),
    cellTouchedBackground = Color(0x73181887),
    cellHighlightedBackground = Color(0xFF166F71),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF00FFF5),
    gridLine = Color(0xFF378981),
    sectorLine = Color(0xFF378981),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF161616),
    keypadButtonContent = Color(0xFFFFFFFF),
    activeModeBackground = Color(0xFF21A5A9),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val LatteSudokuColors = SudokuColorScheme(
    background = Color(0xFFFDFBF7),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFF7F1EA),
    cellGivenBackground = Color(0xFFFFFDE7),
    cellTouchedBackground = Color(0x73BF8864),
    cellHighlightedBackground = Color(0xFFE68A49),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF432D24),
    gridLine = Color(0xFF955423),
    sectorLine = Color(0xFF955423),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFF3ECE4),
    keypadButtonContent = Color(0xFF432D24),
    activeModeBackground = Color(0xFFD77834),
    isDark = false
)

val SunriseSudokuColors = SudokuColorScheme(
    background = Color(0xFFFFF8F6),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFFFF0EC),
    cellGivenBackground = Color(0xFFFFF3E0),
    cellTouchedBackground = Color(0x73E4B0CB),
    cellHighlightedBackground = Color(0xFFEF9584),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFF22972),
    gridLine = Color(0xFFCE4416),
    sectorLine = Color(0xFFCE4416),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFFFECE6),
    keypadButtonContent = Color(0xFF5C2010),
    activeModeBackground = Color(0xFFD55431),
    isDark = false
)

val CrystalSudokuColors = SudokuColorScheme(
    background = Color(0xFFF4FBFE),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEAF5FA),
    cellGivenBackground = Color(0xFFE1F5FE),
    cellTouchedBackground = Color(0x730066B4),
    cellHighlightedBackground = Color(0xFF81D4FA),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFD500F9),
    gridLine = Color(0xFF03A9F4),
    sectorLine = Color(0xFF03A9F4),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE1F5FE),
    keypadButtonContent = Color(0xFF01579B),
    activeModeBackground = Color(0xFF4D9DC1),
    isDark = false
)

val EmeraldSudokuColors = SudokuColorScheme(
    background = Color(0xFFF5FAF5),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEBF5EB),
    cellGivenBackground = Color(0xFFD0F8CE),
    cellTouchedBackground = Color(0x7300A820),
    cellHighlightedBackground = Color(0xFF42BD41),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF154D3E),
    gridLine = Color(0xFF259B24),
    sectorLine = Color(0xFF259B24),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE8F5E9),
    keypadButtonContent = Color(0xFF154D3E),
    activeModeBackground = Color(0xFF2D972C),
    isDark = false
)

val AmethystSudokuColors = SudokuColorScheme(
    background = Color(0xFFFAF5FB),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFF3EAF5),
    cellGivenBackground = Color(0xFFF3E5F5),
    cellTouchedBackground = Color(0x73B432B2),
    cellHighlightedBackground = Color(0xFFCE93D8),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFFAA00FF),
    gridLine = Color(0xFF9C27B0),
    sectorLine = Color(0xFF9C27B0),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFF3E5F5),
    keypadButtonContent = Color(0xFF4A148C),
    activeModeBackground = Color(0xFF975BA0),
    isDark = false
)

val PaperSudokuColors = SudokuColorScheme(
    background = Color(0xFFF4F6F8),
    surface = Color(0xFFFDFDFD),
    cellBackground = Color(0xFFFDFDFD),
    cellEvenBoxBackground = Color(0xFFEFE2C6),
    cellGivenBackground = Color(0xFFFDFDFD),
    cellTouchedBackground = Color(0x73B2DFDB),
    cellHighlightedBackground = Color(0xFF82ADA9),
    cellInvalidBackground = Color(0xFFFFCDD2),
    cellSelectedBorder = Color(0xFF3CFFF5),
    gridLine = Color(0xFF8A8A8A),
    sectorLine = Color(0xFF8A8A8A),
    textValue = Color(0xFF020202),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF020202),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFF629B96),
    isDark = false,
    textMarkTouched = Color(0xFF000000)
)

val BeigePaperSudokuColors = SudokuColorScheme(
    background = Color(0xFFF7EED8),
    surface = Color(0xFFFCF6E8),
    cellBackground = Color(0xFFFCF6E8),
    cellEvenBoxBackground = Color(0xFFEFE2C6),
    cellGivenBackground = Color(0xFFF3E8CE),
    cellTouchedBackground = Color(0x73E2D1B2),
    cellHighlightedBackground = Color(0xFFFFECB3),
    cellInvalidBackground = Color(0xFFFFCDD2),
    cellSelectedBorder = Color(0xFF8D6E63),
    gridLine = Color(0xFFD7CCC8),
    sectorLine = Color(0xFF4E342E),
    textValue = Color(0xFF3E2723),
    textGivenValue = Color(0xFF1B0000),
    textTouched = Color(0xFF5D4037),
    textHighlighted = Color(0xFFE65100),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF6D4C41),
    textMarkHighlighted = Color(0xFF000000),
    // Darker than the usual softer shade, to be readable in the shaded boxes too.
    textSecondaryMark = Color(0xFF91776B),
    keypadButtonBackground = Color(0xFFEFE0C2),
    keypadButtonContent = Color(0xFF3E2723),
    activeModeBackground = Color(0xFFD7CCC8),
    isDark = false,
    isEvenBoxShaded = true
)

val GraphPaperLightSudokuColors = SudokuColorScheme(
    background = Color(0xFFF4F6F8),
    surface = Color(0xFFFDFDFD),
    cellBackground = Color(0xFFFDFDFD),
    cellEvenBoxBackground = Color(0xFFCECECE),
    cellGivenBackground = Color(0xFFDDEDFD),
    cellTouchedBackground = Color(0x73B2DFDB),
    cellHighlightedBackground = Color(0xFF82ADA9),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF51F8E9),
    gridLine = Color(0xFF8A8A8A),
    sectorLine = Color(0xFF8A8A8A),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF020202),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFF410002),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFECEFF1),
    keypadButtonContent = Color(0xFF263238),
    activeModeBackground = Color(0xFF37A69C),
    isDark = false
)

val HighContrastSudokuColors = SudokuColorScheme(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    cellBackground = Color(0xFFFFFFFF),
    cellEvenBoxBackground = Color(0xFFEDEDED),
    cellGivenBackground = Color(0xFFDCDCDC),
    cellTouchedBackground = Color(0x73CCCCFF),
    cellHighlightedBackground = Color(0xFF69DC69),
    cellInvalidBackground = Color(0xFFFFDAD6),
    cellSelectedBorder = Color(0xFF4747FF),
    gridLine = Color(0xFF000000),
    sectorLine = Color(0xFF000000),
    textValue = Color(0xFF000000),
    textGivenValue = Color(0xFF000000),
    textTouched = Color(0xFF000000),
    textHighlighted = Color(0xFF000000),
    textInvalid = Color(0xFFB71C1C),
    textMark = Color(0xFF000000),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFFE0E0E0),
    keypadButtonContent = Color(0xFF000000),
    activeModeBackground = Color(0xFF2AD32A),
    isDark = false
)

val EspressoSudokuColors = SudokuColorScheme(
    background = Color(0xFF140D07),
    surface = Color(0xFF1A120B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF1F160E),
    cellGivenBackground = Color(0xFF2F1A13),
    cellTouchedBackground = Color(0x73543114),
    cellHighlightedBackground = Color(0xFF6D4111),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFFC85),
    gridLine = Color(0xFF432712),
    sectorLine = Color(0xFF432712),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF2B1D12),
    keypadButtonContent = Color(0xFFE0D0C0),
    activeModeBackground = Color(0xFF8C5316),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val HoneyBeeSudokuColors = SudokuColorScheme(
    background = Color(0xFF120B04),
    surface = Color(0xFF1A1005),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF1F1508),
    cellGivenBackground = Color(0xFF592B06),
    cellTouchedBackground = Color(0x73F28045),
    cellHighlightedBackground = Color(0xFFC57514),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFE47C),
    gridLine = Color(0xFF89381D),
    sectorLine = Color(0xFF89381D),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF2C1C0A),
    keypadButtonContent = Color(0xFFFFE082),
    activeModeBackground = Color(0xFFE48411),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val MidnightBlueSudokuColors = SudokuColorScheme(
    background = Color(0xFF060B18),
    surface = Color(0xFF0B1224),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF0F1830),
    cellGivenBackground = Color(0xFF151D6D),
    cellTouchedBackground = Color(0x732D077A),
    cellHighlightedBackground = Color(0xFF0256A4),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF97DCFF),
    gridLine = Color(0xFF4555A6),
    sectorLine = Color(0xFF4555A6),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF121B38),
    keypadButtonContent = Color(0xFFBBDEFB),
    activeModeBackground = Color(0xFF0356E5),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val ForestSudokuColors = SudokuColorScheme(
    background = Color(0xFF061406),
    surface = Color(0xFF0B1F0B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF0F290F),
    cellGivenBackground = Color(0xFF073500),
    cellTouchedBackground = Color(0x73015720),
    cellHighlightedBackground = Color(0xFF2F872F),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF65FF65),
    gridLine = Color(0xFF0A8F08),
    sectorLine = Color(0xFF0A8F08),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF0F2B0F),
    keypadButtonContent = Color(0xFFC8E6C9),
    activeModeBackground = Color(0xFF38A638),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val RubySudokuColors = SudokuColorScheme(
    background = Color(0xFF140507),
    surface = Color(0xFF1F090B),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF290E11),
    cellGivenBackground = Color(0xFF400000),
    cellTouchedBackground = Color(0x73710A2A),
    cellHighlightedBackground = Color(0xFFB0120A),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFD75A0),
    gridLine = Color(0xFFDD191D),
    sectorLine = Color(0xFFDD191D),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF2B0C10),
    keypadButtonContent = Color(0xFFFFCDD2),
    activeModeBackground = Color(0xFFD3160D),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val PaperDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF262626),
    surface = Color(0xFF323232),
    cellBackground = Color(0xFF323232),
    cellEvenBoxBackground = Color(0xFF3A3A3A),
    cellGivenBackground = Color(0xFF424242),
    cellTouchedBackground = Color(0x737F8C85),
    cellHighlightedBackground = Color(0xFF486F6A),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF63FAE7),
    gridLine = Color(0xFF757575),
    sectorLine = Color(0xFF757575),
    textValue = Color(0xFFCCCCCC),
    textGivenValue = Color(0xFFCCCCCC),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFCCCCCC),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF424242),
    keypadButtonContent = Color(0xFFD7CCC8),
    activeModeBackground = Color(0xFF709792),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val GraphPaperDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF3D3D3D),
    surface = Color(0xFF515151),
    cellBackground = Color(0xFF515151),
    cellEvenBoxBackground = Color(0xFF424242),
    cellGivenBackground = Color(0xFF585F64),
    cellTouchedBackground = Color(0x736F8E92),
    cellHighlightedBackground = Color(0xFF5C837F),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFF00FFDF),
    gridLine = Color(0xFF757575),
    sectorLine = Color(0xFF757575),
    textValue = Color(0xFFFDFDFD),
    textGivenValue = Color(0xFFFDFDFD),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFFDFDFD),
    textMarkHighlighted = Color(0xFF000000),
    keypadButtonBackground = Color(0xFF383838),
    keypadButtonContent = Color(0xFFFDFDFD),
    activeModeBackground = Color(0xFF87BDB8),
    isDark = true,
    textMarkTouched = Color(0xFFFFFFFF)
)

val HighContrastDarkSudokuColors = SudokuColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    cellBackground = Color(0xFF000000),
    cellEvenBoxBackground = Color(0xFF141414),
    cellGivenBackground = Color(0xFF282828),
    cellTouchedBackground = Color(0x73313168),
    cellHighlightedBackground = Color(0xFF124912),
    cellInvalidBackground = Color(0xFF93000A),
    cellSelectedBorder = Color(0xFFFFE93A),
    gridLine = Color(0xFF666666),
    sectorLine = Color(0xFF666666),
    textValue = Color(0xFFFFFFFF),
    textGivenValue = Color(0xFFFFFFFF),
    textTouched = Color(0xFFFFFFFF),
    textHighlighted = Color(0xFFFFFFFF),
    textInvalid = Color(0xFFFFB4AB),
    textMark = Color(0xFFFFFFFF),
    textMarkHighlighted = Color(0xFFFFFFFF),
    keypadButtonBackground = Color(0xFF222222),
    keypadButtonContent = Color(0xFFFFFFFF),
    activeModeBackground = Color(0xFF248C24),
    isDark = true
)

@Immutable
data class ThemeDefinition(
    val code: String,
    val name: String,
    val isDark: Boolean,
    val colors: SudokuColorScheme
)

val BuiltInLightThemes: List<ThemeDefinition> = listOf(
    ThemeDefinition("opensudoku", "Classic", false, LightSudokuColors),
    ThemeDefinition("latte", "Caramel Latte", false, LatteSudokuColors),
    ThemeDefinition("sunrise", "Sunrise", false, SunriseSudokuColors),
    ThemeDefinition("crystal", "Crystal", false, CrystalSudokuColors),
    ThemeDefinition("emerald", "Emerald", false, EmeraldSudokuColors),
    ThemeDefinition("amethyst", "Amethyst", false, AmethystSudokuColors),
    ThemeDefinition("paper_light", "Paper", false, PaperSudokuColors),
    ThemeDefinition("beige_paper", "Beige Paper", false, BeigePaperSudokuColors),
    ThemeDefinition("graph_paper_light", "Graph Paper", false, GraphPaperLightSudokuColors),
    ThemeDefinition("high_contrast_light", "High Contrast", false, HighContrastSudokuColors)
)

val BuiltInDarkThemes: List<ThemeDefinition> = listOf(
    ThemeDefinition("amoled", "AMOLED (Pure Black)", true, AmoledSudokuColors),
    ThemeDefinition("espresso", "Espresso", true, EspressoSudokuColors),
    ThemeDefinition("honey_bee", "Honey Bee", true, HoneyBeeSudokuColors),
    ThemeDefinition("midnight_blue", "Midnight Blue", true, MidnightBlueSudokuColors),
    ThemeDefinition("forest", "Forest", true, ForestSudokuColors),
    ThemeDefinition("ruby", "Ruby", true, RubySudokuColors),
    ThemeDefinition("paper_dark", "Paper Dark", true, PaperDarkSudokuColors),
    ThemeDefinition("graph_paper_dark", "Graph Paper Dark", true, GraphPaperDarkSudokuColors),
    ThemeDefinition("high_contrast_dark", "High Contrast Dark", true, HighContrastDarkSudokuColors)
)

fun getAvailableThemes(
    isDark: Boolean,
    settingsRepository: io.github.opensudokuce.settings.GameSettingsRepository? = null
): List<ThemeDefinition> {
    val builtIn = if (isDark) BuiltInDarkThemes else BuiltInLightThemes
    val customCode = if (isDark) "custom_dark" else "custom_light"
    val customColors = if (settingsRepository != null) {
        settingsRepository.getCustomColorScheme(isDark)
    } else {
        if (isDark) AmoledSudokuColors else LightSudokuColors
    }
    val customTheme = ThemeDefinition(
        code = customCode,
        name = "Custom",
        isDark = isDark,
        colors = customColors
    )
    return builtIn + customTheme
}

val LocalSudokuColors = staticCompositionLocalOf { LightSudokuColors }
 
/**
 * Computes a high-contrast text color (dark charcoal/black or white) against any background color
 * using WCAG contrast ratios to ensure maximum readability for highlighted/active elements.
 */
fun getContrastingContentColor(backgroundColor: Color): Color {
    val lum = backgroundColor.luminance()
    val contrastWithWhite = 1.05f / (lum + 0.05f)
    val contrastWithBlack = (lum + 0.05f) / 0.05f
    return if (contrastWithBlack >= contrastWithWhite) Color(0xFF111111) else Color.White
}

/**
 * Calculates WCAG contrast ratio between two colors (ranging from 1.0 to 21.0).
 */
fun calculateContrastRatio(color1: Color, color2: Color): Float {
    val lum1 = color1.luminance()
    val lum2 = color2.luminance()
    val lighter = maxOf(lum1, lum2)
    val darker = minOf(lum1, lum2)
    return (lighter + 0.05f) / (darker + 0.05f)
}
