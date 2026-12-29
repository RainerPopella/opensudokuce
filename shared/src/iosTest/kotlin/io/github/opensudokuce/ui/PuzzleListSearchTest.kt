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

package io.github.opensudokuce.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.definition.PuzzleAuthor
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleMetadata
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PuzzleListSearchTest {
    private val driver: SqlDriver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(driver)
    private val settings = GameSettingsRepository(MapSettings()).apply {
        isShowTutorial = false
        hasSeenLongTapTutorial = true // its card is shown even with the tutorial off and covers the back button
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun addPuzzle(folderId: Long, title: String, author: String) {
        val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        repository.insertPuzzle(SudokuGame(SudokuBoard.fromString(clues, false)).apply {
            this.folderId = folderId
            this.title = title
            definitionData = PuzzleDefinitionCodec.encode(
                PuzzleDefinition(
                    board = PuzzleBoard.create(9, 9),
                    givens = clues.map { it.digitToInt() },
                    metadata = PuzzleMetadata(authors = listOf(PuzzleAuthor(author)))
                )
            )
        })
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.waitUntilGone(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty() }

    @Test
    fun `the search by title and author stays after a puzzle and ends when the folder is left`() = runComposeUiTest {
        val folderId = repository.insertFolder("My folder").id
        addPuzzle(folderId, title = "Alpha one", author = "Alice")
        addPuzzle(folderId, title = "Alpha two", author = "Bob")
        addPuzzle(folderId, title = "Beta", author = "Alice")
        setContent { OpenSudokuApp(repository = repository, settingsRepository = settings) }
        onNodeWithText("Browse Puzzles", substring = true).performClick()
        waitForText("My folder")
        onNodeWithText("My folder").performClick()
        waitForText("Beta")

        onNodeWithContentDescription("Search and filter").performClick()
        onNodeWithText("Search by title…").performTextInput("alph")
        waitUntilGone("Beta")
        onNodeWithText("Filter by author…").performTextInput("ali")
        waitUntilGone("Alpha two")
        onNodeWithText("Alpha one").performClick()
        waitForText("Mistakes:")

        onNodeWithContentDescription("Back").performClick()
        waitForText("Alpha one")
        onNode(hasSetTextAction() and hasText("alph")).assertExists()
        onNode(hasSetTextAction() and hasText("ali")).assertExists()
        onNodeWithText("Alpha two").assertDoesNotExist()
        onNodeWithText("Beta").assertDoesNotExist()

        onNodeWithContentDescription("Back").performClick()
        waitForText("My folder")
        onNodeWithText("My folder").performClick()
        waitForText("Alpha two")
        waitForText("Beta")
        onNode(hasSetTextAction()).assertDoesNotExist()
    }
}
