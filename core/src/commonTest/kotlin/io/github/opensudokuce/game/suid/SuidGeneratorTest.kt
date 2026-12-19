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

package io.github.opensudokuce.game.suid

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.SudokuBoard
import kotlin.test.Test

class SuidGeneratorTest {

    @Test
    fun `should roundtrip encode and decode unique solution puzzle`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        val suid = SuidGenerator3F().encode(board)
        suid.isNotEmpty().shouldBeTrue()

        // Decoded string should match original puzzle values
        val decoded = SuidGenerator3F().decode(suid)
        decoded shouldBe board.originalValues
    }

    @Test
    fun `should return empty string for board with multiple solutions`() {
        val emptyBoard = SudokuBoard.createEmpty(false)
        val generator = SuidGenerator3F()
        val suid = generator.encode(emptyBoard)

        suid shouldBe ""
    }

    @Test
    fun `should convert BigInteger to base62 and back`() {
        val value = BigInteger("123456789012345678901234567890")
        val base62Str = value.base62
        base62Str.isNotEmpty().shouldBeTrue()

        val roundtrip = base62Str.base62ToBigInteger()
        roundtrip shouldBe value
    }
}
