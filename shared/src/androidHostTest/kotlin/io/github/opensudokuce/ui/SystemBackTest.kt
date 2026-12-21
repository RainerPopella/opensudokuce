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

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.kotest.matchers.shouldBe
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** The system back button, which exists only on Android. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemBackTest {
    private val driver: SqlDriver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(driver)
    private val settings = GameSettingsRepository(MapSettings()).apply {
        isShowTutorial = false
        hasSeenLongTapTutorial = true // its card is shown even with the tutorial off
    }

    @BeforeTest
    fun registerActivity() {
        val application = RuntimeEnvironment.getApplication()
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun addLastPlayedPuzzle(folderId: Long) {
        val clues = "530678912672195348198342567859761423426853791713924856961537284287419635345286179"
        val game = SudokuGame(SudokuBoard.fromString(clues, false)).apply {
            this.folderId = folderId
            title = "Almost done"
            state = SudokuGame.GAME_STATE_PLAYING
            lastPlayed = 1_700_000_000_000L
        }
        settings.lastGamePuzzleId = repository.insertPuzzle(game)
    }

    private fun AndroidComposeUiTest<ComponentActivity>.resume() {
        setContent { OpenSudokuApp(repository = repository, settingsRepository = settings) }
        onNode(hasText("Continue Game", substring = true)).performClick()
        waitForText("Mistakes:")
    }

    private fun AndroidComposeUiTest<ComponentActivity>.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun AndroidComposeUiTest<ComponentActivity>.pressSystemBack() {
        runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
        waitForIdle()
    }

    @Test
    fun `system back from a resumed puzzle leads to its folder, the title screen and out of the app`() =
        runAndroidComposeUiTest<ComponentActivity> {
            repository.insertFolder("Other folder")
            addLastPlayedPuzzle(repository.insertFolder("My folder").id)
            resume()

            pressSystemBack()
            waitForText("My folder")
            waitForText("Almost done")

            pressSystemBack()
            waitForText("Continue Game")
            activity!!.isFinishing shouldBe false

            pressSystemBack()
            activity!!.isFinishing shouldBe true
        }

    @Test
    fun `system back from a resumed puzzle without a folder leads to the title screen`() =
        runAndroidComposeUiTest<ComponentActivity> {
            addLastPlayedPuzzle(folderId = 999L)
            resume()

            pressSystemBack()
            waitForText("Continue Game")
            activity!!.isFinishing shouldBe false
        }
}
