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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runSkikoComposeUiTest
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.TUTORIAL_COLOR_BUTTON_STEP
import io.github.opensudokuce.ui.OpenSudokuApp
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SkipTutorialTest {
    private val driver: SqlDriver = createTestDriver()
    private val storedSettings = MapSettings()
    private val settings = GameSettingsRepository(storedSettings)
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private var gameState = newGame()
    private var isColoringEnabled by mutableStateOf(false)
    private var opening by mutableIntStateOf(0)

    @AfterTest
    fun tearDown() = driver.close()

    private fun newGame() = SudokuGameState(SudokuGame(SudokuBoard.fromString(clues, false))).apply {
        inputMethod = InputMethodMode.CONTROL_PANEL
    }

    private fun ComposeUiTest.showPlayScreen() = setContent {
        // A new key opens the screen from the beginning, with only what the settings remember.
        key(opening) {
            OpenSudokuTheme {
                OpenSudokuPlayScreen(
                    gameState = gameState,
                    isCellColoringEnabled = isColoringEnabled,
                    hasSeenLongTapTutorial = settings.hasSeenLongTapTutorial,
                    onLongTapTutorialSeen = { settings.hasSeenLongTapTutorial = true },
                    showTutorial = settings.isShowTutorial,
                    isTutorialStepSeen = settings::isTutorialStepSeen,
                    onTutorialStepSeen = settings::markTutorialStepSeen,
                    onTutorialSkipped = { settings.isShowTutorial = false }
                )
            }
        }
    }

    private fun ComposeUiTest.openNewGame() {
        gameState = newGame()
        opening++
        waitForIdle()
    }

    private fun ComposeUiTest.tap(text: String) {
        onNodeWithText(text).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.countOf(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun ComposeUiTest.assertNoCardForAnyInputMethod() = InputMethodMode.entries.forEach { method ->
        gameState.inputMethod = method
        waitForIdle()
        withClue(method) { countOf("Got it") shouldBe 0 }
    }

    @Test
    fun `no card appears after skipping with any input method or in the next game`() = runComposeUiTest {
        showPlayScreen()
        tap("Skip tutorial")
        assertNoCardForAnyInputMethod()

        openNewGame()
        assertNoCardForAnyInputMethod()
        GameSettingsRepository(storedSettings).isShowTutorial shouldBe false
    }

    @Test
    fun `skipping while the pop-up method is chosen also skips the long-press card`() = runComposeUiTest {
        gameState.inputMethod = InputMethodMode.POPUP_DIAL
        showPlayScreen()
        tap("Skip tutorial")
        assertNoCardForAnyInputMethod()
    }

    @Test
    fun `the coloring button is skipped only if it was already visible`() = runComposeUiTest {
        isColoringEnabled = true
        showPlayScreen()
        tap("Skip tutorial")
        assertNoCardForAnyInputMethod()
        settings.isTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP) shouldBe true
    }

    @Test
    fun `the coloring button is explained when it is turned on after skipping`() = runComposeUiTest {
        showPlayScreen()
        tap("Skip tutorial")
        isColoringEnabled = true
        waitForIdle()
        onNodeWithText("Cell Coloring").assertIsDisplayed()
        tap("Got it")
        assertNoCardForAnyInputMethod()
    }

    @Test
    fun `going on shows the other cards without the skip button`() = runComposeUiTest {
        showPlayScreen()
        countOf("Welcome") shouldBe 1
        tap("Got it")
        countOf("Sudoku rules") shouldBe 1
        tap("Got it")

        var cards = 0
        for (method in InputMethodMode.entries) {
            gameState.inputMethod = method
            waitForIdle()
            while (countOf("Got it") > 0) {
                countOf("Skip tutorial") shouldBe 0
                cards++
                if (countOf("That's all") > 0) method shouldBe InputMethodMode.entries.last()
                tap("Got it")
            }
        }
        withClue("3 input methods, pencil marks, input method switch, Hint and That's all") { cards shouldBe 7 }
        settings.isShowTutorial shouldBe true

        openNewGame()
        assertNoCardForAnyInputMethod()
    }

    @Test
    fun `the tutorial can be skipped on the card with the rules too`() = runComposeUiTest {
        showPlayScreen()
        tap("Got it")
        onNodeWithText("Sudoku rules").assertIsDisplayed()
        tap("Skip tutorial")
        assertNoCardForAnyInputMethod()
    }

    @Test
    fun `someone who already knows an input method does not get the rules`() = runComposeUiTest {
        settings.markTutorialStepSeen("welcome")
        settings.markTutorialStepSeen(InputMethodMode.CONTROL_PANEL.name)
        settings.hasSeenLongTapTutorial = true
        showPlayScreen()
        for (method in InputMethodMode.entries) {
            gameState.inputMethod = method
            waitForIdle()
            while (countOf("Got it") > 0) {
                countOf("Sudoku rules") shouldBe 0
                tap("Got it")
            }
        }
    }

    @Test
    fun `the rules follow when the app was closed after the first card`() = runComposeUiTest {
        showPlayScreen()
        tap("Got it")
        openNewGame()
        countOf("Welcome") shouldBe 0
        onNodeWithText("Sudoku rules").assertIsDisplayed()
    }

    @Test
    fun `the tutorial starts again when it is turned on in the settings`() = runComposeUiTest {
        showPlayScreen()
        tap("Skip tutorial")
        settings.isShowTutorial = true
        openNewGame()
        onNodeWithText("Skip tutorial").assertIsDisplayed()
    }

    @Test
    fun `both buttons fit on a small phone in both orientations`() {
        listOf(Size(320f, 568f), Size(568f, 320f)).forEach { size ->
            runSkikoComposeUiTest(size = size) {
                showPlayScreen()
                listOf("Skip tutorial", "Got it").forEach { onNodeWithText(it).assertIsDisplayed() }
            }
        }
    }

    @Test
    fun `the app remembers that the tutorial was skipped`() = runComposeUiTest {
        val repository = SqlDelightSudokuRepository(driver)
        val folderId = repository.insertFolder("My folder").id
        settings.lastGamePuzzleId = repository.insertPuzzle(
            SudokuGame(SudokuBoard.fromString(clues, false)).apply {
                this.folderId = folderId
                state = SudokuGame.GAME_STATE_PLAYING
                lastPlayed = 1_700_000_000_000L
            }
        )
        setContent { key(opening) { OpenSudokuApp(repository = repository, settingsRepository = GameSettingsRepository(storedSettings)) } }
        onNode(hasText("Continue Game", substring = true)).performClick()
        waitForIdle()
        tap("Skip tutorial")
        countOf("Got it") shouldBe 0

        opening++
        waitForIdle()
        onNode(hasText("Continue Game", substring = true)).performClick()
        waitForIdle()
        onNodeWithContentDescription("Back").assertIsDisplayed()
        countOf("Got it") shouldBe 0
    }
}
