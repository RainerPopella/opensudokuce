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

package org.moire.opensudoku.settings

import com.russhwolf.settings.Settings
import org.moire.opensudoku.game.SudokuGame
import org.moire.opensudoku.game.nextstep.HintLevels
import org.moire.opensudoku.gui.settings.DigitCountMode
import org.moire.opensudoku.gui.settings.DoubleMarksMode
import org.moire.opensudoku.gui.settings.FolderSortOption
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.gui.settings.InputMethodMode
import org.moire.opensudoku.gui.settings.PuzzleListItem
import org.moire.opensudoku.gui.settings.PuzzleSortOption
import org.moire.opensudoku.gui.settings.PuzzleStatusFilter
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import org.moire.opensudoku.ui.theme.ContrastCheck
import org.moire.opensudoku.ui.theme.SudokuColorScheme
import org.moire.opensudoku.ui.theme.colorFromArgbInt
import org.moire.opensudoku.ui.theme.closestBuiltInThemeCode
import org.moire.opensudoku.ui.theme.generateThemeFromPrimaryColor
import org.moire.opensudoku.ui.theme.lowContrastChecks
import org.moire.opensudoku.ui.theme.resolveSudokuColors
import org.moire.opensudoku.ui.theme.toArgbInt
import org.moire.opensudoku.gui.settings.TapSafetyZone
import org.moire.opensudoku.gui.settings.TapSafetyZoneMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode

val LocalGameSettingsRepository = staticCompositionLocalOf<GameSettingsRepository?> { null }

const val FOLDER_SORT_OPTION = "folder_sort_option"
const val PUZZLE_SORT_OPTION = "puzzle_sort_option"
const val PUZZLE_STATUS_FILTER = "puzzle_status_filter"
const val IMPORT_STRATEGY = "import_strategy"
const val DEFAULT_HINT_LEVEL = "default_hint_level"
const val MOST_RECENTLY_PLAYED_PUZZLE_ID = "most_recently_played_puzzle_id"
const val HISTORY_COMPACTION_AFTER_ID = "maintenance_history_compaction_after_id"
const val DOUBLE_MARKS_MODE_KEY = "double_marks_mode"
const val EVEN_BOX_COLORING_ENABLED_LIGHT = "pref_enable_even_box_coloring_light"
const val EVEN_BOX_COLORING_ENABLED_DARK = "pref_enable_even_box_coloring_dark"
const val HIGHLIGHT_WRONG_VALUES = "highlight_wrong_values_mode"
const val HIGHLIGHT_TOUCHED_CELL = "highlight_touched_cell"
const val HIGHLIGHT_COMPLETED_VALUES = "highlight_completed_values"
const val SHOW_NUMBER_TOTALS = "show_number_totals"
const val DIGIT_COUNT_MODE = "digit_count_mode"
const val FILTER_STATE_NOT_STARTED = "filter" + SudokuGame.GAME_STATE_NOT_STARTED
const val FILTER_STATE_PLAYING = "filter" + SudokuGame.GAME_STATE_PLAYING
const val FILTER_STATE_SOLVED = "filter" + SudokuGame.GAME_STATE_COMPLETED
const val FILTER_STATE_WITH_MISTAKES = "filter_with_mistakes"
const val FILTER_STATE_WITH_HINTS = "filter_with_hints"
const val RANDOM_ONLY_UNSOLVED = "random_only_unsolved"
const val RANDOM_ONLY_WITH_MISTAKES = "random_only_with_mistakes"
const val RANDOM_ONLY_WITH_HINTS = "random_only_with_hints"
const val SORT_TYPE = "sort_type"
const val SORT_ORDER = "sort_order"
const val SHOW_TIME = "show_time"
const val SHOW_MISTAKE_COUNTER = "show_mistake_counter"
const val SHOW_PUZZLE_LISTS_ON_STARTUP = "show_puzzle_lists_on_startup"
const val KEEP_SCREEN_ON = "keep_screen_on"
const val SCHEMA_VERSION = "schema_version"
const val SCREEN_BORDER_SIZE = "screen_border_size"
const val HIGHLIGHT_SIMILAR_CELLS = "highlight_similar_cells"
const val FILL_IN_VALID_MARKS_ENABLED = "fill_in_marks_enabled"
const val EDITOR_MOVE_RIGHT_ON_INSERT = "im_move_right_on_insert_move_right"
const val VALIDATE_PENCIL_MARKS = "validate_pencil_marks"
const val BELL_ENABLED = "bell_enabled"
const val REMOVE_MARKS_ON_INPUT = "remove_marks_on_input"
const val TAP_SAFETY_ZONE = "tap_safety_zone"
const val TAP_SAFETY_ZONE_MODE = "tap_safety_zone_mode"
const val IM_MOVE_RIGHT_ON_INSERT = "im_move_right_on_insert_move_right"
const val IM_POPUP_ENABLED = "im_popup"
const val IM_INSERT_ON_TAP_ENABLED = "insert_on_tap"
const val IM_SELECT_ON_TAP_ENABLED = "select_on_tap"
const val BIDIRECTIONAL_SELECTION = "bidirectional_selection"
const val HIGHLIGHT_SIMILAR = "highlight_similar"
const val BACKGROUND_COLOR_ENABLED = "background_color_enabled"
const val SHOW_HINTS = "show_hints"
const val SCAN_PUZZLE_ENABLED = "scan_puzzle_enabled"
const val LIGHT_THEME_KEY = "light_theme"
const val DARK_THEME_KEY = "dark_theme"
const val CUSTOM_LIGHT_BASE_THEME_KEY = "custom_light_base_theme"
const val CUSTOM_DARK_BASE_THEME_KEY = "custom_dark_base_theme"
const val THEME_OPENSUDOKU = "opensudoku"
const val THEME_LATTE = "latte"
const val THEME_SUNRISE = "sunrise"
const val THEME_CRYSTAL = "crystal"
const val THEME_EMERALD = "emerald"
const val THEME_AMETHYST = "amethyst"
const val THEME_PAPER = "paper"
const val THEME_PAPER_LIGHT = "paper_light"
const val THEME_GRAPH_PAPER_LIGHT = "graph_paper_light"
const val THEME_HIGH_CONTRAST = "high_contrast"
const val THEME_HIGH_CONTRAST_LIGHT = "high_contrast_light"

