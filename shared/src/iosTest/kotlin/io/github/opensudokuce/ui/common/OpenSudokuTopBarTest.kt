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

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class OpenSudokuTopBarTest {
    @Test
    fun `the back arrow points to the left`() {
        arrowHeadIsOnTheLeft(LayoutDirection.Ltr) shouldBe true
    }

    @Test
    fun `the back arrow points to the right in right-to-left languages`() {
        arrowHeadIsOnTheLeft(LayoutDirection.Rtl) shouldBe false
    }

    private fun arrowHeadIsOnTheLeft(direction: LayoutDirection): Boolean {
        var isOnTheLeft = false
        runComposeUiTest {
            setContent {
                OpenSudokuTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalLayoutDirection provides direction) { OpenSudokuTopBar(title = "Title", onNavigateBack = {}) }
                }
            }
            val picture = onNodeWithContentDescription("Back").captureToImage().toPixelMap()
            isOnTheLeft = picture.drawnIn(0 until picture.width / 2) > picture.drawnIn(picture.width - picture.width / 2 until picture.width)
        }
        return isOnTheLeft
    }

    /** The head of the arrow covers more pixels than its shaft. */
    private fun PixelMap.drawnIn(columns: IntRange): Int {
        val background = this[0, 0]
        return columns.sumOf { x -> (0 until height).count { y -> this[x, y] != background } }
    }
}
