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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import platform.posix.usleep
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class GameClockTest {
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private fun newGame() = SudokuGame(SudokuBoard.fromString(clues, false))

    private fun ComposeUiTest.isClockRunning(game: SudokuGame): Boolean {
        waitForIdle()
        val before = game.playingDuration
        usleep(50_000u)
        return game.playingDuration > before
    }

    @Test
    fun `the clock stands still while it is stopped and runs again afterwards`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        var isStopped by mutableStateOf(true)
        setContent {
            OpenSudokuTheme {
                OpenSudokuPlayScreen(gameState = gameState, isClockStopped = isStopped)
            }
        }

        isClockRunning(game) shouldBe false
        gameState.isPaused shouldBe false
        isStopped = false
        isClockRunning(game) shouldBe true
        isStopped = true
        isClockRunning(game) shouldBe false
    }

    @Test
    fun `the clock stands still while the menu or a window opened from it covers the game`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState) } }
        isClockRunning(game) shouldBe true

        for ((item, closeButton) in listOf("Puzzle Details" to "OK", "Restart Puzzle" to "Cancel", "Help" to "OK")) {
            onNodeWithContentDescription("More options").performClick()
            isClockRunning(game) shouldBe false
            onNode(hasText(item, substring = true)).performScrollTo().performClick()
            onNodeWithText(closeButton).assertExists()
            isClockRunning(game) shouldBe false
            gameState.isPaused shouldBe false
            onNodeWithText(closeButton).performClick()
            isClockRunning(game) shouldBe true
        }
    }

    @Test
    fun `closing a window does not end a pause`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        gameState.isPaused = true
        setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState) } }
        onNodeWithContentDescription("More options").performClick()
        onNode(hasText("Puzzle Details", substring = true)).performClick()
        onNodeWithText("OK").performClick()
        isClockRunning(game) shouldBe false
        gameState.isPaused shouldBe true
    }

    @Test
    fun `the clock stands still while a hint is read`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState) } }
        isClockRunning(game) shouldBe true
        onNodeWithText("Hint").performClick()
        onNodeWithText("Close").assertExists()
        isClockRunning(game) shouldBe false
        onNodeWithText("Close").performClick()
        isClockRunning(game) shouldBe true
    }

    @Test
    fun `the clock starts when the tutorial card is closed`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState, hasSeenLongTapTutorial = false) } }
        isClockRunning(game) shouldBe false
        onNodeWithText("Got it", ignoreCase = true).performClick()
        isClockRunning(game) shouldBe true
    }

    @Test
    fun `the clock runs on while a digit is chosen in the pop-up keypad or a value is about to be overwritten`() = runComposeUiTest {
        val game = newGame()
        val gameState = SudokuGameState(game)
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        gameState.selectCell(0, 2)
        gameState.inputDigit(4)
        setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState) } }
        gameState.showPopupDial = true
        isClockRunning(game) shouldBe true
        gameState.showPopupDial = false
        gameState.inputDigit(1)
        isClockRunning(game) shouldBe true
        (gameState.pendingOverwrite != null) shouldBe true
        gameState.confirmOverwrite()
        game.board.getCell(0, 2).value shouldBe 1
    }
}