const val THEME_AMOLED = "amoled"
const val THEME_ESPRESSO = "espresso"
const val THEME_HONEY_BEE = "honey_bee"
const val THEME_MIDNIGHT_BLUE = "midnight_blue"
const val THEME_FOREST = "forest"
const val THEME_RUBY = "ruby"
const val THEME_PAPER_DARK = "paper_dark"
const val THEME_GRAPH_PAPER_DARK = "graph_paper_dark"
const val THEME_HIGH_CONTRAST_DARK = "high_contrast_dark"
const val THEME_CUSTOM_LIGHT = "custom_light"
const val THEME_CUSTOM_DARK = "custom_dark"
const val COLOR_PREFERENCE_PREFIX_LIGHT = "custom_light_theme_color"
const val COLOR_PREFERENCE_PREFIX_DARK = "custom_dark_theme_color"
const val LEGACY_THEME_KEY = "theme"
const val HIGHLIGHT_SIMILAR_MARKS_MODE = "highlight_similar_marks_mode"
const val UI_MODE_KEY = "ui_mode"
const val UI_MODE_SYSTEM = "system"
const val UI_MODE_LIGHT = "light"
const val UI_MODE_DARK = "dark"
const val ACTIVE_INPUT_METHOD_INDEX = "active_input_method_index"
const val HAS_SEEN_LONG_TAP_TUTORIAL = "has_seen_long_tap_tutorial"
const val SHOW_TUTORIAL = "show_tutorial"
const val LOW_CONTRAST_NOTICE_SEEN_LIGHT = "low_contrast_notice_seen_light"
const val LOW_CONTRAST_NOTICE_SEEN_DARK = "low_contrast_notice_seen_dark"
const val TUTORIAL_STARTED = "tutorial_started"
const val TUTORIAL_STEP_PREFIX = "tutorial_seen_"
const val TUTORIAL_COLOR_BUTTON_STEP = "color_button"
const val KEYPAD_HIGHLIGHTING_ENABLED = "keypad_highlighting_enabled"
const val LAST_GAME_SELECTED_ROW = "last_game_selected_row"
const val LAST_GAME_SELECTED_COLUMN = "last_game_selected_column"
const val INPUT_METHOD_SELECTED_NUMBER = "input_method_selected_number"
const val INPUT_METHOD_EDIT_MODE = "input_method_edit_mode"
const val FONT_SELECTOR = "display_font_selector"
const val HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"

class GameSettingsRepository(val settings: Settings) {

    init {
        migrateLegacySettingsIfNeeded()
    }

    fun migrateLegacySettingsIfNeeded() {
        migrateLegacySortSettingsIfNeeded()
        if (settings.hasKey(LEGACY_THEME_KEY)) {
            val legacyTheme = settings.getString(LEGACY_THEME_KEY, "")
            if (legacyTheme.isNotEmpty()) {
                when (legacyTheme) {
                    THEME_CUSTOM_LIGHT -> {
                        if (!settings.hasKey(LIGHT_THEME_KEY)) theme = THEME_CUSTOM_LIGHT
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_LIGHT
                    }
                    THEME_CUSTOM_DARK -> {
                        if (!settings.hasKey(DARK_THEME_KEY)) darkTheme = THEME_CUSTOM_DARK
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_DARK
                    }
                    THEME_AMOLED -> {
                        if (!settings.hasKey(DARK_THEME_KEY)) darkTheme = THEME_AMOLED
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_DARK
                    }
                    "dark" -> {
                        if (!settings.hasKey(DARK_THEME_KEY)) darkTheme = THEME_OPENSUDOKU
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_DARK
                    }
                    "light", "default" -> {
                        if (!settings.hasKey(LIGHT_THEME_KEY)) theme = THEME_OPENSUDOKU
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_LIGHT
                    }
                    THEME_PAPER -> {
                        if (!settings.hasKey(LIGHT_THEME_KEY)) theme = THEME_PAPER
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_LIGHT
                    }
                    THEME_HIGH_CONTRAST -> {
                        if (!settings.hasKey(LIGHT_THEME_KEY)) theme = THEME_HIGH_CONTRAST
                        if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_LIGHT
                    }
                    else -> {
                        val darkThemes = setOf(THEME_AMOLED, THEME_ESPRESSO, THEME_HONEY_BEE, THEME_MIDNIGHT_BLUE, THEME_FOREST, THEME_RUBY, THEME_PAPER_DARK, THEME_GRAPH_PAPER_DARK, THEME_HIGH_CONTRAST_DARK)
                        if (darkThemes.contains(legacyTheme)) {
                            if (!settings.hasKey(DARK_THEME_KEY)) darkTheme = legacyTheme
                            if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_DARK
                        } else {
                            if (!settings.hasKey(LIGHT_THEME_KEY)) theme = legacyTheme
                            if (!settings.hasKey(UI_MODE_KEY)) uiMode = UI_MODE_LIGHT
                        }
                    }
                }
            }
        }
    }

