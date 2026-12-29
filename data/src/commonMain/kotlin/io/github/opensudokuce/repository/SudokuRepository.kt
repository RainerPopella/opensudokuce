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

import io.github.opensudokuce.backup.BackupContent
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.FolderRatingDetails
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ListPuzzleImportSource
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter

interface SudokuRepository {
    fun getFolderList(withCounts: Boolean = false): List<FolderInfo>

    /** The virtual folders that hold any puzzles, with their counts. */
    fun getVirtualFolders(): List<FolderInfo>
    fun getFolderInfo(folderId: Long): FolderInfo?
    fun getFolderInfoByName(name: String): FolderInfo?

    /** [folderId] can also be the ID of a [VirtualFolder]. */
    fun getFolderInfoWithCounts(folderId: Long): FolderInfo?

    /** [folderId] can also be the ID of a [VirtualFolder]. */
    fun getFolderRatingDetails(folderId: Long): FolderRatingDetails

    /**
     * Rates the puzzles of a folder that have no rating or an outdated one. [folderId] can also be the ID of a [VirtualFolder].
     * Every rating is stored at once, so nothing is lost when [isCancelled] stops the work. [onProgress] gets the number of puzzles done.
     */
    fun rateFolder(folderId: Long, onProgress: (done: Int) -> Unit = {}, isCancelled: () -> Boolean = { false })
    fun insertFolder(name: String, created: Long = 0L): FolderInfo
    fun renameFolder(folderId: Long, name: String)
    fun deleteFolder(folderId: Long)
    fun folderExists(folderName: String): Boolean

    fun getPuzzle(puzzleId: Long, isEditMode: Boolean = false): SudokuGame?
    fun findPuzzle(originalValues: String, isEditMode: Boolean = false): SudokuGame?

    /** The name of a folder that already holds a puzzle with these clues, other than the puzzle [exceptPuzzleId]. */
    fun findFolderNameOfPuzzle(originalValues: String, exceptPuzzleId: Long? = null): String?

    /** The name of a folder that already holds [puzzle], whatever kind of puzzle it is. */
    fun findFolderNameOfPuzzle(puzzle: ParsedPuzzle): String?

    /** Adds [puzzles] to a folder even if they already exist. */
    fun insertCopies(folderId: Long, puzzles: List<ParsedPuzzle>)

    /** The ID of the December challenge puzzle. Adds the puzzle, in the folder [folderName], if it is not there yet. */
    fun findOrAddDecemberChallenge(folderName: String, userNote: String): Long

    /** True when any copy of the December challenge puzzle is solved. */
    fun isDecemberChallengeSolved(): Boolean

    /** [folderId] can also be the ID of a [VirtualFolder]. */
    fun getPuzzlesForFolder(
        folderId: Long,
        isEditMode: Boolean = false,
        statusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
        withMistakes: Boolean = false,
        withHints: Boolean = false,
        strategyFilter: StrategyIds? = null,
        levelFilter: StrategyLevelIds? = null,
        sortOption: PuzzleSortOption = PuzzleSortOption.NUMBER_ASC,
        limit: Int = -1,
        offset: Int = 0
    ): List<SudokuGame>

    /** [folderId] can also be the ID of a [VirtualFolder]. */
    fun countPuzzlesForFolder(
        folderId: Long,
        statusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
        withMistakes: Boolean = false,
        withHints: Boolean = false,
        strategyFilter: StrategyIds? = null,
        levelFilter: StrategyLevelIds? = null
    ): Long
    fun insertPuzzle(game: SudokuGame): Long
    fun insertPuzzleWithId(game: SudokuGame)
    fun updatePuzzle(game: SudokuGame): Int
    fun updatePuzzleRating(
        puzzleId: Long,
        ratingVersion: Int,
        ratingLevel: Int,
        ratingValue: Int,
        ratingStrategies: Map<StrategyIds, Int>
    )
    fun updatePuzzleSuid(puzzleId: Long, suid: String)
    fun updatePuzzleSolution(puzzleId: Long, solution: String?)
    fun updateTitle(puzzleId: Long, title: String?)

    /** Replaces the definition, which holds the author, of a puzzle with classic rules. [definition] must describe the digits of the puzzle. */
    fun updateDefinition(puzzleId: Long, definition: ByteArray?)
    fun updateUserNote(puzzleId: Long, userNote: String)
    fun updateFavorite(puzzleId: Long, isFavorite: Boolean)
    fun resetAllPuzzles(folderId: Long)
    fun resetPuzzle(puzzleId: Long, isTimeKept: Boolean = false)
    fun deletePuzzle(puzzleId: Long)
    fun getRandomPuzzleId(
        unsolved: Boolean = false,
        withMistakes: Boolean = false,
        withHints: Boolean = false,
        folderId: Long? = null
    ): Long?

    /** Writes a backup file to [path], replacing a file that is there. [appVersion] is noted in it. */
    fun exportBackup(path: String, content: BackupContent, appVersion: String)

    /**
     * Prepares the import of a backup or text file. The returned source owns [file].
     * Throws [UnreadableBackupException][io.github.opensudokuce.backup.UnreadableBackupException] if a backup cannot be read.
     * Throws [UnreadableImportFileException][io.github.opensudokuce.game.io.UnreadableImportFileException] if a file of the original
     * Open Sudoku is damaged or too new.
     */
    fun openImportFile(file: ImportFile): PuzzleImportSource

    /** Creates background maintenance tasks for updating stored puzzles while idle. */
    fun createMaintenanceTasks(openPuzzleId: () -> Long?): List<io.github.opensudokuce.maintenance.MaintenanceTask> = emptyList()

    fun batchInsertPuzzles(
        targetFolderId: Long = 0L,
        puzzles: List<ParsedPuzzle>,
        targetFolderName: String? = null,
        importStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
        onProgress: ((current: Int, total: Int, imported: Int, duplicates: Int) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): ImportResult = importPuzzles(
        source = ListPuzzleImportSource(puzzles),
        targetFolderId = targetFolderId,
        targetFolderName = targetFolderName,
        importStrategy = importStrategy,
        onProgress = onProgress,
        isCancelled = isCancelled
    )

    /**
     * Imports the puzzles of [source] in chunks, so a large file never has to be held in memory as a whole.
     * [targetFolderName] or, without it, [targetFolderId] takes all puzzles, whatever folders the file names.
     * With neither of them the puzzles go to the folders of the file, or to "Imported" if it names none.
     */
    fun importPuzzles(
        source: PuzzleImportSource,
        targetFolderId: Long = 0L,
        targetFolderName: String? = null,
        importStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
        onProgress: ((current: Int, total: Int, imported: Int, duplicates: Int) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): ImportResult
}

data class ImportResult(
    val totalProcessed: Int,
    val importedCount: Int,
    val duplicatesCount: Int,
    val isCancelled: Boolean,
    val affectedFolderIds: Set<Long>,
    val updatedCount: Int = 0
)
