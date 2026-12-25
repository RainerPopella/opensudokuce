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

import android.app.Activity
import android.app.UiModeManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.opensudokuce.db.AndroidDatabaseDriverFactory
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.gui.Tag
import io.github.opensudokuce.gui.screen.SudokuScanActivity
import io.github.opensudokuce.platform.EXTERNAL_IMPORT_CACHE_NAME
import io.github.opensudokuce.platform.copyToImportCache
import io.github.opensudokuce.platform.copyUriToImportCache
import io.github.opensudokuce.platform.queryDisplayName
import io.github.opensudokuce.settings.AndroidSettingsFactory
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.OpenSudokuApp
import io.github.opensudokuce.ui.startup.DatabaseStartup
import io.github.opensudokuce.ui.startup.DatabaseStartupGate
import io.github.opensudokuce.ui.tv.LocalIsTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private var pendingScanCallback: ((String) -> Unit)? = null

    private val scanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val cellCollection = result.data?.getStringExtra(Tag.CELL_COLLECTION)
            if (!cellCollection.isNullOrEmpty()) {
                pendingScanCallback?.invoke(cellCollection)
            }
        }
        pendingScanCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val settingsRepository = remember(context) {
                GameSettingsRepository(AndroidSettingsFactory(context).createSettings())
            }
            val startup = remember { databaseStartup(settingsRepository).apply { waitBriefly() } }

            var externalFile by remember { mutableStateOf<ImportFile?>(null) }

            LaunchedEffect(intent) {
                externalFile = withContext(Dispatchers.IO) { copyImportIntentToCache(intent) }
            }

            val isTv = remember { isTelevision() }
            val canScan = remember { hasScannerLibrary() && (!isTv || packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) }

            CompositionLocalProvider(LocalIsTv provides isTv) {
                DatabaseStartupGate(startup, settingsRepository) { repository ->
                    OpenSudokuApp(
                        repository = repository,
                        settingsRepository = settingsRepository,
                        onScanPuzzle = if (!canScan) null else { folderId, onScanned ->
                            pendingScanCallback = onScanned
                            val scanIntent = Intent(this@MainActivity, SudokuScanActivity::class.java).apply {
                                putExtra(Tag.FOLDER_ID, folderId)
                            }
                            scanLauncher.launch(scanIntent)
                        },
                        externalFile = externalFile,
                        onExternalFileImported = {
                            externalFile = null
                        },
                        // The demo build counts as a debug one, as in the app icon.
                        isDebugBuild = BuildConfig.BUILD_TYPE != "release"
                    )
                }
            }
        }
    }

    private fun isTelevision(): Boolean =
        getSystemService(UiModeManager::class.java)?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

    /** The build leaves OpenCV out for some processors. */
    private fun hasScannerLibrary(): Boolean = File(applicationInfo.nativeLibraryDir, System.mapLibraryName("opencv_java5")).exists()

    private fun databaseStartup(settingsRepository: GameSettingsRepository): DatabaseStartup =
        processDatabaseStartup ?: DatabaseStartup(
            driverFactory = AndroidDatabaseDriverFactory(applicationContext),
            onNewInstallation = { settingsRepository.sortFoldersByOrderAddedUnlessChosen() }
        ).also { processDatabaseStartup = it }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    /**
     * Copies a file (or shared text) opened with the app into the app cache, so the import can stream it
     * instead of loading it into memory. Returns null when the intent carries nothing to import.
     */
    private fun copyImportIntentToCache(incomingIntent: Intent?): ImportFile? {
        if (incomingIntent == null) return null
        val action = incomingIntent.action
        val isView = action == Intent.ACTION_VIEW
        val isSend = action == Intent.ACTION_SEND
        if (!isView && !isSend) return null

        val uri: Uri? = incomingIntent.data
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM)
            }

        val file = try {
            if (uri != null) {
                val fileName = queryDisplayName(this, uri) ?: uri.lastPathSegment
                copyUriToImportCache(this, uri, EXTERNAL_IMPORT_CACHE_NAME, fileName)
            } else {
                val text = incomingIntent.getStringExtra(Intent.EXTRA_TEXT)
                if (text.isNullOrBlank()) return null
                copyToImportCache(this, text.byteInputStream(Charsets.UTF_8), EXTERNAL_IMPORT_CACHE_NAME, null)
            }
        } catch (_: Exception) {
            null
        }
        return file?.takeIf { it.sizeBytes > 0L }
    }

    private companion object {
        /** Kept for the whole process, so a recreated or reopened activity joins a running database update. */
        var processDatabaseStartup: DatabaseStartup? = null
    }
}
