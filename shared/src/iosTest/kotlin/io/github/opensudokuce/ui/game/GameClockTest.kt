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
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import platform.posix.usleep
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class GameClockTest {
    @Test
    fun `the clock stands still while it is stopped and runs again afterwards`() = runComposeUiTest {
        val board = SudokuBoard.fromString(
            "530070000600195000098000060800060003400803001700020006060000280000419005000080079", false
        )
        val game = SudokuGame(board)
        val gameState = SudokuGameState(game)
        var isStopped by mutableStateOf(true)
        setContent {
            OpenSudokuTheme {
                OpenSudokuPlayScreen(gameState = gameState, isClockStopped = isStopped)
            }
        }

        fun playedDuringWait(): Long {
            waitForIdle()
            val before = game.playingDuration
            usleep(50_000u)
            return game.playingDuration - before
        }

        playedDuringWait() shouldBe 0L
        gameState.isPaused shouldBe false
        isStopped = false
        (playedDuringWait() > 0L) shouldBe true
        isStopped = true
        playedDuringWait() shouldBe 0L
    }
}
