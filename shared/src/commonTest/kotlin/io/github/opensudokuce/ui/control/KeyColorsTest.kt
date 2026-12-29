/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.ui.control

import io.github.opensudokuce.ui.theme.BuiltInDarkThemes
import io.github.opensudokuce.ui.theme.BuiltInLightThemes
import io.github.opensudokuce.ui.theme.LightSudokuColors
import io.github.opensudokuce.ui.theme.MIN_MODE_COLOR_CONTRAST
import io.github.opensudokuce.ui.theme.MIN_TEXT_CONTRAST
import io.github.opensudokuce.ui.theme.calculateContrastRatio
import androidx.compose.ui.graphics.Color
import io.kotest.assertions.withClue
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class KeyColorsTest {
    private val themes = BuiltInLightThemes + BuiltInDarkThemes

    @Test
    fun `a selected key is readable and has a visible frame in every built-in theme`() = themes.forEach { theme ->
        withClue(theme.code) {
            val selected = theme.colors.keyColors(isSelected = true)
            calculateContrastRatio(selected.content, selected.background) shouldBeGreaterThanOrEqual MIN_TEXT_CONTRAST
            calculateContrastRatio(selected.frame!!, theme.colors.keypadBackground) shouldBeGreaterThanOrEqual MIN_MODE_COLOR_CONTRAST
            selected.background shouldNotBe theme.colors.keypadBackground
        }
    }

    @Test
    fun `a dimmed key still shows whether it is selected`() {
        val states = listOf(true, false).flatMap { isSelected -> listOf(true, false).map { LightSudokuColors.keyColors(isSelected, isDimmed = it) } }
        states.map { it.background }.toSet().size shouldBe 4
        states.map { it.frame != null } shouldBe listOf(true, true, false, false)
        states[0].frame shouldNotBe states[1].frame
    }

    @Test
    fun `own colors of the keypad are used as they are and the text stays readable on a selected key`() {
        val scheme = LightSudokuColors.copy(keypadBackground = Color.Black, keypadText = Color.White, keypadSelected = Color.White)
        val selected = scheme.keyColors(isSelected = true)
        selected.frame shouldBe Color.White
        calculateContrastRatio(selected.content, selected.background) shouldBeGreaterThanOrEqual MIN_TEXT_CONTRAST

        val pale = LightSudokuColors.copy(keypadBackground = Color.White, keypadSelected = Color(0xFFFFFF88))
        pale.selectedKey shouldBe Color(0xFFFFFF88)
    }
}
