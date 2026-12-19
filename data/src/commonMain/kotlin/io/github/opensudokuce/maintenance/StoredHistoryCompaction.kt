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

package io.github.opensudokuce.maintenance

import io.github.opensudokuce.repository.SudokuRepository
import kotlin.concurrent.Volatile

/**
 * Shrinks undo histories stored before issue #260, which list the pencil marks of all 81 cells for every value entry.
 * Loading a puzzle compacts its history ([io.github.opensudokuce.game.command.CommandStack.deserialize]);
 * this task writes the compact history back for puzzles that are not being opened.
 *
 * Puzzles are checked in ID windows. The last checked ID is saved, so the scan resumes after a restart
 * and stops once it reaches the newest puzzle; puzzles added later are checked when they appear.
 */
class StoredHistoryCompaction(
    private val repository: SudokuRepository,
    private val loadCheckedUntilId: () -> Long,
    private val saveCheckedUntilId: (Long) -> Unit,
    /** IDs of puzzles open on screen, which save their own (already compacted) history. */
    private val openPuzzleIds: () -> Set<Long>,
    private val windowSize: Long = 500,
) : MaintenanceTask {
    private val pendingIds = ArrayDeque<Long>()
    private var windowEndId = 0L

    @Volatile
    private var isRestartRequested = false

    override fun runStep(): Boolean {
        if (isRestartRequested) {
            isRestartRequested = false
            pendingIds.clear()
            saveCheckedUntilId(0L)
        }
        if (pendingIds.isEmpty()) {
            val checkedUntilId = loadCheckedUntilId()
            val maxId = repository.getMaxPuzzleId()
            if (checkedUntilId >= maxId) return false
            windowEndId = minOf(checkedUntilId + windowSize, maxId)
            pendingIds.addAll(repository.findPuzzleIdsWithFullMarksHistory(checkedUntilId, windowEndId))
            if (pendingIds.isEmpty()) {
                saveCheckedUntilId(windowEndId)
                return true
            }
        }
        val puzzleId = pendingIds.removeFirst()
        if (puzzleId !in openPuzzleIds()) {
            compact(puzzleId)
        }
        if (pendingIds.isEmpty()) {
            saveCheckedUntilId(windowEndId)
        }
        return true
    }

    private fun compact(puzzleId: Long) {
        val game = repository.getPuzzle(puzzleId) ?: return
        val storedStack = game.storedCommandStack ?: return
        val compactStack = game.commandStack.serialize()
        // A stack that could not be read is loaded empty; keep the stored one rather than lose it.
        // Compaction never changes the number of commands, which is the first token.
        if (compactStack.substringBefore('|') != storedStack.substringBefore('|')) return
        if (compactStack.length < storedStack.length) {
            repository.updateCommandStackIfUnchanged(puzzleId, storedStack, compactStack)
        }
    }

    /**
     * Checks all puzzles again from the next step on, e.g. after an import that may have brought old histories
     * into existing rows. Safe to call from any thread.
     */
    fun restart() {
        isRestartRequested = true
    }
}
