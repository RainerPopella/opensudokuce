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
import app.cash.sqldelight.db.use
import io.github.opensudokuce.db.Folders
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.Puzzles
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.state.SavedProgress

/** Puzzles of a backup file, read a few at a time. Create it with [open]. */
internal class BackupImportSource private constructor(
    private val file: ImportFile,
    private val openBackup: (path: String) -> SqlDriver,
    override val puzzleCount: Int,
    override val hasFolderNames: Boolean
) : PuzzleImportSource {

    override fun <T> usePuzzles(block: (Sequence<ParsedPuzzle>) -> T): T = openBackup(file.path).use { block(puzzles(OpenSudokuDatabase(it))) }

    private fun puzzles(database: OpenSudokuDatabase): Sequence<ParsedPuzzle> = sequence {
        val folders = database.folderQueries.selectAll().executeAsList().associateBy { it._id }
        var lastId = Long.MIN_VALUE
        while (true) {
            val page = database.puzzleQueries.selectAfterId(lastId, PAGE_SIZE).executeAsList()
            page.forEach { yield(it.toParsedPuzzle(folders[it.folder_id])) }
            if (page.size < PAGE_SIZE) break
            lastId = page.last()._id
        }
    }

    private fun Puzzles.toParsedPuzzle(folder: Folders?): ParsedPuzzle {
        val definitionHash = try {
            definition?.let { PuzzleDefinitionCodec.identityHash(PuzzleDefinitionCodec.decode(it)) }
        } catch (e: IllegalArgumentException) {
            throw UnreadableBackupException(cause = e)
        }
        // Puzzles with classic rules are opened as boards of 81 cells.
        val isClassic = definitionHash == null
        if (isClassic && !(original_values.length == 81 && original_values.all { it in '0'..'9' })) throw UnreadableBackupException()
        return ParsedPuzzle(
            folderName = folder?.name,
            originalValues = original_values,
            created = created,
            state = state.toInt(),
            time = time,
            mistakeCounter = mistake_counter?.toInt(),
            hintUsage = hint_usage?.toInt(),
            lastPlayed = last_played,
            storedProgress = SavedProgress(board_state, history),
            userNote = user_note.orEmpty(),
            ratingLevel = rating_level.toInt(),
            ratingValue = rating_value.toInt(),
            suid = suid,
            solution = solution,
            ratingStrategies = rating_strategies,
            ratingVersion = rating_version.toInt(),
            title = title,
            definition = definition,
            definitionHash = definitionHash,
            isSolverUsed = is_solver_used != 0L,
            isFavorite = is_favorite != 0L,
            folderCreated = folder?.created
        )
    }

    override fun dispose() = file.delete()

    companion object {
        private const val PAGE_SIZE = 100L

        /** Tables that a backup can have. The last two are created by SQLite and by Android. */
        private val TABLES = setOf("folders", "puzzles", BackupFormat.INFO_TABLE, "sqlite_sequence", "android_metadata")

        /** The indexes that the migrations add when a backup of an older version is opened. */
        private val MIGRATION_INDEXES = setOf(
            "CREATE INDEX puzzles_favorite_idx ON puzzles(state) WHERE is_favorite = 1",
            "CREATE INDEX puzzles_in_progress_idx ON puzzles(state) WHERE state = 0",
            "CREATE INDEX puzzles_list_idx ON puzzles(folder_id, state, created, time, last_played, rating_level, rating_value, mistake_counter, hint_usage, definition_hash, title, rating_strategies)"
        )

        /** Checks [file]. Throws [UnreadableBackupException] if it is not a backup that this version of the app can read. */
        fun open(file: ImportFile, openBackup: (path: String) -> SqlDriver): BackupImportSource {
            BackupFormat.checkHeader(file)
            return try {
                openBackup(file.path).use { driver ->
                    checkContent(driver)
                    val database = OpenSudokuDatabase(driver)
                    BackupImportSource(
                        file = file,
                        openBackup = openBackup,
                        puzzleCount = database.puzzleQueries.countAll().executeAsOne().toInt(),
                        hasFolderNames = database.folderQueries.selectAll().executeAsList().isNotEmpty()
                    )
                }
            } catch (e: UnreadableBackupException) {
                throw e
            } catch (e: Exception) {
                throw UnreadableBackupException(cause = e)
            }
        }

        /** Anyone can make such a file, so nothing is read from it before it is known to hold plain tables only. */
        private fun checkContent(driver: SqlDriver) {
            val entries = query(driver, "SELECT type, name, sql FROM sqlite_master", columns = 3)
            val isPlain = entries.all { (type, name, sql) ->
                when (type) {
                    "table" -> name in TABLES && sql.orEmpty().startsWith("CREATE TABLE")
                    "index" -> sql == null /* made by SQLite for a UNIQUE column */ || sql in MIGRATION_INDEXES
                    else -> false
                }
            }
            if (!isPlain) throw UnreadableBackupException()
            val formatVersion = query(driver, "SELECT format_version FROM ${BackupFormat.INFO_TABLE}", columns = 1).single().single()?.toLong()
            if (formatVersion == null) throw UnreadableBackupException()
            if (formatVersion > BackupFormat.FORMAT_VERSION) throw UnreadableBackupException(isNewer = true)
            if (query(driver, "PRAGMA quick_check(1)", columns = 1).single().single() != "ok") throw UnreadableBackupException()
        }

        private fun query(driver: SqlDriver, sql: String, columns: Int): List<List<String?>> = driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                val rows = mutableListOf<List<String?>>()
                while (cursor.next().value) rows.add(List(columns) { cursor.getString(it) })
                QueryResult.Value(rows)
            },
            parameters = 0
        ).value
    }
}
