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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BitPackingTest {
    @Test
    fun `values are packed from the highest bit`() {
        packBits(listOf(5, 3, 0, 9), 4).toHexString() shouldBe "5309"
        packBits(listOf(1, 2, 3), 9).toHexString() shouldBe "00808060"
    }

    @Test
    fun `packed values are read back for every width`() {
        for (bits in 1..16) {
            val values = List(81) { it * 7919 and ((1 shl bits) - 1) }
            unpackBits(packBits(values, bits), values.size, bits) shouldBe values
        }
    }

    @Test
    fun `width fits the largest value`() {
        listOf(0, 1, 4, 9, 15, 16).map(::bitsFor) shouldBe listOf(1, 1, 3, 4, 4, 5)
    }

    @Test
    fun `wrong sizes and values are refused`() {
        shouldThrow<IllegalArgumentException> { packBits(listOf(16), 4) }
        shouldThrow<IllegalArgumentException> { unpackBits(ByteArray(40), 81, 4) }
    }
}
