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

package io.github.opensudokuce.game

expect fun currentTimeMillis(): Long

/** Returns a compact timestamp string for export file names, e.g. "2026-10-18_13-15-34". */
expect fun getTimestamp(): String

/** Whether it is December in the device's time zone. */
fun isDecember(timestamp: String = getTimestamp()): Boolean = timestamp.substring(5, 7) == "12"

/** Formats epoch milliseconds as a localized date and time string. */
expect fun formatDateTime(millis: Long): String
