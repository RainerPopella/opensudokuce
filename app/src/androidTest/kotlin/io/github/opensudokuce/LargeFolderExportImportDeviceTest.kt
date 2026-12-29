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

package io.github.opensudokuce

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import io.github.opensudokuce.backup.BackupContent
import io.github.opensudokuce.db.AndroidDatabaseDriverFactory
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.platform.copyToImportCache
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import java.io.File
import kotlin.concurrent.thread

/**
 * One-off device check for issues #253 and #264: export a 400,000-puzzle folder and import it back with Sync,
 * on Android SQLite and within the app's real heap limit, through the same code paths as the app.
 * Also imports an XML file of an older version with long undo histories (#264).
 * Uses its own database name, so the app's puzzles are not touched.
 *
 * Takes minutes, so it only runs when asked for:
 * ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.stress=true \
 *     -Pandroid.testInstrumentationRunnerArguments.class=io.github.opensudokuce.LargeFolderExportImportDeviceTest
 */
@RunWith(AndroidJUnit4::class)
class LargeFolderExportImportDeviceTest {

    private val total = 400_000
    private val inProgressEvery = 1000
    private val deletedCount = 100
    private val longHistoryStart = 200_001
    private val longHistoryCount = 2000
    private val basePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Test
    fun export400kPuzzlesAndSyncImport() {
        assumeTrue(
            "Set instrumentation argument stress=true to run",
            InstrumentationRegistry.getArguments().getString("stress") == "true"
        )
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val heap = HeapSampler()
        log("Max heap: ${Runtime.getRuntime().maxMemory() / MB} MB")

        val dbName = "stress-test-253"
        val freshDbName = "stress-test-253-fresh"
        context.deleteDatabase(dbName)
        context.deleteDatabase(freshDbName)
        val factory = AndroidDatabaseDriverFactory(context, dbName)
        val driver = factory.createDriver()
        val repository = SqlDelightSudokuRepository(driver, factory::openBackup)
        val exportFile = File(context.cacheDir, "stress-export.opensudokuce")
        try {
            // 1. Fill a folder with 400K distinct puzzles, in batches to stay within the device heap.
            val folder = repository.insertFolder("Stress Folder", 1000L)
            heap.phase("seed") {
                for (start in 0 until total step 20_000) {
                    val sdm = buildString {
                        for (i in start until minOf(total, start + 20_000)) appendLine(generatePuzzle(i))
                    }
                    repository.batchInsertPuzzles(targetFolderId = folder.id, puzzles = SudokuImportExport.parse(sdm))
                }
            }
            assertEquals(total.toLong(), repository.countPuzzlesForFolder(folder.id))

            // 2. Put some puzzles in progress, with an undoable move.
            val ids = (1L..total).toList() // a new database numbers its puzzles from 1
            val inProgressIds = ids.filterIndexed { index, _ -> index % inProgressEvery == 0 }
            val longHistoryIds = (ids.subList(longHistoryStart, longHistoryStart + longHistoryCount)) - inProgressIds.toSet()
            val lastIds = ids.takeLast(deletedCount)
            val movedCells = mutableMapOf<Long, Pair<Int, Int>>()
            heap.phase("play") {
                for ((n, id) in inProgressIds.withIndex()) {
                    val game = repository.getPuzzle(id)!!
                    val cell = game.board.cells.flatten().first { it.isEditable && it.value == 0 }
                    game.setCellValue(cell, 1 + n % 9, true)
                    game.state = SudokuGame.GAME_STATE_PLAYING
                    game.playingDuration = 60_000L + n
                    game.lastPlayed = 1_700_000_000_000L + n
                    repository.updatePuzzle(game)
                    movedCells[id] = cell.rowIndex to cell.columnIndex
                }
            }

            // 2b. Play consecutive puzzles almost to the end with all pencil marks filled in.
            heap.phase("play long histories") {
                for ((n, id) in longHistoryIds.withIndex()) {
                    val game = repository.getPuzzle(id)!!
                    game.board.solutionCount
                    game.fillInMarksWithAllValuesManual()
                    val emptyCells = game.board.cells.flatten().filter { it.isEditable && it.value == 0 }
                    for (cell in emptyCells.dropLast(1)) game.setCellValue(cell, cell.solution, true)
                    game.state = SudokuGame.GAME_STATE_PLAYING
                    game.playingDuration = 600_000L + n
                    game.lastPlayed = 1_710_000_000_000L + n
                    repository.updatePuzzle(game)
                }
            }

            // 3. Export the folder as the app does.
            heap.phase("export") {
                repository.exportBackup(exportFile.path, BackupContent.Folder(folder.id), "test")
            }
            log("Export file size: ${exportFile.length() / MB} MB")

            // 4. Make the database older than the backup: reset the played puzzles, delete some.
            inProgressIds.forEach { repository.resetPuzzle(it) }
            lastIds.forEach { repository.deletePuzzle(it) }

            // 5. Import with Sync as the app does: copy into the import cache, check, import.
            lateinit var source: PuzzleImportSource
            heap.phase("copy + check for import dialog") {
                val importFile = copyToImportCache(context, exportFile.inputStream(), "stress-import.tmp", exportFile.name)
                source = repository.openImportFile(importFile)
                assertEquals(total, source.puzzleCount)
                assertTrue(source.hasFolderNames)
            }
            heap.phase("sync import (same DB)") {
                val result = repository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                assertEquals(total, result.totalProcessed)
                assertEquals(deletedCount, result.importedCount)
                assertEquals(inProgressIds.size, result.updatedCount) // only these have newer progress in the file
            }
            assertEquals(1, repository.getFolderList().size)
            assertEquals(total.toLong(), repository.countPuzzlesForFolder(folder.id))
            for ((n, id) in inProgressIds.withIndex()) {
                val game = repository.getPuzzle(id)!!
                assertEquals(SudokuGame.GAME_STATE_PLAYING, game.state)
                assertEquals(60_000L + n, game.playingDuration)
                val (row, col) = movedCells.getValue(id)
                assertEquals(1 + n % 9, game.board.getCell(row, col).value)
                assertTrue(game.hasSomethingToUndo())
                game.undo()
                assertEquals(0, game.board.getCell(row, col).value)
            }

            // A long history survives export and import, and undoes back to the empty puzzle.
            val longHistoryGame = repository.getPuzzle(longHistoryIds.first())!!
            while (longHistoryGame.hasSomethingToUndo()) longHistoryGame.undo()
            for (cell in longHistoryGame.board.cells.flatten().filter { it.isEditable }) {
                assertEquals(0, cell.value)
                assertTrue(cell.primaryMarks.isEmpty)
            }

            // 6. Restore the backup on a fresh database (e.g. a new phone).
            val freshDriver = AndroidDatabaseDriverFactory(context, freshDbName).createDriver()
            try {
                val freshRepository = SqlDelightSudokuRepository(freshDriver, factory::openBackup)
                heap.phase("sync import (fresh DB)") {
                    val result = freshRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                    assertEquals(total, result.importedCount)
                }
                val restoredFolder = freshRepository.getFolderInfoByName(folder.name)!!
                assertEquals(total.toLong(), freshRepository.countPuzzlesForFolder(restoredFolder.id))
                assertEquals(
                    (inProgressIds.size + longHistoryIds.size).toLong(),
                    freshRepository.countPuzzlesForFolder(restoredFolder.id, PuzzleStatusFilter.PLAYING)
                )

                // 7. A text file of an older version, with histories that list the marks of all 81 cells (issue #264).
                val xmlFile = File(context.cacheDir, "stress-import.tmp")
                heap.phase("write XML file") { writeXmlWithLongHistories(xmlFile) }
                log("XML file size: ${xmlFile.length() / MB} MB")
                heap.phase("XML import") {
                    val xmlSource = freshRepository.openImportFile(ImportFile(xmlFile.path, xmlFile.name, xmlFile.length()))
                    try {
                        val result = freshRepository.importPuzzles(source = xmlSource, importStrategy = ImportStrategy.SYNCHRONIZE)
                        assertEquals(longHistoryCount, result.importedCount)
                    } finally {
                        xmlSource.dispose()
                    }
                }
            } finally {
                freshDriver.close()
            }
            source.dispose()
        } finally {
            heap.stop()
            exportFile.delete()
            driver.close()
            context.deleteDatabase(dbName)
            context.deleteDatabase(freshDbName)
        }
    }

