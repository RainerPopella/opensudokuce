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

package org.moire.opensudoku.gui.settings

enum class WrongValueHighlightMode {
    OFF,
    DIRECT,
    INDIRECT;

    fun toPreferenceValue(): String = when (this) {
        OFF -> "off"
        DIRECT -> "direct"
        INDIRECT -> "indirect"
    }

    companion object {
        fun fromString(string: String?): WrongValueHighlightMode {
            return when (string?.lowercase()) {
                "off", "false" -> OFF
                "direct" -> DIRECT
                "indirect", "true" -> INDIRECT
                else -> INDIRECT
            }
        }
    }
}

enum class SameValueHighlightMode {
    NONE,
    NUMBERS,
    NUMBERS_AND_MARK_VALUES,
    NUMBERS_AND_MARK_CELLS,
    HINTS_ONLY;

    companion object {
        fun fromString(string: String?): SameValueHighlightMode {
            return when (string?.lowercase()) {
                "values" -> NUMBERS_AND_MARK_VALUES
                "cells" -> NUMBERS_AND_MARK_CELLS
                "off", "none", "false" -> NONE
                else -> NUMBERS
            }
        }
    }
}

enum class DoubleMarksMode {
    SINGLE,
    WITH_CORNER,
    WITH_POSITIONAL;

    fun toPreferenceValue(): String = when (this) {
        SINGLE -> "single"
        WITH_POSITIONAL -> "positional"
        WITH_CORNER -> "corner"
    }

    companion object {
        fun fromString(string: String?): DoubleMarksMode {
            return when (string) {
                "corner", "WITH_CORNER" -> WITH_CORNER
                "positional", "WITH_POSITIONAL" -> WITH_POSITIONAL
                else -> SINGLE
            }
        }
    }
}

enum class InputMethodMode(val id: Int) {
    CONTROL_PANEL(0),
    INSERT_ON_TAP(1),
    POPUP_DIAL(2);

    fun next(): InputMethodMode = when (this) {
        CONTROL_PANEL -> INSERT_ON_TAP
        INSERT_ON_TAP -> POPUP_DIAL
        POPUP_DIAL -> CONTROL_PANEL
    }

    companion object {
        fun fromId(id: Int): InputMethodMode {
            return entries.firstOrNull { it.id == id } ?: CONTROL_PANEL
        }
    }
}

enum class ImportStrategy(val value: Int, val key: String) {
    NO_DUPLICATES(0, "nodup"),
    CLEAN(1, "clean"),
    SYNCHRONIZE(2, "sync");

    companion object {
        fun fromKey(key: String?): ImportStrategy = when (key?.lowercase()) {
            "clean" -> CLEAN
            "sync" -> SYNCHRONIZE
            else -> NO_DUPLICATES
        }

        fun fromValue(value: Int): ImportStrategy = when (value) {
            1 -> CLEAN
            2 -> SYNCHRONIZE
            else -> NO_DUPLICATES
        }
    }
}

enum class FolderSortOption {
    NAME_ASC,
    NAME_DESC,
    PROGRESS_DESC,
    PUZZLES_COUNT_DESC,
    DATE_CREATED_DESC,
    DATE_CREATED_ASC,
    ID_ASC,
    ID_DESC;

    companion object {
        fun fromName(name: String?): FolderSortOption {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NAME_ASC
        }
    }
}

enum class PuzzleStatusFilter {
    ALL,
    NOT_STARTED,
    PLAYING,
    SOLVED;

    companion object {
        fun fromName(name: String?): PuzzleStatusFilter {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ALL
        }
    }
}

enum class PuzzleSortOption {
    NUMBER_ASC,
    NUMBER_DESC,
    CREATED_ASC,
    CREATED_DESC,
    TIME_ASC,
    TIME_DESC,
    STATUS_SOLVED_FIRST,
    STATUS_UNSOLVED_FIRST,
    LAST_PLAYED_DESC,
    LAST_PLAYED_ASC,
    RATING_DESC,
    RATING_ASC;

    companion object {
        fun fromName(name: String?): PuzzleSortOption {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CREATED_DESC
        }
    }
}

/** Share of a cell's width or height along its inner borders where "Insert on tap" taps are guarded (see [TapSafetyZoneMode]). */
enum class TapSafetyZone(val edgeFraction: Float) {
    OFF(0f),
    SMALL(0.1f),
    LARGE(0.2f);

    fun toPreferenceValue(): String = when (this) {
        OFF -> "off"
        SMALL -> "small"
        LARGE -> "large"
    }

    companion object {
        fun fromString(string: String?): TapSafetyZone = when (string?.lowercase()) {
            "small" -> SMALL
            "large" -> LARGE
            else -> OFF
        }
    }
}

/** How taps in the [TapSafetyZone] margin are handled. */
enum class TapSafetyZoneMode {
    /** Every tap in the margin is ignored. */
    DEAD_ZONE,

    /** Like [DEAD_ZONE], but in value entry a tap goes to the tapped cell or the neighbour across the nearest border when it has the entered digit as a pencil mark. */
    SMART_ZONE;

    fun toPreferenceValue(): String = when (this) {
        DEAD_ZONE -> "dead"
        SMART_ZONE -> "smart"
    }

    companion object {
        fun fromString(string: String?): TapSafetyZoneMode = when (string?.lowercase()) {
            "smart" -> SMART_ZONE
            else -> DEAD_ZONE
        }
    }
}

/** A detail shown in each row of the puzzle list, which the user can turn on or off. The puzzle title is always shown. */
enum class PuzzleListItem(val preferenceKey: String) {
    THUMBNAIL("puzzle_list_show_thumbnail"),
    STATUS("puzzle_list_show_status"),
    PLAYING_TIME("puzzle_list_show_time"),
    LAST_PLAYED("puzzle_list_show_last_played"),
    DIFFICULTY("puzzle_list_show_difficulty"),
    MISTAKES_AND_HINTS("puzzle_list_show_mistakes_and_hints"),
    NOTE("puzzle_list_show_note"),
    SUID("puzzle_list_show_suid")
}
