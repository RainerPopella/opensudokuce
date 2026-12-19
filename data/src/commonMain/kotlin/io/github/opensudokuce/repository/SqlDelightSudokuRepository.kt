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

import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.Puzzles
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter

class SqlDelightSudokuRepository(private val database: OpenSudokuDatabase) : SudokuRepository {

    private val folderQueries = database.folderQueries
    private val puzzleQueries = database.puzzleQueries

    override fun getFolderList(withCounts: Boolean): List<FolderInfo> {
        val folders = folderQueries.selectAll().executeAsList().map { it.toFolderInfo() }
        if (withCounts) {
            folders.forEach { supplyCounts(it) }
        }
        return folders
    }

    override fun getFolderInfo(folderId: Long): FolderInfo? {
        return folderQueries.selectById(folderId).executeAsOneOrNull()?.toFolderInfo()
    }

    override fun getFolderInfoByName(name: String): FolderInfo? {
        return folderQueries.selectByName(name).executeAsOneOrNull()?.toFolderInfo()
    }

    override fun getFolderInfoWithCounts(folderId: Long): FolderInfo? {
        val folder = getFolderInfo(folderId) ?: return null
        supplyCounts(folder)
        return folder
    }

    private fun supplyCounts(folder: FolderInfo) {
        val counts = puzzleQueries.countPuzzlesByStateForFolder(folder.id).executeAsList()
        folder.puzzleCount = 0
        folder.solvedCount = 0
        folder.playingCount = 0
        for (row in counts) {
            val count = row.count.toInt()
            folder.puzzleCount += count
            if (row.state.toInt() == SudokuGame.GAME_STATE_COMPLETED) {
                folder.solvedCount = count
            } else if (row.state.toInt() == SudokuGame.GAME_STATE_PLAYING) {
                folder.playingCount = count
            }
        }
    }

    override fun insertFolder(name: String, created: Long): FolderInfo {
        val existing = getFolderInfoByName(name)
        if (existing != null) return existing

        val creationTime = if (created > 0L) created else currentTimeMillis()
        val rowId = database.transactionWithResult {
            folderQueries.insertFolder(creationTime, name)
            val id = folderQueries.lastInsertRowId().executeAsOne()
            if (id > 0L) id else (folderQueries.selectByName(name).executeAsOneOrNull()?._id ?: id)
        }
        val finalId = if (rowId > 0L) rowId else (getFolderInfoByName(name)?.id ?: rowId)
        return FolderInfo(finalId, name, creationTime)
    }

    override fun renameFolder(folderId: Long, name: String) {
        folderQueries.updateFolderName(name, folderId)
    }

    override fun deleteFolder(folderId: Long) {
        database.transaction {
            puzzleQueries.deletePuzzlesInFolder(folderId)
            folderQueries.deleteFolder(folderId)
        }
    }

    override fun folderExists(folderName: String): Boolean {
        return getFolderInfoByName(folderName) != null
    }

    override fun getPuzzle(puzzleId: Long, isEditMode: Boolean): SudokuGame? {
        return puzzleQueries.selectById(puzzleId).executeAsOneOrNull()?.toSudokuGame(isEditMode)
    }

    override fun findPuzzle(originalValues: String, isEditMode: Boolean): SudokuGame? {
        return puzzleQueries.selectByOriginalValues(originalValues).executeAsOneOrNull()?.toSudokuGame(isEditMode)
    }

    override fun findFolderNameOfPuzzle(originalValues: String, exceptPuzzleId: Long?): String? =
        puzzleQueries.selectFolderNameByOriginalValues(originalValues, exceptPuzzleId ?: -1L).executeAsOneOrNull()

    override fun findOrAddDecemberChallenge(folderName: String, userNote: String): Long {
        puzzleQueries.selectByOriginalValues(DECEMBER_CHALLENGE).executeAsOneOrNull()?.let { return it._id }
        val challenge = SudokuGame(SudokuBoard.fromString(DECEMBER_CHALLENGE, false)).apply {
            folderId = insertFolder(folderName).id
            created = currentTimeMillis()
            this.userNote = userNote
        }
        return insertPuzzle(challenge)
    }

