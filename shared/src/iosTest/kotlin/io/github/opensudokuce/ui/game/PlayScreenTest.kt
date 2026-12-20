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

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PlayScreenTest {
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private fun ComposeUiTest.showPlayScreen(gameState: SudokuGameState, doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE) = setContent {
        OpenSudokuTheme {
            OpenSudokuPlayScreen(gameState = gameState, doubleMarksMode = doubleMarksMode)
        }
    }

    private fun newGame() = SudokuGame(SudokuBoard.fromString(clues, false))

    @Test
    fun `an already solved puzzle shows its board without the result window or the keypad`() = runComposeUiTest {
        val game = newGame()
        SudokuGameState(game).solvePuzzle()
        val gameState = SudokuGameState(game)
        showPlayScreen(gameState)
        waitForIdle()
        onNodeWithText("Play Again").assertDoesNotExist()
        onNodeWithText("⌫", substring = true).assertDoesNotExist()
        gameState.restart()
        waitForIdle()
        gameState.isViewingSolved shouldBe false
    }

    @Test
    fun `the result window appears when the puzzle is solved`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        showPlayScreen(gameState)
        waitForIdle()
        gameState.solvePuzzle()
        waitForIdle()
        onNode(hasText("Play Again", ignoreCase = true)).assertExists()
    }

    @Test
    fun `undo to checkpoint asks first`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.setCheckpoint()
        gameState.selectCell(0, 2)
        gameState.inputDigit(4)
        showPlayScreen(gameState)
        onNodeWithText("⋮").performClick()
        onNode(hasText("Undo to Checkpoint", substring = true)).performClick()
        waitForIdle()
        gameState.selectedCell!!.value shouldBe 4
        onNodeWithText("Undo").performClick()
        waitForIdle()
        gameState.selectedCell!!.value shouldBe 0
    }

    @Test
    fun `the keyboard clears the pencil marks of the selected cell only`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.fillInAllMarks()
        for (cell in gameState.game.board.cells.flatMap { it.toList() }) cell.secondaryMarks = CellMarks.fromIntArray(arrayOf(1, 2))
        gameState.selectCell(0, 2)
        showPlayScreen(gameState, DoubleMarksMode.WITH_CORNER)
        waitForIdle()
        val selected = gameState.selectedCell!!
        val other = gameState.game.board.getCell(0, 3)

        onRoot().performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.Delete) } }
        waitForIdle()
        listOf(selected.primaryMarks.isEmpty, selected.secondaryMarks.isEmpty, other.primaryMarks.isEmpty) shouldBe listOf(true, false, false)

        onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Delete) } }
        waitForIdle()
        listOf(selected.secondaryMarks.isEmpty, other.secondaryMarks.isEmpty) shouldBe listOf(true, false)

        onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Four) } }
        waitForIdle()
        listOf(selected.secondaryMarks.hasNumber(4), selected.value == 0) shouldBe listOf(true, true)
    }

    @Test
    fun `with secondary marks off Shift and a digit enter the value`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.selectCell(0, 2)
        showPlayScreen(gameState)
        waitForIdle()
        onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Four) } }
        waitForIdle()
        gameState.selectedCell!!.value shouldBe 4
        gameState.selectedCell!!.secondaryMarks.isEmpty shouldBe true
    }

    @Test
    fun `undo and redo work with buttons and the keyboard`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.selectCell(0, 2)
        gameState.inputDigit(4)
        showPlayScreen(gameState)
        waitForIdle()
        val cell = gameState.game.board.getCell(0, 2)
        fun check(value: Int, action: () -> Unit) {
            action()
            waitForIdle()
            cell.value shouldBe value
        }

        onNodeWithContentDescription("Redo").assertIsNotEnabled()
        check(0) { onNodeWithContentDescription("Undo").performClick() }
        check(4) { onNodeWithContentDescription("Redo").performClick() }
        check(0) { onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } } }
        check(4) { onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Z) } } } }
        check(0) { onRoot().performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.Z) } } }
        check(4) { onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Y) } } }

        gameState.undo()
        gameState.isPaused = true
        waitForIdle()
        onNodeWithContentDescription("Redo").assertIsNotEnabled()
        check(0) { onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Y) } } }
    }

    @Test
    fun `the title is shown above the board and can be changed in the details`() = runComposeUiTest {
        showPlayScreen(SudokuGameState(newGame().apply { title = "Thermo test" }))
        onNodeWithText("Thermo test").assertExists()
        onNodeWithText("⋮").performClick()
        onNode(hasText("Puzzle Details", substring = true)).performClick()
        onNodeWithContentDescription("Edit Title").performClick()
        onNode(hasSetTextAction()).performTextReplacement("New name")
        onNodeWithText("Save").performClick()
        waitForIdle()
        onAllNodesWithText("New name").fetchSemanticsNodes().size shouldBe 2
        onNodeWithContentDescription("Edit Title").assertExists()
    }
}
