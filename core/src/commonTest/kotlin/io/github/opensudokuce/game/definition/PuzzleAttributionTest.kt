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

package io.github.opensudokuce.game.definition

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PuzzleAttributionTest {
    @Test
    fun storedDefinitionGivesAuthorsSourceAndLicence() {
        PuzzleAttribution.of(PuzzleDefinitionCodec.encode(PuzzleFixtures.withMetadata.definition)) shouldBe
            PuzzleAttribution("Żółta Łódź, B", "https://example.org, 2026-12-19", "CC-BY-4.0")
    }

    @Test
    fun puzzleWithoutCreditsShowsNothing() {
        PuzzleAttribution.of(PuzzleDefinitionCodec.encode(PuzzleFixtures.classic.definition)).isEmpty shouldBe true
        PuzzleAttribution.of(null as ByteArray?).isEmpty shouldBe true
        PuzzleAttribution.of(byteArrayOf(1, 2, 3)).isEmpty shouldBe true
    }

    @Test
    fun sourceTitleIsPreferredToItsLinkAndBlankPartsAreLeftOut() {
        val metadata = PuzzleMetadata(
            authors = listOf(PuzzleAuthor(" "), PuzzleAuthor("Ann")),
            source = PuzzleSource("book", title = "Puzzles", url = "https://example.org"),
            license = " "
        )
        PuzzleAttribution.of(metadata) shouldBe PuzzleAttribution("Ann", "Puzzles", null)
        PuzzleAttribution.of(PuzzleMetadata(source = PuzzleSource("website"))).isEmpty shouldBe true
    }
}