    private fun migrateLegacySortSettingsIfNeeded() {
        if (!settings.hasKey(SORT_TYPE)) return

        val legacySortType = settings.getInt(SORT_TYPE, 0)
        val isAscending = settings.getBoolean(SORT_ORDER, false)

        if (!settings.hasKey(FOLDER_SORT_OPTION)) {
            folderSortOption = when (legacySortType) {
                0 -> if (isAscending) FolderSortOption.NAME_ASC else FolderSortOption.NAME_DESC
                1 -> if (isAscending) FolderSortOption.DATE_CREATED_ASC else FolderSortOption.DATE_CREATED_DESC
                2 -> if (isAscending) FolderSortOption.ID_ASC else FolderSortOption.ID_DESC
                else -> if (isAscending) FolderSortOption.NAME_ASC else FolderSortOption.NAME_DESC
            }
        }

        if (!settings.hasKey(PUZZLE_SORT_OPTION)) {
            puzzleSortOption = when (legacySortType) {
                0 -> if (isAscending) PuzzleSortOption.CREATED_ASC else PuzzleSortOption.CREATED_DESC
                1 -> if (isAscending) PuzzleSortOption.TIME_ASC else PuzzleSortOption.TIME_DESC
                2 -> if (isAscending) PuzzleSortOption.LAST_PLAYED_ASC else PuzzleSortOption.LAST_PLAYED_DESC
                3 -> if (isAscending) PuzzleSortOption.RATING_ASC else PuzzleSortOption.RATING_DESC
                else -> if (isAscending) PuzzleSortOption.CREATED_ASC else PuzzleSortOption.CREATED_DESC
            }
        }

        settings.remove(SORT_TYPE)
        settings.remove(SORT_ORDER)
    }

    var schemaVersion: Int
        get() = settings.getInt(SCHEMA_VERSION, 20240205)
        set(value) = settings.putInt(SCHEMA_VERSION, value)

    var screenBorderSize: Int
        get() = settings.getInt(SCREEN_BORDER_SIZE, 0)
        set(value) = settings.putInt(SCREEN_BORDER_SIZE, value)

    var sortType: Int
        get() = settings.getInt(SORT_TYPE, 0)
        set(value) = settings.putInt(SORT_TYPE, value)

    var isSortAscending: Boolean
        get() = settings.getBoolean(SORT_ORDER, false)
        set(value) = settings.putBoolean(SORT_ORDER, value)

    var lastGameSelectedRow: Int
        get() = settings.getInt(LAST_GAME_SELECTED_ROW, -1)
        set(value) = settings.putInt(LAST_GAME_SELECTED_ROW, value)

    var lastGameSelectedColumn: Int
        get() = settings.getInt(LAST_GAME_SELECTED_COLUMN, -1)
        set(value) = settings.putInt(LAST_GAME_SELECTED_COLUMN, value)

    var selectedInputMethod: Int
        get() = settings.getInt(ACTIVE_INPUT_METHOD_INDEX, -1)
        set(value) = settings.putInt(ACTIVE_INPUT_METHOD_INDEX, value)

    var lastGameKeyboardSelectedNumber: Int
        get() = settings.getInt(INPUT_METHOD_SELECTED_NUMBER, 0)
        set(value) = settings.putInt(INPUT_METHOD_SELECTED_NUMBER, value)

    var lastGameKeyboardEditMode: Int
        get() = settings.getInt(INPUT_METHOD_EDIT_MODE, 0)
        set(value) = settings.putInt(INPUT_METHOD_EDIT_MODE, value)

    /** Background history shrinking has checked all puzzles with IDs up to this one. */
    var historyCompactionAfterId: Long
        get() = settings.getLong(HISTORY_COMPACTION_AFTER_ID, 0L)
        set(value) = settings.putLong(HISTORY_COMPACTION_AFTER_ID, value)

