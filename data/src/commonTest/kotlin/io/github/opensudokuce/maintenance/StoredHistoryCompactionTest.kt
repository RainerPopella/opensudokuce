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

import app.cash.sqldelight.db.SqlDriver
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.repository.SudokuRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class StoredHistoryCompactionTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightSudokuRepository
    private var checkedUntilId = 0L

    @BeforeTest
    fun setUp() {
        driver = createTestDriver()
        repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
        checkedUntilId = 0L
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    private class StoredPuzzle(val id: Long, val boardBefore: String, val legacyStack: String)

    /**
     * Stores a puzzle with pencil marks and one value entry, its history saved the way it was before issue #260
     * (marks of all 81 cells).
     */
    private fun insertLegacyPuzzle(): StoredPuzzle {
        val board = SudokuBoard.fromString(puzzle, false)
        board.fillInPrimaryMarks()
        board.getCell(0, 5).secondaryMarks = CellMarks.fromIntArray(arrayOf(4))
        val boardBefore = board.serialize()
        val legacyStack = StringBuilder().apply {
            append("2|c0|c6|81|")
            board.cells.forEach { row -> row.forEach { append("${it.rowIndex}|${it.columnIndex}|"); it.primaryMarks.serialize(this) } }
            append("81|")
            board.cells.forEach { row -> row.forEach { append("${it.rowIndex}|${it.columnIndex}|"); it.secondaryMarks.serialize(this) } }
            append("0|2|4|0|")
        }.toString()
        val cell = board.getCell(0, 2)
        board.removeMarksForChangedCell(cell, 4)
        cell.primaryMarks = CellMarks.EMPTY
        cell.secondaryMarks = CellMarks.EMPTY
        cell.value = 4

        val game = SudokuGame(board)
        game.state = SudokuGame.GAME_STATE_PLAYING
        val id = repository.insertPuzzle(game)
        val storedStack = repository.getPuzzle(id)!!.storedCommandStack!!
        repository.updateCommandStackIfUnchanged(id, storedStack, legacyStack).shouldBeTrue()
        return StoredPuzzle(id, boardBefore, legacyStack)
    }

    private fun storedStack(id: Long): String = repository.getPuzzle(id)!!.storedCommandStack!!

    private fun task(
        repo: SudokuRepository = repository,
        openPuzzleIds: Set<Long> = emptySet(),
        windowSize: Long = 500,
    ) = StoredHistoryCompaction(
        repository = repo,
        loadCheckedUntilId = { checkedUntilId },
        saveCheckedUntilId = { checkedUntilId = it },
        openPuzzleIds = { openPuzzleIds },
        windowSize = windowSize
    )

    private fun runToEnd(task: StoredHistoryCompaction) {
        var steps = 0
        while (task.runStep()) {
            steps++
            (steps < 1000).shouldBeTrue()
        }
    }

    @Test
    fun `old history is stored compact and still undoes to the same board`() {
        val stored = insertLegacyPuzzle()

        runToEnd(task())

        storedStack(stored.id).length shouldBeLessThan stored.legacyStack.length / 5
        val game = repository.getPuzzle(stored.id)!!
        game.undo()
        game.board.serialize() shouldBe stored.boardBefore
        checkedUntilId shouldBe stored.id
    }

    @Test
    fun `row saved after it was read is not overwritten`() {
        val stored = insertLegacyPuzzle()
        val savedByUser = "2|c0|c5|"
        val racingRepository = object : SudokuRepository by repository {
            override fun getPuzzle(puzzleId: Long, isEditMode: Boolean): SudokuGame? {
                val game = repository.getPuzzle(puzzleId, isEditMode)
                repository.updateCommandStackIfUnchanged(puzzleId, stored.legacyStack, savedByUser)
                return game
            }
        }

        runToEnd(task(repo = racingRepository))

        storedStack(stored.id) shouldBe savedByUser
    }

    @Test
    fun `puzzle open on screen is skipped`() {
        val stored = insertLegacyPuzzle()

        runToEnd(task(openPuzzleIds = setOf(stored.id)))

        storedStack(stored.id) shouldBe stored.legacyStack
    }

    @Test
    fun `puzzle with older board data is skipped`() {
        val stored = insertLegacyPuzzle()
        val board = repository.getPuzzle(stored.id)!!.board
        driver.execute(null, "UPDATE puzzles SET cells_data = ? WHERE _id = ?", 2) {
            bindString(0, board.serialize(SudokuBoard.DATA_VERSION_4))
            bindLong(1, stored.id)
        }

        runToEnd(task())

        storedStack(stored.id) shouldBe stored.legacyStack
    }

    @Test
    fun `scan resumes after the saved ID and picks up new puzzles`() {
        val first = insertLegacyPuzzle()
        val second = insertLegacyPuzzle()
        checkedUntilId = first.id

        runToEnd(task(windowSize = 1))

        storedStack(first.id) shouldBe first.legacyStack
        (storedStack(second.id).length < second.legacyStack.length).shouldBeTrue()
        checkedUntilId shouldBe second.id

        val third = insertLegacyPuzzle()
        runToEnd(task(windowSize = 1))
        (storedStack(third.id).length < third.legacyStack.length).shouldBeTrue()
    }

    @Test
    fun `restart checks all puzzles again`() {
        val stored = insertLegacyPuzzle()
        val task = task()
        runToEnd(task)
        val savedByImport = stored.legacyStack
        repository.updateCommandStackIfUnchanged(stored.id, storedStack(stored.id), savedByImport).shouldBeTrue()

        task.runStep().shouldBeFalse()
        task.restart()
        runToEnd(task)

        (storedStack(stored.id).length < savedByImport.length).shouldBeTrue()
    }

    @Test
    fun `runner waits until the user is idle and no long operation runs`() {
        val time = TestTimeSource()
        val activity = UserActivityTracker(time)
        var isBusy = false
        val runner = IdleMaintenanceRunner(emptyList(), activity, isBusy = { isBusy }, idleThreshold = 3.seconds)

        runner.timeUntilIdle() shouldBe 3.seconds
        time += 2.seconds
        runner.timeUntilIdle() shouldBe 1.seconds
        time += 1.seconds
        (runner.timeUntilIdle() <= Duration.ZERO).shouldBeTrue()

        activity.onUserInput()
        runner.timeUntilIdle() shouldBe 3.seconds

        time += 5.seconds
        isBusy = true
        (runner.timeUntilIdle() > Duration.ZERO).shouldBeTrue()
    }

    @Test
    fun `failing step does not stop the runner`() {
        var calls = 0
        val failing = object : MaintenanceTask {
            override fun runStep(): Boolean {
                calls++
                error("database is locked")
            }
        }
        val runner = IdleMaintenanceRunner(listOf(failing), UserActivityTracker())

        runner.runOneStep().shouldBeTrue()
        runner.runOneStep().shouldBeTrue()
        calls shouldBe 2
    }
}
