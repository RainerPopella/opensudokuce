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

import app.cash.sqldelight.db.SqlDriver
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.Puzzles
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.db.openTestBackup
import io.github.opensudokuce.db.temporaryFilePath
import io.github.opensudokuce.db.writeTestFile
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.definition.PuzzleFixtures
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ListPuzzleImportSource
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.platform.deleteFileQuietly
import io.github.opensudokuce.platform.openFileForReading
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import kotlin.test.AfterTest
import kotlin.test.Test

class BackupTest {
    private val puzzle = PuzzleFixtures.CLASSIC_GIVENS
    private val otherPuzzle = "000200000007000309100308204040000038000905000750000060401709003509000700000004000"

    private val drivers = mutableListOf<SqlDriver>()
    private val driver = newDriver()
    private val repository = SqlDelightSudokuRepository(driver, ::openTestBackup)
    private val path = temporaryFilePath("backup-test.opensudokuce")
    private val file = ImportFile(path, "backup-test.opensudokuce", 0L)

    private fun newDriver() = createTestDriver().also { drivers.add(it) }

    @AfterTest
    fun tearDown() {
        drivers.forEach { it.close() }
        deleteFileQuietly(path)
    }

    private fun rows(of: SqlDriver): List<Puzzles> = OpenSudokuDatabase(of).puzzleQueries.selectAll().executeAsList()

    /** Everything in a row but its IDs, in a form that can be compared. */
    private fun content(row: Puzzles): String =
        row.copy(_id = 0L, folder_id = 0L, definition = null, board_state = null, history = null).toString() +
            listOf(row.definition, row.board_state, row.history).map { it?.toList() }

    private fun restoreOnNewDevice(strategy: ImportStrategy = ImportStrategy.NO_DUPLICATES): SqlDriver {
        val target = newDriver()
        val targetRepository = SqlDelightSudokuRepository(target, ::openTestBackup)
        targetRepository.importPuzzles(targetRepository.openImportFile(file), importStrategy = strategy)
        return target
    }

    private fun playedGame(clues: String = puzzle) = SudokuGame(SudokuBoard.fromString(clues, false)).apply {
        fillInMarksManual()
        setCellValue(board.getCell(0, 2), 4, true)
        setCellSecondaryMarks(board.getCell(0, 3), CellMarks.fromIntArray(arrayOf(2, 6)), true)
        setCellColor(board.getCell(8, 0), 7, true)
        state = SudokuGame.GAME_STATE_PLAYING
        created = 1_700_000_000_000L
        playingDuration = 61_000L
        lastPlayed = 1_700_000_100_000L
        mistakeCounter = 2
        hintUsage = 9
        title = "Zażółć \"数独\""
        userNote = "Line one\nline two & 🧩"
        ratingVersion = 3
        ratingLevel = 2
        ratingValue = 71
        ratingStrategies = mapOf(StrategyIds.NAKED_SINGLE to 4)
        suid = "abc123"
        isFavorite = true
        solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
    }

    private fun variant(definition: PuzzleDefinition) = ParsedPuzzle(
        folderName = "Variants",
        originalValues = definition.givensText,
        created = 1000L,
        title = "Variant",
        definition = PuzzleDefinitionCodec.encode(definition),
        definitionHash = PuzzleDefinitionCodec.identityHash(definition)
    )

