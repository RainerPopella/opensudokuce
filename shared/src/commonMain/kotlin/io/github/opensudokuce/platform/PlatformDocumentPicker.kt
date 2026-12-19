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

import androidx.compose.runtime.Composable
import io.github.opensudokuce.game.io.ImportFile

interface PlatformDocumentPicker {
    /**
     * Lets the user pick a puzzle file, which is copied into app storage in the background so it can be
     * imported in streaming passes. [onCopying] is called on the main thread when the copy starts;
     * [onFilePicked] on the main thread with the copy, or with null if the file could not be read.
     */
    fun pickDocument(onCopying: () -> Unit = {}, onFilePicked: (ImportFile?) -> Unit)
}

/** Cache file name for a file picked in the import dialog; each pick replaces the previous one. */
const val PICKED_IMPORT_CACHE_NAME = "picked-import.tmp"

/** Cache file name for a file opened from outside the app; each one replaces the previous one. */
const val EXTERNAL_IMPORT_CACHE_NAME = "external-import.tmp"

@Composable
expect fun rememberDocumentPicker(): PlatformDocumentPicker
