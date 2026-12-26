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

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun getTimestamp(): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US)
    return sdf.format(java.util.Date())
}

actual fun utcOffsetMillis(atMillis: Long, timeZoneId: String?): Long =
    (timeZoneId?.let(java.util.TimeZone::getTimeZone) ?: java.util.TimeZone.getDefault()).getOffset(atMillis).toLong()

actual fun formatDateTime(millis: Long): String {
    val df = java.text.DateFormat.getDateTimeInstance(
        java.text.DateFormat.MEDIUM,
        java.text.DateFormat.SHORT
    )
    return df.format(java.util.Date(millis))
}