    @Test
    fun `backup of all folders restores every detail`() {
        val played = repository.insertFolder("Played", 1L)
        val other = repository.insertFolder("Other", 2L)
        repository.insertFolder("Empty", 3L)
        repository.insertPuzzle(playedGame().apply { folderId = played.id })
        repository.insertPuzzle(SudokuGame(SudokuBoard.fromString(otherPuzzle, false)).apply { folderId = other.id })

        repository.exportBackup(path, BackupContent.AllFolders, "1.2.3")
        val source = repository.openImportFile(file)
        source.puzzleCount shouldBe 2
        source.hasFolderNames shouldBe true
        val restored = restoreOnNewDevice()

        rows(restored).map(::content) shouldBe rows(driver).map(::content)
        val restoredRepository = SqlDelightSudokuRepository(restored)
        restoredRepository.getFolderList().map { it.name to it.created }.sortedBy { it.first } shouldBe listOf("Other" to 2L, "Played" to 1L)

        val game = restoredRepository.getPuzzle(1L).shouldNotBeNull()
        game.board.serialize() shouldBe playedGame().board.serialize()
        while (game.hasSomethingToUndo()) game.undo()
        game.board.getCell(0, 2).value shouldBe 0
        game.board.getCell(0, 2).primaryMarks.isEmpty shouldBe true
    }

    @Test
    fun `backup of one folder or puzzle holds nothing else`() {
        val first = repository.insertFolder("First", 1L)
        val second = repository.insertFolder("Second", 2L)
        repository.insertPuzzle(playedGame().apply { folderId = first.id })
        val id = repository.insertPuzzle(playedGame(otherPuzzle).apply { folderId = second.id })
        repository.insertPuzzle(playedGame().apply { folderId = second.id })

        repository.exportBackup(path, BackupContent.Folder(second.id), "1.0.0")
        rows(openBackup()).map { it._id } shouldBe listOf(id, id + 1)
        OpenSudokuDatabase(openBackup()).folderQueries.selectAll().executeAsList().map { it.name } shouldBe listOf("Second")

        // The file is replaced, not added to.
        repository.exportBackup(path, BackupContent.Puzzle(id), "1.0.0")
        rows(openBackup()).map { it.original_values } shouldBe listOf(otherPuzzle)
        OpenSudokuDatabase(openBackup()).folderQueries.selectAll().executeAsList().map { it.name } shouldBe listOf("Second")
    }

    @Test
    fun `a chosen folder takes the puzzles of all folders of a backup`() {
        val first = repository.insertFolder("First", 1L)
        val second = repository.insertFolder("Second", 2L)
        repository.insertPuzzle(playedGame().apply { folderId = first.id })
        repository.insertPuzzle(playedGame(otherPuzzle).apply { folderId = second.id })
        repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")

        val target = SqlDelightSudokuRepository(newDriver(), ::openTestBackup)
        target.importPuzzles(target.openImportFile(file), targetFolderName = "First").importedCount shouldBe 2
        val folder = target.getFolderList().single()
        folder.name shouldBe "First"
        (folder.created > 2L) shouldBe true
        target.getPuzzlesForFolder(folder.id).size shouldBe 2
    }

    private fun openBackup() = openTestBackup(path).also { drivers.add(it) }

    @Test
    fun `puzzles of every kind are restored and recognized as copies`() {
        val puzzles = PuzzleFixtures.all.map { variant(it.definition) }
        repository.importPuzzles(ListPuzzleImportSource(puzzles), importStrategy = ImportStrategy.SYNCHRONIZE)
        val stored = rows(driver)
        stored.size shouldBe puzzles.distinctBy { p -> PuzzleDefinitionCodec.identityBytes(PuzzleDefinitionCodec.decode(p.definition!!)).toList() }.size

        repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
        val restored = restoreOnNewDevice()
        rows(restored).map(::content) shouldBe stored.map(::content)

        val restoredRepository = SqlDelightSudokuRepository(restored, ::openTestBackup)
        for (strategy in ImportStrategy.entries) {
            withClue(strategy) {
                restoredRepository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
                val result = restoredRepository.importPuzzles(restoredRepository.openImportFile(file), importStrategy = strategy)
                result.importedCount shouldBe 0
                rows(restored) shouldHaveSize stored.size
            }
        }
    }

