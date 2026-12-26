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
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.rating.PuzzleRating
import io.github.opensudokuce.game.rating.RatingResultState
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize
import io.github.opensudokuce.game.suid.SuidGenerator3F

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

internal class MissingSuidTask(
    private val database: OpenSudokuDatabase,
    private val openPuzzleId: () -> Long?,
) : MaintenanceTask {
    override fun runStep(): Boolean {
        val excludeId = openPuzzleId() ?: -1L
        val row = database.puzzleQueries.selectNextMissingSuid(excludeId).executeAsOneOrNull() ?: return false
        val (board, _) = SudokuBoard.deserialize(row.original_values, false)
        val suid = SuidGenerator3F().encode(board)
        database.puzzleQueries.updatePuzzleSuidIfNull(suid = suid, id = row._id)
        return true
    }
}

internal class MissingSolutionTask(
    private val database: OpenSudokuDatabase,
    private val openPuzzleId: () -> Long?,
) : MaintenanceTask {
    override fun runStep(): Boolean {
        val excludeId = openPuzzleId() ?: -1L
        val row = database.puzzleQueries.selectNextMissingSolution(excludeId).executeAsOneOrNull() ?: return false
        val (board, _) = SudokuBoard.deserialize(row.original_values, false)
        val solution = if (board.solutionCount == 1) {
            board.cells.flatten().joinToString("") { it.solution.toString() }
        } else {
            ""
        }
        database.puzzleQueries.updatePuzzleSolutionIfNull(solution = solution, id = row._id)
        return true
    }
}

internal class OutdatedRatingTask(
    private val database: OpenSudokuDatabase,
    private val openPuzzleId: () -> Long?,
) : MaintenanceTask {
    override fun runStep(): Boolean {
        val excludeId = openPuzzleId() ?: -1L
        val targetVersion = StrategyIds.RATING_VERSION.toLong()
        val row = database.puzzleQueries.selectNextOutdatedRating(targetVersion, excludeId).executeAsOneOrNull()
            ?: return false
        val (board, _) = SudokuBoard.deserialize(row.original_values, false)
        val game = SudokuGame(board)
        val puzzleRating = PuzzleRating(game, DefaultStringResolver)
        val state = puzzleRating.startRatingOriginal()
        val (level, value, strategies) = when (state) {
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
        database.puzzleQueries.updatePuzzleRatingIfOutdated(
            rating_version = targetVersion,
            rating_level = level,
            rating_value = value,
            rating_strategies = strategies,
            id = row._id,
        )
        return true
    }
}
