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
import io.github.opensudokuce.game.io.cbor.CborFloat
import io.github.opensudokuce.game.io.cbor.CborInt
import io.github.opensudokuce.game.io.cbor.CborMap
import io.github.opensudokuce.game.io.cbor.CborText

/** @property solution value of every cell, or null if the fixture only tests storage */
class PuzzleFixture(val name: String, val definition: PuzzleDefinition, val solution: List<Int>? = null) {
    override fun toString() = name
}

/** Test puzzles for every kind of board and rule. Those with a solution follow their rules. */
object PuzzleFixtures {
    const val CLASSIC_GIVENS = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private const val CLASSIC_SOLUTION = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"

    private val givens = values(CLASSIC_GIVENS)
    private val solution = values(CLASSIC_SOLUTION)

    val classic = PuzzleFixture("classic", PuzzleDefinition(PuzzleBoard.CLASSIC, givens), solution)

    /** Rules for the 9×9 grid with the classic solution. */
    private val solvedRules: List<PuzzleRule> = listOf(
        CellsRule(RuleType.ODD, listOf(0, 1)),
        CellsRule(RuleType.EVEN, listOf(2, 3)),
        CellsRule(RuleType.MINIMUM, listOf(7)),
        CellsRule(RuleType.MAXIMUM, listOf(6)),
        CellsRule(RuleType.EXTRA_REGION, listOf(0, 1, 2, 3, 4, 12, 13, 23, 20)),
        CloneRule(listOf(0, 1), listOf(57, 58)),
        QuadrupleRule(listOf(0, 1, 9, 10), listOf(3, 7)),
        CellsRule(RuleType.DIFFERENCE, listOf(0, 9), "1"),
        CellsRule(RuleType.RATIO, listOf(2, 11), "2"),
        CellsRule(RuleType.XV, listOf(1, 10), "X"),
        CellsRule(RuleType.GREATER_THAN, listOf(9, 0)),
        LinesRule(RuleType.THERMOMETER, listOf(listOf(1, 2, 3, 4, 5, 6))),
        LinesRule(RuleType.SLOW_THERMOMETER, listOf(listOf(3, 4, 13))),
        LinesRule(RuleType.ARROW, listOf(listOf(5, 14, 15)), bulb = listOf(5)),
        LinesRule(RuleType.PALINDROME, listOf(listOf(13, 5, 6))),
        LinesRule(RuleType.RENBAN, listOf(listOf(3, 4, 5))),
        LinesRule(RuleType.WHISPERS, listOf(listOf(6, 7)), value = "5"),
        LinesRule(RuleType.REGION_SUM_LINE, listOf(listOf(1, 2, 3, 12))),
        LinesRule(RuleType.BETWEEN_LINE, listOf(listOf(1, 2, 3))),
        LinesRule(RuleType.ENTROPIC_LINE, listOf(listOf(0, 1, 10))),
        LinesRule(RuleType.MODULAR_LINE, listOf(listOf(0, 1, 10))),
        LinesRule(RuleType.ZIPPER_LINE, listOf(listOf(2, 10, 1))),
        LinesRule(RuleType.DOUBLE_ARROW, listOf(listOf(1, 10, 2))),
        LinesRule(RuleType.NABNER, listOf(listOf(0, 1, 10))),
        CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), "8"),
        OutsideRule(RuleType.LITTLE_KILLER_SUM, -1, -1, "50", DiagonalDirection.DOWN_RIGHT),
        OutsideRule(RuleType.SANDWICH_SUM, 3, -1, "13"),
        OutsideRule(RuleType.X_SUM, 0, -1, "25"),
        OutsideRule(RuleType.SKYSCRAPER, 0, -1, "5"),
        CellsRule(RuleType.ROW_INDEXER, listOf(7)),
        CellsRule(RuleType.COLUMN_INDEXER, listOf(18)),
        CellsRule(RuleType.BOX_INDEXER, listOf(19))
    )

    /** One puzzle per rule that the classic solution fulfils. */
    val singleRules: List<PuzzleFixture> = solvedRules.map { rule ->
        PuzzleFixture("rule ${ruleName(rule)}", PuzzleDefinition(PuzzleBoard.CLASSIC, givens, rules = listOf(rule)), solution)
    }

    /** Rules for the whole grid, without a solution. */
    val gridRules: List<PuzzleFixture> = RuleType.entries.filter { it.shape == RuleShape.FLAG }.map(::FlagRule)
        .plus(NegativeRule(listOf(RuleType.RATIO, RuleType.XV)))
        .map { PuzzleFixture("rule ${ruleName(it)}", PuzzleDefinition(PuzzleBoard.CLASSIC, givens, rules = listOf(it))) }

    val allRulesTogether = PuzzleFixture(
        "all rules together", PuzzleDefinition(PuzzleBoard.CLASSIC, List(81) { 0 }, rules = solvedRules), solution
    )

    /** Boards other than the classic one. */
    val boards: List<PuzzleFixture> = listOf(4, 6, 12, 16).map(::patternPuzzle) + listOf(
        PuzzleFixture(
            "irregular regions",
            PuzzleDefinition(PuzzleBoard.create(4, 4, regions = "AAABABBBCCCDCDDD".map { it - 'A' }), values("1000020000300004"))
        ),
        PuzzleFixture("no regions", PuzzleDefinition(PuzzleBoard.create(9, 9, regions = List(81) { PuzzleBoard.NO_REGION }), givens)),
        PuzzleFixture("5×5 without usual boxes", PuzzleDefinition(PuzzleBoard.create(5, 5), values("1234500000000000000000000"))),
        PuzzleFixture(
            "not square, digits from 0",
            PuzzleDefinition(PuzzleBoard.create(6, 4, digits = "012345"), values("100000020000003000000400"))
        ),
        PuzzleFixture(
            "given pencil marks",
            PuzzleDefinition(PuzzleBoard.CLASSIC, List(81) { 0 }, givenMarks = solution.map { (1 shl (it - 1)) or 0b100000001 }),
            solution
        )
    )

    val withMetadata = PuzzleFixture(
        "shapes and metadata",
        PuzzleDefinition(
            PuzzleBoard.CLASSIC, givens,
            cosmetics = listOf(
                Cosmetic(
                    CosmeticType.CIRCLE,
                    CborMap(
                        mapOf(
                            CborText("cells") to CborArray(CborText("R1C1")),
                            CborText("width") to CborFloat(0.8)
                        )
                    )
                )
            ),
            metadata = PuzzleMetadata(
                authors = listOf(PuzzleAuthor("Żółta Łódź", listOf("https://example.org/a")), PuzzleAuthor("B")),
                source = PuzzleSource("website", url = "https://example.org", date = "2026-12-19"),
                license = "CC-BY-4.0",
                rulesText = "Normal sudoku rules apply.\nSecond line.",
                ratings = listOf(PuzzleRatingInfo("Sudoku Explainer", "7.2")),
                extras = mapOf("successMessage" to CborText("Done"))
            )
        ),
        solution
    )

    val unknownRule = PuzzleFixture(
        "unknown rule",
        PuzzleDefinition(
            PuzzleBoard.CLASSIC, givens,
            rules = listOf(
                UnknownRule("futurerule", CborArray(CborMap(mapOf(CborText("value") to CborInt(3))))),
                NewerRule(CborArray(CborInt(9999), CborArray(CborInt(1), CborInt(2)), CborText("x")))
            )
        )
    )

    val all: List<PuzzleFixture> =
        listOf(classic, withMetadata, unknownRule, allRulesTogether) + singleRules + gridRules + boards + SoloFixtures.all

    private fun ruleName(rule: PuzzleRule): String = when (rule) {
        is FlagRule -> rule.type.jsonName
        is NegativeRule -> RuleType.NEGATIVE.jsonName
        is CellsRule -> rule.type.jsonName
        is CloneRule -> RuleType.CLONE.jsonName
        is QuadrupleRule -> RuleType.QUADRUPLE.jsonName
        is LinesRule -> rule.type.jsonName
        is OutsideRule -> rule.type.jsonName
        is UnknownRule -> rule.jsonName
        is NewerRule -> "newer"
    }

    /** A solved grid made by shifting rows, with every third cell given. */
    private fun patternPuzzle(size: Int): PuzzleFixture {
        val board = PuzzleBoard.create(size, size)
        val boxWidth = board.regions.takeWhile { it == 0 }.size
        val boxHeight = size / boxWidth
        val solution = List(size * size) { cell ->
            val row = cell / size
            (row % boxHeight * boxWidth + row / boxHeight + cell % size) % size + 1
        }
        return PuzzleFixture("$size×$size", PuzzleDefinition(board, solution.mapIndexed { i, value -> if (i % 3 == 0) value else 0 }), solution)
    }

    private fun values(digits: String): List<Int> = digits.map { it.digitToInt() }
}
