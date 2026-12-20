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

/** Compresses text like lz-string's `compressToBase64`, for test links of any content. */
internal fun lzCompressToBase64(text: String): String {
    val bits = mutableListOf<Int>()
    fun write(value: Int, count: Int) = repeat(count) { bits += value shr it and 1 }

    val entries = mutableMapOf<String, Int>()
    val newCharacters = mutableSetOf<String>()
    var nextCode = 3
    var width = 2
    var untilWider = 2
    fun countCode() {
        if (--untilWider == 0) {
            untilWider = 1 shl width
            width++
        }
    }

    fun writeEntry(entry: String) {
        if (newCharacters.remove(entry)) {
            val is8Bits = entry[0].code < 256
            write(if (is8Bits) 0 else 1, width)
            write(entry[0].code, if (is8Bits) 8 else 16)
            countCode()
        } else {
            write(entries.getValue(entry), width)
        }
        countCode()
    }

    var current = ""
    for (character in text.map { it.toString() }) {
        if (character !in entries) {
            entries[character] = nextCode++
            newCharacters += character
        }
        if (current + character in entries) {
            current += character
        } else {
            writeEntry(current)
            entries[current + character] = nextCode++
            current = character
        }
    }
    if (current.isNotEmpty()) writeEntry(current)
    write(2, width)

    val symbols = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    val data = bits.chunked(6) { group -> symbols[(group + List(6 - group.size) { 0 }).fold(0) { value, bit -> value * 2 + bit }] }
    return data.joinToString("").let { it.padEnd((it.length + 3) / 4 * 4, '=') }
}
