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

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

class AndroidDatabaseDriverFactory(
    private val context: Context,
    private val databaseName: String = "opensudoku"
) : DatabaseDriverFactory {
    override fun createDriver(onMigrate: () -> Unit): SqlDriver =
        AndroidSqliteDriver(OpenSudokuDatabase.Schema.withMigrationCallback(onMigrate), context, databaseName)

    override fun openBackup(path: String): SqlDriver = AndroidSqliteDriver(OpenSudokuDatabase.Schema, context, path)
}
