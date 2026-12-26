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

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

interface DatabaseDriverFactory {
    /**
     * Opens the app's own database and creates it if it does not exist.
     *
     * @param onMigrate called when an existing database is being migrated to a newer schema version
     */
    fun createDriver(onMigrate: () -> Unit = {}): SqlDriver

    /** Opens the backup file at [path], whose header was already checked. */
    fun openBackup(path: String): SqlDriver
}

internal fun SqlSchema<QueryResult.Value<Unit>>.withMigrationCallback(
    onMigrate: () -> Unit
): SqlSchema<QueryResult.Value<Unit>> = object : SqlSchema<QueryResult.Value<Unit>> by this {
    override fun migrate(
        driver: SqlDriver,
        oldVersion: Long,
        newVersion: Long,
        vararg callbacks: AfterVersion
    ): QueryResult.Value<Unit> {
        onMigrate()
        return this@withMigrationCallback.migrate(driver, oldVersion, newVersion, *callbacks)
    }
}
