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

package io.github.opensudokuce.game.state

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.XmlFixtures
import kotlin.test.Test

class SavedProgressTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"

    private fun playedGame() = SudokuGame(SudokuBoard.fromString(puzzle, false)).apply {
        fillInMarksManual()
        setCellValue(board.getCell(0, 2), 4, true)
        setCellColor(board.getCell(0, 3), 5, true)
        setCellSecondaryMarks(board.getCell(0, 5), CellMarks.fromIntArray(arrayOf(2, 8)), true)
    }

    @Test
    fun `untouched puzzle has nothing to save`() {
        SudokuGame(SudokuBoard.fromString(puzzle, false)).savedProgress.isEmpty shouldBe true
        SudokuGame(puzzle).apply { board.solutionCount }.savedProgress.isEmpty shouldBe true
    }

    @Test
    fun `saved game opens with the same board and history`() {
        val game = playedGame()
        val start = SudokuBoard.fromString(puzzle, false).serialize()

        val opened = SudokuGame(puzzle, game.savedProgress)
        opened.board.serialize() shouldBe game.board.serialize()
        while (opened.hasSomethingToUndo()) opened.undo()
        opened.board.serialize() shouldBe start
    }

    @Test
    fun `game that was not opened keeps the stored bytes`() {
        val saved = playedGame().savedProgress
        val game = SudokuGame(puzzle, saved)
        game.originalValues shouldBe puzzle
        (game.savedProgress.boardState === saved.boardState) shouldBe true
        (game.savedProgress.history === saved.history) shouldBe true
    }

    @Test
    fun `damaged data leaves a playable puzzle`() {
        val saved = playedGame().savedProgress
        val noise = byteArrayOf(1, 2, 3)
        for (progress in listOf(SavedProgress(noise, saved.history), SavedProgress(saved.boardState, noise), SavedProgress(noise, noise))) {
            val game = SudokuGame(puzzle, progress)
            game.board.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
            game.hasSomethingToUndo() shouldBe false
            game.setCellValue(game.board.getCell(0, 2), 4, true)
            game.undo()
            game.board.getCell(0, 2).value shouldBe 0
        }
    }

    @Test
    fun `game without its history cannot be saved`() {
        val game = SudokuGame(puzzle, SavedProgress(playedGame().savedProgress.boardState, null)).apply { isHistoryOmitted = true }
        shouldThrow<IllegalStateException> { game.savedProgress }
    }

    @Test
    fun `solved game with a history of all marks is converted to a small one`() {
        val board = SudokuBoard.fromString(puzzle, false)
        val history = XmlFixtures.solveWithFullMarksHistory(board, solution)
        for (version in listOf(SudokuBoard.DATA_VERSION_4, SudokuBoard.DATA_VERSION_5)) {
            val progress = SavedProgress.fromText(board.serialize(version), history)
            (progress.history!!.size < 2000) shouldBe true
            val game = SudokuGame(puzzle, progress)
            game.board.serialize() shouldBe board.serialize()
            while (game.hasSomethingToUndo()) game.undo()
            game.board.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
        }
    }

    @Test
    fun `text that cannot be read counts as not played`() {
        SavedProgress.fromText(null, null).isEmpty shouldBe true
        SavedProgress.fromText("version: 5\nnonsense", "2|c0|").isEmpty shouldBe true
        val board = SudokuBoard.fromString(puzzle, false).apply { getCell(0, 2).value = 4 }
        val progress = SavedProgress.fromText(board.serialize(), "nonsense")
        progress.history.shouldBeNull()
        SudokuGame(puzzle, progress).board.getCell(0, 2).value shouldBe 4
    }
}
