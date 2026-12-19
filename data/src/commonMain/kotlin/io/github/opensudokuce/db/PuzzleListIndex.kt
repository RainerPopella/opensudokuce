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

package io.github.opensudokuce.db

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

/** The same definition as in Puzzle.sq. */
private const val CREATE_LIST_INDEX = "CREATE INDEX puzzles_list_idx ON puzzles(" +
    "folder_id, state, created, time, last_played, rating_level, rating_value, mistake_counter, hint_usage)"

/**
 * Adds the puzzle list index to a database created by an earlier version of the app. Reads the whole table.
 * [onAdding] is called first, only if the index is missing.
 */
fun addPuzzleListIndexIfMissing(driver: SqlDriver, onAdding: () -> Unit = {}) {
    val exists = driver.executeQuery(
        null,
        "SELECT 1 FROM sqlite_master WHERE type = 'index' AND name = 'puzzles_list_idx'",
        { cursor -> QueryResult.Value(cursor.next().value) },
        0
    ).value
    if (exists) return
    onAdding()
    try {
        driver.execute(null, CREATE_LIST_INDEX, 0)
    } catch (_: Exception) {
        // For example a full disk. Lists are only slower without the index, and the next start tries again.
    }
}