    /** Solved puzzles of a folder "Old", each with a history of about 50 KB. */
    private fun writeXmlWithLongHistories(file: File) = file.bufferedWriter().use { out ->
        out.append("<opensudoku version=\"3\"><folder name=\"Old\" created=\"1000\">\n")
        repeat(longHistoryCount) { n ->
            val board = SudokuBoard.fromString(generatePuzzle(n), false)
            board.solutionCount
            val cells = board.cells.flatten()
            fun allMarks(marks: (Cell) -> CellMarks) = buildString {
                append("81|")
                for (cell in cells) {
                    append(cell.rowIndex).append('|').append(cell.columnIndex).append('|')
                    marks(cell).serialize(this)
                }
            }
            val commands = StringBuilder()
            var count = 0
            board.fillInPrimaryMarks()
            for (cell in cells.filter { it.value == 0 }) {
                commands.append("c0|c6|").append(allMarks { it.primaryMarks }).append(allMarks { it.secondaryMarks })
                    .append("${cell.rowIndex}|${cell.columnIndex}|${cell.solution}|0|")
                board.removeMarksForChangedCell(cell, cell.solution)
                cell.primaryMarks = CellMarks.EMPTY
                cell.value = cell.solution
                count += 2
            }
            out.append("<game created=\"$n\" state=\"2\" time=\"600000\" last_played=\"1700000000000\" cells_data=\"")
                .append(board.serialize().replace("\n", "&#10;"))
                .append("\" command_stack=\"$count|").append(commands).append("\" />\n")
        }
        out.append("</folder></opensudoku>\n")
    }

