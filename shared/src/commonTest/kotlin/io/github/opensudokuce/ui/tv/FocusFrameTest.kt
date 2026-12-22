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

package io.github.opensudokuce.ui.tv

import io.github.opensudokuce.ui.theme.SudokuColorScheme
import io.github.opensudokuce.ui.theme.calculateContrastRatio
import io.github.opensudokuce.ui.theme.resolveSudokuColors
import io.kotest.assertions.withClue
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import kotlin.test.Test

class FocusFrameTest {
    private val lightThemes = listOf("opensudoku", "latte", "sunrise", "crystal", "emerald", "amethyst", "paper_light", "beige_paper", "graph_paper_light", "high_contrast_light")
    private val darkThemes = listOf("amoled", "espresso", "honey_bee", "midnight_blue", "forest", "ruby", "paper_dark", "graph_paper_dark", "high_contrast_dark")

    private fun SudokuColorScheme.surfaces() = listOf(background, surface, keypadButtonBackground, activeModeBackground, cellTouchedBackground)

    @Test
    fun `the focus frame is visible in every theme on every surface`() {
        val schemes = lightThemes.map { it to resolveSudokuColors(darkTheme = false, themeVariant = it) } +
            darkThemes.map { it to resolveSudokuColors(darkTheme = true, themeVariant = it) }
        for ((name, scheme) in schemes) {
            val frame = focusFrameColors(scheme.background)
            withClue("$name: outer line on the background") {
                calculateContrastRatio(frame.outer, scheme.background) shouldBeGreaterThanOrEqual 4.5f
            }
            for (surface in scheme.surfaces()) withClue("$name on $surface") {
                maxOf(calculateContrastRatio(frame.outer, surface), calculateContrastRatio(frame.inner, surface)) shouldBeGreaterThanOrEqual 4f
            }
        }
    }
}
