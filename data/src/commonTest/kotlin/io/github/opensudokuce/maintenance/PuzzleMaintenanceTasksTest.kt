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

package io.github.opensudokuce.maintenance

import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.Puzzles
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.io.ListPuzzleImportSource
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.kotest.assertions.withClue
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import kotlin.test.AfterTest
import kotlin.test.Test

class PuzzleMaintenanceTasksTest {
    private val uniquePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val otherUniquePuzzle = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

    /** The solution as it is stored: with 0 in the cells of the clues. */
    private val uniqueSolution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
        .mapIndexed { cell, digit -> if (uniquePuzzle[cell] == '0') digit else '0' }.joinToString("")

    /** Nothing repeats, but the last cell of the first row can only be 9, which its column already has. */
    private val impossiblePuzzle = "123456780" + "0".repeat(35) + "9" + "0".repeat(36)
    private val clashingPuzzle = "55" + "0".repeat(79)
    private val ambiguousPuzzle = "530070000" + "0".repeat(72)
    private val emptyPuzzle = "0".repeat(81)

    private val driver = createTestDriver()
    private val database = OpenSudokuDatabase(driver)
    private val repository = SqlDelightSudokuRepository(driver)
    private val folderId = repository.insertFolder("F", 1L).id
    private var openPuzzleId: Long? = null

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private fun insert(clues: String): Long =
        repository.insertPuzzle(SudokuGame(SudokuBoard.fromString(clues, false)).also { it.folderId = folderId })

    /** Digits that cannot be read as a board. */
    private fun insertUnreadable(): Long = insert(uniquePuzzle).also {
        driver.execute(null, "UPDATE puzzles SET original_values = '' WHERE _id = $it", 0)
    }

    private fun row(id: Long): Puzzles = database.puzzleQueries.selectById(id).executeAsOne()

    private fun newRunner() = IdleMaintenanceRunner(createPuzzleMaintenanceTasks(database) { openPuzzleId }, UserActivityTracker())

    /** Runs all steps up to the long pause and returns their number. */
    private fun IdleMaintenanceRunner.runAll(): Int {
        var steps = 0
        while (runOneStep()) {
            steps++
            check(steps < 100) { "The maintenance never comes to an end" }
        }
        return steps
    }

    private fun open(id: Long): SudokuGame = repository.getPuzzle(id).shouldNotBeNull()

    @Test
    fun `puzzle with one solution gets everything`() {
        val id = insert(uniquePuzzle)

        newRunner().runAll()

        val row = row(id)
        row.suid.shouldNotBeNull().shouldNotBeEmpty()
        row.solution shouldBe uniqueSolution
        row.rating_version shouldBe StrategyIds.RATING_VERSION.toLong()
        row.rating_level shouldBeGreaterThan 0L

        val game = open(id)
        game.board.solutionCount shouldBe 1
        game.board.hasMistakes shouldBe false
        game.solve() shouldBe 1
        game.board.isSolved shouldBe true
    }

    /** A puzzle with classic rules that has an author and a source, so it also has a definition. */
    private fun insertAttributed(clues: String): Long {
        val givens = clues.chunked(9).joinToString(",") { "\"${it.replace('0', '.')}\"" }
        return insertJson(""""size":[9,9],"givens":[$givens],"authors":[{"name":"Ann"}],"source":{"title":"Book"}""")
    }

    private fun insertJson(content: String): Long {
        val known = repository.getPuzzlesForFolder(folderId).map { it.id }.toSet()
        repository.insertCopies(folderId, SudokuImportExport.parse("""{"format":"opensudoku-puzzle","version":1,$content}"""))
        return repository.getPuzzlesForFolder(folderId).single { it.id !in known }.id
    }

    @Test
    fun `puzzle with an author and a source gets everything`() {
        val id = insertAttributed(uniquePuzzle)
        val definition = row(id).definition.shouldNotBeNull()

        val runner = newRunner()
        runner.runAll()

        val row = row(id)
        row.suid.shouldNotBeNull().shouldNotBeEmpty()
        row.solution shouldBe uniqueSolution
        row.rating_version shouldBe StrategyIds.RATING_VERSION.toLong()
        row.rating_level shouldBeGreaterThan 0L
        row.definition.contentEquals(definition) shouldBe true
        runner.runAll() shouldBe 0
    }

    @Test
    fun `folder rating includes puzzles with an author and leaves out variants`() {
        val attributed = insertAttributed(uniquePuzzle)
        val variant = insertJson(""""size":[4,4],"givens":["1...","..2.",".3..","...4"],"antiking":true""")
        repository.updateFavorite(attributed, true)
        repository.updateFavorite(variant, true)

        for (folder in listOf(folderId, VirtualFolder.FAVORITES.id, VirtualFolder.ALL_PUZZLES.id)) withClue(folder) {
            driver.execute(null, "UPDATE puzzles SET rating_version = 0, rating_level = 0", 0)
            repository.getFolderRatingDetails(folder).pendingPuzzles shouldBe 1

            repository.rateFolder(folder)

            repository.getFolderRatingDetails(folder).pendingPuzzles shouldBe 0
            row(attributed).rating_level shouldBeGreaterThan 0L
            row(variant).rating_version shouldBe 0L
        }
    }

    @Test
    fun `variants are left alone`() {
        val id = insertJson(""""size":[4,4],"givens":["1...","..2.",".3..","...4"],"antiking":true""")
        val before = row(id)

        newRunner().runAll() shouldBe 0

        row(id).suid shouldBe before.suid
        row(id).solution shouldBe before.solution
        row(id).rating_version shouldBe 0L
    }

