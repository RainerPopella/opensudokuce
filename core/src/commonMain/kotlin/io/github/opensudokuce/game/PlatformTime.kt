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

/** How far the time zone [timeZoneId] (that of the device if null) is ahead of UTC at [atMillis], in milliseconds. */
expect fun utcOffsetMillis(atMillis: Long, timeZoneId: String? = null): Long

/**
 * The first moment of the day that starts at [utcMidnight] in UTC, in the time zone [timeZoneId] (that of the device if null).
 * It is midnight, or later where the clock is moved forward at midnight.
 */
fun startOfLocalDay(utcMidnight: Long, timeZoneId: String? = null): Long {
    // Local midnight is less than a day away from midnight in UTC, so only a change of the clock between these two can matter.
    val before = utcOffsetMillis(utcMidnight - MILLIS_PER_DAY, timeZoneId)
    val after = utcOffsetMillis(utcMidnight + MILLIS_PER_DAY, timeZoneId)
    val earlier = utcMidnight - maxOf(before, after)
    val later = utcMidnight - minOf(before, after)
    return if (before == after || utcOffsetMillis(earlier, timeZoneId) == maxOf(before, after)) earlier else later
}

internal const val MILLIS_PER_DAY = 86_400_000L

/** Formats epoch milliseconds as a localized date and time string. */
expect fun formatDateTime(millis: Long): String
