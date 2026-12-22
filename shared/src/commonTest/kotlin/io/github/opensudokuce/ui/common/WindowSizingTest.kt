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

import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WindowSizingTest {
    @Test
    fun phonesAndTelevisionsKeepTheOrdinarySizes() {
        val windows = listOf(360 to 640, 402 to 874, 480 to 480, 440 to 956, 960 to 540)
        for ((width, height) in windows) for (sizing in listOf(resolveWindowSizing(width.dp, height.dp), resolveWindowSizing(height.dp, width.dp))) {
            sizing.isLarge shouldBe false
            sizing.scale shouldBe 1f
            sizing.listSidePadding() shouldBe 16.dp
        }
    }

    @Test
    fun largeWindowsAreEnlargedGradually() {
        resolveWindowSizing(600.dp, 960.dp).scale shouldBe 1f
        resolveWindowSizing(800.dp, 1280.dp).scale shouldBe (1.125f plusOrMinus 0.001f)
        resolveWindowSizing(834.dp, 1210.dp).scale shouldBe (1.146f plusOrMinus 0.001f)
        resolveWindowSizing(1032.dp, 1376.dp).scale shouldBe 1.25f
        resolveWindowSizing(1376.dp, 1032.dp).scale shouldBe 1.25f
    }

    @Test
    fun listsAreACenteredColumnInLargeWindows() {
        resolveWindowSizing(600.dp, 960.dp).listSidePadding() shouldBe 16.dp
        for ((width, height) in listOf(1032 to 1376, 1376 to 1032, 1280 to 800)) {
            val sizing = resolveWindowSizing(width.dp, height.dp)
            (sizing.width - sizing.listSidePadding() * 2).value shouldBe (READABLE_WIDTH.value plusOrMinus 0.01f)
        }
    }

    @Test
    fun nearlySquareWindows() {
        resolveWindowSizing(360.dp, 360.dp).isNearlySquare shouldBe true
        resolveWindowSizing(673.dp, 841.dp).isNearlySquare shouldBe true
        resolveWindowSizing(1376.dp, 1032.dp).isNearlySquare shouldBe false
        resolveWindowSizing(360.dp, 640.dp).isNearlySquare shouldBe false
    }
}
