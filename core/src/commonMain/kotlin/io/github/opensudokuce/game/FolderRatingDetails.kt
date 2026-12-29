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

import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds

/** The difficulty ratings of the puzzles in a folder. */
data class FolderRatingDetails(
    val totalPuzzles: Int,
    val ratedPuzzles: Int,
    /** Puzzles without a rating, or with one of an older version, that can be rated. */
    val pendingPuzzles: Int,
    val maxRatingValue: Int,
    val avgRatingValue: Int,
    /** The number of rated puzzles that need each strategy. */
    val strategyCounts: Map<StrategyIds, Int>,
    /** The number of rated puzzles of each difficulty level. */
    val levelCounts: Map<StrategyLevelIds, Int> = emptyMap()
)
