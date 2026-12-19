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

import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter

interface SudokuRepository {
    fun getFolderList(withCounts: Boolean = false): List<FolderInfo>
    fun getFolderInfo(folderId: Long): FolderInfo?
    fun getFolderInfoByName(name: String): FolderInfo?
    fun getFolderInfoWithCounts(folderId: Long): FolderInfo?
    fun insertFolder(name: String, created: Long = 0L): FolderInfo
    fun renameFolder(folderId: Long, name: String)
    fun deleteFolder(folderId: Long)
    fun folderExists(folderName: String): Boolean

    fun getPuzzle(puzzleId: Long, isEditMode: Boolean = false): SudokuGame?
    fun findPuzzle(originalValues: String, isEditMode: Boolean = false): SudokuGame?

    /** The name of a folder that already holds a puzzle with these clues, other than the puzzle [exceptPuzzleId]. */
    fun findFolderNameOfPuzzle(originalValues: String, exceptPuzzleId: Long? = null): String?

    /** The ID of the December challenge puzzle. Adds the puzzle, in the folder [folderName], if it is not there yet. */
    fun findOrAddDecemberChallenge(folderName: String, userNote: String): Long

    /** True when any copy of the December challenge puzzle is solved. */
    fun isDecemberChallengeSolved(): Boolean

    fun getPuzzlesForFolder(
        folderId: Long,
        isEditMode: Boolean = false,
        statusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
        withMistakes: Boolean = false,
        withHints: Boolean = false,
        sortOption: PuzzleSortOption = PuzzleSortOption.NUMBER_ASC,
        limit: Int = -1,
        offset: Int = 0
    ): List<SudokuGame>
    fun countPuzzlesForFolder(
        folderId: Long,
        statusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
        withMistakes: Boolean = false,
        withHints: Boolean = false
    ): Long
    /**
     * Small chunks: a played puzzle's command stack stores pencil marks of up to 81 cells per move,
     * so a single row can take 100+ KB and 1000 such rows exceed a 256 MB Android heap (issue #264).
     */
    fun getPuzzlesForFolderSequence(
        folderId: Long,
        chunkSize: Int = 100
    ): Sequence<SudokuGame>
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

    /** The largest puzzle ID, or 0 when there are no puzzles. */
    fun getMaxPuzzleId(): Long

    /**
     * IDs in (afterId, untilId] of puzzles in the current board data version whose command stack
     * lists all 81 cells for a value entry, as stacks saved before issue #260 do.
     */
    fun findPuzzleIdsWithFullMarksHistory(afterId: Long, untilId: Long): List<Long>

    /** Replaces the stored command stack only if it still equals [oldStack]. Returns true if the row was updated. */
    fun updateCommandStackIfUnchanged(puzzleId: Long, oldStack: String, newStack: String): Boolean
    fun updatePuzzleSolution(puzzleId: Long, solution: String?)
    fun updateUserNote(puzzleId: Long, userNote: String)
    fun resetAllPuzzles(folderId: Long)
    fun resetPuzzle(puzzleId: Long)
    fun deletePuzzle(puzzleId: Long)
    fun getRandomPuzzleId(
        unsolved: Boolean = false,
        withMistakes: Boolean = false,
        withHints: Boolean = false,
        folderId: Long? = null
    ): Long?

    fun batchInsertPuzzles(
        targetFolderId: Long = 0L,
        puzzles: List<io.github.opensudokuce.game.io.ParsedPuzzle>,
        targetFolderName: String? = null,
        importStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
        onProgress: ((current: Int, total: Int, imported: Int, duplicates: Int) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): ImportResult = importPuzzles(
        source = io.github.opensudokuce.game.io.ListPuzzleImportSource(puzzles),
        targetFolderId = targetFolderId,
        targetFolderName = targetFolderName,
        importStrategy = importStrategy,
        onProgress = onProgress,
        isCancelled = isCancelled
    )

    /** Imports the puzzles of [source] in chunks, so a large file never has to be held in memory as a whole. */
    fun importPuzzles(
        source: io.github.opensudokuce.game.io.PuzzleImportSource,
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
