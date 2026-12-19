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
import io.github.opensudokuce.db.AndroidDatabaseDriverFactory
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.FilePuzzleImportSource
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.platform.copyToImportCache
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import java.io.File
import kotlin.concurrent.thread

/**
 * One-off device check for issues #253 and #264: export a 400,000-puzzle folder and import it back with Sync,
 * on Android SQLite and within the app's real heap limit, through the same code paths as the app.
 * A run of consecutive puzzles is played with long undo histories, so whole export chunks are large (#264).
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
        val driver = AndroidDatabaseDriverFactory(context, dbName).createDriver()
        val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
        val exportFile = File(context.cacheDir, "stress-export.opensudoku")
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
            val inProgressIds = mutableListOf<Long>()
            val longHistoryIds = mutableListOf<Long>()
            val lastIds = ArrayDeque<Long>()
            repository.getPuzzlesForFolderSequence(folder.id).forEachIndexed { index, game ->
                if (index % inProgressEvery == 0) inProgressIds.add(game.id)
                else if (index - longHistoryStart in 0 until longHistoryCount) longHistoryIds.add(game.id)
                lastIds.addLast(game.id)
                if (lastIds.size > deletedCount) lastIds.removeFirst()
            }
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

            // 2b. Play consecutive puzzles almost to the end with all pencil marks filled in, and store their
            // histories the way versions before issue #260 saved them: every value entry lists the marks of all
            // 81 cells. Such rows stay in users' databases until they are compacted, so whole export chunks
            // can still be this large (issue #264).
            var historyChars = 0L
            heap.phase("play long histories") {
                for ((n, id) in longHistoryIds.withIndex()) {
                    val game = repository.getPuzzle(id)!!
                    game.board.solutionCount
                    game.fillInMarksWithAllValuesManual()
                    val start = game.commandStack.serialize()
                    var commandCount = start.substringBefore('|').toInt()
                    val legacyCommands = StringBuilder(start.substringAfter('|'))
                    val emptyCells = game.board.cells.flatten().filter { it.isEditable && it.value == 0 }
                    for (cell in emptyCells.dropLast(1)) {
                        val primaryBefore = allCellMarks(game) { it.primaryMarks }
                        val secondaryBefore = allCellMarks(game) { it.secondaryMarks }
                        game.setCellValue(cell, cell.solution, true)
                        val stack = game.commandStack.serialize()
                        legacyCommands.append("c0|")
                            .append(legacyValueEntry(stack.substring(stack.lastIndexOf("|c6|") + 1), primaryBefore, secondaryBefore))
                        commandCount += 2
                    }
                    game.state = SudokuGame.GAME_STATE_PLAYING
                    game.playingDuration = 600_000L + n
                    game.lastPlayed = 1_710_000_000_000L + n
                    repository.updatePuzzle(game)
                    val legacyHistory = "$commandCount|$legacyCommands"
                    assertTrue(repository.updateCommandStackIfUnchanged(id, game.commandStack.serialize(), legacyHistory))
                    historyChars += legacyHistory.length
                }
            }
            log("Long undo history: %d KB per puzzle".format(historyChars / longHistoryIds.size / 1024))

            // 3. Export exactly as the app does: chunked sequence streamed into a buffered file writer.
            heap.phase("export") {
                exportFile.bufferedWriter(Charsets.UTF_8).use { out ->
                    SudokuImportExport.exportToXmlTo(
                        folder.name,
                        repository.getPuzzlesForFolderSequence(folder.id).asIterable(),
                        out
                    )
                }
            }
            log("Export file size: ${exportFile.length() / MB} MB")

            // 4. Make the database older than the backup: reset the played puzzles, delete some.
            inProgressIds.forEach { repository.resetPuzzle(it) }
            lastIds.forEach { repository.deletePuzzle(it) }

            // 5. Import with Sync as the app does: copy into the import cache, counting pass, streamed import.
            lateinit var source: FilePuzzleImportSource
            heap.phase("copy + scan for import dialog") {
                val importFile = copyToImportCache(context, exportFile.inputStream(), "stress-import.tmp", exportFile.name)
                source = FilePuzzleImportSource.scan(importFile)
                assertEquals(total, source.puzzleCount)
                assertTrue(source.hasFolderNames)
            }
            heap.phase("sync import (same DB)") {
                val result = repository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                assertEquals(total, result.totalProcessed)
                assertEquals(deletedCount, result.importedCount)
                assertEquals(total - deletedCount, result.updatedCount)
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

            // An old-format history survives export and import, and undoes back to the empty puzzle.
            val longHistoryGame = repository.getPuzzle(longHistoryIds.first())!!
            while (longHistoryGame.hasSomethingToUndo()) longHistoryGame.undo()
            for (cell in longHistoryGame.board.cells.flatten().filter { it.isEditable }) {
                assertEquals(0, cell.value)
                assertTrue(cell.primaryMarks.isEmpty)
            }

            // 6. Restore the backup on a fresh database (e.g. a new phone).
            val freshDriver = AndroidDatabaseDriverFactory(context, freshDbName).createDriver()
            try {
                val freshRepository = SqlDelightSudokuRepository(OpenSudokuDatabase(freshDriver))
                heap.phase("sync import (fresh DB)") {
                    val result = freshRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                    assertEquals(total, result.importedCount)
                }
                val restoredFolder = freshRepository.getFolderInfoByName(folder.name)!!
                assertEquals(total.toLong(), freshRepository.countPuzzlesForFolder(restoredFolder.id))
                val restoredInProgress = freshRepository.getPuzzlesForFolderSequence(restoredFolder.id)
                    .count { it.state == SudokuGame.GAME_STATE_PLAYING }
                assertEquals(inProgressIds.size + longHistoryIds.size, restoredInProgress)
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

    /** `row|col|marks|` entries for all 81 cells. */
    private fun allCellMarks(game: SudokuGame, marks: (Cell) -> CellMarks): String = buildString {
        for (cell in game.board.cells.flatten()) {
            append(cell.rowIndex).append('|').append(cell.columnIndex).append('|')
            marks(cell).serialize(this)
        }
    }

    /** Turns a value entry ([compactC6], as stored now) into the old form that lists the marks of all 81 cells. */
    private fun legacyValueEntry(compactC6: String, primaryBefore: String, secondaryBefore: String): String {
        val tokens = compactC6.split('|')
        var i = 1
        i += 1 + 3 * tokens[i].toInt()
        i += 1 + 3 * tokens[i].toInt()
        return "c6|81|${primaryBefore}81|$secondaryBefore" + tokens.subList(i, tokens.size).joinToString("|")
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
