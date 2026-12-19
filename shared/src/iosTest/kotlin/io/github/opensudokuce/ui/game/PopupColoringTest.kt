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

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.settings.TUTORIAL_COLOR_BUTTON_STEP
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PopupColoringTest {
    private val seenSteps = mutableSetOf<String>()
    private val gameState = SudokuGameState(
        SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false))
    ).apply {
        inputMethod = InputMethodMode.POPUP_DIAL
        selectedRow = 0
        selectedCol = 2
        editMode = SudokuEditMode.COLOR
    }

    private fun ComposeUiTest.showPlayScreen(isColoringEnabled: Boolean = true) = setContent {
        OpenSudokuTheme {
            OpenSudokuPlayScreen(
                gameState = gameState,
                isCellColoringEnabled = isColoringEnabled,
                enabledInputMethods = listOf(InputMethodMode.POPUP_DIAL),
                isTutorialStepSeen = { it in seenSteps },
                onTutorialStepSeen = { seenSteps += it }
            )
        }
    }

    @Test
    fun `the coloring tab is explained once when the dial first opens`() = runComposeUiTest {
        showPlayScreen()
        onAllNodesWithText("Cell Coloring").assertCountEquals(0)

        gameState.showPopupDial = true
        waitForIdle()
        onAllNodesWithText("Cell Coloring").assertCountEquals(1)
        onNodeWithText("Got it", ignoreCase = true).performClick()
        waitForIdle()

        onAllNodesWithText("Cell Coloring").assertCountEquals(0)
        seenSteps shouldBe setOf(TUTORIAL_COLOR_BUTTON_STEP)
        gameState.showPopupDial shouldBe true
    }

    @Test
    fun `no explanation while coloring is off`() = runComposeUiTest {
        gameState.showPopupDial = true
        showPlayScreen(isColoringEnabled = false)
        waitForIdle()
        onAllNodesWithText("Cell Coloring").assertCountEquals(0)
    }

    @Test
    fun `the bottom keypad is not a coloring keypad after the dial closes`() = runComposeUiTest {
        // A coloring keypad marks the color of the selected cell with a dot.
        gameState.selectedCell!!.color = 3
        showPlayScreen()
        waitForIdle()
        onAllNodesWithText("●").assertCountEquals(0)
    }
}
