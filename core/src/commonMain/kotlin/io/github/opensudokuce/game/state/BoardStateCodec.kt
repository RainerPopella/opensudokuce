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

package io.github.opensudokuce.game.state

import io.github.opensudokuce.game.io.bitsFor
import io.github.opensudokuce.game.io.cbor.CborException
import io.github.opensudokuce.game.io.cbor.CborReader
import io.github.opensudokuce.game.io.cbor.CborWriter
import io.github.opensudokuce.game.io.packBits
import io.github.opensudokuce.game.io.unpackBits

/**
 * Stored form of a [BoardState]: CBOR `[FORMAT_VERSION, {key: bytes}]` with one key per used field.
 * The bytes hold the field of every cell, packed into as few bits as the puzzle's digits need.
 */
object BoardStateCodec {
    const val FORMAT_VERSION = 1

    /** Returns null for a puzzle in which nothing was entered. */
    fun encode(state: BoardState, digitCount: Int): ByteArray? {
        if (state.isEmpty) return null
        val writer = CborWriter(256)
        writer.writeArrayHeader(2)
        writer.writeInt(FORMAT_VERSION)
        writer.writeMapHeader(state.fields.size)
        for (field in CellField.entries) {
            val contents = state.fields[field] ?: continue
            writer.writeInt(key(field))
            writer.writeBytes(packBits(contents, bitsFor(field.maxContent(digitCount))))
        }
        return writer.toByteArray()
    }

    /** Throws [IllegalArgumentException] if [bytes] are damaged or were written by a newer version of the app. */
    fun decode(bytes: ByteArray?, cellCount: Int, digitCount: Int): BoardState {
        if (bytes == null) return BoardState(emptyMap())
        val reader = CborReader(bytes)
        if (reader.readArrayHeader() != 2) throw CborException("Wrong board state")
        if (reader.readInt() > FORMAT_VERSION) throw CborException("Board state from a newer version of the app")
        val fields = LinkedHashMap<CellField, List<Int>>()
        repeat(reader.readMapHeader()) {
            val key = reader.readInt()
            val field = CellField.entries.find { key(it) == key } ?: throw CborException("Unknown field $key")
            val maxContent = field.maxContent(digitCount)
            val contents = unpackBits(reader.readBytes(), cellCount, bitsFor(maxContent))
            if (contents.any { it > maxContent }) throw CborException("Wrong content of ${field.name}")
            fields[field] = contents
        }
        reader.requireEnd()
        return BoardState(fields.filterValues { contents -> contents.any { it != 0 } })
    }

    private fun key(field: CellField) = field.id + 1
}
