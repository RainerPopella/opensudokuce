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
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import kotlin.test.Test

class SecondaryPencilMarksPositioningTest {

    @Test
    fun testCornersFirstPositionsForVaryingCounts() {
        // 1 value: top-left corner
        val oneVal = listOf(3)
        listOf(getSecondaryMarkPosition(oneVal, 0, DoubleMarksMode.WITH_CORNER)) shouldBe listOf(0)

        // 2 values: top-left, top-right
        val twoVals = listOf(2, 7)
        twoVals.indices.map { getSecondaryMarkPosition(twoVals, it, DoubleMarksMode.WITH_CORNER) } shouldBe listOf(0, 4)

        // 3 values: top-left, top-right, bottom-left
        val threeVals = listOf(1, 4, 9)
        threeVals.indices.map { getSecondaryMarkPosition(threeVals, it, DoubleMarksMode.WITH_CORNER) } shouldBe listOf(0, 4, 5)

        // 4 values: 4 corners (top-left, top-right, bottom-left, bottom-right)
        val fourVals = listOf(1, 2, 8, 9)
        fourVals.indices.map { getSecondaryMarkPosition(fourVals, it, DoubleMarksMode.WITH_CORNER) } shouldBe listOf(0, 4, 5, 8)

        // 5 values: corners first, then moving toward middle (5 distinct positions without overlap)
        val fiveVals = listOf(1, 2, 3, 4, 5)
        val fivePositions = fiveVals.indices.map { getSecondaryMarkPosition(fiveVals, it, DoubleMarksMode.WITH_CORNER) }
        fivePositions shouldBe listOf(0, 1, 4, 5, 8)
        fivePositions.distinct().size shouldBe 5

        // 6 values: 6 distinct positions
        val sixVals = listOf(1, 2, 3, 4, 5, 6)
        val sixPositions = sixVals.indices.map { getSecondaryMarkPosition(sixVals, it, DoubleMarksMode.WITH_CORNER) }
        sixPositions shouldBe listOf(0, 1, 3, 4, 5, 8)
        sixPositions.distinct().size shouldBe 6

        // 9 values: all 9 slots filled without overlap
        val nineVals = (1..9).toList()
        val ninePositions = nineVals.indices.map { getSecondaryMarkPosition(nineVals, it, DoubleMarksMode.WITH_CORNER) }
        ninePositions shouldBe listOf(0, 1, 2, 3, 4, 5, 6, 7, 8)
        ninePositions.distinct().size shouldBe 9
    }

    @Test
    fun testPositionalPositionsMatchValueMinusOne() {
        val values = listOf(1, 3, 5, 6, 9)
        val positions = values.indices.map { getSecondaryMarkPosition(values, it, DoubleMarksMode.WITH_POSITIONAL) }
        positions shouldBe listOf(0, 2, 4, 5, 8)
        positions.distinct().size shouldBe 5
    }

    @Test
    fun testCellMarkXYCoordinatesDoNotOverlap() {
        val cellWidth = 90f
        val cellHeight = 90f

        // Top row positions (0..4) and bottom row positions (5..8)
        val offsets = (0..8).map { pos ->
            getCellMarkXY(
                row0Cols = 5,
                row1Cols = 0,
                position = pos,
                cellLeft = 0f,
                cellTop = 0f,
                cellWidth = cellWidth,
                cellHeight = cellHeight
            )
        }

        // Top row marks are in row 0 (y = 15f)
        for (i in 0..4) {
            offsets[i].y shouldBe 15f
        }
        // Bottom row marks are in row 2 (y = 75f)
        for (i in 5..8) {
            offsets[i].y shouldBe 75f
        }

        // X coordinates in top row are strictly increasing
        for (i in 0 until 4) {
            (offsets[i].x < offsets[i + 1].x) shouldBe true
        }

        // X coordinates in bottom row are strictly increasing
        for (i in 5 until 8) {
            (offsets[i].x < offsets[i + 1].x) shouldBe true
        }
    }

    @Test
    fun testEdgeRowInsetMovesMarksAwayFromCellBorders() {
        val cellHeight = 90f
        val inset = 4f

        val top = getCellMarkXY(3, 3, 0, 0f, 0f, 90f, cellHeight, edgeRowInset = inset)
        val bottom = getCellMarkXY(3, 3, 6, 0f, 0f, 90f, cellHeight, edgeRowInset = inset)

        top.y shouldBe 19f
        bottom.y shouldBe 71f
    }

    @Test
    fun testSingleMarkTopRowGetsSlightlyLargerVerticalInset() {
        val offset = getCellMarkXY(
            row0Cols = 3,
            row1Cols = 3,
            position = 0,
            cellLeft = 0f,
            cellTop = 0f,
            cellWidth = 90f,
            cellHeight = 90f,
            edgeRowInset = 3.6f,
            topEdgeRowInset = 4.5f
        )

        offset.y shouldBe 19.5f
    }

    @Test
    fun testHorizontalEdgeInsetMovesOutermostMarksInward() {
        val cellWidth = 90f
        val inset = 4f

        val offsets = (0..4).map { position ->
            getCellMarkXY(
                row0Cols = 5,
                row1Cols = 0,
                position = position,
                cellLeft = 0f,
                cellTop = 0f,
                cellWidth = cellWidth,
                cellHeight = 90f,
                horizontalEdgeInset = inset
            )
        }

        offsets.first().x shouldBe 13f
        offsets.last().x shouldBe 77f
        offsets[1].x shouldBe 27f
        offsets[2].x shouldBe 45f
    }
}
