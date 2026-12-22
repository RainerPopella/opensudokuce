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

import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PrimaryPencilMarksPositioningTest {
    private val cellSize = 100f

    /** Widths of a bold digit in the system fonts, and of a full-width symbol, at the largest size of a mark. */
    private val markWidths = listOf(20f, 23f, 35f)

    private fun centers(count: Int, markWidth: Float) =
        (0 until count).map { getPrimaryMarkLayout(count, it, markWidth, 0f, 0f, cellSize, cellSize).first }

    @Test
    fun marksNeverOverlap() {
        for (markWidth in markWidths) for (count in 2..9) {
            val drawnWidth = markWidth * getPrimaryMarkScale(count, markWidth, cellSize)
            centers(count, markWidth).zipWithNext { left, right ->
                // A digit has empty space of at least 5% of its width on each side.
                right.x - left.x shouldBeGreaterThan drawnWidth * 0.9f
            }
        }
    }

    @Test
    fun marksStayCenteredInsideTheCell() {
        for (markWidth in markWidths) for (count in 1..9) {
            val drawnWidth = markWidth * getPrimaryMarkScale(count, markWidth, cellSize)
            val centers = centers(count, markWidth)
            centers.forEach { it.y shouldBe 50f }
            centers.first().x + centers.last().x shouldBe (cellSize plusOrMinus 0.01f)
            centers.last().x - centers.first().x + drawnWidth shouldBeLessThan cellSize
        }
    }

    @Test
    fun upToFourDigitsKeepTheFullSize() {
        for (count in 1..4) getPrimaryMarkScale(count, 23f, cellSize) shouldBe 1f
        (4..9).map { getPrimaryMarkScale(it, 23f, cellSize) }.zipWithNext { fewer, more -> more shouldBeLessThan fewer }
        getPrimaryMarkScale(9, 23f, cellSize) shouldBeGreaterThan 0.5f
    }

    @Test
    fun twoMarksAreSpreadWiderThanNeeded() {
        centers(2, 23f).map { it.x } shouldBe listOf(37.5f, 62.5f)
    }

    @Test
    fun highlightCircleHasTheSameSizeForAnyNumberOfMarks() {
        for (count in 1..9) for (index in 0 until count) {
            getPrimaryMarkLayout(count, index, 23f, 0f, 0f, cellSize, cellSize).second shouldBe (cellSize / 7f * 1.3f plusOrMinus 0.001f)
        }
    }
}
