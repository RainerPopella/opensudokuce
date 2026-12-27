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

import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.game.io.TextChunkReader
import io.github.opensudokuce.game.io.UnreadableImportFileException
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize
import io.github.opensudokuce.game.state.MoveHistory
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class OpenSudokuJsonTest {
    private val givens = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val otherGivens = "000000010400000000020000000000050407008000300001090000300400200050100000000806000"

    private fun file(puzzles: String, version: Int = 4) =
        """{"format":"opensudoku","version":$version,"folders":[{"name":"Folder","puzzles":[$puzzles]}]}"""

    private fun played(game: String) = SudokuImportExport.parse(file("""{"givens":"$givens","game":{"state":"playing",$game}}""")).single()

    private fun ParsedPuzzle.open(): Pair<SudokuBoard, MoveHistory> {
        val board = SudokuBoard.fromString(originalValues, false)
        return board to progress.restoreTo(board)
    }

    private fun SudokuBoard.values() = cells.flatten().joinToString("") { it.value.toString() }
    private fun SudokuBoard.marks(row: Int, col: Int) = getCell(row - 1, col - 1).primaryMarks.marksValues.toList()
    private fun SudokuBoard.centerMarks(row: Int, col: Int) = getCell(row - 1, col - 1).secondaryMarks.marksValues.toList()

    @Test
    fun `all fields are read whatever their order`() {
        val text = """
            {
              "folders": [
                {
                  "puzzles": [
                    {
                      "game": {
                        "hints": 4, "mistakes": 3, "lastPlayed": "2023-11-14T22:13:29Z", "timeMs": 61000, "state": "completed",
                        "somethingNew": [{}, "]"]
                      },
                      "rating": { "strategies": { "nakedSingle": 20, "basicFish2nXWing": 1, "unheardOf": 2 }, "value": 42, "level": 3, "version": 1 },
                      "suid": "abc123", "solutions": 0, "note": "Zażółć \"数独\"\n🧩 \u00e9 {[", "created": "2023-11-14T22:13:25.500Z", "givens": "$givens"
                    }
                  ],
                  "created": "2023-11-14T22:13:20Z", "icon": "star", "name": "First \"}"
                },
                { "name": "Empty", "puzzles": [] },
                { "name": "Second", "puzzles": [ { "givens": "$otherGivens" } ] }
              ],
              "somethingNew": { "a": [1, {"b": null}] },
              "version": 4,
              "format": "opensudoku"
            }
        """.trimIndent()

        val (first, second) = SudokuImportExport.parse(text).also { it shouldHaveSize 2 }
        first.folderName shouldBe "First \"}"
        first.folderCreated shouldBe 1_700_000_000_000L
        first.originalValues shouldBe givens
        first.created shouldBe 1_700_000_005_500L
        first.state shouldBe SudokuGame.GAME_STATE_COMPLETED
        first.usedSolver shouldBe false
        first.time shouldBe 61_000L
        first.lastPlayed shouldBe 1_700_000_009_000L
        first.mistakeCounter shouldBe 3
        first.hintUsage shouldBe 4
        first.userNote shouldBe "Zażółć \"数独\"\n🧩 é {["
        first.suid shouldBe "abc123"
        first.ratingVersion shouldBe 1
        first.ratingLevel shouldBe 3
        first.ratingValue shouldBe 42
        first.ratingStrategies shouldBe ratingStrategiesSerialize(mapOf(StrategyIds.NAKED_SINGLE to 20, StrategyIds.BASIC_FISH_2N_X_WING to 1))

        second.folderName shouldBe "Second"
        second.originalValues shouldBe otherGivens
        second.state shouldBe SudokuGame.GAME_STATE_NOT_STARTED
        second.progress.isEmpty shouldBe true
    }

    @Test
    fun `values and pencil marks and colors are put on the board`() {
        val (board, history) = played(
            """"entries":"004${"0".repeat(78)}","cells":{"r1c4":{"marks":[2,6],"centerMarks":[9]},"r9c1":{"color":7},"r1c1":{"marks":[1]}}"""
        ).open()

        board.values() shouldBe givens.replaceRange(2, 3, "4")
        board.getCell(0, 2).isEditable shouldBe true
        board.marks(1, 4) shouldBe listOf(2, 6)
        board.centerMarks(1, 4) shouldBe listOf(9)
        board.marks(1, 1) shouldBe listOf(1)
        board.getCell(8, 0).color shouldBe 7
        history.canUndo shouldBe false
        history.canRedo shouldBe false
    }

    /** One group for each kind of move, with what [describe] shows after it. */
    private val moves = listOf(
        """{"do":"marks","cell":"r1c3","marks":[1,2,4],"was":[]}""" to "0 [1, 2, 4] [] 0",
        """{"do":"centerMarks","cell":"r1c3","marks":[2],"was":[]}""" to "0 [1, 2, 4] [2] 0",
        """{"do":"color","cell":"r1c3","color":5,"was":0}""" to "0 [1, 2, 4] [2] 5",
        """{"do":"valueRemovingMarks","cell":"r1c4","value":2,"was":0,"marksWere":{"r1c3":[1,2,4]},"centerMarksWere":{"r1c3":[2]}}""" to "0 [1, 4] [] 5",
        """{"do":"value","cell":"r1c3","value":4,"was":0}""" to "4 [1, 4] [] 5",
        """{"do":"value","cell":"r1c3","value":0,"was":4}""" to "0 [1, 4] [] 5",
        """{"do":"fillAllMarks","marksWere":{"r1c3":[1,4]}}""" to "0 [1, 2, 3, 4, 5, 6, 7, 8, 9] [] 5",
        """{"do":"fillMarks","marksWere":{"r1c3":[1,2,3,4,5,6,7,8,9]}}""" to "0 [1, 4] [] 5",
        """{"do":"centerMarks","cell":"r1c3","marks":[8,9],"was":[]}""" to "0 [1, 4] [8, 9] 5",
        """{"do":"clearCenterMarks","centerMarksWere":{"r1c3":[8,9]}}""" to "0 [1, 4] [] 5",
        """{"do":"clearMarks","marksWere":{"r1c3":[1,4]}}""" to "0 [] [] 5",
        """{"do":"marks","cell":"r1c3","marks":[1],"was":[]},{"do":"centerMarks","cell":"r1c3","marks":[2],"was":[]}""" to "0 [1] [2] 5",
        """{"do":"clearAllMarks","marksWere":{"r1c3":[1]},"centerMarksWere":{"r1c3":[2]}}""" to "0 [] [] 5",
        """{"do":"clearColors","colorsWere":{"r1c3":5}}""" to "0 [] [] 0"
    )

    private fun SudokuBoard.describe() = "${getCell(0, 2).value} ${marks(1, 3)} ${centerMarks(1, 3)} ${getCell(0, 2).color}"

    private fun checkMoves(board: SudokuBoard, history: MoveHistory) {
        while (history.canUndo) history.undo()
        board.describe() shouldBe "0 [] [] 0"
        board.values() shouldBe givens
        for ((move, expected) in moves) withClue(move) {
            history.redo()
            board.describe() shouldBe expected
        }
        history.canRedo shouldBe false
        board.values() shouldBe givens.replaceRange(3, 4, "2")
        for ((move, expected) in moves.asReversed()) withClue(move) {
            board.describe() shouldBe expected
            history.undo()
        }
        history.canUndo shouldBe false
        board.values() shouldBe givens
    }

    @Test
    fun `every kind of move can be undone`() {
        val steps = moves.joinToString(",") { (move, _) -> """{"do":"begin"},$move""" }
        val (board, history) = played(""""entries":"0002${"0".repeat(77)}","history":{"moves":[$steps]}""").open()
        history.canRedo shouldBe false
        checkMoves(board, history)
    }

    @Test
    fun `every kind of undone move can be redone`() {
        val groups = moves.asReversed().joinToString(",") { (move, _) -> """[{"do":"begin"},$move]""" }
        val (board, history) = played(""""history":{"moves":[],"redo":[$groups]}""").open()
        history.canUndo shouldBe false
        checkMoves(board, history)
    }

    @Test
    fun `a checkpoint is kept and its other ways are left out`() {
        val (board, history) = played(
            """"entries":"0012${"0".repeat(77)}","history":{"moves":[
                {"do":"begin"},{"do":"value","cell":"r1c4","value":2,"was":0},
                {"do":"checkpoint","point":{"current":0,"next":2,"branches":[{"number":1,"moves":[{"do":"begin"},{"do":"value","cell":"r1c3","value":4,"was":0}]}]}},
                {"do":"begin"},{"do":"value","cell":"r1c3","value":1,"was":0}
            ]}"""
        ).open()
        history.hasCheckpoint shouldBe true
        history.undoToCheckpoint()
        board.values() shouldBe givens.replaceRange(3, 4, "2")
        history.redo()
        board.values() shouldBe givens.replaceRange(2, 4, "12")
    }

    @Test
    fun `of a damaged history the latest moves are kept`() {
        val (board, history) = played(
            """"entries":"0012${"0".repeat(77)}","history":{"moves":[
                {"do":"begin"},{"do":"somethingNew","cell":"r1c5"},
                {"do":"begin"},{"do":"value","cell":"r1c4","value":2,"was":0},
                {"do":"begin"},{"do":"value","cell":"r1c3","value":1,"was":0}
            ]}"""
        ).open()
        while (history.canUndo) history.undo()
        board.values() shouldBe givens
    }

    @Test
    fun `a puzzle with unreadable progress can be played from the start`() {
        for (game in listOf(""""entries":"123"""", """"entries":5""", """"cells":{"r0c1":{"marks":[1]}}""", """"cells":{"r1c3":{"marks":[10]}}""", """"cells":{"r1c3":7}""")) {
            withClue(game) {
                val (board, history) = played(game).open()
                board.values() shouldBe givens
                history.canUndo shouldBe false
            }
        }
    }

    @Test
    fun `puzzles without readable givens are left out`() {
        val puzzles = SudokuImportExport.parse(file("""{"givens":"123"},{"note":"none"},{"givens":null},7,{"givens":"$givens"}"""))
        puzzles.map { it.originalValues } shouldBe listOf(givens)
    }

    @Test
    fun `files of newer versions are told apart`() {
        for (text in listOf(
            file("", version = 5),
            """{"format":"opensudoku","version":5,"folders":{"all":"different"}}""",
            """{"folders":[],"version":12,"format":"opensudoku"}"""
        )) withClue(text) {
            shouldThrow<UnreadableImportFileException> { SudokuImportExport.parse(text) }.isNewer shouldBe true
        }
    }

    @Test
    fun `damaged files are refused`() {
        val whole = file("""{"givens":"$givens","note":"a"}""")
        val afterFormat = whole.indexOf(',')
        for (length in afterFormat..<whole.length) withClue(whole.take(length)) {
            shouldThrow<UnreadableImportFileException> { SudokuImportExport.parse(whole.take(length)) }.isNewer shouldBe false
        }
    }

    @Test
    fun `other JSON is not taken for this format`() {
        for (text in listOf("{}", "{", "[1]", """{"format":"something","version":9}""", """{"version":4,"folders":[]}""", """{"size":9,"grid":[]}""")) {
            withClue(text) { OpenSudokuJson.readOutline(chunks(text, 3)) shouldBe null }
        }
    }

    private fun chunks(text: String, size: Int) = object : TextChunkReader {
        private val parts = text.chunked(size).iterator()
        override fun next(): String? = if (parts.hasNext()) parts.next() else null
        override fun close() {}
    }

    @Test
    fun `text can be split anywhere`() {
        val text = file("""{"givens":"$givens","note":"\\\"} ]\u00e9"},{"givens":"$otherGivens","game":{"timeMs":12345}}""").replace(",", " ,\n ")
        for (size in 1..20) withClue(size) {
            val outline = OpenSudokuJson.readOutline(chunks(text, size)).shouldNotBeNull()
            outline.puzzleCount shouldBe 2
            outline.hasFolderNames shouldBe true
            val puzzles = OpenSudokuJson.puzzles(chunks(text, size), outline).toList()
            puzzles.map { Triple(it.originalValues, it.userNote, it.time) } shouldBe
                listOf(Triple(givens, "\\\"} ]é", 0L), Triple(otherGivens, "", 12_345L))
        }
    }
}
