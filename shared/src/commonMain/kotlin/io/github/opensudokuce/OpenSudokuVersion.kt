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

/**
 * Global application version definition synchronized across Android and iOS.
 */
object OpenSudokuVersion {
    const val VERSION_NAME = "1.6.0"
    const val VERSION_CODE = 100600000L

    /** Beta releases have ordinary version numbers, because Apple accepts only digits; this only adds a label to them. */
    const val IS_BETA = true

    /** The version as shown to the player. */
    val displayName: String = if (IS_BETA) "$VERSION_NAME beta" else VERSION_NAME
}
