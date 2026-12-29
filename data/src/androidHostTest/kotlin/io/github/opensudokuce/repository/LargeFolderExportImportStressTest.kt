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
import io.github.opensudokuce.backup.BackupContent
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.db.openTestBackup
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import java.io.File
import java.util.zip.GZIPOutputStream
import kotlin.concurrent.thread
import kotlin.test.Test

/**
 * One-off stress check for issue #253: export a 400,000-puzzle folder to a backup as the app does,
 * then import the file back with the Sync strategy.
 *
 * Takes minutes, so it only runs when OPENSUDOKU_STRESS_TEST=1 is set:
 * OPENSUDOKU_STRESS_TEST=1 ./gradlew :data:testAndroidHostTest --tests '*LargeFolderExportImportStressTest*'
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
        val repository = SqlDelightSudokuRepository(driver, ::openTestBackup)
        val exportFile = File.createTempFile("stress-export", ".opensudokuce")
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
            val ids = (1L..total).toList() // a new database numbers its puzzles from 1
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

            // 3. Export the folder as the app does.
            heap.phase("export") {
                repository.exportBackup(exportFile.path, BackupContent.Folder(folder.id), "test")
            }
            println("Export file size: ${exportFile.length() / MB} MB")

            // 4. Make the database older than the backup: reset the played puzzles, delete some.
            inProgressIds.forEach { repository.resetPuzzle(it) }
            val deletedIds = ids.takeLast(deletedCount)
            deletedIds.forEach { repository.deletePuzzle(it) }

            // 5. Import the file with Sync, as the app does: checked for the dialog, then imported.
            val importFile = ImportFile(exportFile.absolutePath, exportFile.name, exportFile.length())
            lateinit var source: PuzzleImportSource
            heap.phase("check for import dialog") {
                source = repository.openImportFile(importFile)
                source.puzzleCount shouldBe total
                source.hasFolderNames shouldBe true
            }
            heap.phase("sync import (same DB)") {
                val result = repository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                result.totalProcessed shouldBe total
                result.importedCount shouldBe deletedCount
                result.updatedCount shouldBe inProgressIds.size // only these have newer progress in the file
            }
            repository.getFolderList().size shouldBe 1
            repository.countPuzzlesForFolder(folder.id) shouldBe total.toLong()
            assertProgressRestored(repository, inProgressIds, movedCells)

            // 6. Restore the backup on a fresh database (e.g. a new phone).
            val freshDriver = createTestDriver()
            try {
                val freshRepository = SqlDelightSudokuRepository(freshDriver, ::openTestBackup)
                heap.phase("sync import (fresh DB)") {
                    val result = freshRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                    result.importedCount shouldBe total
                }
                val restoredFolder = freshRepository.getFolderInfoByName(folder.name)!!
                freshRepository.countPuzzlesForFolder(restoredFolder.id) shouldBe total.toLong()
                freshRepository.countPuzzlesForFolder(restoredFolder.id, PuzzleStatusFilter.PLAYING) shouldBe inProgressIds.size.toLong()
            } finally {
                freshDriver.close()
            }
        } finally {
            heap.stop()
            exportFile.delete()
            driver.close()
        }
    }

    /** A file of the original Open Sudoku, every tenth puzzle played. */
    @Test
    fun import400kPuzzlesOfTheOriginalApp() {
        if (System.getenv("OPENSUDOKU_STRESS_TEST") != "1") {
            println("LargeFolderExportImportStressTest skipped (set OPENSUDOKU_STRESS_TEST=1 to run)")
            return
        }
        val heap = HeapSampler()
        val driver = createTestDriver()
        val file = File.createTempFile("stress-original", ".opensudoku")
        try {
            GZIPOutputStream(file.outputStream()).bufferedWriter().use { out ->
                out.write("""{"format":"opensudoku","version":4,"folders":[{"name":"Stress Folder","puzzles":[""")
                for (i in 0 until total) {
                    if (i > 0) out.write(",")
                    out.write("""{"givens":"${generatePuzzle(i)}","created":"2026-01-01T00:00:00Z"""")
                    if (i % 10 == 0) {
                        out.write(""","game":{"state":"playing","timeMs":$i,"entries":"0010${"0".repeat(77)}","history":{"moves":[""")
                        out.write((1..100).joinToString(",") { """{"do":"begin"},{"do":"marks","cell":"r1c4","marks":[${it % 9 + 1}],"was":[]}""" })
                        out.write("""]}}""")
                    }
                    out.write("}")
                }
                out.write("]}]}")
            }
            println("Import file size: ${file.length() / MB} MB")
            val repository = SqlDelightSudokuRepository(driver, ::openTestBackup)
            lateinit var source: PuzzleImportSource
            heap.phase("check of an original file for import dialog") {
                source = repository.openImportFile(ImportFile(file.path, file.name, file.length()))
                source.puzzleCount shouldBe total
            }
            heap.phase("import of an original file") {
                repository.importPuzzles(source, importStrategy = ImportStrategy.SYNCHRONIZE).importedCount shouldBe total
            }
        } finally {
            heap.stop()
            file.delete()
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
