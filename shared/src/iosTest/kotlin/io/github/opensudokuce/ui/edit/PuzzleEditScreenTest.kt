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

package io.github.opensudokuce.ui.edit

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.io.json.PuzzleSharing
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PuzzleEditScreenTest {
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val session = PuzzleEditSession()
    private val game = SudokuGame(SudokuBoard.fromString(clues, isEditMode = true))
    private var savedCount = 0

    private fun ComposeUiTest.showEditor(puzzleId: Long?, folders: List<FolderInfo> = emptyList()) = setContent {
        OpenSudokuTheme {
            PuzzleEditScreen(
                puzzleId = puzzleId,
                availableFolders = folders,
                initialGame = game,
                onSavePuzzle = { _, _ -> savedCount++ },
                onNavigateBack = {},
                findFolderWithPuzzle = { "Hard" },
                editSession = session
            )
        }
    }

    @Test
    fun `saving a puzzle that already exists asks first`() = runComposeUiTest {
        showEditor(puzzleId = null)
        onNodeWithContentDescription("Save").performClick()
        onNodeWithText("This puzzle already exists in the Hard folder.").assertExists()
        savedCount shouldBe 0
        onNodeWithText("Save Anyway").performClick()
        waitForIdle()
        savedCount shouldBe 1
    }

    @Test
    fun `an existing puzzle with unchanged clues is saved without asking`() = runComposeUiTest {
        showEditor(puzzleId = 5L)
        onNodeWithContentDescription("Save").performClick()
        waitForIdle()
        savedCount shouldBe 1
    }

    @Test
    fun `the keyboard works as soon as the editor opens`() = runComposeUiTest {
        session.selectedRow = 0
        session.selectedCol = 2
        showEditor(puzzleId = 5L)
        waitForIdle()
        onRoot().performKeyInput { pressKey(Key.Four) }
        waitForIdle()
        game.board.getCell(0, 2).value shouldBe 4
        // The clues have changed now, so the same puzzle elsewhere matters.
        onNodeWithContentDescription("Save").performClick()
        onNodeWithText("This puzzle already exists in the Hard folder.").assertExists()
        savedCount shouldBe 0
    }

    @Test
    fun `undo and redo work with buttons and the keyboard`() = runComposeUiTest {
        session.selectedRow = 0
        session.selectedCol = 2
        showEditor(puzzleId = 5L)
        waitForIdle()
        onNodeWithContentDescription("Redo").assertIsNotEnabled()
        // With nothing to undo the shortcut must not mark the puzzle as modified.
        onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        waitForIdle()
        session.isModified shouldBe false

        onRoot().performKeyInput { pressKey(Key.Four) }
        onNodeWithContentDescription("Undo").performClick()
        waitForIdle()
        game.board.getCell(0, 2).value shouldBe 0
        session.highlightedValue shouldBe 0
        onNodeWithContentDescription("Redo").performClick()
        waitForIdle()
        game.board.getCell(0, 2).value shouldBe 4
        session.highlightedValue shouldBe 4
        onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        waitForIdle()
        game.board.getCell(0, 2).value shouldBe 0
        onRoot().performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Z) } } }
        waitForIdle()
        game.board.getCell(0, 2).value shouldBe 4
    }

    @Test
    fun `a new puzzle is saved with the pasted title`() = runComposeUiTest {
        showEditor(puzzleId = null, folders = listOf(FolderInfo(1L, "Easy", created = 1L)))
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Paste puzzle", ignoreCase = true).performClick()
        onNode(hasSetTextAction()).performTextReplacement(PuzzleSharing.toJson(SudokuGame(clues.replaceFirst('5', '0')).apply { title = "Shared one" }))
        onNodeWithText("Apply", substring = true).performClick()
        waitForIdle()
        game.board.getCell(0, 0).value shouldBe 0

        onNodeWithContentDescription("Save").performClick()
        waitForIdle()
        onNode(hasText("Save Anyway")).performClick()
        waitForIdle()
        onNode(hasSetTextAction()).performTextInput("!")
        onNode(hasText("Save") and hasClickAction()).performClick()
        waitForIdle()
        savedCount shouldBe 1
        game.title?.replace("!", "") shouldBe "Shared one"
        game.title?.length shouldBe 11
    }
}
