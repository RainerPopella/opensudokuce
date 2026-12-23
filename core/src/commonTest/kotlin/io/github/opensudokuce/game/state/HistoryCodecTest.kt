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
import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.io.cbor.CborArray
import io.github.opensudokuce.game.io.cbor.CborInt
import io.github.opensudokuce.game.io.cbor.CborNull
import io.github.opensudokuce.game.io.cbor.CborValue
import kotlin.random.Random
import kotlin.test.Test

class HistoryCodecTest {
    /** Entering 4 in r1c3, which removes the mark 4 from r1c4 and r2c2. */
    private val entry = HistoryAction.of(
        2,
        listOf(
            CellChange(CellField.PRIMARY_MARKS, 10, 40, 32),
            CellChange(CellField.PRIMARY_MARKS, 2, 11, 0),
            CellChange(CellField.PRIMARY_MARKS, 3, 11, 3),
            CellChange(CellField.VALUE, 2, 0, 4),
        )
    )

    @Test
    fun `stored history has the documented form`() {
        val history = HistoryData(listOf(entry, HistoryCheckpoint, HistoryAction.of(null, listOf(CellChange(CellField.COLOR, 80, 9, 0)))), 2)
        val bytes = HistoryCodec.encode(history)!!

        CborValue.decode(bytes).toString() shouldBe
            "[1, 2, [1, 2, [0, 2, 0, 4], [1, 2, 11, 0, 1, 11, 3, 7, 40, 32]], [2], [1, null, [3, 80, 9, 0]]]"
        HistoryCodec.decode(bytes, 81, 9) shouldBe history
    }

    @Test
    fun `value entry takes about 20 bytes`() {
        HistoryCodec.encode(HistoryData(listOf(entry), 1))!!.size shouldBe 24
    }

    @Test
    fun `empty history is not stored`() {
        HistoryCodec.encode(HistoryData(emptyList(), 0)).shouldBeNull()
        HistoryCodec.decode(null, 81, 9) shouldBe HistoryData(emptyList(), 0)
    }

    @Test
    fun `an unsettled action is stored`() {
        val unsettled = HistoryAction.of(2, listOf(CellChange(CellField.VALUE, 2, 0, 4)), isUnsettled = true)
        val history = HistoryData(listOf(entry, unsettled), 2)
        HistoryCodec.decode(HistoryCodec.encode(history), 81, 9) shouldBe history
    }

    @Test
    fun `history of a 16x16 puzzle is stored`() {
        val random = Random(16)
        val records = List(200) { i ->
            if (i % 20 == 19) HistoryCheckpoint else HistoryAction.of(
                random.nextInt(256).takeIf { i % 3 != 0 },
                CellField.entries.flatMap { field ->
                    (0..<256).shuffled(random).take(5).map { cell ->
                        CellChange(field, cell, random.nextInt(field.maxContent(16) + 1), random.nextInt(field.maxContent(16) + 1))
                    }
                }
            )
        }
        val history = HistoryData(records, 150)
        HistoryCodec.decode(HistoryCodec.encode(history), 256, 16) shouldBe history
    }

    @Test
    fun `damaged or newer history is refused`() {
        fun refuse(text: String, bytes: ByteArray) {
            withClue(text) { shouldThrow<IllegalArgumentException> { HistoryCodec.decode(bytes, 81, 9) } }
        }
        fun list(vararg items: Any?): CborValue = CborArray(items.map {
            when (it) {
                null -> CborNull
                is CborValue -> it
                else -> CborInt((it as Int).toLong())
            }
        })

        val good = HistoryCodec.encode(HistoryData(listOf(entry), 1))!!
        for (size in good.indices) refuse("cut to $size bytes", good.copyOf(size))
        refuse("newer version", list(2, 0).encode())
        refuse("position after the end", list(1, 1).encode())
        refuse("unknown record", list(1, 1, list(4)).encode())
        refuse("unsettled action without a cell", list(1, 1, list(3, null, list(0, 0, 0, 1))).encode())
        refuse("unknown field", list(1, 1, list(1, 0, list(4, 0, 0, 1))).encode())
        refuse("cell outside the board", list(1, 1, list(1, 0, list(0, 81, 0, 1))).encode())
        refuse("focus outside the board", list(1, 1, list(1, 81, list(0, 0, 0, 1))).encode())
        refuse("wrong digit", list(1, 1, list(1, 0, list(0, 0, 0, 10))).encode())
        refuse("repeated cell", list(1, 1, list(1, 0, list(0, 0, 0, 1, 0, 1, 2))).encode())
        refuse("incomplete change", list(1, 1, list(1, 0, list(0, 0, 0))).encode())
    }
}
