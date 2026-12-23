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

package io.github.opensudokuce.game

import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ResetTest {
    private val game = SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false)).apply {
        start()
        setCellValue(board.getCell(0, 2), 5, true)
        hintUsage = 3
        pause()
        playingDuration = 90_000L
    }

    private fun checkCleared() {
        game.board.getCell(0, 2).value shouldBe 0
        game.hasSomethingToUndo() shouldBe false
        game.mistakeCounter shouldBe 0
        game.hintUsage shouldBe 0
    }

    @Test
    fun `a restart clears the time and makes the puzzle not started`() {
        game.reset()
        checkCleared()
        game.playingDuration shouldBe 0L
        game.lastPlayed shouldBe 0L
        game.state shouldBe SudokuGame.GAME_STATE_NOT_STARTED
    }

    @Test
    fun `a restart keeping the time leaves the puzzle started`() {
        val before = currentTimeMillis()
        game.reset(isTimeKept = true)
        checkCleared()
        game.playingDuration shouldBe 90_000L
        game.lastPlayed shouldBeGreaterThan before - 1
        game.state shouldBe SudokuGame.GAME_STATE_PLAYING
    }

    @Test
    fun `without any time to keep the puzzle is not started`() {
        game.playingDuration = 0L
        game.reset(isTimeKept = true)
        game.lastPlayed shouldBe 0L
        game.state shouldBe SudokuGame.GAME_STATE_NOT_STARTED
    }
}
