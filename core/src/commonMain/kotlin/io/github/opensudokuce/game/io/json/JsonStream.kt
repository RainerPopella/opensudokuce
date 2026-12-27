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

package io.github.opensudokuce.game.io.json

import io.github.opensudokuce.game.io.TextChunkReader
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

/**
 * Walks through JSON text too large to be held in memory. Objects and arrays are entered with [forEachProperty] and
 * [forEachItem]; the block must consume each value, with [readText] or [skipValue] or by entering it.
 *
 * Throws [IllegalArgumentException] when the text ends too early or is not JSON.
 */
internal class JsonStream(private val reader: TextChunkReader) {
    private var chunk = ""
    private var pos = 0

    /** The next character that is not white space, which stays unread, or null at the end of the text. */
    fun peek(): Char? {
        while (true) {
            while (pos < chunk.length) {
                val char = chunk[pos]
                if (!char.isWhitespace()) return char
                pos++
            }
            if (!fill()) return null
        }
    }

    inline fun forEachProperty(block: (name: String) -> Unit) {
        expect('{')
        if (skipIf('}')) return
        do {
            if (peek() != '"') fail("Expected a property")
            val name = (Json.parseToJsonElement(readText(MAX_NAME_LENGTH)) as JsonPrimitive).content
            expect(':')
            block(name)
        } while (skipIf(','))
        expect('}')
    }

    inline fun forEachItem(block: () -> Unit) {
        expect('[')
        if (skipIf(']')) return
        do block() while (skipIf(','))
        expect(']')
    }

    /** The text of the next value, which is not checked to be right inside. */
    fun readText(maxLength: Int): String = StringBuilder().also { scanValue(it, maxLength) }.toString()

    fun skipValue() = scanValue(null, Int.MAX_VALUE)

    fun expect(char: Char) {
        if (!skipIf(char)) fail("Expected $char")
    }

    fun skipIf(char: Char): Boolean = (peek() == char).also { if (it) pos++ }

    private fun fill(): Boolean {
        chunk = reader.next() ?: return false
        pos = 0
        return true
    }

    /** Moves behind the next value, adding its text to [target]. */
    private fun scanValue(target: StringBuilder?, maxLength: Int) {
        val first = peek() ?: fail("Unexpected end")
        if (first == ',' || first == ':' || first == ']' || first == '}') fail("Expected a value")
        var depth = 0
        var isInString = false
        var isEscaped = false
        while (true) {
            val start = pos
            var isComplete = false
            while (pos < chunk.length) {
                val char = chunk[pos]
                if (isInString) {
                    pos++
                    when {
                        isEscaped -> isEscaped = false
                        char == '\\' -> isEscaped = true
                        char == '"' -> {
                            isInString = false
                            isComplete = depth == 0
                        }
                    }
                } else when (char) {
                    '"' -> {
                        pos++
                        isInString = true
                    }
                    '{', '[' -> {
                        pos++
                        depth++
                    }
                    // At depth 0 these end a number, true, false or null, and belong to what is around it.
                    '}', ']' -> if (depth == 0) isComplete = true else {
                        pos++
                        isComplete = --depth == 0
                    }
                    ',' -> if (depth == 0) isComplete = true else pos++
                    else -> pos++
                }
                if (isComplete) break
            }
            if (target != null) {
                if (target.length + (pos - start) > maxLength) fail("Too long")
                target.append(chunk, start, pos)
            }
            if (isComplete) return
            if (!fill()) fail("Unexpected end")
        }
    }

    companion object {
        const val MAX_NAME_LENGTH = 10_000
    }
}
