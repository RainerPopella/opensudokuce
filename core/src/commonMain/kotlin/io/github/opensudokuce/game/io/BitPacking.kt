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

package io.github.opensudokuce.game.io

/** Number of bits that hold every value from 0 to [maxValue]. */
internal fun bitsFor(maxValue: Int): Int = maxOf(1, 32 - maxValue.countLeadingZeroBits())

/** Packs each value into [bits] bits, highest bit first, one after another. */
internal fun packBits(values: List<Int>, bits: Int): ByteArray {
    val result = ByteArray((values.size * bits + 7) / 8)
    values.forEachIndexed { index, value ->
        require(value >= 0 && value ushr bits == 0) { "Value $value does not fit in $bits bits" }
        for (bit in 0..<bits) {
            if (value ushr (bits - 1 - bit) and 1 == 0) continue
            val position = index * bits + bit
            result[position / 8] = (result[position / 8].toInt() or (0x80 ushr (position % 8))).toByte()
        }
    }
    return result
}

/** Reverses [packBits] for [count] values. */
internal fun unpackBits(data: ByteArray, count: Int, bits: Int): List<Int> {
    require(data.size == (count * bits + 7) / 8) { "Expected $count values of $bits bits, got ${data.size} bytes" }
    return List(count) { index ->
        var value = 0
        for (position in index * bits..<(index + 1) * bits) {
            value = (value shl 1) or (data[position / 8].toInt() ushr (7 - position % 8) and 1)
        }
        value
    }
}
