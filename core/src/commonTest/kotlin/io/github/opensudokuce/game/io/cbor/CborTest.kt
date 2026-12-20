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

package io.github.opensudokuce.game.io.cbor

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class CborTest {
    private fun map(vararg entries: Pair<CborValue, CborValue>) = CborMap(mapOf(*entries))
    private fun ints(vararg values: Int) = CborArray(values.map { CborInt(it) })

    /** Examples of RFC 8949, Appendix A, that are already in the form the writer uses. */
    private val written: List<Pair<String, CborValue>> = listOf(
        "00" to CborInt(0),
        "17" to CborInt(23),
        "1818" to CborInt(24),
        "1864" to CborInt(100),
        "1903e8" to CborInt(1000),
        "1a000f4240" to CborInt(1000000),
        "1b000000e8d4a51000" to CborInt(1000000000000),
        "20" to CborInt(-1),
        "3863" to CborInt(-100),
        "3903e7" to CborInt(-1000),
        "fa47c35000" to CborFloat(100000.0),
        "fa7f7fffff" to CborFloat(3.4028234663852886e+38),
        "fb3ff199999999999a" to CborFloat(1.1),
        "fb7e37e43c8800759c" to CborFloat(1.0e+300),
        "fbc010666666666666" to CborFloat(-4.1),
        "f4" to CborBool(false),
        "f5" to CborBool(true),
        "f6" to CborNull,
        "40" to CborBytes(byteArrayOf()),
        "4401020304" to CborBytes(byteArrayOf(1, 2, 3, 4)),
        "60" to CborText(""),
        "6449455446" to CborText("IETF"),
        "62225c" to CborText("\"\\"),
        "62c3bc" to CborText("ü"),
        "63e6b0b4" to CborText("水"),
        "64f0908591" to CborText("\uD800\uDD51"),
        "80" to CborArray(),
        "83010203" to ints(1, 2, 3),
        "8301820203820405" to CborArray(CborInt(1), ints(2, 3), ints(4, 5)),
        "98190102030405060708090a0b0c0d0e0f101112131415161718181819" to CborArray((1..25).map { CborInt(it) }),
        "a0" to map(),
        "a201020304" to map(CborInt(1) to CborInt(2), CborInt(3) to CborInt(4)),
        "a26161016162820203" to map(CborText("a") to CborInt(1), CborText("b") to ints(2, 3))
    )

    /** Further examples that the writer encodes differently. */
    private val onlyRead: List<Pair<String, CborValue>> = listOf(
        "f90001" to CborFloat(5.960464477539063e-8),
        "f90400" to CborFloat(0.00006103515625),
        "f93e00" to CborFloat(1.5),
        "f97bff" to CborFloat(65504.0),
        "f9c400" to CborFloat(-4.0),
        "f97c00" to CborFloat(Double.POSITIVE_INFINITY),
        "f97e00" to CborFloat(Double.NaN),
        "f7" to CborNull,
        "c11a514b67b0" to CborInt(1363896240),
        "5f42010243030405ff" to CborBytes(byteArrayOf(1, 2, 3, 4, 5)),
        "7f657374726561646d696e67ff" to CborText("streaming"),
        "9fff" to CborArray(),
        "9f018202039f0405ffff" to CborArray(CborInt(1), ints(2, 3), ints(4, 5)),
        "bf61610161629f0203ffff" to map(CborText("a") to CborInt(1), CborText("b") to ints(2, 3))
    )

    @Test
    fun `examples of the standard are written and read`() {
        for ((hex, value) in written) withClue(hex) {
            value.encode().toHexString() shouldBe hex
            CborValue.decode(hex.hexToByteArray()) shouldBe value
        }
        for ((hex, value) in onlyRead) withClue(hex) {
            CborValue.decode(hex.hexToByteArray()) shouldBe value
        }
    }

    @Test
    fun `largest and smallest numbers survive`() {
        for (number in listOf(Long.MAX_VALUE, Long.MIN_VALUE, 255L, 256L, 65535L, 65536L, 4294967295L, 4294967296L, -257L)) {
            CborValue.decode(CborInt(number).encode()) shouldBe CborInt(number)
        }
    }

    @Test
    fun `maps with the same entries give the same bytes`() {
        val entries = listOf(CborText("b"), CborInt(100), CborText("aa"), CborInt(-1), CborInt(3)).map { it to CborNull }

        CborMap(entries.toMap()).encode().toHexString() shouldBe CborMap(entries.reversed().toMap()).encode().toHexString()
        CborMap(entries.toMap()).encode().toHexString() shouldBe "a5" + "03f6" + "1864f6" + "20f6" + "6162f6" + "626161f6"
    }

    @Test
    fun `reader passes over items of any type`() {
        for ((hex, _) in written + onlyRead) withClue(hex) {
            val reader = CborReader((hex + "182a").hexToByteArray())
            reader.skip()
            reader.readInt() shouldBe 42
            reader.isAtEnd shouldBe true
        }
    }

    @Test
    fun `damaged data is refused`() {
        val damaged = listOf(
            "", "18", "1901", "44010203", "8301", "9f01", "a101", "ff", "1c", "fc",
            "9b7fffffffffffffff", "5affffffff", "1bffffffffffffffff", "61ff", "0000", "a201000100", "5f6161ff",
            "81".repeat(1000) + "00"
        )
        for (hex in damaged) withClue(hex.take(40)) {
            shouldThrow<CborException> { CborValue.decode(hex.hexToByteArray()) }
        }
    }
}
