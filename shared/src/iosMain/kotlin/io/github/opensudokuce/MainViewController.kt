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

package io.github.opensudokuce

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import io.github.opensudokuce.db.IosDatabaseDriverFactory
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.platform.EXTERNAL_IMPORT_CACHE_NAME
import io.github.opensudokuce.platform.copyUrlToImportCache
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.IosSettingsFactory
import io.github.opensudokuce.ui.OpenSudokuApp
import io.github.opensudokuce.ui.startup.DatabaseStartup
import io.github.opensudokuce.ui.startup.DatabaseStartupGate
import platform.Foundation.NSURL
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi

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

private var processDatabaseStartup: DatabaseStartup? = null

@OptIn(ExperimentalNativeApi::class)
fun MainViewController(): UIViewController = ComposeUIViewController(
    configure = {
        enforceStrictPlistSanityCheck = false
    }
) {
    val settingsRepository = remember { GameSettingsRepository(IosSettingsFactory().createSettings()) }
    val startup = remember {
        val startup = processDatabaseStartup ?: DatabaseStartup(
            driverFactory = IosDatabaseDriverFactory(),
            onNewInstallation = { settingsRepository.sortFoldersByOrderAddedUnlessChosen() }
        ).also { processDatabaseStartup = it }
        startup.apply { waitBriefly() }
    }

    DatabaseStartupGate(startup, settingsRepository) { repository ->
        OpenSudokuApp(
            repository = repository,
            settingsRepository = settingsRepository,
            externalFile = IosFileImporter.incomingFile,
            onExternalFileImported = {
                IosFileImporter.incomingFile = null
            },
            isDebugBuild = Platform.isDebugBinary
        )
    }
}
