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
import io.github.opensudokuce.repository.DatabaseSeeder
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.repository.SudokuRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.default_folder_easy
import opensudoku.shared.generated.resources.default_folder_hard
import opensudoku.shared.generated.resources.default_folder_medium
import org.jetbrains.compose.resources.getString

/** Names of the folders that a new installation starts with. */
data class DefaultFolderNames(val easy: String, val medium: String, val hard: String)

/** The names in the language of the app. */
suspend fun localizedDefaultFolderNames() = DefaultFolderNames(
    easy = getString(Res.string.default_folder_easy),
    medium = getString(Res.string.default_folder_medium),
    hard = getString(Res.string.default_folder_hard)
)

/**
 * Opens the puzzle database in the background and fills a new one with the first puzzles. Create one per process.
 *
 * @param onNewInstallation called before [repository] is set, when the first puzzles were added to an empty database
 * @param defaultFolderNames called only for an empty database; if it fails, the folders get English names
 */
class DatabaseStartup(
    driverFactory: DatabaseDriverFactory,
    onNewInstallation: () -> Unit,
    defaultFolderNames: suspend () -> DefaultFolderNames = ::localizedDefaultFolderNames
) {
    /** Null until the database is ready. */
    var repository by mutableStateOf<SudokuRepository?>(null)
        private set

    /** True while the database schema is being migrated to a newer version. */
    var isMigrating by mutableStateOf(false)
        private set

    /** Why the database could not be opened. */
    var failure by mutableStateOf<Throwable?>(null)
        private set

    private val job = CoroutineScope(Dispatchers.Default).launch {
        try {
            val driver = driverFactory.createDriver { isMigrating = true }
            val database = OpenSudokuDatabase(driver)
            if (DatabaseSeeder.isEmpty(database)) {
                val names = try {
                    defaultFolderNames()
                } catch (_: Throwable) {
                    DefaultFolderNames("Easy", "Medium", "Hard")
                }
                if (DatabaseSeeder.seedIfEmpty(database, names.easy, names.medium, names.hard)) onNewInstallation()
            }
            repository = SqlDelightSudokuRepository(driver, driverFactory::openBackup)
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
