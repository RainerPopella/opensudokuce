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
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.definition.PuzzleAuthor
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleMetadata
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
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
    private val repository = SqlDelightSudokuRepository(driver)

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

    @Test
    fun findsTitlesAndLevelsAmongThePuzzlesOfAllFolders(): Unit = runBlocking {
        val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        fun insert(title: String, level: Int) = repository.insertPuzzle(
            SudokuGame(SudokuBoard.fromString(clues, false)).apply {
                folderId = repository.insertFolder("Folder of $title", 1700000000000L).id
                this.title = title
                ratingLevel = level
            }
        )
        val firstId = insert("Wanted 1", 3)
        // More puzzles than the search reads at once.
        driver.execute(
            null,
            "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 6000) " +
                "INSERT INTO puzzles (folder_id, original_values, title) SELECT folder_id, original_values, 'Other' FROM puzzles, n",
            0
        )
        val lastId = insert("Wanted 2", 4)

        val session = PuzzleListSession(VirtualFolder.ALL_PUZZLES.id)
        val query = PuzzleListQuery(PuzzleStatusFilter.ALL, withMistakes = false, withHints = false, PuzzleSortOption.NUMBER_ASC)
        session.load(repository, query.copy(titleQuery = "wanted"))
        session.puzzles.map { it.id } shouldBe listOf(firstId, lastId)
        session.totalCount shouldBe 2

        session.load(repository, query.copy(levelFilter = StrategyLevelIds.MASTER))
        session.puzzles.map { it.id } shouldBe listOf(lastId)
        session.totalCount shouldBe 1
    }

    @Test
    fun sortsByTitleWithUntitledLastAndFiltersByTitleAndAuthor(): Unit = runBlocking {
        val folder = repository.insertFolder("Titles", 1700000000000L)
        val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        fun insert(title: String?, author: String?): Long = repository.insertPuzzle(
            SudokuGame(SudokuBoard.fromString(clues, false)).apply {
                folderId = folder.id
                this.title = title
                if (author != null) {
                    val metadata = PuzzleMetadata(authors = listOf(PuzzleAuthor(author)))
                    definitionData = PuzzleDefinitionCodec.encode(
                        PuzzleDefinition(
                            board = PuzzleBoard.create(9, 9),
                            givens = List(81) { 0 },
                            metadata = metadata
                        )
                    )
                }
            }
        )

        val untitledId = insert(null, "Alice")
        val betaId = insert("Beta", "Bob")
        val alphaId = insert("alpha", "Alice")

        val session = PuzzleListSession(folder.id)
        val baseQuery = PuzzleListQuery(PuzzleStatusFilter.ALL, withMistakes = false, withHints = false, PuzzleSortOption.TITLE_ASC)

        session.load(repository, baseQuery)
        session.puzzles.map { it.id } shouldBe listOf(alphaId, betaId, untitledId)

        session.load(repository, baseQuery.copy(sortOption = PuzzleSortOption.TITLE_DESC))
        session.puzzles.map { it.id } shouldBe listOf(betaId, alphaId, untitledId)

        session.load(repository, baseQuery.copy(titleQuery = "alp"))
        session.puzzles.map { it.id } shouldBe listOf(alphaId)
        session.totalCount shouldBe 1

        session.load(repository, baseQuery.copy(authorFilter = "alice"))
        session.puzzles.map { it.id } shouldBe listOf(alphaId, untitledId)
        session.totalCount shouldBe 2

        session.load(repository, baseQuery.copy(titleQuery = "beta", authorFilter = "alice"))
        session.puzzles shouldBe emptyList()
        session.totalCount shouldBe 0
    }
}
