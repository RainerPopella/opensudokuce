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

package io.github.opensudokuce.ui.game

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PortraitKeypadLayoutTest {
    private fun layout(width: Dp, height: Dp, showHints: Boolean = true) =
        resolvePortraitKeypadLayout(width, height, width - 16.dp, showHints, hintGap = 5.dp)

    @Test
    fun hintGoesAboveTheKeypadOnTallScreens() {
        val tall = layout(392.dp, 820.dp)
        tall.isHintAbove shouldBe true
        tall.buttonSize shouldBe layout(392.dp, 820.dp, showHints = false).buttonSize
        tall.buttonSize.value shouldBeGreaterThan layout(392.dp, 660.dp).buttonSize.value
    }

    @Test
    fun hintStaysBesideTheKeypadOnShortScreensAndTablets() {
        layout(360.dp, 616.dp).isHintAbove shouldBe false
        layout(375.dp, 647.dp).isHintAbove shouldBe false
        layout(768.dp, 1000.dp).isHintAbove shouldBe false
    }

    @Test
    fun largeWindowsHaveBiggerButtonsWithTheHintBeside() {
        val large = resolvePortraitKeypadLayout(810.dp, 1060.dp, 794.dp, showHints = true, hintGap = 5.dp, isLargeWindow = true)
        large.isHintAbove shouldBe false
        large.buttonSize.value shouldBeGreaterThan 72f
    }

    @Test
    fun noHintRowWhenHintsAreOff() {
        layout(392.dp, 820.dp, showHints = false).isHintAbove shouldBe false
    }

    @Test
    fun theHeaderHasMoreHeightOnTallScreens() {
        val short = layout(360.dp, 580.dp).heightForHeader(360.dp, 580.dp)
        val tall = layout(360.dp, 740.dp).heightForHeader(360.dp, 740.dp)
        tall.value shouldBeGreaterThan short.value
        tall.value shouldBeGreaterThan 60f
    }
}
