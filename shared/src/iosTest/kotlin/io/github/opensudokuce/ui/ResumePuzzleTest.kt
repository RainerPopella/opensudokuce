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

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ResumePuzzleTest {
    private val driver: SqlDriver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(driver)
    private val settings = GameSettingsRepository(MapSettings()).apply {
        isShowTutorial = false
        hasSeenLongTapTutorial = true // its card is shown even with the tutorial off and covers the back button
    }

    @AfterTest
    fun tearDown() = driver.close()

    /** A started puzzle, played last, where only the 4 in the third cell is missing. */
    private fun addLastPlayedPuzzle(folderId: Long): Long {
        val clues = "530678912672195348198342567859761423426853791713924856961537284287419635345286179"
        val game = SudokuGame(SudokuBoard.fromString(clues, false)).apply {
            this.folderId = folderId
            title = "Almost done"
            state = SudokuGame.GAME_STATE_PLAYING
            lastPlayed = 1_700_000_000_000L
        }
        return repository.insertPuzzle(game).also {
            settings.lastGamePuzzleId = it
            settings.lastGameSelectedRow = 0
            settings.lastGameSelectedColumn = 2
        }
    }

    private fun ComposeUiTest.resume() {
        setContent { OpenSudokuApp(repository = repository, settingsRepository = settings) }
        onNode(hasText("Continue Game", substring = true)).performClick()
        waitForIdle()
        onNode(hasText("Mistakes:", substring = true)).assertExists()
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `going back from a resumed puzzle leads to its folder and then to the title screen`() = runComposeUiTest {
        repository.insertFolder("Other folder")
        addLastPlayedPuzzle(repository.insertFolder("My folder").id)
        resume()

        onNodeWithContentDescription("Back").performClick()
        waitForText("My folder")
        waitForText("Almost done")

        onNodeWithContentDescription("Back").performClick()
        waitForText("Continue Game")
    }

    @Test
    fun `Continue after solving a resumed puzzle leads to its folder with the new state`() = runComposeUiTest {
        val puzzleId = addLastPlayedPuzzle(repository.insertFolder("My folder").id)
        resume()

        onRoot().performKeyInput { pressKey(Key.Four) }
        waitForText("Well done!")
        onNodeWithText("Continue").performClick()
        waitForText("My folder")
        waitForText("Almost done")
        waitForText("✓ Solved")
        waitForText("Solved (1)")
        repository.getPuzzle(puzzleId)!!.state shouldBe SudokuGame.GAME_STATE_COMPLETED

        onNodeWithContentDescription("Back").performClick()
        waitForText("Browse Puzzles")
        onNode(hasText("Continue Game", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `a resumed puzzle without a folder leads back to the title screen`() = runComposeUiTest {
        addLastPlayedPuzzle(folderId = 999L)
        resume()

        onNodeWithContentDescription("Back").performClick()
        waitForText("Continue Game")
    }

    @Test
    fun `a puzzle marked while playing is listed in the favorites and leaves them when unmarked`() = runComposeUiTest {
        val puzzleId = addLastPlayedPuzzle(repository.insertFolder("My folder").id)
        resume()
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Add to Favorites").performClick()
        waitForIdle()
        repository.getPuzzle(puzzleId)!!.isFavorite shouldBe true

        onNodeWithContentDescription("Back").performClick()
        waitForText("Almost done")
        onNodeWithContentDescription("Back").performClick()
        waitForText("Browse Puzzles")
        repository.getPuzzle(puzzleId)!!.isFavorite shouldBe true

        onNodeWithText("Browse Puzzles", substring = true).performClick()
        waitForText("Favorites")
        onNodeWithText("Favorites").performClick()
        waitForText("Almost done")
        onNodeWithText("My folder").assertExists()
        onAllNodesWithContentDescription("More options")[0].performClick()
        onNodeWithText("Remove from Favorites").performClick()
        waitForText("No favorite puzzles")
        repository.getPuzzle(puzzleId)!!.isFavorite shouldBe false

        onNodeWithContentDescription("Back").performClick()
        waitForText("My folder")
        onNodeWithText("Favorites").assertDoesNotExist()
    }
}
