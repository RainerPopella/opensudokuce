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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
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
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.WindowSizing
import io.github.opensudokuce.ui.control.SudokuHeader
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.math.abs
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
        onNodeWithContentDescription("Erase").assertDoesNotExist()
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
    fun `a restart can keep the time played so far`() = runComposeUiTest {
        var shownGameState by mutableStateOf(SudokuGameState(newGame()))
        setContent { OpenSudokuTheme { key(shownGameState) { OpenSudokuPlayScreen(gameState = shownGameState) } } }
        for ((button, seconds) in listOf("Cancel" to 90L, "Restart and Keep Time" to 90L, "Restart and Clear Time" to 0L)) {
            val gameState = SudokuGameState(newGame())
            gameState.selectCell(0, 2)
            gameState.inputDigit(4)
            gameState.isPaused = true
            gameState.game.pause()
            gameState.game.playingDuration = 90_000L
            shownGameState = gameState
            waitForIdle()
            onNodeWithContentDescription("More options").performClick()
            onNode(hasText("Restart Puzzle", substring = true)).performClick()
            onNodeWithText(button).performClick()
            waitForIdle()
            onNodeWithText(button).assertDoesNotExist()
            gameState.game.playingDuration shouldBe seconds * 1000
            gameState.elapsedSeconds shouldBe seconds
            gameState.game.board.getCell(0, 2).value shouldBe if (button == "Cancel") 4 else 0
        }
    }

    @Test
    fun `a delayed mistake is counted after the chosen time unless it is corrected`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame().apply { mistakeDelay = 2.seconds })
        gameState.selectCell(0, 2)
        showPlayScreen(gameState)
        waitForIdle()
        mainClock.autoAdvance = false
        fun enterWrong() {
            gameState.inputDigit(5)
            mainClock.advanceTimeByFrame()
            mainClock.advanceTimeByFrame()
            mainClock.advanceTimeBy(1_800)
            gameState.mistakesCount shouldBe 0
        }
        enterWrong()
        gameState.undo()
        mainClock.advanceTimeBy(4_000)
        gameState.mistakesCount shouldBe 0

        enterWrong()
        mainClock.advanceTimeBy(400)
        gameState.mistakesCount shouldBe 1
    }

    @Test
    fun `undo to checkpoint asks first`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.setCheckpoint()
        gameState.selectCell(0, 2)
        gameState.inputDigit(4)
        showPlayScreen(gameState)
        onNodeWithContentDescription("More options").performClick()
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
        onNodeWithContentDescription("More options").performClick()
        onNode(hasText("Puzzle Details", substring = true)).performClick()
        onNodeWithContentDescription("Edit Title").performClick()
        onNode(hasSetTextAction()).performTextReplacement("New name")
        onNodeWithText("Save").performClick()
        waitForIdle()
        onAllNodesWithText("New name").fetchSemanticsNodes().size shouldBe 2
        onNodeWithContentDescription("Edit Title").assertExists()
    }

    @Test
    fun `on a nearly square screen all keypad buttons fit beside the board`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.selectCell(0, 2)
        setContent {
            OpenSudokuTheme {
                CompositionLocalProvider(LocalWindowSizing provides WindowSizing(width = 360.dp, isNearlySquare = true)) {
                    Box(Modifier.requiredSize(360.dp, 330.dp)) {
                        OpenSudokuPlayScreen(gameState = gameState, doubleMarksMode = DoubleMarksMode.WITH_CORNER)
                    }
                }
            }
        }
        waitForIdle()
        fun bounds(name: String) = onNodeWithContentDescription(name).getBoundsInRoot()
        val value = bounds("Value Mode")
        val erase = bounds("Erase")
        erase.top shouldBeGreaterThan value.top
        bounds("Secondary Pencil Marks").top shouldBe value.top
        (erase.right - erase.left) shouldBeGreaterThanOrEqualTo 32.dp
        abs((erase.bottom - erase.top - (erase.right - erase.left)).value) shouldBeLessThan 1f
        erase.bottom shouldBeLessThanOrEqualTo onRoot().getBoundsInRoot().bottom
        onNodeWithText("4").performClick()
        waitForIdle()
        gameState.selectedCell!!.value shouldBe 4
    }

    @Test
    fun `buttons of the hint window have equal sizes in each row`() = runComposeUiTest {
        val gameState = SudokuGameState(newGame())
        gameState.fillInValidMarks()
        showPlayScreen(gameState)
        waitForIdle()
        onNodeWithText("Hint").performClick()
        waitForIdle()
        fun bounds(name: String) = onNode(hasText(name, substring = true) and hasClickAction()).getBoundsInRoot()
        val close = bounds("Close")
        val apply = bounds("Apply Step")
        apply.top shouldBe close.top
        apply.bottom shouldBe close.bottom
        abs((apply.right - apply.left - (close.right - close.left)).value) shouldBeLessThan 1f
        val reveal = bounds("Reveal More Detail")
        reveal.left shouldBe close.left
        reveal.right shouldBe apply.right
    }

    @Test
    fun `both counters fit in the header of a narrow screen`() = runComposeUiTest {
        setContent {
            OpenSudokuTheme {
                Box(Modifier.requiredSize(360.dp, 330.dp)) {
                    SudokuHeader(
                        title = "Puzzle #78", elapsedSeconds = 804, mistakesCount = 12, hintsCount = 34,
                        onUndoClicked = {}, onRedoClicked = {}, onNavigateBack = {}, actions = { Box(Modifier.size(36.dp)) }
                    )
                }
            }
        }
        waitForIdle()
        val mistakes = onNodeWithText("Mistakes: 12", substring = true).getBoundsInRoot()
        val hints = onNodeWithText("Hints: 34").getBoundsInRoot()
        (hints.top >= mistakes.bottom || hints.left >= mistakes.right) shouldBe true
        (hints.right <= 360.dp) shouldBe true
        (hints.right - hints.left) shouldBeGreaterThan 40.dp
    }
}
