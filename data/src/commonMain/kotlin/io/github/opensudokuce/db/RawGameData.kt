/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2025-2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.db

class RawGameData(
    val id: Long,
    val folderId: Long,
    val created: Long,
    val state: Int,
    val playingDuration: Long,
    val mistakeCounter: Int?,
    val hintUsage: Int?,
    val lastPlayed: Long,
    val cellsData: String,
    val commandStack: String,
    val userNote: String,
    val ratingVersion: Int,
    val ratingLevel: Int,
    val ratingValue: Int,
    val ratingStrategies: String?,
    val suid: String?,
    val solution: String?
)
