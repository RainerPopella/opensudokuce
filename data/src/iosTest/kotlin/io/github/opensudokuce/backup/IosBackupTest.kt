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

package io.github.opensudokuce.backup

import co.touchlab.sqliter.DatabaseFileContext
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.IosDatabaseDriverFactory
import io.github.opensudokuce.db.temporaryFilePath
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import kotlin.test.Test

/** Exports and imports with the app's own database settings: a file with a write-ahead log and several connections. */
class IosBackupTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Test
    fun `puzzles are exported from and imported into a database file`() {
        val name = "ios-backup-test.db"
        val factory = IosDatabaseDriverFactory(name)
        val driver = factory.createDriver()
        val path = temporaryFilePath("ios-backup-test.opensudokuce")
        try {
            val repository = SqlDelightSudokuRepository(driver, factory::openBackup)
            val folder = repository.insertFolder("F", 1L)
            val game = SudokuGame(SudokuBoard.fromString(puzzle, false)).apply {
                folderId = folder.id
                lastPlayed = 1000L // only newer progress replaces the stored one
            }
            game.setCellValue(game.board.getCell(0, 2), 4, true)
            val id = repository.insertPuzzle(game)

            repeat(2) { repository.exportBackup(path, BackupContent.AllFolders, "1.0.0") }
            repository.resetPuzzle(id)

            val source = repository.openImportFile(ImportFile(path, null, 0L))
            repository.importPuzzles(source, importStrategy = ImportStrategy.SYNCHRONIZE).updatedCount shouldBe 1
            source.dispose()
            repository.getPuzzle(id)!!.board.getCell(0, 2).value shouldBe 4
        } finally {
            driver.close()
            DatabaseFileContext.deleteDatabase(name)
        }
    }
}