    @Test
    fun `classic puzzle and variant with the same digits are different puzzles`() {
        val classic = ParsedPuzzle(folderName = "F", originalValues = puzzle)
        val rule = PuzzleFixtures.singleRules.first().definition
        val variant = ParsedPuzzle(
            folderName = "F", originalValues = puzzle,
            definition = PuzzleDefinitionCodec.encode(rule), definitionHash = PuzzleDefinitionCodec.identityHash(rule)
        )
        repository.batchInsertPuzzles(puzzles = listOf(variant, classic, variant, classic)).importedCount shouldBe 2
        repository.findPuzzle(puzzle).shouldNotBeNull().definitionHash shouldBe null
    }

    @Test
    fun `editing the digits of a puzzle drops its definition`() {
        val definition = PuzzleFixtures.withMetadata.definition
        repository.batchInsertPuzzles(puzzles = listOf(variant(definition)))
        val game = repository.getPuzzle(1L).shouldNotBeNull()
        (game.definitionData != null) shouldBe true
        game.userNote = "changed"
        repository.updatePuzzle(game)
        repository.getPuzzle(1L)!!.definitionData!!.toList() shouldBe PuzzleDefinitionCodec.encode(definition)!!.toList()

        repository.updatePuzzle(SudokuGame(SudokuBoard.fromString(otherPuzzle, false)).apply { id = 1L; folderId = 1L })
        repository.getPuzzle(1L)!!.definitionData shouldBe null
    }

    private fun exportOnePuzzle() {
        val folder = repository.insertFolder("F", 1L)
        repository.insertPuzzle(playedGame().apply { folderId = folder.id })
        repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
    }

    private fun changeBackup(vararg statements: String) {
        val backup = openTestBackup(path)
        statements.forEach { backup.execute(null, it, 0) }
        backup.close()
    }

    private fun openFailure() = shouldThrow<UnreadableBackupException> { repository.openImportFile(file) }

    @Test
    fun `backups of newer versions are recognized`() {
        exportOnePuzzle()
        changeBackup("UPDATE backup_info SET format_version = ${BackupFormat.FORMAT_VERSION + 1}")
        openFailure().isNewer shouldBe true

        repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
        changeBackup("PRAGMA user_version = ${OpenSudokuDatabase.Schema.version + 1}")
        openFailure().isNewer shouldBe true
    }

    @Test
    fun `other databases are refused`() {
        for (change in listOf(
            "PRAGMA application_id = 1",
            "DROP TABLE backup_info",
            "DROP TABLE puzzles",
            "CREATE TABLE other (id INTEGER)",
            "CREATE VIEW names AS SELECT name FROM folders",
            "CREATE TRIGGER t AFTER INSERT ON folders BEGIN DELETE FROM puzzles; END"
        )) {
            withClue(change) {
                if (repository.getFolderList().isEmpty()) exportOnePuzzle() else repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
                changeBackup(change)
                openFailure().isNewer shouldBe false
            }
        }
    }

    @Test
    fun `damaged files are refused`() {
        val folder = repository.insertFolder("F", 1L)
        repeat(200) { repository.insertPuzzle(playedGame().apply { folderId = folder.id }) }
        repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
        val bytes = openFileForReading(path).use { source ->
            val buffer = ByteArray(1_000_000)
            var size = 0
            while (true) {
                val read = source.read(buffer, size, buffer.size - size)
                if (read < 0) break
                size += read
            }
            buffer.copyOf(size)
        }

        writeTestFile(path, bytes.copyOf(bytes.size / 2))
        openFailure()
        writeTestFile(path, bytes.copyOf(40))
        openFailure()
        writeTestFile(path, bytes.copyOf().also { it.fill(0x55, bytes.size / 4, bytes.size / 2) })
        openFailure()
    }

    @Test
    fun `puzzles that cannot be opened are refused`() {
        for (change in listOf("original_values = '123'", "original_values = replace(original_values, '5', 'x')", "definition = x'0102'")) {
            withClue(change) {
                if (repository.getFolderList().isEmpty()) exportOnePuzzle() else repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
                changeBackup("UPDATE puzzles SET $change")
                shouldThrow<UnreadableBackupException> { repository.importPuzzles(repository.openImportFile(file)) }
            }
        }
    }

