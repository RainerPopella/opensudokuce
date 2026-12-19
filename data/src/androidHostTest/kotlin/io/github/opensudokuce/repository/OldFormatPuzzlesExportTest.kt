/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.repository

import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.FilePuzzleImportSource
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import java.io.File
import kotlin.test.Test

/**
 * Export of played puzzles saved by OpenSudoku 4.x (issues #264 and #266). Their board data is older than the current
 * version, so export cannot copy the rows verbatim: it builds the board and the undo history of every such puzzle.
 * Holding too many of them at once ran out of memory on phones.
 */
class OldFormatPuzzlesExportTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
    private val puzzleCount = 500

    @Test
    fun `export of many played version 4 puzzles uses little memory and keeps their undo history`() {
        val board = SudokuBoard.fromString(puzzle, false)
        val history = playWithFullHistory(board)
        val cellsData = board.serialize(SudokuBoard.DATA_VERSION_4)

        val driver = createTestDriver()
        val restoredDriver = createTestDriver()
        val exportFile = File.createTempFile("old-format-export", ".opensudoku")
        try {
            val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
            val folder = repository.insertFolder("Old Folder", 1000L)
            repeat(puzzleCount) { n ->
                driver.execute(
                    null,
                    "INSERT INTO puzzles(folder_id, created, state, time, last_played, original_values, cells_data, command_stack) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    8
                ) {
                    bindLong(0, folder.id)
                    bindLong(1, n.toLong())
                    bindLong(2, SudokuGame.GAME_STATE_COMPLETED.toLong())
                    bindLong(3, 600_000L)
                    bindLong(4, 1_700_000_000_000L + n)
                    bindString(5, puzzle)
                    bindString(6, cellsData)
                    bindString(7, history)
                }
            }

            val memoryBefore = liveMemory()
            var peakMemory = memoryBefore
            var exportedCount = 0
            exportFile.bufferedWriter(Charsets.UTF_8).use { out ->
                val games = repository.getPuzzlesForFolderSequence(folder.id).onEach {
                    exportedCount++
                    if (exportedCount % 50 == 0) peakMemory = maxOf(peakMemory, liveMemory())
                }
                SudokuImportExport.exportToXmlTo(folder.name, games.asIterable(), out)
            }
            exportedCount shouldBe puzzleCount
            val usedMegabytes = (peakMemory - memoryBefore) / MB
            println("Export memory: $usedMegabytes MB")
            usedMegabytes shouldBeLessThan MAX_EXPORT_MEMORY_MB

            val restoredRepository = SqlDelightSudokuRepository(OpenSudokuDatabase(restoredDriver))
            val source = FilePuzzleImportSource.scan(ImportFile(exportFile.absolutePath, exportFile.name, exportFile.length()))
            source.puzzleCount shouldBe puzzleCount
            restoredRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
            val restoredFolder = restoredRepository.getFolderInfoByName(folder.name)!!
            val restored = restoredRepository.getPuzzlesForFolderSequence(restoredFolder.id).first()
            values(restored.board) shouldBe solution
            while (restored.hasSomethingToUndo()) restored.undo()
            restored.board.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
        } finally {
            exportFile.delete()
            driver.close()
            restoredDriver.close()
        }
    }

    /** Solves [board] and returns its undo history in the form that lists the marks of all 81 cells for every move. */
    private fun playWithFullHistory(board: SudokuBoard): String {
        val commands = StringBuilder()
        var count = 0
        val cells = board.cells.flatten()
        fun appendAllMarks() {
            for (marks in listOf<(Int) -> CellMarks>({ cells[it].primaryMarks }, { cells[it].secondaryMarks })) {
                commands.append("81|")
                cells.forEachIndexed { index, cell ->
                    commands.append("${cell.rowIndex}|${cell.columnIndex}|")
                    marks(index).serialize(commands)
                }
            }
        }

        commands.append("c0|c3|")
        appendAllMarks()
        board.fillInPrimaryMarks()
        count += 2
        cells.forEachIndexed { index, cell ->
            if (cell.value == 0) {
                val digit = solution[index].digitToInt()
                commands.append("c0|c6|")
                appendAllMarks()
                commands.append("${cell.rowIndex}|${cell.columnIndex}|$digit|0|")
                board.removeMarksForChangedCell(cell, digit)
                cell.primaryMarks = CellMarks.EMPTY
                cell.secondaryMarks = CellMarks.EMPTY
                cell.value = digit
                count += 2
            }
        }
        return "$count|$commands"
    }

    private fun values(board: SudokuBoard): String = board.cells.flatten().joinToString("") { it.value.toString() }

    private fun liveMemory(): Long {
        System.gc()
        return Runtime.getRuntime().run { totalMemory() - freeMemory() }
    }

    private companion object {
        const val MB = 1024L * 1024L
        const val MAX_EXPORT_MEMORY_MB = 40L
    }
}
