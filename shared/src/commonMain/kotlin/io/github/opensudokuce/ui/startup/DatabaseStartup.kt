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

package io.github.opensudokuce.ui.startup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.opensudokuce.db.DatabaseDriverFactory
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.addPuzzleListIndexIfMissing
import io.github.opensudokuce.repository.DatabaseSeeder
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.repository.SudokuRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Opens the puzzle database in the background, with everything an update of the app has to do to it, which can take
 * many seconds for a large collection. Create one per process: a second opening would collide with a running update.
 *
 * @param createDriverFactory gets a callback to call before a one-time update of an existing database
 * @param onNewInstallation called before [repository] is set, when the first puzzles were added to an empty database
 */
class DatabaseStartup(
    createDriverFactory: (onUpdate: () -> Unit) -> DatabaseDriverFactory,
    onNewInstallation: () -> Unit
) {
    /** Null until the database is ready. */
    var repository by mutableStateOf<SudokuRepository?>(null)
        private set

    /** True while a one-time update runs, as opposed to an ordinary slow start. */
    var isUpdating by mutableStateOf(false)
        private set

    /** Why the database could not be opened. */
    var failure by mutableStateOf<Throwable?>(null)
        private set

    private val job = CoroutineScope(Dispatchers.Default).launch {
        try {
            val driver = createDriverFactory { isUpdating = true }.createDriver()
            val database = OpenSudokuDatabase(driver)
            if (DatabaseSeeder.seedIfEmpty(database)) onNewInstallation()
            addPuzzleListIndexIfMissing(driver, onAdding = { isUpdating = true })
            repository = SqlDelightSudokuRepository(database)
        } catch (e: Throwable) {
            failure = e
        }
    }

    /** Waits for an ordinary, fast start, so that the first frame already shows the app and not an empty screen. */
    fun waitBriefly() {
        if (job.isCompleted) return
        runBlocking { withTimeoutOrNull(MAX_WAIT_MS) { job.join() } }
    }

    private companion object {
        const val MAX_WAIT_MS = 300L
    }
}
