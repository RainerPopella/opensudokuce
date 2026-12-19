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

package io.github.opensudokuce.ui.puzzle

import app.cash.sqldelight.db.SqlDriver
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test

class PuzzleListSessionTest {
    private val driver: SqlDriver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))

    @AfterTest
    fun tearDown() = driver.close()

    @Test
    fun keepsRowsOnReloadAndStartsOverForAnotherQuery(): Unit = runBlocking {
        val folder = repository.insertFolder("Session", 1700000000000L)
        val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val ids = List(250) { repository.insertPuzzle(SudokuGame(SudokuBoard.fromString(clues, false)).apply { folderId = folder.id }) }
        val session = PuzzleListSession(folder.id)
        val byNumber = PuzzleListQuery(PuzzleStatusFilter.ALL, withMistakes = false, withHints = false, PuzzleSortOption.NUMBER_ASC)

        session.load(repository, byNumber)
        session.puzzles.map { it.id } shouldBe ids.take(100)
        coroutineScope { session.loadMore(this, repository) }
        session.puzzles.map { it.id } shouldBe ids.take(200)

        val position = session.listState
        repository.deletePuzzle(ids[0])
        session.load(repository, byNumber)
        session.puzzles.map { it.id } shouldBe ids.subList(1, 201)
        session.totalCount shouldBe 249
        (session.listState === position) shouldBe true

        session.load(repository, byNumber.copy(sortOption = PuzzleSortOption.NUMBER_DESC))
        session.puzzles.map { it.id } shouldBe ids.reversed().take(100)
        (session.listState === position) shouldBe false
    }
}