    override fun isDecemberChallengeSolved(): Boolean =
        puzzleQueries.isSolvedByOriginalValues(DECEMBER_CHALLENGE, SudokuGame.GAME_STATE_COMPLETED.toLong()).executeAsOne()

    override fun getPuzzlesForFolder(
        folderId: Long,
        isEditMode: Boolean,
        statusFilter: PuzzleStatusFilter,
        withMistakes: Boolean,
        withHints: Boolean,
        sortOption: PuzzleSortOption,
        limit: Int,
        offset: Int
    ): List<SudokuGame> {
        val statusState = when (statusFilter) {
            PuzzleStatusFilter.ALL -> -1L
            PuzzleStatusFilter.NOT_STARTED -> SudokuGame.GAME_STATE_NOT_STARTED.toLong()
            PuzzleStatusFilter.PLAYING -> SudokuGame.GAME_STATE_PLAYING.toLong()
            PuzzleStatusFilter.SOLVED -> SudokuGame.GAME_STATE_COMPLETED.toLong()
        }
        val sortCode = when (sortOption) {
            PuzzleSortOption.NUMBER_ASC -> 0L
            PuzzleSortOption.NUMBER_DESC -> 1L
            PuzzleSortOption.CREATED_ASC -> 2L
            PuzzleSortOption.CREATED_DESC -> 3L
            PuzzleSortOption.TIME_ASC -> 4L
            PuzzleSortOption.TIME_DESC -> 5L
            PuzzleSortOption.STATUS_SOLVED_FIRST -> 6L
            PuzzleSortOption.STATUS_UNSOLVED_FIRST -> 7L
            PuzzleSortOption.LAST_PLAYED_DESC -> 8L
            PuzzleSortOption.LAST_PLAYED_ASC -> 9L
            PuzzleSortOption.RATING_DESC -> 10L
            PuzzleSortOption.RATING_ASC -> 11L
        }
        return puzzleQueries.selectByFolderIdFiltered(
            folderId = folderId,
            statusState = statusState,
            withMistakes = if (withMistakes) 1L else 0L,
            withHints = if (withHints) 1L else 0L,
            sortOption = sortCode,
            limit = limit.toLong(),
            offset = offset.toLong(),
            mapper = ::Puzzles
        ).executeAsList().map { row ->
            row.toSudokuGame(isEditMode).apply { isCommandStackOmitted = true }
        }
    }

    override fun countPuzzlesForFolder(
        folderId: Long,
        statusFilter: PuzzleStatusFilter,
        withMistakes: Boolean,
        withHints: Boolean
    ): Long {
        val statusState = when (statusFilter) {
            PuzzleStatusFilter.ALL -> -1L
            PuzzleStatusFilter.NOT_STARTED -> SudokuGame.GAME_STATE_NOT_STARTED.toLong()
            PuzzleStatusFilter.PLAYING -> SudokuGame.GAME_STATE_PLAYING.toLong()
            PuzzleStatusFilter.SOLVED -> SudokuGame.GAME_STATE_COMPLETED.toLong()
        }
        return puzzleQueries.countPuzzlesByFolderFiltered(
            folderId = folderId,
            statusState = statusState,
            withMistakes = if (withMistakes) 1L else 0L,
            withHints = if (withHints) 1L else 0L
        ).executeAsOne()
    }

    override fun getPuzzlesForFolderSequence(folderId: Long, chunkSize: Int): Sequence<SudokuGame> = sequence {
        // Keyset pagination: OFFSET would make SQLite sort and skip the whole folder for every chunk.
        var lastId = Long.MIN_VALUE
        while (true) {
            val chunk = puzzleQueries.selectByFolderIdAfterId(
                folderId = folderId,
                afterId = lastId,
                limit = chunkSize.toLong()
            ).executeAsList().map { it.toSudokuGame() }
            if (chunk.isEmpty()) break
            for (game in chunk) {
                yield(game)
            }
            if (chunk.size < chunkSize) break
            lastId = chunk.last().id
        }
    }

