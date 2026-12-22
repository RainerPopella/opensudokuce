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
import io.github.opensudokuce.ui.common.resolveWindowSizing
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class LargeBoardLayoutTest {
    private class Device(val name: String, val shorterSide: Dp, val longerSide: Dp) {
        val scale = resolveWindowSizing(shorterSide, longerSide).scale
    }

    private val tablets = listOf(
        Device("7 inch Android", 600.dp, 960.dp),
        Device("10 inch Android", 800.dp, 1280.dp),
        Device("iPad 11", 834.dp, 1210.dp),
        Device("iPad 13", 1032.dp, 1376.dp)
    )
    private val hintGap = 5.dp

    /** System bars, header and side padding, which the board and the keypad do not get. */
    private fun contentWidth(windowWidth: Dp, scale: Float) = windowWidth / scale - 16.dp
    private fun contentHeight(windowHeight: Dp, scale: Float) = (windowHeight - 48.dp) / scale - 58.dp

    @Test
    fun portraitFitsAndKeepsTheProportions() {
        for (device in tablets) {
            val width = contentWidth(device.shorterSide, device.scale)
            val height = contentHeight(device.longerSide, device.scale)
            val (board, button) = resolveLargePortraitLayout(width, height, hintGap)
            board.value shouldBeLessThanOrEqual width.value
            (board + keypadHeight(button)).value shouldBeLessThanOrEqual height.value + 0.01f
            (keypadWidth(button) + hintGap + button).value shouldBeLessThanOrEqual width.value + 0.01f
            // Buttons are bigger than board cells, and the board stays the largest element.
            (button / board) shouldBeGreaterThanOrEqual 1f / 9f
            (board / width) shouldBeGreaterThan 0.85f
        }
    }

    @Test
    fun landscapeFitsAndKeepsTheProportions() {
        for (device in tablets) {
            val width = contentWidth(device.longerSide, device.scale)
            val height = contentHeight(device.shorterSide, device.scale)
            val (board, button) = resolveLargeLandscapeLayout(width, height, heightAboveKeypad = 52.dp)
            board.value shouldBeLessThanOrEqual height.value
            (board + keypadWidth(button)).value shouldBeLessThanOrEqual width.value
            (52.dp + keypadHeight(button)).value shouldBeLessThanOrEqual height.value
            (button / board) shouldBeGreaterThanOrEqual 1f / 9f
            // A board of half the width would leave space unused.
            board.value shouldBeGreaterThan minOf(height, width / 2f).value - 0.01f
        }
    }

    @Test
    fun sizesOnTheLargestIpad() {
        val scale = 1.25f
        val portrait = resolveLargePortraitLayout(contentWidth(1032.dp, scale), contentHeight(1376.dp, scale), hintGap)
        portrait.boardSize.value * scale shouldBe (902f plusOrMinus 3f)
        portrait.buttonSize.value * scale shouldBe (113f plusOrMinus 1f)
        val landscape = resolveLargeLandscapeLayout(contentWidth(1376.dp, scale), contentHeight(1032.dp, scale), 52.dp)
        landscape.boardSize.value * scale shouldBe (791f plusOrMinus 3f)
        landscape.buttonSize.value * scale shouldBe (99f plusOrMinus 1f)
    }

    @Test
    fun editorKeypadWithoutHintButtonFits() {
        for (device in tablets) {
            val width = contentWidth(device.shorterSide, device.scale)
            val button = resolveLargePortraitLayout(width, contentHeight(device.longerSide, device.scale), hintGap = null).buttonSize
            keypadWidth(button).value shouldBeLessThanOrEqual width.value
        }
    }
}
