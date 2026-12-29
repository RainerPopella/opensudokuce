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

import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.definition.CellsRule
import io.github.opensudokuce.game.definition.CosmeticType
import io.github.opensudokuce.game.definition.DiagonalDirection
import io.github.opensudokuce.game.definition.FlagRule
import io.github.opensudokuce.game.definition.LinesRule
import io.github.opensudokuce.game.definition.OutsideRule
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleFixtures
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.UnknownRule
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.SudokuImportExport
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class FPuzzlesTest {
    private fun grid(size: Int, cells: Map<Int, String> = emptyMap()) =
        List(size) { row -> List(size) { column -> cells[row * size + column] ?: "{}" }.joinToString(",", "[", "]") }.joinToString(",", "[", "]")

    private val ParsedPuzzle.puzzle: PuzzleDefinition get() = PuzzleDefinitionCodec.decode(definition!!)

    private val variant = """{"size":6,"title":"Six","author":"Ann","ruleset":"Rules","grid":${
        grid(
            6,
            mapOf(
                0 to """{"value":3,"given":true}""",
                1 to """{"value":4}""",
                2 to """{"givenPencilMarks":[1,6],"centerPencilMarks":[2]}""",
                3 to """{"region":0}""",
                4 to """{"region":null}"""
            )
        )
    },"diagonal+":true,"antiknight":false,"negative":[],
        "thermometer":[{"lines":[["R1C1","R2C2"],["R1C1","R1C2"]]}],
        "arrow":[{"lines":[["R3C3","R3C4"]],"cells":["R3C3"]}],
        "killercage":[{"cells":["R1C1","R1C2"],"value":"7"}],
        "odd":[{"cell":"R2C2"}],
        "difference":[{"cells":["R1C1","R1C2"],"value":""}],
        "quadruple":[{"cells":["R1C1","R1C2","R2C1","R2C2"],"values":[1,2]}],
        "littlekillersum":[{"cell":"R0C1","cells":["R1C2"],"direction":"DR","value":"10"}],
        "text":[{"cells":["R1C1"],"value":"A","fontC":"#000000"}],
        "fogofwar":["R1C1"],"newrule":[{"cells":["R1C1"]}],"successMessage":"Done","disabledlogic":[]}"""

    @Test
    fun readsAllPartsOfAPuzzle() {
        val parsed = SudokuImportExport.parse(variant).single()
        parsed.title shouldBe "Six"
        val puzzle = parsed.puzzle
        puzzle.board.width shouldBe 6
        puzzle.board.regions.take(6) shouldContainExactly listOf(0, 0, 0, 0, PuzzleBoard.NO_REGION, 1)
        // A digit entered by the solver is not a clue.
        puzzle.givens.filter { it != 0 } shouldContainExactly listOf(3)
        puzzle.givenMarks[2] shouldBe 0b100001
        puzzle.rules.filter { it !is UnknownRule } shouldContainExactly listOf(
            FlagRule(RuleType.POSITIVE_DIAGONAL),
            LinesRule(RuleType.THERMOMETER, listOf(listOf(0, 7), listOf(0, 1))),
            LinesRule(RuleType.ARROW, listOf(listOf(14, 15)), bulb = listOf(14)),
            CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), "7"),
            CellsRule(RuleType.ODD, listOf(7)),
            CellsRule(RuleType.DIFFERENCE, listOf(0, 1)),
            QuadrupleRule(listOf(0, 1, 6, 7), listOf(1, 2)),
            OutsideRule(RuleType.LITTLE_KILLER_SUM, -1, 0, "10", DiagonalDirection.DOWN_RIGHT)
        )
        puzzle.rules.filterIsInstance<UnknownRule>().map { it.jsonName } shouldContainExactly listOf("newrule")
        puzzle.cosmetics.map { it.type } shouldContainExactly listOf(CosmeticType.TEXT)
        puzzle.metadata.authors.single().name shouldBe "Ann"
        puzzle.metadata.rulesText shouldBe "Rules"
        puzzle.metadata.extras.keys shouldBe setOf("fogofwar", "successMessage")
    }

    @Test
    fun readsAClassicPuzzleAsPlayable() {
        val puzzle = SudokuImportExport.parse("""{"size":9,"grid":${grid(9, mapOf(80 to """{"value":9,"given":true}"""))}}""").single()
        puzzle.originalValues shouldBe "0".repeat(80) + "9"
        puzzle.definitionHash.shouldBeNull()
        puzzle.definition.shouldBeNull()
    }

    @Test
    fun readsLinksBetweenOtherLines() {
        val data = LzString.compressToBase64(variant)
        val links = listOf(data, data.replace("+", "%2B").replace("/", "%2F").replace("=", "%3D"), data.trimEnd('='))
            .map { "https://www.f-puzzles.com/?load=$it" }
        val puzzles = SudokuImportExport.parse((listOf("1".padEnd(81, '.')) + links).joinToString("\n"))
        puzzles.size shouldBe 4
        puzzles.drop(1).forEach { it.title shouldBe "Six" }
        puzzles.drop(1).map { it.definitionHash }.toSet().size shouldBe 1
    }

    @Test
    fun otherLinksAndDamagedPuzzlesAreIgnored() {
        val data = LzString.compressToBase64(variant)
        val texts = listOf(
            "https://example.org/?load=$data",
            "https://www.f-puzzles.com/?id=" + "y".repeat(90),
            "https://www.f-puzzles.com/?load=" + data.take(data.length / 2),
            variant.replace("\"size\":6", "\"size\":7"),
            variant.replace("\"size\":6", "\"size\":99999"),
            variant.replace("\"value\":3", "\"value\":8"),
            variant.replace("\"R2C2\"", "\"R9C9\"")
        )
        for (text in texts) SudokuImportExport.parse(text).shouldBeEmpty()
    }

    /** f-puzzles knows some rules only with one cell each. */
    private fun PuzzleDefinition.withSingleCells() = copy(rules = rules.flatMap { rule ->
        val isSingle = rule is CellsRule && rule.type in setOf(RuleType.ODD, RuleType.EVEN, RuleType.MINIMUM, RuleType.MAXIMUM)
        if (isSingle) rule.cells.map { rule.copy(cells = listOf(it)) } else listOf(rule)
    })

    @Test
    fun everyKindOfPuzzleIsReadBackFromItsLink() {
        val unsupported = setOf("unknown rule", "not square, digits from 0")
        for (fixture in PuzzleFixtures.all) withClue(fixture.name) {
            val solution = fixture.solution?.joinToString("") { fixture.definition.board.digits[it - 1].toString() }
            val link = FPuzzles.link(SharedPuzzle("Tytuł \"1\"", fixture.definition, solution))
            if (fixture.name in unsupported) {
                link.shouldBeNull()
                return@withClue
            }
            val read = SudokuImportExport.parse(link!!).single()
            read.title shouldBe "Tytuł \"1\""
            read.originalValues shouldBe fixture.definition.givensText
            read.definitionHash shouldBe PuzzleDefinitionCodec.identityHash(fixture.definition.withSingleCells())
            if (read.definitionHash != null) read.solution shouldBe solution
            val definition = read.definition?.let(PuzzleDefinitionCodec::decode) ?: PuzzleDefinition(PuzzleBoard.CLASSIC, List(81) { 0 })
            definition.cosmetics shouldBe fixture.definition.cosmetics
            definition.metadata.rulesText shouldBe fixture.definition.metadata.rulesText
            definition.metadata.extras shouldBe fixture.definition.metadata.extras
            definition.metadata.authors.map { it.name } shouldBe
                listOfNotNull(fixture.definition.metadata.authors.joinToString(", ") { it.name }.ifEmpty { null })
        }
    }

    @Test
    fun writesWhatTheSiteItselfReads() {
        val rules = listOf(
            CellsRule(RuleType.ODD, listOf(0, 5)),
            QuadrupleRule(listOf(0, 1, 16, 17), listOf(1, 16)),
            LinesRule(RuleType.ARROW, listOf(listOf(3, 4))),
            CellsRule(RuleType.DIFFERENCE, listOf(0, 1))
        )
        val board = PuzzleBoard.create(16, 16)
        val json = FPuzzles.write(SharedPuzzle(null, PuzzleDefinition(board, listOf(16) + List(255) { 0 }, rules = rules)))!!
        json.keys shouldBe setOf("size", "grid", "odd", "quadruple", "arrow", "difference")
        json.getValue("grid").asArray()[0].asArray().take(2).toString() shouldBe """[{"value":16,"given":true}, {}]"""
        json.getValue("odd").toString() shouldBe """[{"cell":"R1C1"},{"cell":"R1C6"}]"""
        json.getValue("quadruple").toString() shouldBe """[{"cells":["R1C1","R1C2","R2C1","R2C2"],"values":[1,16]}]"""
        json.getValue("arrow").toString() shouldBe """[{"lines":[["R1C4","R1C5"]],"cells":[]}]"""
        json.getValue("difference").toString() shouldBe """[{"cells":["R1C1","R1C2"]}]"""
    }

    @Test
    fun theLinkHoldsNothingThePlayerDid() {
        val game = SudokuGame(PuzzleFixtures.CLASSIC_GIVENS).apply { title = "Easy one" }
        val link = PuzzleSharing.toFPuzzlesLink(game)!!
        link.substringBefore('=') shouldBe "https://www.f-puzzles.com/?load"
        game.board.getCell(0, 2).value = 4
        PuzzleSharing.toFPuzzlesLink(game) shouldBe link
        val read = SudokuImportExport.parse(link).single()
        read.originalValues shouldBe PuzzleFixtures.CLASSIC_GIVENS
        read.title shouldBe "Easy one"
    }
}
