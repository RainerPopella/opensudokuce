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


package io.github.opensudokuce.repository

import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.db.temporaryFilePath
import io.github.opensudokuce.db.writeTestFile
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.UnreadableImportFileException
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.platform.deleteFileQuietly
import io.github.opensudokuce.platform.openGzipFileForReading
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.Test

/** Import of an `.opensudoku` file made by the original Open Sudoku 5.2.0. */
class OpenSudokuFileImportTest {
    private val driver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(driver)
    private val path = temporaryFilePath("original.opensudoku")

    /** Has a checkpoint, a move to redo and nearly every kind of move in the history of the puzzle with the note "every move". */
    private val compressed = Base64.decode(
        """
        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
        """.filterNot { it.isWhitespace() }
    )

    @AfterTest
    fun tearDown() {
        deleteFileQuietly(path)
        driver.close()
    }

    private fun open(content: ByteArray): PuzzleImportSource {
        writeTestFile(path, content)
        return repository.openImportFile(ImportFile(path, "original.opensudoku", content.size.toLong()))
    }

    private fun decompressed(): ByteArray {
        writeTestFile(path, compressed)
        return openGzipFileForReading(path).use { source ->
            val buffer = ByteArray(100_000)
            var size = 0
            while (true) {
                val count = source.read(buffer, size, buffer.size - size)
                if (count <= 0) break
                size += count
            }
            buffer.copyOf(size)
        }
    }

    private fun SudokuGame.values() = board.cells.flatten().joinToString("") { it.value.toString() }

    private fun checkImport(content: ByteArray) {
        val source = open(content)
        source.puzzleCount shouldBe 4
        source.hasFolderNames shouldBe true
        repository.importPuzzles(source, importStrategy = ImportStrategy.NO_DUPLICATES).importedCount shouldBe 4

        val folder = repository.getFolderList().single()
        folder.name shouldBe "Round trip"
        folder.created shouldBe 1_798_410_780_844L
        val games = (1L..4L).map { repository.getPuzzle(it)!! }.associateBy { it.userNote }

        val played = games.getValue("played")
        played.values() shouldBe "534070000600195000098000060800060003400803001700020006060000280000419005000080079"
        played.state shouldBe SudokuGame.GAME_STATE_PLAYING
        played.mistakeCounter shouldBe 2
        played.hintUsage shouldBe 1
        played.suid shouldBe "suid"
        played.ratingLevel shouldBe 3
        played.ratingValue shouldBe 42
        played.ratingVersion shouldBe 1
        played.ratingStrategies.entries.associate { it.key.name to it.value } shouldBe mapOf("NAKED_SINGLE" to 20, "HIDDEN_SINGLE" to 5)

        games.getValue("untouched").state shouldBe SudokuGame.GAME_STATE_NOT_STARTED
        games.getValue("counted nothing").board.getCell(0, 3).value shouldBe 6
        checkEveryMove(games.getValue("every move"))
    }

    private fun checkEveryMove(game: SudokuGame) {
        val givens = "000260701680070090190004500820100040004602900050003028009300074040050036703018000"
        game.playingDuration shouldBe 61_000L
        game.lastPlayed shouldBe 1_798_000_000_000L
        val last = game.values()
        last shouldBe givens.replaceRange(2, 3, "1")

        game.redo()
        game.board.getCell(2, 2).color shouldBe 5
        game.hasSomethingToRedo() shouldBe false
        repeat(2) { game.undo() } // the color, and the pencil marks cleared before it
        game.board.getCell(4, 4).primaryMarks.marksValues.toList() shouldBe (1..9).toList()
        game.undo() // the colors cleared before
        game.board.getCell(1, 1).color shouldBe 3
        game.undo() // all pencil marks filled in
        game.board.getCell(0, 0).primaryMarks.marksValues.toList() shouldBe listOf(3, 4, 5)
        game.values() shouldBe last
        game.undoToCheckpoint()
        game.values() shouldBe givens
        while (game.hasSomethingToUndo()) game.undo()
        game.board.cells.flatten().all { it.primaryMarks.isEmpty && it.secondaryMarks.isEmpty && it.color == 0 } shouldBe true
        game.values() shouldBe givens
    }

    @Test
    fun `a compressed file is imported with everything in it`() = checkImport(compressed)

    @Test
    fun `an uncompressed file is imported with everything in it`() = checkImport(decompressed())

    @Test
    fun `files that cannot be read are refused`() {
        val damaged = compressed.copyOf().also { bytes -> for (i in 700..<800) bytes[i] = 0 }
        val contents = mapOf(
            "cut off" to compressed.copyOf(compressed.size / 2),
            "header only" to compressed.copyOf(10),
            "damaged" to damaged,
            "cut off text" to decompressed().let { it.copyOf(it.size / 2) }
        )
        for ((name, content) in contents) withClue(name) {
            shouldThrow<UnreadableImportFileException> { open(content) }.isNewer shouldBe false
        }
        val newer = decompressed().decodeToString().replace("\"version\":4", "\"version\":5").encodeToByteArray()
        shouldThrow<UnreadableImportFileException> { open(newer) }.isNewer shouldBe true
    }
}
