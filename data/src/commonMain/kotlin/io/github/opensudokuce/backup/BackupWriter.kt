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

package io.github.opensudokuce.backup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.platform.deleteFileQuietly

/** Writes backup files. SQLite copies the rows from one file to the other, so even huge folders need little memory. */
internal class BackupWriter(private val driver: SqlDriver) {

    /** Replaces the file at [path]. Leaves no file behind if it fails. */
    fun write(path: String, content: BackupContent, appVersion: String) {
        deleteFileQuietly(path)
        execute("ATTACH DATABASE ? AS backup", path)
        try {
            try {
                // The same statements that created the app's tables, so the copied rows fit. Indexes are left out to save space.
                for (table in listOf("folders", "puzzles")) {
                    execute(tableSql(table).replaceFirst(Regex("CREATE TABLE \"?$table\"?"), "CREATE TABLE backup.$table"))
                }
                val (puzzles, folders) = when (content) {
                    is BackupContent.AllFolders -> "folder_id IN (SELECT _id FROM main.folders)" to "1"
                    is BackupContent.Folder -> "folder_id = ${content.id}" to "_id = ${content.id}"
                    is BackupContent.Virtual -> {
                        val isMember = when (content.folder) {
                            VirtualFolder.IN_PROGRESS -> "state = ${SudokuGame.GAME_STATE_PLAYING}"
                            VirtualFolder.FAVORITES -> "is_favorite = 1"
                            VirtualFolder.ALL_PUZZLES -> "folder_id IN (SELECT _id FROM main.folders)"
                        }
                        isMember to "_id IN (SELECT folder_id FROM main.puzzles WHERE $isMember)"
                    }
                    is BackupContent.Puzzle ->
                        "_id = ${content.id}" to "_id = (SELECT folder_id FROM main.puzzles WHERE _id = ${content.id})"
                }
                execute("INSERT INTO backup.folders SELECT * FROM main.folders WHERE $folders")
                execute("INSERT INTO backup.puzzles SELECT * FROM main.puzzles WHERE $puzzles ORDER BY _id")

                execute(
                    "CREATE TABLE backup.${BackupFormat.INFO_TABLE} (" +
                        "format_version INTEGER NOT NULL, app_version TEXT NOT NULL, created INTEGER NOT NULL, puzzle_count INTEGER NOT NULL)"
                )
                execute(
                    "INSERT INTO backup.${BackupFormat.INFO_TABLE} " +
                        "SELECT ${BackupFormat.FORMAT_VERSION}, ?, ${currentTimeMillis()}, COUNT(*) FROM backup.puzzles",
                    appVersion
                )
                execute("PRAGMA backup.user_version = ${OpenSudokuDatabase.Schema.version}")
                execute("PRAGMA backup.application_id = ${BackupFormat.APPLICATION_ID}")
            } finally {
                execute("DETACH DATABASE backup")
            }
        } catch (e: Throwable) {
            deleteFileQuietly(path)
            throw e
        }
    }

    private fun tableSql(table: String): String = driver.executeQuery(
        identifier = null,
        sql = "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = ?",
        mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
        parameters = 1
    ) { bindString(0, table) }.value ?: error("No table $table")

    private fun execute(sql: String, text: String? = null) {
        driver.execute(identifier = null, sql = sql, parameters = if (text == null) 0 else 1) {
            if (text != null) bindString(0, text)
        }.value
    }
}
