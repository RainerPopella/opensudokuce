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

import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.platform.openFileForReading

/**
 * Backup files (`.opensudokuce`) are SQLite databases with the app's own `folders` and `puzzles` tables and a table
 * [INFO_TABLE]. [APPLICATION_ID] in the file header tells them from other databases, and `user_version` is the version
 * of the app's database schema.
 */
object BackupFormat {
    /** "OSDK". Never change it. */
    const val APPLICATION_ID = 0x4F53444BL

    /** Increase it when older apps could not read new backups correctly, unless the schema version changes anyway. */
    const val FORMAT_VERSION = 1L

    const val INFO_TABLE = "backup_info"

    private const val HEADER_SIZE = 72
    private const val USER_VERSION_OFFSET = 60
    private const val APPLICATION_ID_OFFSET = 68
    private val SIGNATURE = "SQLite format 3\u0000".encodeToByteArray()

    /** True for any SQLite file; text files with puzzles never start like one. */
    fun isBackup(file: ImportFile): Boolean = readHeader(file).let { header ->
        header.size >= SIGNATURE.size && SIGNATURE.indices.all { header[it] == SIGNATURE[it] }
    }

    /** Checks the header before the file is opened as a database. Throws [UnreadableBackupException]. */
    internal fun checkHeader(file: ImportFile) {
        val header = readHeader(file)
        if (header.size < HEADER_SIZE || readInt(header, APPLICATION_ID_OFFSET) != APPLICATION_ID) throw UnreadableBackupException()
        val schemaVersion = readInt(header, USER_VERSION_OFFSET)
        if (schemaVersion > OpenSudokuDatabase.Schema.version) throw UnreadableBackupException(isNewer = true)
        if (schemaVersion < 1) throw UnreadableBackupException()
    }

    private fun readHeader(file: ImportFile): ByteArray = openFileForReading(file.path).use { source ->
        val header = ByteArray(HEADER_SIZE)
        var size = 0
        while (size < HEADER_SIZE) {
            val read = source.read(header, size, HEADER_SIZE - size)
            if (read < 0) break
            size += read
        }
        header.copyOf(size)
    }

    private fun readInt(bytes: ByteArray, offset: Int): Long =
        (0..3).fold(0L) { value, i -> (value shl 8) or (bytes[offset + i].toLong() and 0xFF) }
}

/** @property isNewer made by a newer version of the app; otherwise the file is not a backup or is damaged */
class UnreadableBackupException(val isNewer: Boolean = false, cause: Throwable? = null) :
    Exception(if (isNewer) "The backup is from a newer version of the app" else "Not a readable backup", cause)

/** What a backup file holds. */
sealed interface BackupContent {
    data object AllFolders : BackupContent
    data class Folder(val id: Long) : BackupContent

    /** The puzzles of a virtual folder, with the folders they are in. */
    data class Virtual(val folder: VirtualFolder) : BackupContent
    data class Puzzle(val id: Long) : BackupContent
}