    override fun insertPuzzle(game: SudokuGame): Long {
        checkCommandStackLoaded(game)
        val targetFolder = if (game.folderId > 0L) game.folderId else 1L
        val rowId = database.transactionWithResult {
            puzzleQueries.insertPuzzle(
                folder_id = targetFolder,
                created = game.created,
                state = game.state.toLong(),
                time = game.playingDuration,
                mistake_counter = game.mistakeCounter?.toLong(),
                hint_usage = game.hintUsage?.toLong(),
                last_played = game.lastPlayed,
                original_values = game.board.originalValues,
                cells_data = game.board.serialize(),
                command_stack = game.commandStack.serialize(),
                user_note = game.userNote,
                rating_level = game.ratingLevel.toLong(),
                rating_value = game.ratingValue.toLong(),
                suid = game.suid,
                solution = game.solution,
                rating_strategies = ratingStrategiesSerialize(game.ratingStrategies),
                rating_version = game.ratingVersion.toLong(),
                is_solver_used = if (game.usedSolver()) 1L else 0L
            )
            val id = puzzleQueries.lastInsertRowId().executeAsOne()
            if (id > 0L) id else (puzzleQueries.selectByOriginalValues(game.board.originalValues).executeAsOneOrNull()?._id ?: id)
        }
        game.id = rowId
        return rowId
    }

    override fun insertPuzzleWithId(game: SudokuGame) {
        checkCommandStackLoaded(game)
        puzzleQueries.insertPuzzleWithId(
            id = game.id,
            folder_id = game.folderId,
            created = game.created,
            state = game.state.toLong(),
            time = game.playingDuration,
            mistake_counter = game.mistakeCounter?.toLong(),
            hint_usage = game.hintUsage?.toLong(),
            last_played = game.lastPlayed,
            original_values = game.board.originalValues,
            cells_data = game.board.serialize(),
            command_stack = game.commandStack.serialize(),
            user_note = game.userNote,
            rating_level = game.ratingLevel.toLong(),
            rating_value = game.ratingValue.toLong(),
            suid = game.suid,
            solution = game.solution,
            rating_strategies = ratingStrategiesSerialize(game.ratingStrategies),
            rating_version = game.ratingVersion.toLong(),
            is_solver_used = if (game.usedSolver()) 1L else 0L
        )
    }

    private fun checkCommandStackLoaded(game: SudokuGame) {
        // Saving a list row would replace the stored undo history with an empty one.
        check(!game.isCommandStackOmitted) { "Puzzle ${game.id} was loaded without its undo history" }
    }

    override fun updatePuzzle(game: SudokuGame): Int {
        checkCommandStackLoaded(game)
        puzzleQueries.updatePuzzle(
            folder_id = game.folderId,
            created = game.created,
            state = game.state.toLong(),
            time = game.playingDuration,
            mistake_counter = game.mistakeCounter?.toLong(),
            hint_usage = game.hintUsage?.toLong(),
            last_played = game.lastPlayed,
            original_values = game.board.originalValues,
            cells_data = game.board.serialize(),
            command_stack = game.commandStack.serialize(),
            user_note = game.userNote,
            rating_level = game.ratingLevel.toLong(),
            rating_value = game.ratingValue.toLong(),
            suid = game.suid,
            solution = game.solution,
            rating_strategies = ratingStrategiesSerialize(game.ratingStrategies),
            rating_version = game.ratingVersion.toLong(),
            is_solver_used = if (game.usedSolver()) 1L else 0L,
            id = game.id
        )
        return 1
    }

    override fun updatePuzzleRating(
        puzzleId: Long,
        ratingVersion: Int,
        ratingLevel: Int,
        ratingValue: Int,
        ratingStrategies: Map<StrategyIds, Int>
    ) {
        puzzleQueries.updatePuzzleRating(
            rating_version = ratingVersion.toLong(),
            rating_level = ratingLevel.toLong(),
            rating_value = ratingValue.toLong(),
            rating_strategies = ratingStrategiesSerialize(ratingStrategies),
            id = puzzleId
        )
    }

    override fun updatePuzzleSuid(puzzleId: Long, suid: String) {
        puzzleQueries.updatePuzzleSuid(suid, puzzleId)
    }

    override fun getMaxPuzzleId(): Long = puzzleQueries.selectMaxId().executeAsOne().max_id ?: 0L

    override fun findPuzzleIdsWithFullMarksHistory(afterId: Long, untilId: Long): List<Long> =
        puzzleQueries.selectIdsWithFullMarksHistory(
            afterId = afterId,
            untilId = untilId,
            cellsDataPrefix = "version: ${SudokuBoard.CURRENT_DATA_VERSION}\n%"
        ).executeAsList()

