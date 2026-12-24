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
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

actual fun createTestDriver(): SqlDriver {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    OpenSudokuDatabase.Schema.create(driver)
    return driver
}

actual fun openTestBackup(path: String): SqlDriver = JdbcSqliteDriver("jdbc:sqlite:$path", Properties(), OpenSudokuDatabase.Schema)

actual fun temporaryFilePath(name: String): String = File(System.getProperty("java.io.tmpdir"), "${ProcessHandle.current().pid()}-$name").path

actual fun writeTestFile(path: String, bytes: ByteArray) = File(path).writeBytes(bytes)
