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

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class IosDatabaseDriverFactory(
    private val databaseName: String = "opensudoku.db"
) : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver {
        val driver = NativeSqliteDriver(
            schema = OpenSudokuDatabase.Schema,
            name = databaseName
        )
        try {
            driver.execute(null, "ALTER TABLE puzzles ADD COLUMN is_solver_used INTEGER NOT NULL DEFAULT 0;", 0)
        } catch (_: Exception) {
            // Column already exists
        }
        return driver
    }
}