    @Test
    fun `text files are still imported`() {
        writeTestFile(path, "$puzzle\n$otherPuzzle\n".encodeToByteArray())
        val source = repository.openImportFile(file)
        source.puzzleCount shouldBe 2
        source.hasFolderNames shouldBe false
    }

    /** Changes the backup into one made with version 1 of the schema, which had no favorites. */
    private fun makeBackupOld() = changeBackup("ALTER TABLE puzzles DROP COLUMN is_favorite", "PRAGMA user_version = 1")

    @Test
    fun `a backup made before favorites existed is imported`() {
        exportOnePuzzle()
        makeBackupOld()
        val restored = restoreOnNewDevice()
        rows(restored).map(::content) shouldBe rows(driver).map { content(it.copy(is_favorite = 0L)) }
    }

    @Test
    fun `a backup of every older version is imported`() {
        exportOnePuzzle()
        for (version in 2 until OpenSudokuDatabase.Schema.version) {
            withClue(version) {
                changeBackup("PRAGMA user_version = $version")
                rows(restoreOnNewDevice()).map(::content) shouldBe rows(driver).map(::content)
            }
        }
    }

    @Test
    fun `an old backup never takes the favorite mark away`() {
        exportOnePuzzle()
        for (strategy in ImportStrategy.entries) {
            withClue(strategy) {
                repository.exportBackup(path, BackupContent.AllFolders, "1.0.0")
                makeBackupOld()
                repository.importPuzzles(repository.openImportFile(file), importStrategy = strategy)
                rows(driver).single().is_favorite shouldBe 1L
            }
        }
    }

    @Test
    fun `other indexes are refused also under the name of an index of the app`() {
        exportOnePuzzle()
        changeBackup("CREATE INDEX puzzles_favorite_idx ON puzzles(abs(state))")
        openFailure().isNewer shouldBe false
    }

    @Test
    fun `backup of the favorites holds them with their own folders`() {
        val first = repository.insertFolder("First", 1L)
        val second = repository.insertFolder("Second", 2L)
        repository.insertFolder("Third", 3L)
        val id = repository.insertPuzzle(playedGame().apply { folderId = first.id })
        repository.insertPuzzle(playedGame(otherPuzzle).apply { folderId = second.id; isFavorite = false })

        repository.exportBackup(path, BackupContent.Virtual(VirtualFolder.FAVORITES), "1.0.0")
        rows(openBackup()).map { it._id } shouldBe listOf(id)
        OpenSudokuDatabase(openBackup()).folderQueries.selectAll().executeAsList().map { it.name } shouldBe listOf("First")
    }

    @Test
    fun `backup of the puzzles in progress holds them with their own folders`() {
        val first = repository.insertFolder("First", 1L)
        val second = repository.insertFolder("Second", 2L)
        repository.insertPuzzle(playedGame().apply { folderId = first.id; state = SudokuGame.GAME_STATE_COMPLETED })
        val id = repository.insertPuzzle(playedGame(otherPuzzle).apply { folderId = second.id; state = SudokuGame.GAME_STATE_PLAYING })

        repository.exportBackup(path, BackupContent.Virtual(VirtualFolder.IN_PROGRESS), "1.0.0")
        rows(openBackup()).map { it._id } shouldBe listOf(id)
        OpenSudokuDatabase(openBackup()).folderQueries.selectAll().executeAsList().map { it.name } shouldBe listOf("Second")

        repository.exportBackup(path, BackupContent.Virtual(VirtualFolder.ALL_PUZZLES), "1.0.0")
        rows(openBackup()).size shouldBe 2
        OpenSudokuDatabase(openBackup()).folderQueries.selectAll().executeAsList().map { it.name } shouldBe listOf("First", "Second")
    }
}
