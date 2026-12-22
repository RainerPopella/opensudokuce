/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.opensudokuce.game.io.ImportFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.no_file_picker
import org.jetbrains.compose.resources.getString

/** Display name of the document at [uri], or null if the provider does not report one. */
fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        }
    } catch (_: Exception) {
        null
    }
}

private class PickerCallbacks(val onCopying: () -> Unit, val onFilePicked: (ImportFile?) -> Unit)

@Composable
actual fun rememberDocumentPicker(): PlatformDocumentPicker {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeCallbacks by remember { mutableStateOf<PickerCallbacks?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val callbacks = activeCallbacks
        if (uri != null && callbacks != null) {
            callbacks.onCopying()
            coroutineScope.launch {
                val file = withContext(Dispatchers.IO) {
                    try {
                        copyUriToImportCache(context, uri, PICKED_IMPORT_CACHE_NAME, queryDisplayName(context, uri))
                    } catch (_: Throwable) {
                        null
                    }
                }
                callbacks.onFilePicked(file)
            }
        }
    }

    return remember {
        object : PlatformDocumentPicker {
            override fun pickDocument(onCopying: () -> Unit, onFilePicked: (ImportFile?) -> Unit) {
                activeCallbacks = PickerCallbacks(onCopying, onFilePicked)
                try {
                    launcher.launch(arrayOf("*/*"))
                } catch (_: ActivityNotFoundException) {
                    activeCallbacks = null
                    coroutineScope.launch { showNoFilePickerMessage(context) }
                }
            }
        }
    }
}

/** Some devices, mostly TVs, have no system app for choosing files. */
internal suspend fun showNoFilePickerMessage(context: Context) {
    Toast.makeText(context, getString(Res.string.no_file_picker), Toast.LENGTH_LONG).show()
}
