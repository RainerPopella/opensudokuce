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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.HintHighlight
import io.github.opensudokuce.ui.theme.LightSudokuColors
import kotlin.test.Test

class CellColorsTest {
    private val colors = LightSudokuColors.copy(
        cellTouchedBackground = Color(0xFF4BAFA6),
        textMarkTouched = Color.Red,
        textEvenBoxValue = Color.Green,
        textEvenBoxMark = Color.Blue,
        textEvenBoxGivenValue = Color.Yellow,
        cellEvenBoxBackground = Color.Magenta,
        cellEvenBoxGivenBackground = Color.Cyan
    )

    @Test
    fun `touched row and column win over same value but not over errors`() {
        resolveCellColors(colors, isTouched = true, isSameValue = true, isSameMark = true, cellTint = Color.Gray) shouldBe
                CellColors(colors.cellTouchedBackground, colors.textTouched, Color.Red, Color.Red)
        resolveCellColors(colors, isError = true, isTouched = true).let {
            it.background shouldBe colors.cellInvalidBackground
            it.valueText shouldBe colors.textInvalid
        }
        resolveCellColors(colors, isSameValue = true, isEvenBox = true).background shouldBe colors.cellHighlightedBackground
    }

    @Test
    fun `a partly transparent touched color shows the color behind it`() {
        val touched = LightSudokuColors.cellTouchedBackground
        fun background(isSameValue: Boolean = false, cellTint: Color? = null) =
            resolveCellColors(LightSudokuColors, isTouched = true, isSameValue = isSameValue, cellTint = cellTint).background

        background() shouldBe touched.compositeOver(LightSudokuColors.cellBackground)
        background(isSameValue = true) shouldBe touched.compositeOver(LightSudokuColors.cellHighlightedBackground)
        background(cellTint = Color.Red) shouldBe touched.compositeOver(Color.Red)
    }

    @Test
    fun `even boxes use their own colors`() {
        resolveCellColors(colors, isEvenBox = true) shouldBe CellColors(Color.Magenta, Color.Green, Color.Blue, Color.Blue)
        resolveCellColors(colors, isEvenBox = true, isGiven = true) shouldBe CellColors(Color.Cyan, Color.Yellow, Color.Blue, Color.Blue)
        resolveCellColors(colors) shouldBe CellColors(colors.cellBackground, colors.textValue, colors.textMark, colors.textSecondaryMark)
    }

    @Test
    fun `secondary marks have their own color only on an ordinary background`() {
        val scheme = LightSudokuColors.copy(textSecondaryMark = Color.Blue)
        resolveCellColors(scheme).secondaryMarkText shouldBe Color.Blue
        resolveCellColors(scheme, isEvenBox = true).secondaryMarkText shouldBe Color.Blue
        listOf(
            resolveCellColors(scheme, isError = true),
            resolveCellColors(scheme, hintHighlight = HintHighlight.REGION),
            resolveCellColors(scheme, isTouched = true),
            resolveCellColors(scheme, isSameMark = true),
            resolveCellColors(scheme, cellTint = Color.Gray)
        ).forEach { it.secondaryMarkText shouldBe it.markText }
    }
}
