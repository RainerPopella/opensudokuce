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
import co.touchlab.sqliter.JournalMode

class IosDatabaseDriverFactory(
    private val databaseName: String = "opensudoku.db"
) : DatabaseDriverFactory {
    override fun createDriver(onMigrate: () -> Unit): SqlDriver =
        NativeSqliteDriver(OpenSudokuDatabase.Schema.withMigrationCallback(onMigrate), databaseName)

    override fun openBackup(path: String): SqlDriver = openBackupDriver(path)
}

/** The folder goes into the configuration, because a database name must not contain one. */
internal fun openBackupDriver(path: String): SqlDriver = NativeSqliteDriver(
    schema = OpenSudokuDatabase.Schema,
    name = path.substringAfterLast('/'),
    onConfiguration = { configuration ->
        configuration.copy(
            journalMode = JournalMode.DELETE, // no files next to the backup
            extendedConfig = configuration.extendedConfig.copy(basePath = path.substringBeforeLast('/'))
        )
    }
)
