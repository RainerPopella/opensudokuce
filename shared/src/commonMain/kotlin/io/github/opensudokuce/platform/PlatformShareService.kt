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

interface PlatformShareService {
    fun shareText(text: String, title: String = "")

    /** Offers a text file for saving, sharing and copying to the clipboard. */
    fun shareFile(fileName: String, content: String)

    /** Offers a file that [write] creates at the given path for saving and sharing. */
    fun shareBinaryFile(fileName: String, write: (path: String) -> Unit)
}

@Composable
expect fun rememberShareService(): PlatformShareService
