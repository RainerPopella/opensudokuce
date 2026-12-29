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

/** Text compressed like the JavaScript library lz-string does it (`compressToBase64`), which f-puzzles uses in its links. */
internal object LzString {
    private const val BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val BITS_PER_CHARACTER = 6

    private const val CODE_8_BITS = 0
    private const val CODE_16_BITS = 1
    private const val CODE_END = 2
    private const val FIRST_ENTRY = 3
    private const val NO_ENTRY = -1

    /** The same text as the original library gives. */
    fun compressToBase64(text: String): String {
        val bits = BitWriter()
        val characterCodes = HashMap<Char, Int>()
        // A longer entry is found by the code of its beginning and its last character.
        val longerEntries = HashMap<Pair<Int, Char>, Int>()
        // Characters that were not written yet, by their codes.
        val newCharacters = HashMap<Int, Char>()
        var nextCode = FIRST_ENTRY
        var codeWidth = 2
        var codesUntilWider = 2

        fun countCode() {
            if (--codesUntilWider == 0) {
                codesUntilWider = 1 shl codeWidth
                codeWidth++
            }
        }

        fun write(entry: Int) {
            val newCharacter = newCharacters.remove(entry)
            if (newCharacter == null) {
                bits.write(entry, codeWidth)
            } else {
                val is8Bits = newCharacter.code < 256
                bits.write(if (is8Bits) CODE_8_BITS else CODE_16_BITS, codeWidth)
                bits.write(newCharacter.code, if (is8Bits) 8 else 16)
                countCode()
            }
            countCode()
        }

        var current = NO_ENTRY
        for (character in text) {
            val characterCode = characterCodes.getOrPut(character) {
                newCharacters[nextCode] = character
                nextCode++
            }
            val longer = if (current == NO_ENTRY) characterCode else longerEntries[current to character]
            if (longer != null) {
                current = longer
            } else {
                write(current)
                longerEntries[current to character] = nextCode++
                current = characterCode
            }
        }
        if (current != NO_ENTRY) write(current)
        bits.write(CODE_END, codeWidth)
        return bits.finish()
    }

    /** Throws [IllegalArgumentException] for damaged data or a text longer than [maxLength], which can be much longer than [data]. */
    fun decompressFromBase64(data: String, maxLength: Int): String {
        val bits = BitReader(data.trimEnd('='))
        // Codes 0 to 2 have a special meaning, so the first entry gets 3.
        val entries = mutableListOf("", "", "")
        var codeWidth = 2
        val result = StringBuilder()

        fun newCharacter(code: Int) = bits.read(if (code == CODE_8_BITS) 8 else 16).toChar().toString()
        fun growCodes() {
            // The compressor adds an entry after writing each code, so it is one entry ahead.
            if (entries.size + 1 > 1 shl codeWidth) codeWidth++
        }

        val first = bits.read(codeWidth)
        if (first == CODE_END) return ""
        if (first != CODE_8_BITS && first != CODE_16_BITS) fail("Damaged link")
        var previous = newCharacter(first)
        entries += previous
        result.append(previous)
        codeWidth = 3

        while (true) {
            var code = bits.read(codeWidth)
            if (code == CODE_END) return result.toString()
            if (code == CODE_8_BITS || code == CODE_16_BITS) {
                entries += newCharacter(code)
                code = entries.lastIndex
                growCodes()
            }
            val entry = when {
                code < entries.size -> entries[code]
                code == entries.size -> previous + previous[0]
                else -> fail("Damaged link")
            }
            if (result.length + entry.length > maxLength) fail("Text too long")
            result.append(entry)
            entries += previous + entry[0]
            growCodes()
            previous = entry
        }
    }

    /** The opposite of [BitReader]. */
    private class BitWriter {
        private val data = StringBuilder()
        private var bits = 0
        private var bitCount = 0

        fun write(value: Int, count: Int) {
            for (i in 0..<count) {
                bits = bits shl 1 or (value shr i and 1)
                if (++bitCount == BITS_PER_CHARACTER) writeCharacter()
            }
        }

        /** Always adds one more character, even without bits left, as the original library does. */
        fun finish(): String {
            bits = bits shl BITS_PER_CHARACTER - bitCount
            writeCharacter()
            while (data.length % 4 != 0) data.append('=')
            return data.toString()
        }

        private fun writeCharacter() {
            data.append(BASE64[bits])
            bits = 0
            bitCount = 0
        }
    }

    /** Numbers with their lowest bit first, in characters with their highest bit first. */
    private class BitReader(private val data: String) {
        private var position = 0

        fun read(count: Int): Int {
            var value = 0
            for (i in 0..<count) {
                val character = data.getOrNull(position / BITS_PER_CHARACTER) ?: fail("Incomplete link")
                val bits = BASE64.indexOf(character)
                if (bits < 0) fail("Damaged link")
                val bit = bits shr (BITS_PER_CHARACTER - 1 - position % BITS_PER_CHARACTER) and 1
                value = value or (bit shl i)
                position++
            }
            return value
        }
    }
}
