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
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.rating.PuzzleRating
import io.github.opensudokuce.game.rating.RatingResultState
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize
import io.github.opensudokuce.game.suid.SuidGenerator3F
import kotlinx.coroutines.CancellationException

/**
 * Creates the ordered list of idle maintenance tasks for classic 9x9 puzzles:
 * 1. Missing SUIDs
 * 2. Missing solutions
 * 3. Outdated or missing difficulty ratings
 */
fun createPuzzleMaintenanceTasks(
    database: OpenSudokuDatabase,
    openPuzzleId: () -> Long? = { null },
): List<MaintenanceTask> = listOf(
    MissingSuidTask(database, openPuzzleId),
    MissingSolutionTask(database, openPuzzleId),
    OutdatedRatingTask(database, openPuzzleId),
)

/**
 * A task that goes through the stored puzzles one by one in the order of their IDs.
 * A puzzle whose step fails is passed over, so it never holds up the others, and gets another try in the next pass.
 */
internal abstract class PuzzleMaintenanceTask(private val openPuzzleId: () -> Long?) : MaintenanceTask {
    private var lastId = Long.MIN_VALUE

    override fun startPass() {
        lastId = Long.MIN_VALUE
    }

    override fun runStep(): Boolean {
        val puzzle = selectNext(afterId = lastId, excludeId = openPuzzleId() ?: -1L) ?: return false
        lastId = puzzle.id
        try {
            update(puzzle)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Unreadable digits or a locked database.
        }
        return true
    }

    /** The first puzzle after [afterId] that needs this task. */
    protected abstract fun selectNext(afterId: Long, excludeId: Long): StoredPuzzle?

    protected abstract fun update(puzzle: StoredPuzzle)
}

internal class StoredPuzzle(val id: Long, private val originalValues: String) {
    fun readBoard(): SudokuBoard = SudokuBoard.deserialize(originalValues, false).first
}

internal class MissingSuidTask(
    private val database: OpenSudokuDatabase,
    openPuzzleId: () -> Long?,
) : PuzzleMaintenanceTask(openPuzzleId) {
    override fun selectNext(afterId: Long, excludeId: Long) =
        database.puzzleQueries.selectNextMissingSuid(afterId = afterId, excludeId = excludeId, mapper = ::StoredPuzzle).executeAsOneOrNull()

    override fun update(puzzle: StoredPuzzle) {
        val board = puzzle.readBoard()
        when (board.solutionCount) {
            1 -> database.puzzleQueries.updatePuzzleSuidIfNull(suid = SuidGenerator3F().encode(board), id = puzzle.id)
            else -> database.storeNoUniqueSolution(puzzle.id, board)
        }
    }
}

internal class MissingSolutionTask(
    private val database: OpenSudokuDatabase,
    openPuzzleId: () -> Long?,
) : PuzzleMaintenanceTask(openPuzzleId) {
    override fun selectNext(afterId: Long, excludeId: Long) =
        database.puzzleQueries.selectNextMissingSolution(afterId = afterId, excludeId = excludeId, mapper = ::StoredPuzzle).executeAsOneOrNull()

    override fun update(puzzle: StoredPuzzle) {
        val board = puzzle.readBoard()
        when (board.solutionCount) {
            1 -> database.puzzleQueries.updatePuzzleSolutionIfNull(solution = board.serializeSolution(), id = puzzle.id)
            else -> database.storeNoUniqueSolution(puzzle.id, board)
        }
    }
}

/**
 * Marks a puzzle that has no solution or several with an empty SUID, so that it is not solved again in every pass.
 * With several solutions the column `solution` stays NULL.
 */
private fun OpenSudokuDatabase.storeNoUniqueSolution(id: Long, board: SudokuBoard) = transaction {
    if (board.solutionCount == 0) puzzleQueries.updatePuzzleSolutionIfNull(solution = "none", id = id)
    puzzleQueries.updatePuzzleSuidIfNull(suid = "", id = id)
}

internal class OutdatedRatingTask(
    private val database: OpenSudokuDatabase,
    openPuzzleId: () -> Long?,
) : PuzzleMaintenanceTask(openPuzzleId) {
    private val targetVersion = StrategyIds.RATING_VERSION.toLong()

    override fun selectNext(afterId: Long, excludeId: Long) = database.puzzleQueries.selectNextOutdatedRating(
        afterId = afterId, excludeId = excludeId, targetVersion = targetVersion, mapper = ::StoredPuzzle
    ).executeAsOneOrNull()

    override fun update(puzzle: StoredPuzzle) = database.storeRating(puzzle)
}

private fun OpenSudokuDatabase.storeRating(puzzle: StoredPuzzle) {
    val puzzleRating = PuzzleRating(SudokuGame(puzzle.readBoard()), DefaultStringResolver)
    val (level, value, strategies) = when (puzzleRating.startRatingOriginal()) {
        RatingResultState.RATING_FINISHED -> Triple(
            puzzleRating.getRatingLevel().toLong(),
            puzzleRating.getRatingValue().toLong(),
            ratingStrategiesSerialize(puzzleRating.getStrategyUsedMap()),
        )
        RatingResultState.RATING_INCOMPLETE -> Triple(
            StrategyLevelIds.MASTER.getStrategyLevelId().toLong(),
            999L,
            ratingStrategiesSerialize(puzzleRating.getStrategyUsedMap()),
        )
        else -> Triple(0L, 0L, null)
    }
    puzzleQueries.updatePuzzleRatingIfOutdated(
        rating_version = StrategyIds.RATING_VERSION.toLong(),
        rating_level = level,
        rating_value = value,
        rating_strategies = strategies,
        id = puzzle.id,
    )
}

/** See [SudokuRepository.rateFolder][io.github.opensudokuce.repository.SudokuRepository.rateFolder]. A puzzle that cannot be read is passed over. */
internal fun rateOutdatedPuzzles(database: OpenSudokuDatabase, folderId: Long, onProgress: (done: Int) -> Unit, isCancelled: () -> Boolean) {
    val targetVersion = StrategyIds.RATING_VERSION.toLong()
    var afterId = Long.MIN_VALUE
    var done = 0
    while (!isCancelled()) {
        val query = when (VirtualFolder.of(folderId)) {
            null -> database.puzzleQueries.selectNextOutdatedRatingInFolder(folderId, afterId, targetVersion, ::StoredPuzzle)
            VirtualFolder.ALL_PUZZLES -> database.puzzleQueries.selectNextOutdatedRating(afterId, -1L, targetVersion, ::StoredPuzzle)
            else -> database.puzzleQueries.selectNextOutdatedRatingInVirtualFolder(folderId, afterId, targetVersion, ::StoredPuzzle)
        }
        val puzzle = query.executeAsOneOrNull() ?: return
        afterId = puzzle.id
        try {
            database.storeRating(puzzle)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Unreadable digits or a locked database.
        }
        onProgress(++done)
    }
}
