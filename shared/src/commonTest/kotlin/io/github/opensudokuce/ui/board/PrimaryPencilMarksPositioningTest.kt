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

import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.test.Test

class PrimaryPencilMarksPositioningTest {

    @Test
    fun testPrimaryMarkScaleMaintainsLargerDigits() {
        // 1 to 5 primary marks stay at full size (scale = 1.0f)
        for (count in 1..5) {
            getPrimaryMarkScale(count) shouldBe 1.0f
        }

        // Higher counts scale down gently, staying significantly larger than legacy 4/N
        getPrimaryMarkScale(6) shouldBe 0.96f
        getPrimaryMarkScale(7) shouldBe 0.88f
        getPrimaryMarkScale(8) shouldBe 0.80f
        getPrimaryMarkScale(9) shouldBe 0.72f
    }

    @Test
    fun testFewPencilMarksLayoutPreservesOriginalSpread() {
        val cellWidth = 100f
        val cellHeight = 100f

        // 1 value: exact center
        val layout1 = getPrimaryMarkLayout(1, 0, 0f, 0f, cellWidth, cellHeight)
        layout1.first.x shouldBe 50f
        layout1.first.y shouldBe 50f

        // 2 values: spaced at 37.5f and 62.5f (spacing = 25f)
        val layout2 = (0..1).map { getPrimaryMarkLayout(2, it, 0f, 0f, cellWidth, cellHeight) }
        layout2[0].first.x shouldBe 37.5f
        layout2[1].first.x shouldBe 62.5f
        layout2[0].first.y shouldBe 50f
        layout2[1].first.y shouldBe 50f

        // 3 values: spaced at 30f, 50f, 70f (spacing = 20f)
        val layout3 = (0..2).map { getPrimaryMarkLayout(3, it, 0f, 0f, cellWidth, cellHeight) }
        layout3[0].first.x shouldBe 30f
        layout3[1].first.x shouldBe 50f
        layout3[2].first.x shouldBe 70f
    }

    @Test
    fun testMultiplePencilMarksReducesSpread() {
        val cellWidth = 100f
        val cellHeight = 100f

        var previousSpacing = 21f

        for (count in 4..9) {
            val layouts = (0 until count).map {
                getPrimaryMarkLayout(count, it, 0f, 0f, cellWidth, cellHeight)
            }

            // Strictly sorted X positions
            for (i in 0 until count - 1) {
                (layouts[i].first.x < layouts[i + 1].first.x) shouldBe true
            }

            // All Y coordinates in middle row (y = 50f)
            layouts.forEach { it.first.y shouldBe 50f }

            // Symmetrically placed around center (X = 50f)
            val leftMargin = layouts.first().first.x
            val rightMargin = cellWidth - layouts.last().first.x
            (abs(leftMargin - rightMargin) < 0.001f) shouldBe true

            // Spacing is strictly smaller than previous count, reducing empty space between digits
            val spacing = layouts[1].first.x - layouts[0].first.x
            (spacing < previousSpacing) shouldBe true
            previousSpacing = spacing

            // Total spread is bounded within cell bounds
            val currentSpread = layouts.last().first.x - layouts.first().first.x
            (currentSpread <= cellWidth * 0.95f) shouldBe true

            // Circle radius is constant across all counts (matching single-digit central mark size)
            layouts.forEach {
                (abs(it.second - minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f) < 0.001f) shouldBe true
            }
        }
    }

    @Test
    fun testHighlightCircleRadiusIsConstantAcrossAllMarkCounts() {
        val cellWidth = 100f
        val cellHeight = 100f
        val expectedRadius = minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f

        for (count in 1..9) {
            for (index in 0 until count) {
                val layout = getPrimaryMarkLayout(count, index, 0f, 0f, cellWidth, cellHeight)
                (abs(layout.second - expectedRadius) < 0.001f) shouldBe true
            }
        }
    }

    @Test
    fun testSixValuesSpecificLayoutAndSpread() {
        val cellWidth = 100f
        val cellHeight = 100f

        val layouts = (0..5).map { getPrimaryMarkLayout(6, it, 0f, 0f, cellWidth, cellHeight) }

        // Spread is 80f (span fraction 0.80)
        val spread = layouts.last().first.x - layouts.first().first.x
        (abs(spread - 80f) < 0.001f) shouldBe true

        // Margins on both sides are 10f
        (abs(layouts.first().first.x - 10f) < 0.001f) shouldBe true
        (abs(cellWidth - layouts.last().first.x - 10f) < 0.001f) shouldBe true

        // Spacing between each digit is exactly 16.0f
        for (i in 0 until 5) {
            val delta = layouts[i + 1].first.x - layouts[i].first.x
            (abs(delta - 16.0f) < 0.001f) shouldBe true
        }

        // Highlight circle radius is constant single-digit radius
        layouts.forEach {
            (abs(it.second - minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f) < 0.001f) shouldBe true
        }
    }
}