    override fun updateCommandStackIfUnchanged(puzzleId: Long, oldStack: String, newStack: String): Boolean =
        puzzleQueries.updateCommandStackIfUnchanged(newStack = newStack, id = puzzleId, oldStack = oldStack).value > 0

    override fun updatePuzzleSolution(puzzleId: Long, solution: String?) {
        puzzleQueries.updatePuzzleSolution(solution, puzzleId)
    }

    override fun updateUserNote(puzzleId: Long, userNote: String) {
        puzzleQueries.updateUserNote(user_note = userNote, id = puzzleId)
    }

    override fun resetAllPuzzles(folderId: Long) {
        puzzleQueries.resetPuzzlesInFolder(folderId)
    }

    override fun resetPuzzle(puzzleId: Long) {
        val game = getPuzzle(puzzleId) ?: return
        game.reset()
        updatePuzzle(game)
    }

    override fun deletePuzzle(puzzleId: Long) {
        puzzleQueries.deletePuzzle(puzzleId)
    }

    override fun getRandomPuzzleId(
        unsolved: Boolean,
        withMistakes: Boolean,
        withHints: Boolean,
        folderId: Long?
    ): Long? {
        return puzzleQueries.selectRandomPuzzleId(
            folderId = folderId,
            unsolved = if (unsolved) 1L else 0L,
            withMistakes = if (withMistakes) 1L else 0L,
            withHints = if (withHints) 1L else 0L
        ).executeAsOneOrNull()
    }

    private data class ExistingPuzzleSummary(
        val id: Long,
        val folderId: Long,
        val state: Int,
        val lastPlayed: Long,
        val created: Long
    ) {
        /** Keeps the earliest known creation date, so updating progress from an import never moves a puzzle in "Newest first" order. */
        fun mergedCreated(importedCreated: Long): Long = when {
            created <= 0L -> importedCreated
            importedCreated <= 0L -> created
            else -> minOf(created, importedCreated)
        }
    }

