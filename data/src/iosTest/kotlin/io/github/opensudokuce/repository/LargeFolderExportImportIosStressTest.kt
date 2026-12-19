/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026-2026 by Open Sudoku authors.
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

import co.touchlab.sqliter.DatabaseFileContext
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import io.github.opensudokuce.db.IosDatabaseDriverFactory
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.FilePuzzleImportSource
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.platform.copyUrlToImportCache
import io.github.opensudokuce.platform.deleteFileQuietly
import io.github.opensudokuce.platform.writeStreamedFile
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.posix.RUSAGE_SELF
import platform.posix.getenv
import platform.posix.getrusage
import platform.posix.rusage
import kotlin.test.Test
import kotlin.time.TimeSource

/**
 * One-off iOS check for issue #253: export a 400,000-puzzle folder and import it back with Sync, on the native SQLite
 * driver, with the app's own iOS file writer, import-cache copy and file reader.
 * Uses its own database names, so no app data is touched.
 *
 * Takes minutes, so it only runs when asked for (simctl passes SIMCTL_CHILD_* variables to the test process):
 * SIMCTL_CHILD_OPENSUDOKU_STRESS_TEST=1 ./gradlew :shared:iosSimulatorArm64Test --tests '*LargeFolderExportImportIosStressTest*'
 */
@OptIn(ExperimentalForeignApi::class)
class LargeFolderExportImportIosStressTest {

    private val total = 400_000
    private val inProgressEvery = 1000
    private val deletedCount = 100
    private val basePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Test
    fun export400kPuzzlesAndSyncImport() {
        if (getenv("OPENSUDOKU_STRESS_TEST")?.toKString() != "1") {
            println("LargeFolderExportImportIosStressTest skipped (set SIMCTL_CHILD_OPENSUDOKU_STRESS_TEST=1 to run)")
            return
        }

        val dbName = "stress-test-253.db"
        val freshDbName = "stress-test-253-fresh.db"
        deleteDatabases(dbName, freshDbName)
        val driver = IosDatabaseDriverFactory(dbName).createDriver()
        val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
        val exportPath = NSTemporaryDirectory() + "stress-export.opensudoku"
        try {
            // 1. Fill a folder with 400K distinct puzzles, in batches.
            val folder = repository.insertFolder("Stress Folder", 1000L)
            phase("seed") {
                for (start in 0 until total step 20_000) {
                    val sdm = buildString {
                        for (i in start until minOf(total, start + 20_000)) appendLine(generatePuzzle(i))
                    }
                    repository.batchInsertPuzzles(targetFolderId = folder.id, puzzles = SudokuImportExport.parse(sdm))
                }
            }
            repository.countPuzzlesForFolder(folder.id) shouldBe total.toLong()

            // 2. Put some puzzles in progress, with an undoable move.
            val inProgressIds = mutableListOf<Long>()
            val lastIds = ArrayDeque<Long>()
            repository.getPuzzlesForFolderSequence(folder.id).forEachIndexed { index, game ->
                if (index % inProgressEvery == 0) inProgressIds.add(game.id)
                lastIds.addLast(game.id)
                if (lastIds.size > deletedCount) lastIds.removeFirst()
            }
            val movedCells = mutableMapOf<Long, Pair<Int, Int>>()
            phase("play") {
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

            // 3. Export with the app's iOS streamed file writer.
            var exportBytes = 0L
            phase("export") {
                exportBytes = writeStreamedFile(exportPath) { out ->
                    SudokuImportExport.exportToXmlTo(
                        folder.name,
                        repository.getPuzzlesForFolderSequence(folder.id).asIterable(),
                        out
                    )
                }
            }
            println("Export file size: ${exportBytes / MB} MB")

            // 4. Make the database older than the backup: reset the played puzzles, delete some.
            inProgressIds.forEach { repository.resetPuzzle(it) }
            lastIds.forEach { repository.deletePuzzle(it) }

            // 5. Import with Sync as the app does: copy into the import cache, counting pass, streamed import.
            lateinit var source: FilePuzzleImportSource
            phase("copy + scan for import dialog") {
                val importFile = copyUrlToImportCache(
                    NSURL.fileURLWithPath(exportPath), "stress-import.tmp", "stress-export.opensudoku"
                )!!
                source = FilePuzzleImportSource.scan(importFile)
                source.puzzleCount shouldBe total
                source.hasFolderNames shouldBe true
            }
            phase("sync import (same DB)") {
                val result = repository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                result.totalProcessed shouldBe total
                result.importedCount shouldBe deletedCount
                result.updatedCount shouldBe total - deletedCount
            }
            repository.getFolderList().size shouldBe 1
            repository.countPuzzlesForFolder(folder.id) shouldBe total.toLong()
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

            // 6. Restore the backup on a fresh database (e.g. a new phone).
            val freshDriver = IosDatabaseDriverFactory(freshDbName).createDriver()
            try {
                val freshRepository = SqlDelightSudokuRepository(OpenSudokuDatabase(freshDriver))
                phase("sync import (fresh DB)") {
                    val result = freshRepository.importPuzzles(source = source, importStrategy = ImportStrategy.SYNCHRONIZE)
                    result.importedCount shouldBe total
                }
                val restoredFolder = freshRepository.getFolderInfoByName(folder.name)!!
                freshRepository.countPuzzlesForFolder(restoredFolder.id) shouldBe total.toLong()
                freshRepository.getPuzzlesForFolderSequence(restoredFolder.id)
                    .count { it.state == SudokuGame.GAME_STATE_PLAYING } shouldBe inProgressIds.size
            } finally {
                freshDriver.close()
            }
            source.dispose()
        } finally {
            deleteFileQuietly(exportPath)
            driver.close()
            deleteDatabases(dbName, freshDbName)
        }
    }

    private fun deleteDatabases(vararg names: String) {
        for (name in names) {
            try {
                DatabaseFileContext.deleteDatabase(name)
            } catch (_: Exception) {
                // Not there.
            }
        }
    }

    /** Runs [block] and prints its time and the process's peak resident memory so far. */
    private fun phase(name: String, block: () -> Unit) {
        val start = TimeSource.Monotonic.markNow()
        block()
        val seconds = start.elapsedNow().inWholeMilliseconds / 1000.0
        println("Phase '$name': $seconds s, peak resident memory so far ${peakResidentBytes() / MB} MB")
    }

    private fun peakResidentBytes(): Long = memScoped {
        val usage = alloc<rusage>()
        getrusage(RUSAGE_SELF, usage.ptr)
        usage.ru_maxrss // bytes on Darwin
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

    private companion object {
        const val MB = 1024L * 1024L
    }
}
