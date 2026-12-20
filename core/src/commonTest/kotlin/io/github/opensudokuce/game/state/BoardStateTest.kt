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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import kotlin.random.Random
import kotlin.test.Test

class BoardStateTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private fun playedBoard(): SudokuBoard {
        val board = SudokuBoard.fromString(puzzle, false)
        board.fillInPrimaryMarks()
        board.getCell(0, 2).apply {
            value = 4
            primaryMarks = CellMarks.EMPTY
            color = 9
        }
        board.getCell(8, 0).secondaryMarks = CellMarks.fromIntArray(arrayOf(1, 9))
        board.getCell(0, 0).color = 1 // a clue can be colored too
        return board
    }

    private fun roundTrip(state: BoardState, cellCount: Int, digitCount: Int) =
        BoardStateCodec.decode(BoardStateCodec.encode(state, digitCount), cellCount, digitCount)

    @Test
    fun `state put on the clues gives the same board`() {
        val board = playedBoard()
        val state = roundTrip(BoardState.of(board), 81, 9)

        val restored = SudokuBoard.fromString(puzzle, false)
        state.applyTo(restored)

        restored.serialize() shouldBe board.serialize()
    }

    @Test
    fun `clues are not part of the state`() {
        val values = BoardState.of(playedBoard()).fields.getValue(CellField.VALUE)
        values.withIndex().filter { it.value != 0 }.map { it.index to it.value } shouldBe listOf(2 to 4)
    }

    @Test
    fun `untouched puzzle has no stored state`() {
        val state = BoardState.of(SudokuBoard.fromString(puzzle, false))
        BoardStateCodec.encode(state, 9).shouldBeNull()
        BoardStateCodec.decode(null, 81, 9) shouldBe state
    }

    @Test
    fun `only used fields are stored`() {
        val board = SudokuBoard.fromString(puzzle, false)
        board.getCell(0, 2).value = 4
        val bytes = BoardStateCodec.encode(BoardState.of(board), 9)!!

        // [1, {1: 41 bytes}]: 81 values of 4 bits each
        bytes.size shouldBe 6 + 41
        bytes.take(6).map { it.toInt() and 0xFF } shouldBe listOf(0x82, 0x01, 0xA1, 0x01, 0x58, 41)
        bytes[7].toInt() and 0xFF shouldBe 0x40
        BoardStateCodec.decode(bytes, 81, 9).fields.keys shouldBe setOf(CellField.VALUE)
    }

    @Test
    fun `boards of other sizes are stored too`() {
        val random = Random(16)
        for ((cellCount, digitCount) in listOf(16 to 4, 36 to 6, 81 to 9, 144 to 12, 256 to 16)) {
            val state = BoardState(CellField.entries.associateWith { field ->
                List(cellCount) { random.nextInt(field.maxContent(digitCount) + 1) }
            })
            roundTrip(state, cellCount, digitCount) shouldBe state
        }
    }

    @Test
    fun `state stays small`() {
        val random = Random(1)
        fun size(vararg fields: CellField) = BoardStateCodec.encode(
            BoardState(fields.associateWith { field -> List(81) { random.nextInt(field.maxContent(9) + 1) } }), 9
        )!!.size

        size(CellField.VALUE, CellField.PRIMARY_MARKS) shouldBeLessThan 145
        size(*CellField.entries.toTypedArray()) shouldBeLessThan 285
    }

    @Test
    fun `damaged or newer state is refused`() {
        val bytes = BoardStateCodec.encode(BoardState.of(playedBoard()), 9)!!

        shouldThrow<IllegalArgumentException> { BoardStateCodec.decode(bytes.copyOf(bytes.size - 1), 81, 9) }
        shouldThrow<IllegalArgumentException> { BoardStateCodec.decode(bytes + 0, 81, 9) }
        shouldThrow<IllegalArgumentException> { BoardStateCodec.decode(bytes, 256, 16) }
        shouldThrow<IllegalArgumentException> { BoardStateCodec.decode(ByteArray(0), 81, 9) }
        shouldThrow<IllegalArgumentException> {
            BoardStateCodec.decode(bytes.copyOf().also { it[1] = 2 }, 81, 9)
        }
    }
}
