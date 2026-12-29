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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlin.random.Random
import kotlin.test.Test

class LzStringTest {
    @Test
    fun readsTextCompressedByTheOriginalLibrary() {
        LzString.decompressFromBase64("BIUwNmD2A0AEDukBOYAmBCIA", 100) shouldBe "Hello, world!"
    }

    @Test
    fun writesTheSameTextAsTheOriginalLibrary() {
        LzString.compressToBase64("Hello, world!") shouldBe "BIUwNmD2A0AEDukBOYAmBCIA"
        LzString.compressToBase64("") shouldBe "Q==="
    }

    @Test
    fun readsTextOfAnyLengthAndAlphabet() {
        val random = Random(1)
        val texts = listOf("", "a", "aaaaaaaaaaaaaaaaaaaaaaa", "Żółta łódź 数独 Żółta łódź", "{\"size\":9}".repeat(500)) +
            List(200) { length -> CharArray(length * 7) { if (random.nextInt(9) == 0) random.nextInt(65536).toChar() else 'a' + random.nextInt(5) }.concatToString() }
        for (text in texts) LzString.decompressFromBase64(LzString.compressToBase64(text), 100_000) shouldBe text
    }

    @Test
    fun refusesDamagedAndTooLongText() {
        val data = LzString.compressToBase64("a".repeat(5000))
        shouldThrow<IllegalArgumentException> { LzString.decompressFromBase64(data, 4999) }
        shouldThrow<IllegalArgumentException> { LzString.decompressFromBase64(data.dropLast(8), 5000) }
        shouldThrow<IllegalArgumentException> { LzString.decompressFromBase64("BIUw*mD2", 5000) }
        shouldThrow<IllegalArgumentException> { LzString.decompressFromBase64("", 5000) }
    }

    @Test
    fun randomDataNeverFailsInAnotherWay() {
        val random = Random(2)
        val symbols = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        repeat(3000) {
            val data = CharArray(random.nextInt(60)) { symbols[random.nextInt(64)] }.concatToString()
            try {
                LzString.decompressFromBase64(data, 10_000)
            } catch (_: PuzzleJsonException) {
            }
        }
    }
}
