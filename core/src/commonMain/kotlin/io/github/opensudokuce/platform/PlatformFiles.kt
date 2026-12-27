/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.platform

/** Sequential byte input from a local file. */
interface ByteSource : AutoCloseable {
    /** Reads up to [length] bytes into [buffer] at [offset]; returns the number of bytes read, or -1 at the end. */
    fun read(buffer: ByteArray, offset: Int, length: Int): Int
}

/** Opens the local file at [path] for reading. Throws if it cannot be opened. */
expect fun openFileForReading(path: String): ByteSource

/**
 * Opens the local file at [path], compressed with gzip, for reading its decompressed content. Throws if it cannot be opened;
 * reading damaged data throws [UnreadableImportFileException][io.github.opensudokuce.game.io.UnreadableImportFileException].
 */
expect fun openGzipFileForReading(path: String): ByteSource

/** Deletes the local file at [path], ignoring failures. */
expect fun deleteFileQuietly(path: String)
