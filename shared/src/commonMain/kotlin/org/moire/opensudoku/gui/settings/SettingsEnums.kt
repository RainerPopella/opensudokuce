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

import org.moire.opensudoku.game.SudokuGame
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

/** Number shown under each keypad digit. */
enum class DigitCountMode {
    OFF,
    PLACED,
    REMAINING;

    fun toPreferenceValue(): String = name.lowercase()

    /** The number to show for a digit that is on the board [placed] times, or null when counts are off. */
    fun countFor(placed: Int): Int? = when (this) {
        OFF -> null
        PLACED -> placed
        REMAINING -> 9 - placed
    }

    companion object {
        fun fromString(string: String?): DigitCountMode? = entries.firstOrNull { it.toPreferenceValue() == string }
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

enum class FolderSortField { ORDER_ADDED, NAME, SOLVED, PUZZLE_COUNT, DATE }

/** Saved by name, so the names must stay stable. */
enum class FolderSortOption(val field: FolderSortField, val isAscending: Boolean) {
    NAME_ASC(FolderSortField.NAME, true),
    NAME_DESC(FolderSortField.NAME, false),
    PROGRESS_ASC(FolderSortField.SOLVED, true),
    PROGRESS_DESC(FolderSortField.SOLVED, false),
    PUZZLES_COUNT_ASC(FolderSortField.PUZZLE_COUNT, true),
    PUZZLES_COUNT_DESC(FolderSortField.PUZZLE_COUNT, false),
    DATE_CREATED_DESC(FolderSortField.DATE, false),
    DATE_CREATED_ASC(FolderSortField.DATE, true),
    ID_ASC(FolderSortField.ORDER_ADDED, true),
    ID_DESC(FolderSortField.ORDER_ADDED, false);

    companion object {
        fun of(field: FolderSortField, isAscending: Boolean): FolderSortOption =
            entries.first { it.field == field && it.isAscending == isAscending }

        fun fromName(name: String?): FolderSortOption {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NAME_ASC
        }
    }
}

/** A status the puzzle list can be limited to. Several can be chosen together; none means all puzzles. Saved by name, so the names must stay stable. */
enum class PuzzleStatusFilter(val state: Int) {
    NOT_STARTED(SudokuGame.GAME_STATE_NOT_STARTED),
    PLAYING(SudokuGame.GAME_STATE_PLAYING),
    SOLVED(SudokuGame.GAME_STATE_COMPLETED);

    companion object {
        /** Turns [status] on or off in [chosen]. Choosing every status is the same as choosing none. */
        fun toggle(chosen: Set<PuzzleStatusFilter>, status: PuzzleStatusFilter): Set<PuzzleStatusFilter> {
            val toggled = if (status in chosen) chosen - status else chosen + status
            return if (toggled.size == entries.size) emptySet() else toggled
        }

        fun toPreferenceValue(chosen: Set<PuzzleStatusFilter>): String = chosen.sorted().joinToString(",") { it.name }

        fun fromPreferenceValue(value: String): Set<PuzzleStatusFilter> {
            val names = value.split(",")
            return entries.filter { it.name in names }.toSet()
        }
    }
}

enum class PuzzleSortField {
    CREATED,
    NUMBER,
    PLAY_TIME,
    LAST_PLAYED,
    DIFFICULTY,
    STATUS;

    /** False when every puzzle with the chosen [statuses] has the same value in this field, so sorting by it changes nothing. */
    fun isUsefulFor(statuses: Set<PuzzleStatusFilter>): Boolean = when (this) {
        STATUS -> statuses.size != 1
        PLAY_TIME, LAST_PLAYED -> statuses != setOf(PuzzleStatusFilter.NOT_STARTED)
        CREATED, NUMBER, DIFFICULTY -> true
    }
}

/** Saved by name, so the names must stay stable. */
enum class PuzzleSortOption(val field: PuzzleSortField, val isAscending: Boolean) {
    NUMBER_ASC(PuzzleSortField.NUMBER, true),
    NUMBER_DESC(PuzzleSortField.NUMBER, false),
    CREATED_ASC(PuzzleSortField.CREATED, true),
    CREATED_DESC(PuzzleSortField.CREATED, false),
    TIME_ASC(PuzzleSortField.PLAY_TIME, true),
    TIME_DESC(PuzzleSortField.PLAY_TIME, false),
    STATUS_SOLVED_FIRST(PuzzleSortField.STATUS, false),

    /** Started puzzles, then not started, then solved. */
    STATUS_UNSOLVED_FIRST(PuzzleSortField.STATUS, true),
    LAST_PLAYED_DESC(PuzzleSortField.LAST_PLAYED, false),
    LAST_PLAYED_ASC(PuzzleSortField.LAST_PLAYED, true),
    RATING_DESC(PuzzleSortField.DIFFICULTY, false),
    RATING_ASC(PuzzleSortField.DIFFICULTY, true);

    companion object {
        fun of(field: PuzzleSortField, isAscending: Boolean): PuzzleSortOption =
            entries.first { it.field == field && it.isAscending == isAscending }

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
