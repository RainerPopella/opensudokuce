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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TouchHighlightCanvasTest {
    private var selected by mutableStateOf(-1 to -1)
    private var isSelecting = true
    private var isHintShown by mutableStateOf(false)

    private fun ComposeUiTest.showBoard(highlight: TouchHighlight, isKept: Boolean) = setContent {
        OpenSudokuTheme {
            SudokuBoardCanvas(
                board = board,
                selectedRow = selected.first,
                selectedCol = selected.second,
                touchHighlight = highlight,
                isTouchHighlightKept = isKept,
                isStrategyHighlightActive = isHintShown,
                modifier = Modifier.size(270.dp).testTag("board"),
                onCellClicked = { row, col -> if (isSelecting) selected = row to col }
            )
        }
    }

    private val board = SudokuBoard.createEmpty(false)

    private fun ComposeUiTest.touch(row: Int, col: Int) = onNodeWithTag("board").performTouchInput {
        down(Offset((col + 0.5f) * width / 9, (row + 0.5f) * height / 9))
    }

    /** Moves the finger to a position in cells from the top left corner of the board, which can be outside it. */
    private fun ComposeUiTest.dragTo(x: Float, y: Float) = onNodeWithTag("board").performTouchInput {
        moveTo(Offset(x * width / 9, y * height / 9))
    }

    private fun ComposeUiTest.release() = onNodeWithTag("board").performTouchInput { up() }

    /** Cells with another color in the middle than a cell far from the touched ones. */
    private fun ComposeUiTest.highlightedCells(): Set<Pair<Int, Int>> {
        waitForIdle()
        val pixels = onNodeWithTag("board").captureToImage().toPixelMap()
        fun color(row: Int, col: Int) = pixels[((col + 0.5f) * pixels.width / 9).toInt(), ((row + 0.5f) * pixels.height / 9).toInt()]
        return (0..80).map { it / 9 to it % 9 }.filter { (row, col) -> color(row, col) != color(8, 8) }.toSet()
    }

    private fun cellsAround(highlight: TouchHighlight, row: Int, col: Int) =
        (0..80).map { it / 9 to it % 9 }.filter { highlight.includes(it.first, it.second, row, col) }.toSet()

    @Test
    fun `the highlight disappears when the finger is lifted`() = runComposeUiTest {
        showBoard(TouchHighlight.ROW_COLUMN_BOX, isKept = false)
        touch(1, 4)
        highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN_BOX, 1, 4)
        release()
        highlightedCells() shouldBe emptySet()
    }

    @Test
    fun `a kept highlight stays until another cell is touched or selected`() = runComposeUiTest {
        showBoard(TouchHighlight.ROW_COLUMN, isKept = true)
        highlightedCells() shouldBe emptySet()
        touch(1, 4)
        release()
        highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 1, 4)

        isSelecting = false
        touch(5, 2)
        release()
        highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 5, 2)

        selected = 2 to 4
        highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 2, 4)

        isHintShown = true
        highlightedCells() shouldBe emptySet()
        isHintShown = false
        highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 2, 4)
    }

    @Test
    fun `nothing is highlighted when the highlight is off`() = runComposeUiTest {
        showBoard(TouchHighlight.OFF, isKept = true)
        touch(1, 4)
        highlightedCells() shouldBe emptySet()
        release()
        highlightedCells() shouldBe emptySet()
    }

    @Test
    fun `a finger lifted outside the board selects nothing`() = runComposeUiTest {
        selected = 4 to 4
        showBoard(TouchHighlight.ROW_COLUMN, isKept = true)
        for ((x, y) in listOf(-1f to 1.5f, 10f to 1.5f, 4.5f to -1f, 4.5f to 10f)) {
            touch(1, 1)
            dragTo(x, y)
            highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 4, 4)
            release()
            waitForIdle()
            selected shouldBe (4 to 4)
            highlightedCells() shouldBe cellsAround(TouchHighlight.ROW_COLUMN, 4, 4)
        }
    }

    @Test
    fun `a finger that returns to the board selects the cell where it is lifted`() = runComposeUiTest {
        showBoard(TouchHighlight.ROW_COLUMN, isKept = false)
        touch(1, 1)
        dragTo(-1f, 1.5f)
        dragTo(2.5f, 3.5f)
        release()
        waitForIdle()
        selected shouldBe (3 to 2)
    }

    @Test
    fun `a tap that slips a little over the edge still selects the cell`() = runComposeUiTest {
        showBoard(TouchHighlight.ROW_COLUMN, isKept = false)
        onNodeWithTag("board").performTouchInput {
            down(Offset(1f, 1.5f * height / 9))
            moveTo(Offset(-1f, 1.5f * height / 9))
            up()
        }
        waitForIdle()
        selected shouldBe (1 to 0)
    }
}
