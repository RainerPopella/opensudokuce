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

package io.github.opensudokuce.game.io

import io.github.opensudokuce.platform.ByteSource
import io.github.opensudokuce.platform.deleteFileQuietly
import io.github.opensudokuce.platform.openFileForReading

/** Text input delivered in chunks, so large files never have to be held in memory as a whole. */
interface TextChunkReader : AutoCloseable {
    /** Returns the next chunk of text, or null at the end. */
    fun next(): String?
}

/** A [TextChunkReader] over text that is already in memory. */
class StringChunkReader(private var text: String?) : TextChunkReader {
    override fun next(): String? = text.also { text = null }
    override fun close() {
        text = null
    }
}

/** Decodes UTF-8 bytes from [source] chunk by chunk, keeping multi-byte characters split across chunks intact. */
class Utf8TextChunkReader(private val source: ByteSource, bufferSize: Int = 64 * 1024) : TextChunkReader {
    private val buffer = ByteArray(bufferSize)
    private var pending = 0
    private var isFirstChunk = true
    private var isEnd = false

    override fun next(): String? {
        while (!isEnd) {
            val read = source.read(buffer, pending, buffer.size - pending)
            val length = if (read < 0) {
                isEnd = true
                pending
            } else {
                pending + read
            }
            if (length == 0) continue
            val complete = if (isEnd) length else completeUtf8Length(length)
            var text = buffer.decodeToString(0, complete)
            buffer.copyInto(buffer, 0, complete, length)
            pending = length - complete
            if (isFirstChunk) {
                isFirstChunk = false
                if (text.startsWith('﻿')) text = text.substring(1)
            }
            if (text.isNotEmpty()) return text
        }
        return null
    }

    /** Length of the prefix of the first [length] buffered bytes that ends on a whole UTF-8 character. */
    private fun completeUtf8Length(length: Int): Int {
        var i = length - 1
        var continuationBytes = 0
        while (i >= 0 && continuationBytes < 3 && (buffer[i].toInt() and 0xC0) == 0x80) {
            i--
            continuationBytes++
        }
        if (i < 0) return length
        val lead = buffer[i].toInt() and 0xFF
        val sequenceLength = when {
            lead >= 0xF0 -> 4
            lead >= 0xE0 -> 3
            lead >= 0xC0 -> 2
            else -> 1
        }
        return if (length - i >= sequenceLength) length else i
    }

    override fun close() = source.close()
}

/** A puzzle file copied to local app storage, read in streaming passes. */
class ImportFile(val path: String, val fileName: String?, val sizeBytes: Long) {
    fun openText(): TextChunkReader = Utf8TextChunkReader(openFileForReading(path))
    fun delete() = deleteFileQuietly(path)
}

/** Puzzles to import, with what the import dialogs need to know before importing them. */
interface PuzzleImportSource {
    val puzzleCount: Int

    /** True when the puzzles name their own folders (only `.opensudoku` XML with `<folder>` elements does). */
    val hasFolderNames: Boolean

    /** Provides the puzzles for one pass; resources are released when [block] returns. */
    fun <T> usePuzzles(block: (Sequence<ParsedPuzzle>) -> T): T

    /** Releases any temporary storage once the puzzles are no longer needed. */
    fun dispose() {}
}

/** Puzzles that are already parsed in memory, e.g. from the clipboard. */
class ListPuzzleImportSource(val puzzles: List<ParsedPuzzle>) : PuzzleImportSource {
    override val puzzleCount: Int get() = puzzles.size
    override val hasFolderNames: Boolean = SudokuImportExport.hasExplicitFolderNames(puzzles)
    override fun <T> usePuzzles(block: (Sequence<ParsedPuzzle>) -> T): T = block(puzzles.asSequence())
}

/** Puzzles read from [file] on demand; only one puzzle is held in memory at a time. */
class FilePuzzleImportSource private constructor(
    val file: ImportFile,
    override val puzzleCount: Int,
    override val hasFolderNames: Boolean
) : PuzzleImportSource {

    override fun <T> usePuzzles(block: (Sequence<ParsedPuzzle>) -> T): T =
        file.openText().use { reader -> block(SudokuImportExport.parseSequence(reader)) }

    override fun dispose() = file.delete()

    companion object {
        /** Reads [file] once to count its puzzles and check whether it defines folders. */
        fun scan(file: ImportFile): FilePuzzleImportSource {
            var count = 0
            var hasFolderNames = false
            file.openText().use { reader ->
                for (puzzle in SudokuImportExport.parseSequence(reader)) {
                    count++
                    if (!hasFolderNames && !puzzle.folderName.isNullOrBlank()) hasFolderNames = true
                }
            }
            return FilePuzzleImportSource(file, count, hasFolderNames)
        }
    }
}
