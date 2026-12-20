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

import io.github.opensudokuce.game.io.cbor.CborArray
import io.github.opensudokuce.game.io.cbor.CborInt
import io.github.opensudokuce.game.io.cbor.CborMap
import io.github.opensudokuce.game.io.cbor.CborValue
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class PuzzleDefinitionCodecTest {
    private val classic = PuzzleFixtures.classic.definition

    private fun hash(definition: PuzzleDefinition) = PuzzleDefinitionCodec.identityHash(definition)

    @Test
    fun `givens as text tell empty cells from the digit 0`() {
        classic.givensText shouldBe PuzzleFixtures.CLASSIC_GIVENS
        PuzzleDefinition(PuzzleBoard.create(2, 2, digits = "01", regions = listOf(0, 0, 1, 1)), listOf(0, 1, 2, 0)).givensText shouldBe ".01."
    }

    @Test
    fun `every fixture is read back as it was`() {
        for (fixture in PuzzleFixtures.all) withClue(fixture.name) {
            val bytes = PuzzleDefinitionCodec.encode(fixture.definition)
            PuzzleDefinitionCodec.decode(bytes) shouldBe fixture.definition
            PuzzleDefinitionCodec.encode(PuzzleDefinitionCodec.decode(bytes)).toHexString() shouldBe bytes.toHexString()
        }
    }

    /** The stored form must never change by accident: puzzles in databases and backups use it. */
    @Test
    fun `stored form stays the same`() {
        val definition = PuzzleDefinition(
            PuzzleBoard.create(4, 4), List(16) { if (it == 0) 1 else 0 },
            rules = listOf(
                FlagRule(RuleType.ANTI_KNIGHT),
                CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), "5"),
                LinesRule(RuleType.THERMOMETER, listOf(listOf(4, 5))),
                OutsideRule(RuleType.SANDWICH_SUM, -1, 2, "3")
            )
        )
        CborValue.decode(PuzzleDefinitionCodec.encode(definition)).toString() shouldBe
            """[1, {1: [4, 4], 2: h'200000000000', 4: [[3], [50, [0, 1], "5"], [30, [[4, 5]], [], null], [61, -1, 2, "3", null]]}]"""
        hash(definition) shouldBe HASH_OF_EXAMPLE
    }

    @Test
    fun `IDs and names of rules are unique`() {
        RuleType.entries.map { it.id }.toSet().size shouldBe RuleType.entries.size
        RuleType.entries.map { it.jsonName }.toSet().size shouldBe RuleType.entries.size
    }

    @Test
    fun `different puzzles have different hashes`() {
        val definitions = PuzzleFixtures.all.map { it.definition }.filterNot { it.hasClassicRules }
        definitions.map(::hash).toSet().size shouldBe definitions.size
    }

    @Test
    fun `hash ignores metadata shapes and the order of rules`() {
        val rules = PuzzleFixtures.allRulesTogether.definition.rules
        val original = classic.copy(rules = rules)
        val described = PuzzleFixtures.withMetadata.definition

        hash(original.copy(rules = rules.reversed())) shouldBe hash(original)
        hash(original.copy(metadata = described.metadata, cosmetics = described.cosmetics)) shouldBe hash(original)
        hash(original.copy(rules = rules.drop(1))) shouldNotBe hash(original)
        hash(original.copy(givens = List(81) { 0 })) shouldNotBe hash(original)
    }

    @Test
    fun `hash ignores the order of cells only where it has no meaning`() {
        fun hashOf(rule: PuzzleRule) = hash(classic.copy(rules = listOf(rule)))

        hashOf(CellsRule(RuleType.KILLER_CAGE, listOf(1, 0), "8")) shouldBe hashOf(CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), "8"))
        hashOf(CellsRule(RuleType.GREATER_THAN, listOf(1, 0))) shouldNotBe hashOf(CellsRule(RuleType.GREATER_THAN, listOf(0, 1)))
        hashOf(LinesRule(RuleType.THERMOMETER, listOf(listOf(1, 0)))) shouldNotBe
            hashOf(LinesRule(RuleType.THERMOMETER, listOf(listOf(0, 1))))
    }

    @Test
    fun `classic puzzles have no hash`() {
        hash(classic) shouldBe null
        hash(PuzzleFixtures.withMetadata.definition) shouldBe null
        classic.isPlainClassic shouldBe true
        PuzzleFixtures.withMetadata.definition.isPlainClassic shouldBe false
    }

    @Test
    fun `regions named differently give the same board`() {
        val standard = PuzzleBoard.CLASSIC.regions
        PuzzleBoard.create(9, 9, regions = standard.map { 100 - it }) shouldBe PuzzleBoard.CLASSIC
        PuzzleBoard.create(6, 6).regions.take(12) shouldBe listOf(0, 0, 0, 1, 1, 1, 0, 0, 0, 1, 1, 1)
        PuzzleBoard.create(5, 5).regions.toSet() shouldBe setOf(PuzzleBoard.NO_REGION)
    }

    @Test
    fun `a puzzle with one rule stays small`() {
        for (fixture in PuzzleFixtures.singleRules) withClue(fixture.name) {
            PuzzleDefinitionCodec.encode(fixture.definition).size shouldBeLessThan 80
        }
    }

    @Test
    fun `damaged and newer definitions are refused`() {
        val bytes = PuzzleDefinitionCodec.encode(PuzzleFixtures.allRulesTogether.definition)
        for (size in bytes.indices) {
            shouldThrow<IllegalArgumentException> { PuzzleDefinitionCodec.decode(bytes.copyOf(size)) }
        }
        shouldThrow<IllegalArgumentException> {
            PuzzleDefinitionCodec.decode(CborArray(CborInt(PuzzleDefinitionCodec.FORMAT_VERSION + 1), CborMap(emptyMap())).encode())
        }
    }

    @Test
    fun `changed bytes never cause another kind of error`() {
        for (fixture in listOf(PuzzleFixtures.allRulesTogether, PuzzleFixtures.withMetadata)) {
            val bytes = PuzzleDefinitionCodec.encode(fixture.definition)
            for (position in bytes.indices) for (value in listOf(0x00, 0x1B, 0x80, 0x9F, 0xF6, 0xFF)) {
                val changed = bytes.copyOf().also { it[position] = value.toByte() }
                try {
                    PuzzleDefinitionCodec.decode(changed)
                } catch (_: IllegalArgumentException) {
                    // refused, as it should be
                }
            }
        }
    }

    @Test
    fun `rules outside the grid are refused`() {
        shouldThrow<IllegalArgumentException> { classic.copy(rules = listOf(CellsRule(RuleType.ODD, listOf(81)))) }
        shouldThrow<IllegalArgumentException> { classic.copy(rules = listOf(OutsideRule(RuleType.X_SUM, 0, 0, "1"))) }
        shouldThrow<IllegalArgumentException> { CellsRule(RuleType.THERMOMETER, listOf(1)) }
    }

    private companion object {
        const val HASH_OF_EXAMPLE = 3624608600613019936L
    }
}