    @Test
    fun `solution stored in the background equals the one of an opened puzzle`() {
        val id = insert(uniquePuzzle)
        newRunner().runAll()

        val opened = SudokuBoard.fromString(uniquePuzzle, false)
        opened.solutionCount shouldBe 1
        row(id).solution shouldBe opened.serializeSolution()
    }

    @Test
    fun `puzzles without a solution are marked and can be opened`() {
        for (clues in listOf(impossiblePuzzle, clashingPuzzle)) withClue(clues) {
            val id = insert(clues)

            newRunner().runAll()

            row(id).solution shouldBe "none"
            row(id).suid shouldBe ""
            row(id).rating_version shouldBe StrategyIds.RATING_VERSION.toLong()
            row(id).rating_level shouldBe 0L
            open(id).board.solutionCount shouldBe 0
        }
    }

    @Test
    fun `puzzles with several solutions get none and can be opened`() {
        for (clues in listOf(ambiguousPuzzle, emptyPuzzle)) withClue(clues) {
            val id = insert(clues)

            newRunner().runAll()

            row(id).solution.shouldBeNull()
            row(id).suid shouldBe ""
            row(id).rating_version shouldBe StrategyIds.RATING_VERSION.toLong()
            row(id).rating_level shouldBe 0L
            open(id).board.solutionCount shouldBeGreaterThan 1
        }
    }

    @Test
    fun `finished puzzles are not examined again`() {
        listOf(uniquePuzzle, impossiblePuzzle, clashingPuzzle, ambiguousPuzzle, emptyPuzzle).forEach(::insert)
        val runner = newRunner()
        runner.runAll() shouldBeGreaterThan 0

        runner.runAll() shouldBe 0
        withClue("after the app is started again") { newRunner().runAll() shouldBe 0 }
    }

    @Test
    fun `several solutions are remembered also without the step for the SUID`() {
        val id = insert(ambiguousPuzzle)
        val runner = IdleMaintenanceRunner(listOf(MissingSolutionTask(database) { null }), UserActivityTracker())

        runner.runAll() shouldBe 1
        runner.runAll() shouldBe 0

        row(id).solution.shouldBeNull()
    }

    @Test
    fun `unreadable puzzle does not stop the work on the others`() {
        val before = insert(uniquePuzzle)
        val unreadable = insertUnreadable()
        val after = insert(otherUniquePuzzle)

        val runner = newRunner()
        runner.runAll()

        for (id in listOf(before, after)) {
            row(id).suid.shouldNotBeNull().shouldNotBeEmpty()
            row(id).solution.shouldNotBeNull().length shouldBe 81
            row(id).rating_version shouldBe StrategyIds.RATING_VERSION.toLong()
        }
        row(unreadable).suid.shouldBeNull()
        row(unreadable).solution.shouldBeNull()
        row(unreadable).rating_version shouldBe 0L

        withClue("only one try of each task in the next pass") { runner.runAll() shouldBe 3 }
        open(unreadable).board.isEmpty shouldBe true
    }

    @Test
    fun `puzzle that could not be saved is tried again in the next pass`() {
        val first = insert(uniquePuzzle)
        val second = insert(otherUniquePuzzle)
        driver.execute(
            null,
            "CREATE TRIGGER locked BEFORE UPDATE ON puzzles WHEN OLD._id = $first BEGIN SELECT RAISE(ABORT, 'database is locked'); END",
            0
        )
        val runner = newRunner()
        runner.runAll()
        row(first).suid.shouldBeNull()
        row(second).suid.shouldNotBeNull().shouldNotBeEmpty()

        driver.execute(null, "DROP TRIGGER locked", 0)
        runner.runAll()
        row(first).suid.shouldNotBeNull().shouldNotBeEmpty()
        row(first).solution shouldBe uniqueSolution
        row(first).rating_level shouldBeGreaterThan 0L
    }

    @Test
    fun `open puzzle is left alone until it is closed`() {
        val open = insert(uniquePuzzle)
        val other = insert(otherUniquePuzzle)
        openPuzzleId = open
        val runner = newRunner()
        runner.runAll()

        row(open).suid.shouldBeNull()
        row(open).solution.shouldBeNull()
        row(open).rating_version shouldBe 0L
        row(other).solution.shouldNotBeNull()

        openPuzzleId = null
        runner.runAll()
        row(open).suid.shouldNotBeNull().shouldNotBeEmpty()
        row(open).solution shouldBe uniqueSolution
        row(open).rating_level shouldBeGreaterThan 0L
    }

    @Test
    fun `puzzle stored with an empty solution opens`() {
        for ((clues, isSolvable) in listOf(impossiblePuzzle to false, ambiguousPuzzle to true, uniquePuzzle to true)) withClue(clues) {
            val id = insert(clues)
            driver.execute(null, "UPDATE puzzles SET solution = '' WHERE _id = $id", 0)

            val game = open(id)
            game.solution.shouldBeNull()
            (game.board.solutionCount > 0) shouldBe isSolvable
        }
    }

    @Test
    fun `import leaves out an empty solution`() {
        val puzzle = ParsedPuzzle(folderName = "Imported", originalValues = ambiguousPuzzle, solution = "")
        repository.importPuzzles(ListPuzzleImportSource(listOf(puzzle)), importStrategy = ImportStrategy.SYNCHRONIZE)

        val stored = repository.getPuzzlesForFolder(repository.getFolderInfoByName("Imported").shouldNotBeNull().id).single()
        row(stored.id).solution.shouldBeNull()
        open(stored.id).board.solutionCount shouldBe 2
    }
}