    var lastGamePuzzleId: Long
        get() = settings.getLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, 0L)
        set(value) {
            if (value != lastGamePuzzleId) {
                settings.putLong(MOST_RECENTLY_PLAYED_PUZZLE_ID, value)
                lastGameSelectedRow = -1
                lastGameSelectedColumn = -1
                lastGameKeyboardEditMode = 0
                lastGameKeyboardSelectedNumber = 0
            }
        }

    // Same key as the v4 "Move right on value insert" setting, now used only by the puzzle editor.
    var isEditorMoveRightOnInsert: Boolean
        get() = settings.getBoolean(EDITOR_MOVE_RIGHT_ON_INSERT, false)
        set(value) = settings.putBoolean(EDITOR_MOVE_RIGHT_ON_INSERT, value)

    var fillInMarksEnabled: Boolean
        get() = settings.getBoolean(FILL_IN_VALID_MARKS_ENABLED, false)
        set(value) = settings.putBoolean(FILL_IN_VALID_MARKS_ENABLED, value)

    var isValidatePencilMarks: Boolean
        get() = settings.getBoolean(VALIDATE_PENCIL_MARKS, false)
        set(value) = settings.putBoolean(VALIDATE_PENCIL_MARKS, value)

    var bellEnabled: Boolean
        get() = settings.getBoolean(BELL_ENABLED, false)
        set(value) = settings.putBoolean(BELL_ENABLED, value)

    var highlightWrongValues: WrongValueHighlightMode
        get() = WrongValueHighlightMode.fromString(settings.getString(HIGHLIGHT_WRONG_VALUES, ""))
        set(value) = settings.putString(HIGHLIGHT_WRONG_VALUES, value.toPreferenceValue())

    var highlightTouchedCell: Boolean
        get() = settings.getBoolean(HIGHLIGHT_TOUCHED_CELL, true)
        set(value) = settings.putBoolean(HIGHLIGHT_TOUCHED_CELL, value)

    var isRemoveMarksOnInput: Boolean
        get() = settings.getBoolean(REMOVE_MARKS_ON_INPUT, true)
        set(value) = settings.putBoolean(REMOVE_MARKS_ON_INPUT, value)

    var tapSafetyZone: TapSafetyZone
        get() = TapSafetyZone.fromString(settings.getString(TAP_SAFETY_ZONE, ""))
        set(value) = settings.putString(TAP_SAFETY_ZONE, value.toPreferenceValue())

    var tapSafetyZoneMode: TapSafetyZoneMode
        get() = TapSafetyZoneMode.fromString(settings.getString(TAP_SAFETY_ZONE_MODE, ""))
        set(value) = settings.putString(TAP_SAFETY_ZONE_MODE, value.toPreferenceValue())

    var isShowTime: Boolean
        get() = settings.getBoolean(SHOW_TIME, true)
        set(value) = settings.putBoolean(SHOW_TIME, value)

    var isShowMistakeCounter: Boolean
        get() = settings.getBoolean(SHOW_MISTAKE_COUNTER, true)
        set(value) = settings.putBoolean(SHOW_MISTAKE_COUNTER, value)

    var isHighlightCompletedValues: Boolean
        get() = settings.getBoolean(HIGHLIGHT_COMPLETED_VALUES, true)
        set(value) = settings.putBoolean(HIGHLIGHT_COMPLETED_VALUES, value)

    var hasSeenLongTapTutorial: Boolean
        get() = settings.getBoolean(HAS_SEEN_LONG_TAP_TUTORIAL, false)
        set(value) = settings.putBoolean(HAS_SEEN_LONG_TAP_TUTORIAL, value)

    var isShowTutorial: Boolean
        get() = settings.getBoolean(SHOW_TUTORIAL, true)
        set(value) = settings.putBoolean(SHOW_TUTORIAL, value)

    /**
     * Installs that already used the app before the introductory tutorial existed (long-press tutorial seen,
     * tutorial never started) are treated as having finished it. The coloring button step stands on its own: they
     * still get it, and seeing it does not start the rest of the tutorial.
     */
    fun isTutorialStepSeen(step: String): Boolean {
        val default = step != TUTORIAL_COLOR_BUTTON_STEP && !settings.getBoolean(TUTORIAL_STARTED, false) && hasSeenLongTapTutorial
        return settings.getBoolean(TUTORIAL_STEP_PREFIX + step, default)
    }

    fun markTutorialStepSeen(step: String) {
        if (step != TUTORIAL_COLOR_BUTTON_STEP) settings.putBoolean(TUTORIAL_STARTED, true)
        settings.putBoolean(TUTORIAL_STEP_PREFIX + step, true)
    }

    var isKeypadHighlightingEnabled: Boolean
        get() = settings.getBoolean(KEYPAD_HIGHLIGHTING_ENABLED, true)
        set(value) = settings.putBoolean(KEYPAD_HIGHLIGHTING_ENABLED, value)

    var isMoveCellSelectionOnPress: Boolean
        get() = settings.getBoolean(IM_MOVE_RIGHT_ON_INSERT, false)
        set(value) = settings.putBoolean(IM_MOVE_RIGHT_ON_INSERT, value)

    var isPopupEnabled: Boolean
        get() = settings.getBoolean(IM_POPUP_ENABLED, true)
        set(value) = settings.putBoolean(IM_POPUP_ENABLED, value)

    var isInsertOnTapEnabled: Boolean
        get() = settings.getBoolean(IM_INSERT_ON_TAP_ENABLED, true)
        set(value) = settings.putBoolean(IM_INSERT_ON_TAP_ENABLED, value)

    var isControlPanelEnabled: Boolean
        get() = settings.getBoolean(IM_SELECT_ON_TAP_ENABLED, true)
        set(value) = settings.putBoolean(IM_SELECT_ON_TAP_ENABLED, value)

    fun getEnabledInputMethods(): List<InputMethodMode> {
        val list = mutableListOf<InputMethodMode>()
        if (isControlPanelEnabled) list.add(InputMethodMode.CONTROL_PANEL)
        if (isInsertOnTapEnabled) list.add(InputMethodMode.INSERT_ON_TAP)
        if (isPopupEnabled) list.add(InputMethodMode.POPUP_DIAL)
        if (list.isEmpty()) {
            list.add(InputMethodMode.CONTROL_PANEL)
        }
        return list
    }

    var isBidirectionalSelection: Boolean
        get() = settings.getBoolean(BIDIRECTIONAL_SELECTION, true)
        set(value) = settings.putBoolean(BIDIRECTIONAL_SELECTION, value)

    /** "Board Value Selected Highlighting": selecting a value on the board highlights matching values. */
    var isHighlightSimilar: Boolean
        get() = settings.getBoolean(HIGHLIGHT_SIMILAR_CELLS, true) && settings.getBoolean(HIGHLIGHT_SIMILAR, true)
        set(value) {
            settings.putBoolean(HIGHLIGHT_SIMILAR_CELLS, value)
            settings.putBoolean(HIGHLIGHT_SIMILAR, value)
        }

    /**
     * How highlighted values are shown, independent of what triggers highlighting. Never [SameValueHighlightMode.NONE].
     * Stored in the v4 key, where "off" means pencil marks are not highlighted (values only).
     */
    var sameValueHighlightStyle: SameValueHighlightMode
        get() = when (settings.getString(HIGHLIGHT_SIMILAR_MARKS_MODE, "values")) {
            "values" -> SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
            "cells" -> SameValueHighlightMode.NUMBERS_AND_MARK_CELLS
            else -> SameValueHighlightMode.NUMBERS
        }
        set(value) {
            val marksMode = when (value) {
                SameValueHighlightMode.NUMBERS_AND_MARK_CELLS -> "cells"
                SameValueHighlightMode.NUMBERS -> "off"
                else -> "values"
            }
            settings.putString(HIGHLIGHT_SIMILAR_MARKS_MODE, marksMode)
        }

    /** Until the user picks a mode, the on/off value of [SHOW_NUMBER_TOTALS] decides: on means placed digits. */
    var digitCountMode: DigitCountMode
        get() = DigitCountMode.fromString(settings.getString(DIGIT_COUNT_MODE, ""))
            ?: if (settings.getBoolean(SHOW_NUMBER_TOTALS, false)) DigitCountMode.PLACED else DigitCountMode.OFF
        set(value) = settings.putString(DIGIT_COUNT_MODE, value.toPreferenceValue())

    var doubleMarksMode: DoubleMarksMode
        get() = DoubleMarksMode.fromString(settings.getString(DOUBLE_MARKS_MODE_KEY, ""))
        set(value) = settings.putString(DOUBLE_MARKS_MODE_KEY, value.toPreferenceValue())

    var isBackgroundColorEnabled: Boolean
        get() = settings.getBoolean(BACKGROUND_COLOR_ENABLED, false)
        set(value) = settings.putBoolean(BACKGROUND_COLOR_ENABLED, value)

    /** Experimental: scanning a printed puzzle with the camera. */
    var isScanPuzzleEnabled: Boolean
        get() = settings.getBoolean(SCAN_PUZZLE_ENABLED, false)
        set(value) = settings.putBoolean(SCAN_PUZZLE_ENABLED, value)

    var isShowHints: Boolean
        get() = settings.getBoolean(SHOW_HINTS, true)
        set(value) = settings.putBoolean(SHOW_HINTS, value)

    var isShowPuzzleListOnStartup: Boolean
        get() = settings.getBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, false)
        set(value) = settings.putBoolean(SHOW_PUZZLE_LISTS_ON_STARTUP, value)

    var keepScreenOn: Boolean
        get() = settings.getBoolean(KEEP_SCREEN_ON, true)
        set(value) = settings.putBoolean(KEEP_SCREEN_ON, value)

    var isShowNotStarted: Boolean
        get() = settings.getBoolean(FILTER_STATE_NOT_STARTED, true)
        set(value) = settings.putBoolean(FILTER_STATE_NOT_STARTED, value)

    var isShowPlaying: Boolean
        get() = settings.getBoolean(FILTER_STATE_PLAYING, true)
        set(value) = settings.putBoolean(FILTER_STATE_PLAYING, value)

    var isShowCompleted: Boolean
        get() = settings.getBoolean(FILTER_STATE_SOLVED, true)
        set(value) = settings.putBoolean(FILTER_STATE_SOLVED, value)

    var isShowWithMistakes: Boolean
        get() = settings.getBoolean(FILTER_STATE_WITH_MISTAKES, false)
        set(value) = settings.putBoolean(FILTER_STATE_WITH_MISTAKES, value)

    var isShowWithHints: Boolean
        get() = settings.getBoolean(FILTER_STATE_WITH_HINTS, false)
        set(value) = settings.putBoolean(FILTER_STATE_WITH_HINTS, value)

    var randomOnlyUnsolved: Boolean
        get() = settings.getBoolean(RANDOM_ONLY_UNSOLVED, true)
        set(value) = settings.putBoolean(RANDOM_ONLY_UNSOLVED, value)

    var randomOnlyWithMistakes: Boolean
        get() = settings.getBoolean(RANDOM_ONLY_WITH_MISTAKES, false)
        set(value) = settings.putBoolean(RANDOM_ONLY_WITH_MISTAKES, value)

    var randomOnlyWithHints: Boolean
        get() = settings.getBoolean(RANDOM_ONLY_WITH_HINTS, false)
        set(value) = settings.putBoolean(RANDOM_ONLY_WITH_HINTS, value)

    var uiMode: String
        get() = settings.getString(UI_MODE_KEY, UI_MODE_SYSTEM)
        set(value) = settings.putString(UI_MODE_KEY, value)

    var theme: String
        get() = settings.getString(LIGHT_THEME_KEY, THEME_OPENSUDOKU)
        set(value) = settings.putString(LIGHT_THEME_KEY, value)

    var darkTheme: String
        get() = settings.getString(DARK_THEME_KEY, THEME_AMOLED)
        set(value) = settings.putString(DARK_THEME_KEY, value)

    var selectedFont: String
        get() = settings.getString(FONT_SELECTOR, "123456789")
        set(value) = settings.putString(FONT_SELECTOR, value)

    /** Board value highlighting combined with its style: [SameValueHighlightMode.NONE] when board highlighting is off. */
    var sameValueHighlightMode: SameValueHighlightMode
        get() = if (isHighlightSimilar) sameValueHighlightStyle else SameValueHighlightMode.NONE
        set(value) {
            if (value == SameValueHighlightMode.NONE) {
                isHighlightSimilar = false
            } else {
                isHighlightSimilar = true
                sameValueHighlightStyle = value
            }
        }

    var folderSortOption: FolderSortOption
        get() = FolderSortOption.fromName(settings.getString(FOLDER_SORT_OPTION, FolderSortOption.NAME_ASC.name))
        set(value) = settings.putString(FOLDER_SORT_OPTION, value.name)

    /** Keeps the folders of a new installation in the order of their difficulty. A sort order the user chose stays. */
    fun sortFoldersByOrderAddedUnlessChosen() {
        if (!settings.hasKey(FOLDER_SORT_OPTION)) folderSortOption = FolderSortOption.ID_ASC
    }

    var puzzleSortOption: PuzzleSortOption
        get() = PuzzleSortOption.fromName(settings.getString(PUZZLE_SORT_OPTION, PuzzleSortOption.CREATED_DESC.name))
        set(value) = settings.putString(PUZZLE_SORT_OPTION, value.name)

    /** Details shown in the puzzle list rows. */
    val visiblePuzzleListItems: Set<PuzzleListItem>
        get() = PuzzleListItem.entries.filterTo(mutableSetOf()) {
            settings.getBoolean(it.preferenceKey, isShownByDefault(it))
        }

    fun setPuzzleListItemVisible(item: PuzzleListItem, isVisible: Boolean) {
        settings.putBoolean(item.preferenceKey, isVisible)
    }

    /** Until chosen for the list, the playing time follows the gameplay setting that shows it during play. */
    private fun isShownByDefault(item: PuzzleListItem): Boolean = when (item) {
        PuzzleListItem.THUMBNAIL, PuzzleListItem.SUID, PuzzleListItem.MISTAKES_AND_HINTS -> false
        PuzzleListItem.PLAYING_TIME -> isShowTime
        else -> true
    }

    var puzzleStatusFilter: PuzzleStatusFilter
        get() = PuzzleStatusFilter.fromName(settings.getString(PUZZLE_STATUS_FILTER, PuzzleStatusFilter.ALL.name))
        set(value) = settings.putString(PUZZLE_STATUS_FILTER, value.name)

    var activeInputMethod: InputMethodMode
        get() = InputMethodMode.fromId(settings.getInt(ACTIVE_INPUT_METHOD_INDEX, 0))
        set(value) = settings.putInt(ACTIVE_INPUT_METHOD_INDEX, value.id)

    var isHapticFeedbackEnabled: Boolean
        get() = settings.getBoolean(HAPTIC_FEEDBACK_ENABLED, true)
        set(value) = settings.putBoolean(HAPTIC_FEEDBACK_ENABLED, value)

    var defaultHintLevel: HintLevels
        get() {
            val name = settings.getString(DEFAULT_HINT_LEVEL, HintLevels.LEVEL1.name)
            return try {
                HintLevels.valueOf(name)
            } catch (_: Exception) {
                HintLevels.LEVEL1
            }
        }
        set(value) = settings.putString(DEFAULT_HINT_LEVEL, value.name)

    var importStrategy: ImportStrategy
        get() = ImportStrategy.fromKey(settings.getString(IMPORT_STRATEGY, "nodup"))
        set(value) = settings.putString(IMPORT_STRATEGY, value.key)

    fun shouldShowChangelog(versionKey: String): Boolean {
        return !settings.getBoolean("changelog_$versionKey", false)
    }

    fun markChangelogSeen(versionKey: String) {
        settings.putBoolean("changelog_$versionKey", true)
    }

    fun hasKey(key: String): Boolean = settings.hasKey(key)

    fun remove(key: String) = settings.remove(key)

    fun clear() = settings.clear()

    // --- Last Hint State Methods ---

    fun getLastHintLevel(puzzleId: Long): HintLevels? {
        val name = settings.getString("last_hint_level_$puzzleId", "")
        if (name.isEmpty()) return null
        return try {
            HintLevels.valueOf(name)
        } catch (_: Exception) {
            null
        }
    }

    fun getLastHintSignature(puzzleId: Long): String? {
        val sig = settings.getString("last_hint_signature_$puzzleId", "")
        return sig.ifEmpty { null }
    }

    fun getLastHintBoardSnapshot(puzzleId: Long): String? {
        val snap = settings.getString("last_hint_board_$puzzleId", "")
        return snap.ifEmpty { null }
    }

    fun setLastHintState(puzzleId: Long, level: HintLevels, signature: String, boardSnapshot: String) {
        settings.putString("last_hint_level_$puzzleId", level.name)
        settings.putString("last_hint_signature_$puzzleId", signature)
        settings.putString("last_hint_board_$puzzleId", boardSnapshot)
    }

    fun clearLastHintState(puzzleId: Long) {
        settings.remove("last_hint_level_$puzzleId")
        settings.remove("last_hint_signature_$puzzleId")
        settings.remove("last_hint_board_$puzzleId")
    }

    // --- Custom Theme Color Methods ---

    fun getCustomColorKey(isDark: Boolean, suffix: String): String {
        val prefix = if (isDark) COLOR_PREFERENCE_PREFIX_DARK else COLOR_PREFERENCE_PREFIX_LIGHT
        return "$prefix$suffix"
    }

    fun getCustomColor(isDark: Boolean, suffix: String, fallback: Color): Color {
        val key = getCustomColorKey(isDark, suffix)
        return if (settings.hasKey(key)) {
            colorFromArgbInt(settings.getInt(key, fallback.toArgbInt()))
        } else {
            fallback
        }
    }

    fun setCustomColor(isDark: Boolean, suffix: String, color: Color) {
        val key = getCustomColorKey(isDark, suffix)
        settings.putInt(key, color.toArgbInt())
    }

    fun hasCustomColor(isDark: Boolean, suffix: String): Boolean {
        return settings.hasKey(getCustomColorKey(isDark, suffix))
    }

    fun removeCustomColor(isDark: Boolean, suffix: String) {
        settings.remove(getCustomColorKey(isDark, suffix))
    }

    /** True once the user has answered the low contrast question for the custom theme, in the color editor or in a game. */
    fun isLowContrastNoticeSeen(isDark: Boolean): Boolean =
        settings.getBoolean(if (isDark) LOW_CONTRAST_NOTICE_SEEN_DARK else LOW_CONTRAST_NOTICE_SEEN_LIGHT, false)

    fun markLowContrastNoticeSeen(isDark: Boolean) =
        settings.putBoolean(if (isDark) LOW_CONTRAST_NOTICE_SEEN_DARK else LOW_CONTRAST_NOTICE_SEEN_LIGHT, true)

    /** Text colors of the custom theme that are hard to read. */
    fun getLowContrastChecks(isDark: Boolean): List<ContrastCheck> =
        getCustomColorScheme(isDark).lowContrastChecks()

    /** Replaces the hard to read text colors of the custom theme with readable ones. */
    fun fixLowContrast(isDark: Boolean, checks: Collection<ContrastCheck>) {
        for (check in checks) {
            // Read again for every color: an unset even box color follows the ordinary one, which may be fixed by now.
            val scheme = getCustomColorScheme(isDark)
            if (check.isLow(scheme)) setCustomColor(isDark, check.textSuffix, check.readableTextColor(scheme))
        }
    }

    fun getCustomBaseTheme(isDark: Boolean): String {
        val key = if (isDark) CUSTOM_DARK_BASE_THEME_KEY else CUSTOM_LIGHT_BASE_THEME_KEY
        return settings.getString(key, if (isDark) THEME_AMOLED else THEME_OPENSUDOKU)
    }

    fun setCustomBaseTheme(isDark: Boolean, themeCode: String) {
        val key = if (isDark) CUSTOM_DARK_BASE_THEME_KEY else CUSTOM_LIGHT_BASE_THEME_KEY
        settings.putString(key, themeCode)
    }

    fun isEvenBoxColoringEnabled(isDark: Boolean): Boolean {
        val key = if (isDark) EVEN_BOX_COLORING_ENABLED_DARK else EVEN_BOX_COLORING_ENABLED_LIGHT
        return settings.getBoolean(key, false)
    }

    fun setEvenBoxColoringEnabled(isDark: Boolean, enabled: Boolean) {
        val key = if (isDark) EVEN_BOX_COLORING_ENABLED_DARK else EVEN_BOX_COLORING_ENABLED_LIGHT
        settings.putBoolean(key, enabled)
    }

    fun getCustomCellColor(digit: Int, isDark: Boolean, fallback: Color): Color {
        return getCustomColor(isDark, "Value$digit", fallback)
    }

    fun setCustomCellColor(digit: Int, isDark: Boolean, color: Color) {
        setCustomColor(isDark, "Value$digit", color)
    }

    fun resetCustomThemeColors(isDark: Boolean) {
        val prefix = if (isDark) COLOR_PREFERENCE_PREFIX_DARK else COLOR_PREFERENCE_PREFIX_LIGHT
        for (suffix in ALL_CUSTOM_COLOR_SUFFIXES) {
            settings.remove("$prefix$suffix")
        }
    }

    fun resetCustomCellColors(isDark: Boolean) {
        val prefix = if (isDark) COLOR_PREFERENCE_PREFIX_DARK else COLOR_PREFERENCE_PREFIX_LIGHT
        for (i in 1..9) {
            settings.remove("${prefix}Value$i")
        }
    }

    fun resetCustomTheme(isDark: Boolean) {
        resetCustomThemeColors(isDark)
        resetCustomCellColors(isDark)
    }

    fun copyCustomThemeFrom(isDark: Boolean, sourceThemeCode: String) {
        val baseScheme = resolveSudokuColors(darkTheme = isDark, themeVariant = sourceThemeCode)
        setCustomBaseTheme(isDark, sourceThemeCode)
        setCustomColor(isDark, "Line", baseScheme.gridLine)
        setCustomColor(isDark, "SectorLine", baseScheme.sectorLine)
        setCustomColor(isDark, "ValueText", baseScheme.textValue)
        setCustomColor(isDark, "MarksText", baseScheme.textMark)
        setCustomColor(isDark, "Background", baseScheme.cellBackground)
        setCustomColor(isDark, "GivenValueText", baseScheme.textGivenValue)
        setCustomColor(isDark, "GivenValueBackground", baseScheme.cellGivenBackground)
        setCustomColor(isDark, "TouchedText", baseScheme.textTouched)
        setCustomColor(isDark, "TouchedMarksText", baseScheme.textMarkTouched)
        setCustomColor(isDark, "TouchedBackground", baseScheme.cellTouchedBackground)
        setCustomColor(isDark, "SelectedBackground", baseScheme.cellSelectedBorder)
        setCustomColor(isDark, "HighlightedText", baseScheme.textHighlighted)
        setCustomColor(isDark, "HighlightedBackground", baseScheme.cellHighlightedBackground)
        setCustomColor(isDark, "HighlightedMarksText", baseScheme.textMarkHighlighted)
        setCustomColor(isDark, "HighlightedMarksBackground", baseScheme.pencilMarksBackground)
        setCustomColor(isDark, "TextError", baseScheme.textInvalid)
        setCustomColor(isDark, "BackgroundError", baseScheme.cellInvalidBackground)
        setCustomColor(isDark, "EvenText", baseScheme.textEvenBoxValue)
        setCustomColor(isDark, "EvenMarksText", baseScheme.textEvenBoxMark)
        setCustomColor(isDark, "EvenBackground", baseScheme.cellEvenBoxBackground)
        setCustomColor(isDark, "EvenGivenValueText", baseScheme.textEvenBoxGivenValue)
        setCustomColor(isDark, "EvenGivenValueBackground", baseScheme.cellEvenBoxGivenBackground)
    }

    fun generateCustomThemeFromColor(isDark: Boolean, primaryColor: Color) {
        setCustomBaseTheme(isDark, closestBuiltInThemeCode(primaryColor, isDark))
        val generated = generateThemeFromPrimaryColor(primaryColor, isDark)
        for ((suffix, color) in generated) {
            setCustomColor(isDark, suffix, color)
        }
    }

    fun getCustomColorScheme(isDark: Boolean): SudokuColorScheme {
        val baseThemeCode = getCustomBaseTheme(isDark)
        val fallback = resolveSudokuColors(darkTheme = isDark, themeVariant = baseThemeCode)
        val cellBg = getCustomColor(isDark, "Background", fallback.cellBackground)
        val pencilMarksBg = getCustomColor(isDark, "HighlightedMarksBackground", fallback.pencilMarksBackground)
        val selectedBorder = getCustomColor(isDark, "SelectedBackground", fallback.cellSelectedBorder)
        val givenBackground = getCustomColor(isDark, "GivenValueBackground", fallback.cellGivenBackground)
        val valueText = getCustomColor(isDark, "ValueText", fallback.textValue)
        val givenText = getCustomColor(isDark, "GivenValueText", fallback.textGivenValue)
        val markText = getCustomColor(isDark, "MarksText", fallback.textMark)
        val isEvenBoxColored = isEvenBoxColoringEnabled(isDark)
        fun evenBoxColor(suffix: String, unset: Color, ordinary: Color): Color =
            if (isEvenBoxColored) getCustomColor(isDark, suffix, unset) else ordinary

        return SudokuColorScheme(
            background = fallback.background,
            surface = fallback.surface,
            cellBackground = cellBg,
            cellEvenBoxBackground = evenBoxColor("EvenBackground", fallback.cellEvenBoxBackground, cellBg),
            cellGivenBackground = givenBackground,
            cellTouchedBackground = getCustomColor(isDark, "TouchedBackground", fallback.cellTouchedBackground),
            cellHighlightedBackground = getCustomColor(isDark, "HighlightedBackground", fallback.cellHighlightedBackground),
            cellInvalidBackground = getCustomColor(isDark, "BackgroundError", fallback.cellInvalidBackground),
            cellSelectedBorder = selectedBorder,
            gridLine = getCustomColor(isDark, "Line", fallback.gridLine),
            sectorLine = getCustomColor(isDark, "SectorLine", fallback.sectorLine),
            textValue = valueText,
            textGivenValue = givenText,
            textTouched = getCustomColor(isDark, "TouchedText", fallback.textTouched),
            textHighlighted = getCustomColor(isDark, "HighlightedText", fallback.textHighlighted),
            textInvalid = getCustomColor(isDark, "TextError", fallback.textInvalid),
            textMark = markText,
            textMarkHighlighted = getCustomColor(isDark, "HighlightedMarksText", fallback.textMarkHighlighted),
            keypadButtonBackground = fallback.keypadButtonBackground,
            keypadButtonContent = fallback.keypadButtonContent,
            activeModeBackground = fallback.activeModeBackground,
            pencilMarksBackground = pencilMarksBg,
            isDark = isDark,
            isEvenBoxShaded = isEvenBoxColored,
            textMarkTouched = getCustomColor(isDark, "TouchedMarksText", markText),
            textEvenBoxValue = evenBoxColor("EvenText", valueText, valueText),
            textEvenBoxMark = evenBoxColor("EvenMarksText", markText, markText),
            textEvenBoxGivenValue = evenBoxColor("EvenGivenValueText", givenText, givenText),
            cellEvenBoxGivenBackground = evenBoxColor("EvenGivenValueBackground", givenBackground, givenBackground)
        )
    }
}

val ALL_CUSTOM_COLOR_SUFFIXES = listOf(
    "Line",
    "SectorLine",
    "ValueText",
    "MarksText",
    "Background",
    "GivenValueText",
    "GivenValueBackground",
    "TouchedText",
    "TouchedMarksText",
    "TouchedBackground",
    "SelectedBackground",
    "HighlightedText",
    "HighlightedBackground",
    "HighlightedMarksText",
    "HighlightedMarksBackground",
    "TextError",
    "BackgroundError",
    "EvenText",
    "EvenMarksText",
    "EvenBackground",
    "EvenGivenValueText",
    "EvenGivenValueBackground"
)
