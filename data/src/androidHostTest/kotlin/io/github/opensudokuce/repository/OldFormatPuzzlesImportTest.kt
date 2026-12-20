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

import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.XmlFixtures
import io.github.opensudokuce.gui.settings.ImportStrategy
import java.io.File
import kotlin.test.Test

/**
 * Import of played puzzles exported by OpenSudoku 4.x (issues #264 and #266). Their histories are about 50 KB each, and
 * every one is converted on the way in. Holding too many of them at once ran out of memory on phones.
 */
class OldFormatPuzzlesImportTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
    private val puzzleCount = 500

    @Test
    fun `import of many played version 4 puzzles uses little memory and keeps their undo history`() {
        val board = SudokuBoard.fromString(puzzle, false)
        val history = XmlFixtures.solveWithFullMarksHistory(board, solution)
        val cellsData = board.serialize(SudokuBoard.DATA_VERSION_4)

        val driver = createTestDriver()
        val file = File.createTempFile("old-format", ".opensudoku")
        try {
            file.bufferedWriter().use { out ->
                val games = (0..<puzzleCount).asSequence().map { n ->
                    XmlFixtures.Game(
                        cellsData, history,
                        "created" to 1000 + n, "state" to SudokuGame.GAME_STATE_COMPLETED, "time" to 600_000, "last_played" to 1_700_000_000_000L + n
                    )
                }
                XmlFixtures.write(out, listOf("Old Folder" to games.asIterable()))
            }
            val repository = SqlDelightSudokuRepository(driver)
            val source = repository.openImportFile(ImportFile(file.path, file.name, file.length()))
            source.puzzleCount shouldBe puzzleCount

            val memoryBefore = liveMemory()
            var peakMemory = memoryBefore
            val measuredSource = object : PuzzleImportSource by source {
                override fun <T> usePuzzles(block: (Sequence<ParsedPuzzle>) -> T): T = source.usePuzzles { puzzles ->
                    block(puzzles.onEachIndexed { index, _ -> if (index % 50 == 49) peakMemory = maxOf(peakMemory, liveMemory()) })
                }
            }
            repository.importPuzzles(measuredSource, importStrategy = ImportStrategy.SYNCHRONIZE).totalProcessed shouldBe puzzleCount
            val usedMegabytes = (peakMemory - memoryBefore) / MB
            println("Import memory: $usedMegabytes MB")
            usedMegabytes shouldBeLessThan MAX_IMPORT_MEMORY_MB

            val game = repository.getPuzzle(1L)!!
            game.board.cells.flatten().joinToString("") { it.value.toString() } shouldBe solution
            while (game.hasSomethingToUndo()) game.undo()
            game.board.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
        } finally {
            file.delete()
            driver.close()
        }
    }

    private fun liveMemory(): Long {
        System.gc()
        return Runtime.getRuntime().run { totalMemory() - freeMemory() }
    }

    private companion object {
        const val MB = 1024L * 1024L
        const val MAX_IMPORT_MEMORY_MB = 40L
    }
}
