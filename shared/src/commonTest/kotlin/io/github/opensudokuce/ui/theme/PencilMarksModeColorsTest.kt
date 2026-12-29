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
import io.kotest.assertions.withClue
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class PencilMarksModeColorsTest {
    private val themes = BuiltInLightThemes + BuiltInDarkThemes

    private fun checkModeColor(scheme: SudokuColorScheme) {
        val color = scheme.selectedKey
        calculateContrastRatio(color, scheme.background) shouldBeGreaterThanOrEqual MIN_MODE_COLOR_CONTRAST
        calculateContrastRatio(color, scheme.keypadButtonBackground) shouldBeGreaterThanOrEqual MIN_MODE_COLOR_CONTRAST
        calculateContrastRatio(color, getContrastingContentColor(color)) shouldBeGreaterThanOrEqual MIN_TEXT_CONTRAST
    }

    @Test
    fun `the mode color is visible in every built-in theme and with any main color`() {
        val levels = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        for (theme in themes) {
            withClue(theme.code) { checkModeColor(theme.colors) }
            for (red in levels) for (green in levels) for (blue in levels) {
                val accent = Color(red, green, blue)
                withClue("${theme.code} ${accent.toHex()}") { checkModeColor(theme.colors.copy(activeModeBackground = accent)) }
            }
        }
    }

    @Test
    fun `a main color that is visible enough is not changed`() {
        AmoledSudokuColors.selectedKey shouldBe AmoledSudokuColors.activeModeBackground
        BeigePaperSudokuColors.selectedKey shouldNotBe BeigePaperSudokuColors.activeModeBackground
    }

    @Test
    fun `the frames of the two modes differ in every built-in theme`() {
        themes.forEach { theme ->
            withClue(theme.code) {
                rgbDistance(theme.colors.secondaryMarksFrame, theme.colors.selectedKey) shouldBeGreaterThanOrEqual MIN_FRAME_COLOR_DISTANCE
            }
        }
    }

    @Test
    fun `the frame of secondary pencil marks has the color of the selected cell unless it is like the mode color`() {
        LightSudokuColors.secondaryMarksFrame shouldBe LightSudokuColors.cellSelectedBorder
        val similar = AmoledSudokuColors.copy(cellSelectedBorder = AmoledSudokuColors.selectedKey)
        similar.secondaryMarksFrame shouldBe similar.keypadButtonContent
    }
}
