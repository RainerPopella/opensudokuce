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
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleFixture
import io.github.opensudokuce.game.definition.PuzzleFixtures
import io.github.opensudokuce.game.io.SudokuImportExport
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.Test
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class PuzzleJsonTest {
    private fun PuzzleFixture.solutionText() = solution?.joinToString("") { definition.board.digits[it - 1].toString() }

    @Test
    fun everyKindOfPuzzleIsReadBackUnchanged() {
        for (fixture in PuzzleFixtures.all) withClue(fixture.name) {
            val json = PuzzleJson.write(SharedPuzzle("Tytuł \"1\"", fixture.definition, fixture.solutionText()))
            val read = PuzzleJson.read(Json.parseToJsonElement(json).jsonObject)

            read.title shouldBe "Tytuł \"1\""
            read.solution shouldBe fixture.solutionText()
            read.definition.metadata shouldBe fixture.definition.metadata
            read.definition.cosmetics shouldBe fixture.definition.cosmetics
            PuzzleDefinitionCodec.identityBytes(read.definition).toHexString() shouldBe
                PuzzleDefinitionCodec.identityBytes(fixture.definition).toHexString()
        }
    }

    @Test
    fun moreRegionsThanLettersAreReadBack() {
        val board = PuzzleBoard.create(16, 16, regions = List(256) { it / 3 })
        val definition = PuzzleDefinition(board, List(256) { 0 })
        val json = PuzzleJson.write(SharedPuzzle(null, definition))
        PuzzleJson.read(Json.parseToJsonElement(json).jsonObject).definition.board.regions shouldBe board.regions
    }

    @Test
    fun aClassicPuzzleIsWrittenReadably() {
        val game = SudokuGame(PuzzleFixtures.CLASSIC_GIVENS).apply { title = "Easy one" }
        PuzzleSharing.toJson(game) shouldBe """
            {
              "format": "opensudoku-puzzle",
              "version": 1,
              "title": "Easy one",
              "size": [9,9],
              "digits": "123456789",
              "givens": ["53..7....","6..195...",".98....6.","8...6...3","4..8.3..1","7...2...6",".6....28.","...419..5","....8..79"]
            }
        """.trimIndent()
    }

    @Test
    fun anImportedClassicPuzzleNeedsNoDefinition() {
        val json = PuzzleJson.write(SharedPuzzle("Easy one", PuzzleFixtures.classic.definition, PuzzleFixtures.classic.solutionText()))
        val puzzle = SudokuImportExport.parse(json).single()
        puzzle.originalValues shouldBe PuzzleFixtures.CLASSIC_GIVENS
        puzzle.title shouldBe "Easy one"
        puzzle.definition.shouldBeNull()
        puzzle.definitionHash.shouldBeNull()
        puzzle.solution.shouldBeNull()
    }

    @Test
    fun anImportedVariantKeepsItsDefinitionAndSolution() {
        val fixture = PuzzleFixtures.singleRules.first()
        val puzzle = SudokuImportExport.parse("\n  " + PuzzleJson.write(SharedPuzzle("V", fixture.definition, fixture.solutionText()))).single()
        puzzle.definitionHash shouldBe PuzzleDefinitionCodec.identityHash(fixture.definition).shouldNotBeNull()
        PuzzleDefinitionCodec.decode(puzzle.definition!!) shouldBe fixture.definition
        puzzle.solution shouldBe fixture.solutionText()
    }

    @Test
    fun editedCluesAreWrittenWithTheStoredAuthors() {
        val edited = PuzzleFixtures.CLASSIC_GIVENS.replaceFirst('5', '0')
        val game = SudokuGame(edited).apply { definitionData = PuzzleDefinitionCodec.encode(PuzzleFixtures.withMetadata.definition) }
        val json = PuzzleSharing.toJson(game)
        json shouldContain "Żółta Łódź"
        SudokuImportExport.parse(json).single().originalValues shouldBe edited
    }

    @Test
    fun aSolutionThatDoesNotFitTheCluesIsIgnored() {
        val fixture = PuzzleFixtures.singleRules.first()
        val solution = fixture.solutionText()!!
        val json = PuzzleJson.write(SharedPuzzle(null, fixture.definition, solution))
        val firstRow = solution.take(9)
        json shouldContain "\"$firstRow\""
        val wrong = json.replace("\"$firstRow\"", "\"1${firstRow.drop(1)}\"")
        SudokuImportExport.parse(wrong).single().solution.shouldBeNull()
    }

    @Test
    fun theSolutionOfAPlayedPuzzleIsWrittenWithTheClues() {
        val game = SudokuGame(PuzzleFixtures.CLASSIC_GIVENS)
        game.board.solutionCount shouldBe 1
        game.solution = game.board.serializeSolution()
        game.solution!!.take(9) shouldBe "004608912"

        val json = PuzzleSharing.toJson(game)
        json shouldContain "\"solution\": [\"534678912\""
        PuzzleJson.read(Json.parseToJsonElement(json).jsonObject).solution shouldBe PuzzleFixtures.classic.solutionText()
    }

    @Test
    fun anIncompleteSolutionIsNotWritten() {
        val solution = PuzzleFixtures.classic.solutionText()!!
        // The third cell is not a clue, the first one is.
        val incomplete = listOf("none", "", solution.dropLast(1), solution.replaceRange(2, 3, "0"), "1" + solution.drop(1))
        for (text in incomplete) withClue(text) {
            val game = SudokuGame(PuzzleFixtures.CLASSIC_GIVENS).apply { this.solution = text }
            PuzzleSharing.toJson(game) shouldNotContain "\"solution\""
        }
    }

    @Test
    fun namesFilesAfterTheTitle() {
        fun name(title: String?) = PuzzleSharing.fileName(SudokuGame(PuzzleFixtures.CLASSIC_GIVENS).apply { id = 7; this.title = title })
        name("Thermo test") shouldBe "Thermo test.json"
        name("../a:b?/Łódź") shouldBe "a_b__Łódź.json"
        name(null) shouldBe "puzzle-7.json"
        name("???") shouldBe "puzzle-7.json"
    }

    @Test
    fun damagedOrNewerTextIsNotAPuzzle() {
        val json = PuzzleJson.write(SharedPuzzle("T", PuzzleFixtures.allRulesTogether.definition))
        SudokuImportExport.parse(json).size shouldBe 1
        for (length in json.indices step 37) SudokuImportExport.parse(json.take(length)).shouldBeEmpty()
        val damaged = listOf(
            json.replace("\"version\": 1", "\"version\": 2"),
            json.replace("\"size\": [9,9]", "\"size\": [1000000,1000000]"),
            json.replace("\"size\": [9,9]", "\"size\": [9,8]"),
            json.replace("R1C1", "R1C99"),
            json.replace("R1C1", "x"),
            "{}", "{\"a\":[]}", "[1]", "{".repeat(100_000), "{\"format\":\"opensudoku-puzzle\",\"version\":1}",
            json.dropLast(2) + ",\"newerRules\":[\"ff\"]}",
            json.dropLast(2) + ",\"deep\":" + "[".repeat(500) + "]".repeat(500) + "}",
            "{\"deep\":" + "[".repeat(100_000) + "]".repeat(100_000) + "}"
        )
        for (text in damaged) withClue(text.take(200)) { SudokuImportExport.parse(text).shouldBeEmpty() }
    }
}
