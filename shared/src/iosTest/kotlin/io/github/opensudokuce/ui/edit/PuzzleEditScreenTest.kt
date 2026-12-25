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
import io.github.opensudokuce.game.definition.PuzzleAttribution
import io.github.opensudokuce.game.definition.PuzzleAuthor
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleMetadata
import io.github.opensudokuce.game.io.json.PuzzleSharing
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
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

    /** The definition of a puzzle with [digits] made by [author]. */
    private fun definitionBy(author: String, digits: String) = PuzzleDefinitionCodec.encode(
        PuzzleDefinition(PuzzleBoard.CLASSIC, digits.map { it.digitToInt() }, metadata = PuzzleMetadata(authors = listOf(PuzzleAuthor(author))))
    )

    private fun sharedBy(author: String, title: String?, digits: String = clues) = PuzzleSharing.toJson(
        SudokuGame(digits).also {
            it.title = title
            it.definitionData = definitionBy(author, digits)
        }
    )

    private fun ComposeUiTest.paste(text: String) {
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Paste puzzle", ignoreCase = true).performClick()
        onNode(hasSetTextAction()).performTextReplacement(text)
        onNodeWithText("Apply", substring = true).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.save() {
        onNodeWithContentDescription("Save").performClick()
        waitForIdle()
        if (savedCount == 0) onNodeWithText("Save Anyway").performClick()
        waitForIdle()
        savedCount shouldBe 1
    }

    private val SudokuGame.authors get() = PuzzleAttribution.of(definitionData).authors

    @Test
    fun `a new puzzle is saved with the pasted author`() = runComposeUiTest {
        showEditor(puzzleId = null)
        paste(sharedBy("Ann", "Shared one"))
        save()
        game.title shouldBe "Shared one"
        game.authors shouldBe "Ann"
    }

    @Test
    fun `an author is not credited with changed digits`() = runComposeUiTest {
        session.selectedRow = 0
        session.selectedCol = 2
        showEditor(puzzleId = null)
        paste(sharedBy("Ann", "Shared one"))
        onRoot().performKeyInput { pressKey(Key.Four) }
        waitForIdle()
        save()
        game.authors shouldBe null
    }

    @Test
    fun `an existing puzzle keeps its title and gets the author of the pasted digits`() = runComposeUiTest {
        game.title = "Mine"
        game.definitionData = definitionBy("Bob", clues)
        showEditor(puzzleId = 5L)
        paste(sharedBy("Ann", "Shared one", clues.reversed()))
        save()
        game.title shouldBe "Mine"
        game.authors shouldBe "Ann"
    }

    @Test
    fun `an existing puzzle without a title gets the pasted one`() = runComposeUiTest {
        showEditor(puzzleId = 5L)
        paste(sharedBy("Ann", "First", clues.reversed()))
        paste(sharedBy("Eve", "Second"))
        save()
        game.title shouldBe "Second"
        game.authors shouldBe "Eve"
    }

    @Test
    fun `an existing puzzle saved with the same digits keeps its author`() = runComposeUiTest {
        game.definitionData = definitionBy("Bob", clues)
        showEditor(puzzleId = 5L)
        save()
        game.authors shouldBe "Bob"
    }

    @Test
    fun `the pasted title and author survive rebuilding the screen`() = runComposeUiTest {
        var isShown by mutableStateOf(true)
        var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        var saved: SudokuGame? = null
        setContent {
            if (isShown) {
                CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                    OpenSudokuTheme { PuzzleEditScreen(onSavePuzzle = { game, _ -> saved = game }, onNavigateBack = {}) }
                }
            }
        }
        paste(sharedBy("Ann", "Shared one"))
        // A new registry stands for a new activity: only what the old one had saved is left.
        registry = SaveableStateRegistry(registry.performSave().also { isShown = false }) { true }
        waitForIdle()
        isShown = true
        waitForIdle()
        onNodeWithContentDescription("Save").performClick()
        waitForIdle()
        saved?.originalValues shouldBe clues
        saved?.title shouldBe "Shared one"
        saved?.authors shouldBe "Ann"
    }
}
