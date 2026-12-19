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

import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.FilePuzzleImportSource
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import java.io.File
import kotlin.concurrent.thread
import kotlin.test.Test

/**
 * One-off stress check for issue #253: export a 400,000-puzzle folder through the same streaming path as the app,
 * then import the file back with the Sync strategy.
 *
 * The file is imported the way the app does it: a counting pass, then a streamed import in chunks.
 *
 * Takes minutes, so it only runs when OPENSUDOKU_STRESS_TEST=1 is set:
 * OPENSUDOKU_STRESS_TEST=1 ./gradlew :shared:testAndroidHostTest --tests '*LargeFolderExportImportStressTest*'
 */
class LargeFolderExportImportStressTest {

    private val total = 400_000
    private val inProgressEvery = 1000
    private val deletedCount = 100
    private val basePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Test
    fun export400kPuzzlesAndSyncImport() {
        if (System.getenv("OPENSUDOKU_STRESS_TEST") != "1") {
            println("LargeFolderExportImportStressTest skipped (set OPENSUDOKU_STRESS_TEST=1 to run)")
            return
        }
        val heap = HeapSampler()
        println("Max heap: ${Runtime.getRuntime().maxMemory() / MB} MB")

        val driver = createTestDriver()
        val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
        val exportFile = File.createTempFile("stress-export", ".opensudoku")
        try {
            // 1. Fill a folder with 400K distinct puzzles.
            val folder = repository.insertFolder("Stress Folder", 1000L)
            heap.phase("seed") {
                val sdm = buildString(total * 83) {
                    for (i in 0 until total) appendLine(generatePuzzle(i))
                }
                val parsed = SudokuImportExport.parse(sdm)
                parsed.size shouldBe total
                val result = repository.batchInsertPuzzles(targetFolderId = folder.id, puzzles = parsed)
                result.importedCount shouldBe total
            }
            repository.countPuzzlesForFolder(folder.id) shouldBe total.toLong()

            // 2. Put some puzzles in progress, with an undoable move.
            val ids = repository.getPuzzlesForFolderSequence(folder.id).map { it.id }.toList()
            ids.size shouldBe total
            val inProgressIds = ids.filterIndexed { index, _ -> index % inProgressEvery == 0 }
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
            println("Export file size: ${exportFile.length() / MB} MB")

            // 4. Make the database older than the backup: reset the played puzzles, delete some.
            inProgressIds.forEach { repository.resetPuzzle(it) }
            val deletedIds = ids.takeLast(deletedCount)
            deletedIds.forEach { repository.deletePuzzle(it) }

            // 5. Import the file with Sync, as the app does: a counting pass for the dialog, then a streamed import.
            val importFile = ImportFile(exportFile.absolutePath, exportFile.name, exportFile.length())
            lateinit var source: FilePuzzleImportSource
            heap.phase("scan for import dialog") {
                source = FilePuzzleImportSource.scan(importFile)
                source.puzzleCount shouldBe total
                source.hasFolderNames shouldBe true
            }
            heap.phase("sync import (same DB)") {
                val result = repository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                result.totalProcessed shouldBe total
                result.importedCount shouldBe deletedCount
                result.updatedCount shouldBe total - deletedCount
            }
            repository.getFolderList().size shouldBe 1
            repository.countPuzzlesForFolder(folder.id) shouldBe total.toLong()
            assertProgressRestored(repository, inProgressIds, movedCells)

            // 6. Restore the backup on a fresh database (e.g. a new phone).
            val freshDriver = createTestDriver()
            try {
                val freshRepository = SqlDelightSudokuRepository(OpenSudokuDatabase(freshDriver))
                heap.phase("sync import (fresh DB)") {
                    val result = freshRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                    result.importedCount shouldBe total
                }
                val restoredFolder = freshRepository.getFolderInfoByName(folder.name)!!
                freshRepository.countPuzzlesForFolder(restoredFolder.id) shouldBe total.toLong()
                val restored = freshRepository.getPuzzlesForFolderSequence(restoredFolder.id)
                    .filter { it.state == SudokuGame.GAME_STATE_PLAYING }
                    .count()
                restored shouldBe inProgressIds.size
            } finally {
                freshDriver.close()
            }
        } finally {
            heap.stop()
            exportFile.delete()
            driver.close()
        }
    }

    private fun assertProgressRestored(
        repository: SudokuRepository,
        inProgressIds: List<Long>,
        movedCells: Map<Long, Pair<Int, Int>>
    ) {
        for ((n, id) in inProgressIds.withIndex()) {
            val game = repository.getPuzzle(id)!!
            game.state shouldBe SudokuGame.GAME_STATE_PLAYING
            game.playingDuration shouldBe 60_000L + n
            val (row, col) = movedCells.getValue(id)
            game.board.getCell(row, col).value shouldBe 1 + n % 9
            game.hasSomethingToUndo() shouldBe true
            game.undo()
            game.board.getCell(row, col).value shouldBe 0
        }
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

    private class HeapSampler {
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
            println("Phase '$name': %.1f s, peak heap %d MB".format(seconds, peak / MB))
        }

        fun stop() {
            running = false
            sampler.join()
        }
    }

    private companion object {
        const val MB = 1024L * 1024L
    }
}