    /** Distinct valid puzzles: the base puzzle (or its transpose) with digits relabelled by the i-th permutation. */
    private fun generatePuzzle(index: Int): String {
        val permutationCount = 362_880
        val source = if (index < permutationCount) basePuzzle else transpose(basePuzzle)
        val mapping = permutation(index % permutationCount)
        val sb = StringBuilder(81)
        for (ch in source) {
            sb.append(if (ch == '0') '0' else ('0' + mapping[ch - '1']))
        }
        return sb.toString()
    }

    private fun permutation(rank: Int): IntArray {
        val digits = (1..9).toMutableList()
        val result = IntArray(9)
        var r = rank
        var factorial = 40_320 // 8!
        for (i in 0 until 9) {
            val pick = r / factorial
            r %= factorial
            result[i] = digits.removeAt(pick)
            if (i < 8) factorial /= (8 - i)
        }
        return result
    }

    private fun transpose(puzzle: String): String =
        buildString(81) { for (c in 0 until 9) for (r in 0 until 9) append(puzzle[r * 9 + c]) }

    private fun log(message: String) {
        Log.i(TAG, message)
        println("$TAG: $message")
    }

    private inner class HeapSampler {
        @Volatile private var peak = 0L
        @Volatile private var running = true
        private val runtime = Runtime.getRuntime()
        private val sampler = thread(isDaemon = true) {
            while (running) {
                val used = runtime.totalMemory() - runtime.freeMemory()
                if (used > peak) peak = used
                Thread.sleep(20)
            }
        }

        fun phase(name: String, block: () -> Unit) {
            System.gc()
            peak = 0L
            val start = System.nanoTime()
            block()
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            log("Phase '$name': %.1f s, peak heap %d MB".format(seconds, peak / MB))
        }

        fun stop() {
            running = false
            sampler.join()
        }
    }

    private companion object {
        const val TAG = "StressTest253"
        const val MB = 1024L * 1024L
    }
}