    override fun importPuzzles(
        source: io.github.opensudokuce.game.io.PuzzleImportSource,
        targetFolderId: Long,
        targetFolderName: String?,
        importStrategy: ImportStrategy,
        onProgress: ((current: Int, total: Int, imported: Int, duplicates: Int) -> Unit)?,
        isCancelled: () -> Boolean
    ): ImportResult {
        if (source.puzzleCount == 0) {
            return ImportResult(
                totalProcessed = 0,
                importedCount = 0,
                duplicatesCount = 0,
                isCancelled = false,
                affectedFolderIds = emptySet(),
                updatedCount = 0
            )
        }

        val folderCache = mutableMapOf<String, Long>()

        fun getTargetFolderNameForPuzzle(puzzle: io.github.opensudokuce.game.io.ParsedPuzzle): String? {
            if (!puzzle.folderName.isNullOrBlank()) {
                return puzzle.folderName
            }
            if (!targetFolderName.isNullOrBlank()) {
                return targetFolderName
            }
            return null
        }

        fun findExistingFolderId(puzzle: io.github.opensudokuce.game.io.ParsedPuzzle): Long? {
            val name = getTargetFolderNameForPuzzle(puzzle)
            if (!name.isNullOrBlank()) {
                // Existing folders are remembered too, so a large import looks each folder name up only once.
                return folderCache[name] ?: getFolderInfoByName(name)?.id?.also { folderCache[name] = it }
            }
            return if (targetFolderId > 0L) targetFolderId else null
        }

        fun resolveFolderIdOnDemand(puzzle: io.github.opensudokuce.game.io.ParsedPuzzle): Long {
            val name = getTargetFolderNameForPuzzle(puzzle)
            if (!name.isNullOrBlank()) {
                return folderCache.getOrPut(name) {
                    val f = insertFolder(name)
                    f.id
                }
            }
            if (targetFolderId > 0L) {
                return targetFolderId
            }
            val fallbackName = "Imported"
            return folderCache.getOrPut(fallbackName) {
                val f = insertFolder(fallbackName)
                f.id
            }
        }

        // Duplicate checks go to the indexed database, which also sees the puzzles inserted earlier in this
        // import, so no per-puzzle state is kept in memory however large the import is.
        fun existsInDatabase(orig: String): Boolean {
            return puzzleQueries.selectByOriginalValues(orig).executeAsOneOrNull() != null
        }

        fun existsInFolder(folderId: Long, orig: String): Boolean {
            return puzzleQueries.selectByFolderAndOriginalValues(folderId, orig).executeAsOneOrNull() != null
        }

        fun getExistingSummaryInFolder(fId: Long, orig: String): ExistingPuzzleSummary? {
            val row = puzzleQueries.selectByFolderAndOriginalValues(fId, orig).executeAsOneOrNull() ?: return null
            return ExistingPuzzleSummary(row._id, row.folder_id ?: 0L, row.state.toInt(), row.last_played, row.created)
        }

        var processed = 0
        var imported = 0
        var duplicates = 0
        var updated = 0
        var cancelled = false
        val affectedFolders = mutableSetOf<Long>()
        val total = source.puzzleCount
        val chunkSize = 500

        source.usePuzzles { puzzles ->
            // Puzzles are pulled one by one: a list of parsed puzzles with long command stacks can exceed the heap (issue #264).
            val iterator = puzzles.iterator()
            while (iterator.hasNext()) {
                if (isCancelled()) {
                    cancelled = true
                    break
                }
                database.transaction {
                    for (puzzle in iterator.asSequence().take(chunkSize)) {
                        if (isCancelled()) {
                            cancelled = true
                            break
                        }
                        val orig = puzzle.originalValues

                        when (importStrategy) {

                            /** Import strategy NO_DUPLICATES
                             * rating will be updated from import only if newer
                             * CREATE
                             * - create the puzzle only if the original values
                             *   are not present in the db (in all folders)
                             * UPDATE
                             * - update puzzle only the destination folder
                             * - do not update DB-puzzle if completed
                             * - do not update DB-puzzle if last played is higher or equal
                             */
                            ImportStrategy.NO_DUPLICATES -> {
                                val existing = existsInDatabase(orig)
                                if (!existing) {
                                    val destFolderId = resolveFolderIdOnDemand(puzzle)
                                    affectedFolders.add(destFolderId)
                                    puzzleQueries.insertPuzzle(
                                        folder_id = destFolderId,
                                        created = puzzle.created,
                                        state = puzzle.state.toLong(),
                                        time = puzzle.time,
                                        mistake_counter = puzzle.mistakeCounter?.toLong(),
                                        hint_usage = puzzle.hintUsage?.toLong(),
                                        last_played = puzzle.lastPlayed,
                                        original_values = orig,
                                        cells_data = puzzle.cellsData,
                                        command_stack = puzzle.commandStack,
                                        user_note = puzzle.userNote,
                                        rating_level = puzzle.ratingLevel.toLong(),
                                        rating_value = puzzle.ratingValue.toLong(),
                                        suid = puzzle.suid,
                                        solution = puzzle.solution,
                                        rating_strategies = puzzle.ratingStrategies,
                                        rating_version = puzzle.ratingVersion.toLong(),
                                        is_solver_used = if (puzzle.state == SudokuGame.GAME_STATE_COMPLETED && puzzle.time == 0L) 1L else 0L
                                    )
                                    imported++
                                } else {
                                    var shouldUpdate = false
                                    val existingFId = findExistingFolderId(puzzle)
                                    // read puzzle with pseudo key
                                    val puzzleSummaries =
                                        puzzleQueries.selectPuzzleDetailsForImportByFolderIdOriginalValueCreated(
                                            existingFId,
                                            orig,
                                            puzzle.created
                                        ).executeAsList()
                                    // only one found?
                                    if (puzzleSummaries.size == 1) {
                                        shouldUpdate = true
                                    }
                                    // if update allowed?
                                    if (shouldUpdate) {
                                        if (puzzleSummaries.first().state == SudokuGame.GAME_STATE_COMPLETED.toLong()) {
                                            shouldUpdate = false
                                        } else if (puzzleSummaries.first().last_played >= puzzle.lastPlayed) {
                                            shouldUpdate = false
                                        }
                                    }
                                    // update
                                    if (shouldUpdate) {
                                        val updateRating =
                                            puzzleSummaries.first().rating_version < puzzle.ratingVersion.toLong()
                                        puzzleQueries.updatePuzzle(
                                            folder_id = puzzleSummaries.first().folder_id,
                                            created = puzzle.created,
                                            state = puzzle.state.toLong(),
                                            time = puzzle.time,
                                            mistake_counter = puzzle.mistakeCounter?.toLong(),
                                            hint_usage = puzzle.hintUsage?.toLong(),
                                            last_played = puzzle.lastPlayed,
                                            original_values = orig,
                                            cells_data = puzzle.cellsData,
                                            command_stack = puzzle.commandStack,
                                            user_note = puzzle.userNote,
                                            rating_level = if (updateRating) puzzle.ratingLevel.toLong() else puzzleSummaries.first().rating_level,
                                            rating_value = if (updateRating) puzzle.ratingValue.toLong() else puzzleSummaries.first().rating_value,
                                            suid = puzzle.suid,
                                            solution = puzzle.solution,
                                            rating_strategies = if (updateRating) puzzle.ratingStrategies else puzzleSummaries.first().rating_strategies,
                                            rating_version = if (updateRating) puzzle.ratingVersion.toLong() else puzzleSummaries.first().rating_version,
                                            is_solver_used = if (puzzle.state == SudokuGame.GAME_STATE_COMPLETED && puzzle.time == 0L) 1L else 0L,
                                            id = puzzleSummaries.first()._id
                                        )
                                        affectedFolders.add(existingFId!!)
                                        updated++
                                    } else {
                                        duplicates++
                                    }
                                }
                            }

                            /** Import strategy CLEAN
                             * rating will be updated from import only if newer
                             * reset historical and statistical data (== reset game)
                             * CREATE
                             * - create the puzzle only if the original values
                             *   are not present in the destination folder
                             * UPDATE
                             * - update only the puzzle with the correct pseudo key
                             * - update the puzzle only in the destination folder
                             * - update only not started puzzles
                             */
                            ImportStrategy.CLEAN -> {
                                val existingFId = findExistingFolderId(puzzle)
                                val existing = existingFId != null && existsInFolder(existingFId, orig)
                                if (!existing) {
                                    val destFolderId = resolveFolderIdOnDemand(puzzle)
                                    affectedFolders.add(destFolderId)
                                    puzzleQueries.insertPuzzle(
                                        folder_id = destFolderId,
                                        created = puzzle.created,
                                        state = SudokuGame.GAME_STATE_NOT_STARTED.toLong(),
                                        time = 0L,
                                        mistake_counter = null,
                                        hint_usage = null,
                                        last_played = 0L,
                                        original_values = orig,
                                        cells_data = null,
                                        command_stack = null,
                                        user_note = puzzle.userNote,
                                        rating_level = puzzle.ratingLevel.toLong(),
                                        rating_value = puzzle.ratingValue.toLong(),
                                        suid = puzzle.suid,
                                        solution = puzzle.solution,
                                        rating_strategies = puzzle.ratingStrategies,
                                        rating_version = puzzle.ratingVersion.toLong(),
                                        is_solver_used = 0L
                                    )
                                    imported++
                                } else {
                                    var shouldUpdate = false
                                    // read puzzle with pseudo key
                                    val puzzleSummaries =
                                        puzzleQueries.selectPuzzleDetailsForImportByFolderIdOriginalValueCreated(
                                            existingFId,
                                            orig,
                                            puzzle.created
                                        ).executeAsList()
                                    // only one found?
                                    if (puzzleSummaries.size == 1) {
                                        shouldUpdate = true
                                    }
                                    // if update allowed?
                                    if (shouldUpdate) {
                                        if (puzzleSummaries.first().state != SudokuGame.GAME_STATE_NOT_STARTED.toLong()) {
                                            shouldUpdate = false
                                        }
                                    }
                                    // update
                                    if (shouldUpdate) {
                                        val updateRating =
                                            puzzleSummaries.first().rating_version < puzzle.ratingVersion.toLong()
                                        puzzleQueries.updatePuzzle(
                                            folder_id = puzzleSummaries.first().folder_id,
                                            created = puzzle.created,
                                            state = SudokuGame.GAME_STATE_NOT_STARTED.toLong(),
                                            time = 0L,
                                            mistake_counter = null,
                                            hint_usage = null,
                                            last_played = 0L,
                                            original_values = orig,
                                            cells_data = null,
                                            command_stack = null,
                                            user_note = puzzle.userNote,
                                            rating_level = if (updateRating) puzzle.ratingLevel.toLong() else puzzleSummaries.first().rating_level,
                                            rating_value = if (updateRating) puzzle.ratingValue.toLong() else puzzleSummaries.first().rating_value,
                                            suid = puzzle.suid,
                                            solution = puzzle.solution,
                                            rating_strategies = if (updateRating) puzzle.ratingStrategies else puzzleSummaries.first().rating_strategies,
                                            rating_version = if (updateRating) puzzle.ratingVersion.toLong() else puzzleSummaries.first().rating_version,
                                            is_solver_used = 0L,
                                            id = puzzleSummaries.first()._id
                                        )
                                        affectedFolders.add(existingFId)
                                        updated++
                                    } else {
                                        duplicates++
                                    }
                                }
                            }

                            ImportStrategy.SYNCHRONIZE -> {
                                val existingFId = findExistingFolderId(puzzle)
                                val existingSummary = if (existingFId != null) getExistingSummaryInFolder(existingFId, orig) else null
                                if (existingSummary == null) {
                                    val destFolderId = resolveFolderIdOnDemand(puzzle)
                                    affectedFolders.add(destFolderId)
                                    puzzleQueries.insertPuzzle(
                                        folder_id = destFolderId,
                                        created = puzzle.created,
                                        state = puzzle.state.toLong(),
                                        time = puzzle.time,
                                        mistake_counter = puzzle.mistakeCounter?.toLong(),
                                        hint_usage = puzzle.hintUsage?.toLong(),
                                        last_played = puzzle.lastPlayed,
                                        original_values = orig,
                                        cells_data = puzzle.cellsData,
                                        command_stack = puzzle.commandStack,
                                        user_note = puzzle.userNote,
                                        rating_level = puzzle.ratingLevel.toLong(),
                                        rating_value = puzzle.ratingValue.toLong(),
                                        suid = puzzle.suid,
                                        solution = puzzle.solution,
                                        rating_strategies = puzzle.ratingStrategies,
                                        rating_version = puzzle.ratingVersion.toLong(),
                                        is_solver_used = if (puzzle.state == SudokuGame.GAME_STATE_COMPLETED && puzzle.time == 0L) 1L else 0L
                                    )
                                    imported++
                                } else {
                                    puzzleQueries.updatePuzzle(
                                        folder_id = existingFId!!,
                                        created = existingSummary.mergedCreated(puzzle.created),
                                        state = puzzle.state.toLong(),
                                        time = puzzle.time,
                                        mistake_counter = puzzle.mistakeCounter?.toLong(),
                                        hint_usage = puzzle.hintUsage?.toLong(),
                                        last_played = puzzle.lastPlayed,
                                        original_values = orig,
                                        cells_data = puzzle.cellsData,
                                        command_stack = puzzle.commandStack,
                                        user_note = puzzle.userNote,
                                        rating_level = puzzle.ratingLevel.toLong(),
                                        rating_value = puzzle.ratingValue.toLong(),
                                        suid = puzzle.suid,
                                        solution = puzzle.solution,
                                        rating_strategies = puzzle.ratingStrategies,
                                        rating_version = puzzle.ratingVersion.toLong(),
                                        is_solver_used = if (puzzle.state == SudokuGame.GAME_STATE_COMPLETED && puzzle.time == 0L) 1L else 0L,
                                        id = existingSummary.id
                                    )
                                    affectedFolders.add(existingFId)
                                    updated++
                                }
                            }
                        }
                        processed++
                    }
                }
                onProgress?.invoke(processed, total, imported, duplicates)
                if (cancelled) break
            }
        }

        return ImportResult(
            totalProcessed = processed,
            importedCount = imported,
            duplicatesCount = duplicates,
            isCancelled = cancelled,
            affectedFolderIds = affectedFolders,
            updatedCount = updated
        )
    }

    private companion object {
        const val DECEMBER_CHALLENGE = "690040013400792008000010000000409000004573200000020000000108000007000300041237890"
    }
}
