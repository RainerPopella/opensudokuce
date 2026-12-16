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

package org.moire.opensudoku

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import org.moire.opensudoku.db.IosDatabaseDriverFactory
import org.moire.opensudoku.game.io.ImportFile
import org.moire.opensudoku.platform.EXTERNAL_IMPORT_CACHE_NAME
import org.moire.opensudoku.platform.copyUrlToImportCache
import org.moire.opensudoku.db.OpenSudokuDatabase
import org.moire.opensudoku.repository.DatabaseSeeder
import org.moire.opensudoku.repository.SqlDelightSudokuRepository
import org.moire.opensudoku.settings.GameSettingsRepository
import org.moire.opensudoku.settings.IosSettingsFactory
import org.moire.opensudoku.ui.OpenSudokuApp
import platform.Foundation.NSURL
import platform.UIKit.UIViewController

object IosFileImporter {
    var incomingFile by mutableStateOf<ImportFile?>(null)
}

/**
 * Called from Swift for a file opened with the app. Copies it into app storage while the caller holds the
 * security-scoped access, so the import can stream it later without loading it into memory.
 */
fun handleIncomingFileUrl(url: NSURL, fileName: String?) {
    val file = copyUrlToImportCache(url, EXTERNAL_IMPORT_CACHE_NAME, fileName)
    if (file != null && file.sizeBytes > 0L) {
        IosFileImporter.incomingFile = file
    }
}

fun MainViewController(): UIViewController = ComposeUIViewController(
    configure = {
        enforceStrictPlistSanityCheck = false
    }
) {
    val (database, isNewInstallation) = remember {
        val driver = IosDatabaseDriverFactory().createDriver()
        val db = OpenSudokuDatabase(driver)
        db to DatabaseSeeder.seedIfEmpty(db)
    }
    val repository = remember(database) {
        SqlDelightSudokuRepository(database)
    }
    val settingsRepository = remember {
        val settings = IosSettingsFactory().createSettings()
        GameSettingsRepository(settings).apply {
            if (isNewInstallation) sortFoldersByOrderAddedUnlessChosen()
        }
    }

    OpenSudokuApp(
        repository = repository,
        settingsRepository = settingsRepository,
        externalFile = IosFileImporter.incomingFile,
        onExternalFileImported = {
            IosFileImporter.incomingFile = null
        }
    )
}
