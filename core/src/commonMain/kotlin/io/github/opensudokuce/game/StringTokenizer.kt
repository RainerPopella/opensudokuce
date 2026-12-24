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

package io.github.opensudokuce.game

/**
 * Pure Kotlin multiplatform replacement for java.util.StringTokenizer.
 */
class StringTokenizer(private val data: String, private val delimiter: String = "|") {
    private var pos = 0

    fun hasMoreTokens(): Boolean = pos < data.length

    /** The next tokens, [count] at most, without moving past them. */
    fun peekTokens(count: Int): List<String> {
        val start = pos
        return buildList {
            while (size < count && hasMoreTokens()) add(nextToken())
        }.also { pos = start }
    }

    fun nextToken(): String {
        if (pos >= data.length) throw NoSuchElementException("No more tokens")
        val nextDelim = data.indexOf(delimiter, pos)
        val token = if (nextDelim == -1) {
            val t = data.substring(pos)
            pos = data.length
            t
        } else {
            val t = data.substring(pos, nextDelim)
            pos = nextDelim + delimiter.length
            t
        }
        return token
    }
}
