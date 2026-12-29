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

package io.github.opensudokuce.settings

import com.russhwolf.settings.Settings
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.FolderSortOption
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.PuzzleListItem
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.ui.theme.BuiltInDarkThemes
import io.github.opensudokuce.ui.theme.BuiltInLightThemes
import io.github.opensudokuce.ui.theme.ContrastCheck
import io.github.opensudokuce.ui.theme.SudokuColorScheme
import io.github.opensudokuce.ui.theme.colorFromArgbInt
import io.github.opensudokuce.ui.theme.closestBuiltInThemeCode
import io.github.opensudokuce.ui.theme.generateThemeFromPrimaryColor
import io.github.opensudokuce.ui.theme.lowContrastChecks
import io.github.opensudokuce.ui.theme.resolveSudokuColors
import io.github.opensudokuce.ui.theme.toArgbInt
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.gui.settings.MistakeDelay
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode

val LocalGameSettingsRepository = staticCompositionLocalOf<GameSettingsRepository?> { null }

const val FOLDER_SORT_OPTION = "folder_sort_option"
const val PUZZLE_SORT_OPTION = "puzzle_sort_option"
const val IN_PROGRESS_SORT_OPTION = "in_progress_sort_option"
const val PUZZLE_STATUS_FILTER = "puzzle_status_filter"
const val IMPORT_STRATEGY = "import_strategy"
const val DEFAULT_HINT_LEVEL = "default_hint_level"
const val LAST_STARTED_VERSION = "last_started_version"
const val MOST_RECENTLY_PLAYED_PUZZLE_ID = "most_recently_played_puzzle_id"
const val DOUBLE_MARKS_MODE_KEY = "double_marks_mode"
const val EVEN_BOX_COLORING_ENABLED_LIGHT = "pref_enable_even_box_coloring_light"
const val EVEN_BOX_COLORING_ENABLED_DARK = "pref_enable_even_box_coloring_dark"
const val HIGHLIGHT_WRONG_VALUES = "highlight_wrong_values_mode"
const val HIGHLIGHT_TOUCHED_CELL = "highlight_touched_cell"
const val TOUCH_HIGHLIGHT = "touch_highlight"
const val KEEP_TOUCH_HIGHLIGHT = "keep_touch_highlight"
const val MISTAKE_DELAY = "mistake_delay"
const val HIGHLIGHT_COMPLETED_VALUES = "highlight_completed_values"
const val DIGIT_COUNT_MODE = "digit_count_mode"
const val FILTER_STATE_WITH_MISTAKES = "filter_with_mistakes"
const val FILTER_STATE_WITH_HINTS = "filter_with_hints"
const val RANDOM_ONLY_UNSOLVED = "random_only_unsolved"
const val RANDOM_ONLY_WITH_MISTAKES = "random_only_with_mistakes"
const val RANDOM_ONLY_WITH_HINTS = "random_only_with_hints"
const val SHOW_TIME = "show_time"
const val SHOW_MISTAKE_COUNTER = "show_mistake_counter"
const val SHOW_PUZZLE_LISTS_ON_STARTUP = "show_puzzle_lists_on_startup"
const val KEEP_SCREEN_ON = "keep_screen_on"
const val SCREEN_BORDER_SIZE = "screen_border_size"
const val HIGHLIGHT_SIMILAR_CELLS = "highlight_similar_cells"
const val EDITOR_MOVE_RIGHT_ON_INSERT = "im_move_right_on_insert_move_right"
const val VALIDATE_PENCIL_MARKS = "validate_pencil_marks"
const val BELL_ENABLED = "bell_enabled"
const val REMOVE_MARKS_ON_INPUT = "remove_marks_on_input"
const val TAP_SAFETY_ZONE = "tap_safety_zone"
const val TAP_SAFETY_ZONE_MODE = "tap_safety_zone_mode"
const val REJECT_CLASHING_DIGITS = "reject_clashing_digits"
const val IM_POPUP_ENABLED = "im_popup"
const val IM_INSERT_ON_TAP_ENABLED = "insert_on_tap"
const val IM_SELECT_ON_TAP_ENABLED = "select_on_tap"
const val BACKGROUND_COLOR_ENABLED = "background_color_enabled"
const val SHOW_HINTS = "show_hints"
const val SCAN_PUZZLE_ENABLED = "scan_puzzle_enabled"
const val LIGHT_THEME_KEY = "light_theme"
const val DARK_THEME_KEY = "dark_theme"
const val CUSTOM_LIGHT_BASE_THEME_KEY = "custom_light_base_theme"
const val CUSTOM_DARK_BASE_THEME_KEY = "custom_dark_base_theme"
const val THEME_OPENSUDOKU = "opensudoku"
const val THEME_AMOLED = "amoled"
const val THEME_CUSTOM_LIGHT = "custom_light"
const val THEME_CUSTOM_DARK = "custom_dark"
const val COLOR_PREFERENCE_PREFIX_LIGHT = "custom_light_theme_color"
const val COLOR_PREFERENCE_PREFIX_DARK = "custom_dark_theme_color"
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

    var screenBorderSize: Int
        get() = settings.getInt(SCREEN_BORDER_SIZE, 0)
        set(value) = settings.putInt(SCREEN_BORDER_SIZE, value)

    var lastGameSelectedRow: Int
        get() = settings.getInt(LAST_GAME_SELECTED_ROW, -1)
        set(value) = settings.putInt(LAST_GAME_SELECTED_ROW, value)

    var lastGameSelectedColumn: Int
        get() = settings.getInt(LAST_GAME_SELECTED_COLUMN, -1)
        set(value) = settings.putInt(LAST_GAME_SELECTED_COLUMN, value)

    var lastGameKeyboardSelectedNumber: Int
        get() = settings.getInt(INPUT_METHOD_SELECTED_NUMBER, 0)
        set(value) = settings.putInt(INPUT_METHOD_SELECTED_NUMBER, value)

    var lastGameKeyboardEditMode: Int
        get() = settings.getInt(INPUT_METHOD_EDIT_MODE, 0)
        set(value) = settings.putInt(INPUT_METHOD_EDIT_MODE, value)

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

    /** Used only by the puzzle editor. */
    var isEditorMoveRightOnInsert: Boolean
        get() = settings.getBoolean(EDITOR_MOVE_RIGHT_ON_INSERT, false)
        set(value) = settings.putBoolean(EDITOR_MOVE_RIGHT_ON_INSERT, value)

    var isValidatePencilMarks: Boolean
        get() = settings.getBoolean(VALIDATE_PENCIL_MARKS, false)
        set(value) = settings.putBoolean(VALIDATE_PENCIL_MARKS, value)

    var bellEnabled: Boolean
        get() = settings.getBoolean(BELL_ENABLED, false)
        set(value) = settings.putBoolean(BELL_ENABLED, value)

    var highlightWrongValues: WrongValueHighlightMode
        get() = WrongValueHighlightMode.fromString(settings.getString(HIGHLIGHT_WRONG_VALUES, ""))
        set(value) = settings.putString(HIGHLIGHT_WRONG_VALUES, value.toPreferenceValue())

    /** Until it is chosen, follows the stored on/off value of [HIGHLIGHT_TOUCHED_CELL]. */
    var touchHighlight: TouchHighlight
        get() = TouchHighlight.fromString(settings.getString(TOUCH_HIGHLIGHT, ""))
            ?: if (settings.getBoolean(HIGHLIGHT_TOUCHED_CELL, true)) TouchHighlight.ROW_COLUMN else TouchHighlight.OFF
        set(value) = settings.putString(TOUCH_HIGHLIGHT, value.toPreferenceValue())

    /** The touch highlight stays after the finger is lifted. */
    var isTouchHighlightKept: Boolean
        get() = settings.getBoolean(KEEP_TOUCH_HIGHLIGHT, false)
        set(value) = settings.putBoolean(KEEP_TOUCH_HIGHLIGHT, value)

    var isRemoveMarksOnInput: Boolean
        get() = settings.getBoolean(REMOVE_MARKS_ON_INPUT, true)
        set(value) = settings.putBoolean(REMOVE_MARKS_ON_INPUT, value)

    var tapSafetyZone: TapSafetyZone
        get() = TapSafetyZone.fromString(settings.getString(TAP_SAFETY_ZONE, ""))
        set(value) = settings.putString(TAP_SAFETY_ZONE, value.toPreferenceValue())

    var tapSafetyZoneMode: TapSafetyZoneMode
        get() = TapSafetyZoneMode.fromString(settings.getString(TAP_SAFETY_ZONE_MODE, ""))
        set(value) = settings.putString(TAP_SAFETY_ZONE_MODE, value.toPreferenceValue())

    /** "Insert on tap" refuses a digit that clashes with another one or would replace it. */
    var isClashingDigitRejected: Boolean
        get() = settings.getBoolean(REJECT_CLASHING_DIGITS, false)
        set(value) = settings.putBoolean(REJECT_CLASHING_DIGITS, value)

    var isShowTime: Boolean
        get() = settings.getBoolean(SHOW_TIME, true)
        set(value) = settings.putBoolean(SHOW_TIME, value)

    /** Mistakes are shown and counted this long after they are made, so that slips can be corrected. */
    var mistakeDelay: MistakeDelay
        get() = MistakeDelay.fromString(settings.getString(MISTAKE_DELAY, ""))
        set(value) = settings.putString(MISTAKE_DELAY, value.toPreferenceValue())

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

    fun isTutorialStepSeen(step: String): Boolean = settings.getBoolean(TUTORIAL_STEP_PREFIX + step, false)

    fun markTutorialStepSeen(step: String) = settings.putBoolean(TUTORIAL_STEP_PREFIX + step, true)

    var isKeypadHighlightingEnabled: Boolean
        get() = settings.getBoolean(KEYPAD_HIGHLIGHTING_ENABLED, true)
        set(value) = settings.putBoolean(KEYPAD_HIGHLIGHTING_ENABLED, value)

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

    /** "Board Value Selected Highlighting": selecting a value on the board highlights matching values. */
    var isHighlightSimilar: Boolean
        get() = settings.getBoolean(HIGHLIGHT_SIMILAR_CELLS, true)
        set(value) = settings.putBoolean(HIGHLIGHT_SIMILAR_CELLS, value)

    /**
     * How highlighted values are shown, independent of what triggers highlighting. Never [SameValueHighlightMode.NONE].
     * Stored as "off" when pencil marks are not highlighted (values only).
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

    var digitCountMode: DigitCountMode
        get() = DigitCountMode.fromString(settings.getString(DIGIT_COUNT_MODE, "")) ?: DigitCountMode.OFF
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

    /** The order of the list of all puzzles in progress. It has its own, so that the puzzle played last comes first there. */
    var inProgressSortOption: PuzzleSortOption
        get() = PuzzleSortOption.fromName(settings.getString(IN_PROGRESS_SORT_OPTION, PuzzleSortOption.LAST_PLAYED_DESC.name))
        set(value) = settings.putString(IN_PROGRESS_SORT_OPTION, value.name)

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

    /** Remembers the version that is running; true on its first start after an update, false for a new installation. */
    fun recordVersion(version: String): Boolean {
        val lastVersion = settings.getString(LAST_STARTED_VERSION, "")
        settings.putString(LAST_STARTED_VERSION, version)
        return lastVersion.isNotEmpty() && lastVersion != version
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

    /** The color stored for the custom theme, or null if it follows another one. */
    private fun getStoredCustomColor(isDark: Boolean, suffix: String): Int? = settings.getIntOrNull(getCustomColorKey(isDark, suffix))

    fun getCustomColor(isDark: Boolean, suffix: String, fallback: Color): Color =
        getStoredCustomColor(isDark, suffix)?.let(::colorFromArgbInt) ?: fallback

    fun setCustomColor(isDark: Boolean, suffix: String, color: Color) {
        val key = getCustomColorKey(isDark, suffix)
        settings.putInt(key, color.toArgbInt())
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
        // Secondary marks come last, because the marks color of even boxes decides whether they are drawn there.
        for (check in checks.sortedBy { it == ContrastCheck.SECONDARY_PENCIL_MARKS }) {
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

    /** Everything the user changed in the custom theme, except its base theme, goes back to the default. */
    fun resetCustomTheme(isDark: Boolean) {
        resetCustomThemeColors(isDark)
        resetCustomCellColors(isDark)
        setEvenBoxColoringEnabled(isDark, false)
    }

    fun copyCustomThemeFrom(isDark: Boolean, sourceThemeCode: String) {
        val baseScheme = resolveSudokuColors(darkTheme = isDark, themeVariant = sourceThemeCode)
        setCustomBaseTheme(isDark, sourceThemeCode)
        setCustomColor(isDark, "Line", baseScheme.gridLine)
        setCustomColor(isDark, "SectorLine", baseScheme.sectorLine)
        setCustomColor(isDark, "ValueText", baseScheme.textValue)
        setCustomColor(isDark, "MarksText", baseScheme.textMark)
        setCustomColor(isDark, "SecondaryMarksText", baseScheme.textSecondaryMark)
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
        resetCustomKeypadColors(isDark)
    }

    fun generateCustomThemeFromColor(isDark: Boolean, primaryColor: Color) {
        setCustomBaseTheme(isDark, closestBuiltInThemeCode(primaryColor, isDark))
        val generated = generateThemeFromPrimaryColor(primaryColor, isDark)
        for ((suffix, color) in generated) {
            setCustomColor(isDark, suffix, color)
        }
        resetCustomKeypadColors(isDark)
    }

    /** The keypad follows the base theme again. */
    private fun resetCustomKeypadColors(isDark: Boolean) =
        KEYPAD_COLOR_SUFFIXES.forEach { settings.remove(getCustomColorKey(isDark, it)) }

    fun getCustomColorScheme(isDark: Boolean): SudokuColorScheme =
        customColorScheme(isDark, getCustomBaseTheme(isDark), isEvenBoxColoringEnabled(isDark)) { getStoredCustomColor(isDark, it) }

    /** The custom theme for sharing. Colors that are not set stay unset, so they follow the same colors after an import. */
    fun getSharedTheme(isDark: Boolean, name: String?): SharedTheme = SharedTheme(
        name = name,
        isDark = isDark,
        baseTheme = builtInThemeCode(isDark, getCustomBaseTheme(isDark)),
        isEvenBoxShaded = isEvenBoxColoringEnabled(isDark),
        colors = SHARED_THEME_COLORS.mapNotNull { suffix -> getStoredCustomColor(isDark, suffix)?.let { suffix to it } }.toMap()
    )

    /** Replaces the custom light or dark theme with [theme] and selects it. */
    fun importTheme(theme: SharedTheme) {
        val isDark = theme.isDark
        resetCustomTheme(isDark)
        setCustomBaseTheme(isDark, builtInThemeCode(isDark, theme.baseTheme))
        setEvenBoxColoringEnabled(isDark, theme.isEvenBoxShaded)
        for ((suffix, argb) in theme.colors) settings.putInt(getCustomColorKey(isDark, suffix), argb)
        settings.remove(if (isDark) LOW_CONTRAST_NOTICE_SEEN_DARK else LOW_CONTRAST_NOTICE_SEEN_LIGHT)
        if (isDark) darkTheme = THEME_CUSTOM_DARK else this.theme = THEME_CUSTOM_LIGHT
    }
}

/** Names of the colors in a shared theme: those of the board, of the keypad and of the nine cell colors. */
val SHARED_THEME_COLORS: List<String> get() = ALL_CUSTOM_COLOR_SUFFIXES + (1..9).map { "Value$it" }

/** The code of the built-in theme used for [code]: the default one if there is no such theme. */
internal fun builtInThemeCode(isDark: Boolean, code: String?): String =
    (if (isDark) BuiltInDarkThemes else BuiltInLightThemes).find { it.code == code }?.code ?: if (isDark) THEME_AMOLED else THEME_OPENSUDOKU

/** The colors of a custom theme. [storedColor] gives the ARGB value of a color by its name, or null if it is not set. */
internal fun customColorScheme(
    isDark: Boolean,
    baseTheme: String,
    isEvenBoxColored: Boolean,
    storedColor: (suffix: String) -> Int?
): SudokuColorScheme {
    fun color(suffix: String, unset: Color): Color = storedColor(suffix)?.let(::colorFromArgbInt) ?: unset
    val fallback = resolveSudokuColors(darkTheme = isDark, themeVariant = baseTheme)
    val cellBg = color("Background", fallback.cellBackground)
    val pencilMarksBg = color("HighlightedMarksBackground", fallback.pencilMarksBackground)
    val selectedBorder = color("SelectedBackground", fallback.cellSelectedBorder)
    val givenBackground = color("GivenValueBackground", fallback.cellGivenBackground)
    val valueText = color("ValueText", fallback.textValue)
    val givenText = color("GivenValueText", fallback.textGivenValue)
    val markText = color("MarksText", fallback.textMark)
    fun evenBoxColor(suffix: String, unset: Color, ordinary: Color): Color =
        if (isEvenBoxColored) color(suffix, unset) else ordinary

    return SudokuColorScheme(
        background = fallback.background,
        surface = fallback.surface,
        cellBackground = cellBg,
        cellEvenBoxBackground = evenBoxColor("EvenBackground", fallback.cellEvenBoxBackground, cellBg),
        cellGivenBackground = givenBackground,
        cellTouchedBackground = color("TouchedBackground", fallback.cellTouchedBackground),
        cellHighlightedBackground = color("HighlightedBackground", fallback.cellHighlightedBackground),
        cellInvalidBackground = color("BackgroundError", fallback.cellInvalidBackground),
        cellSelectedBorder = selectedBorder,
        gridLine = color("Line", fallback.gridLine),
        sectorLine = color("SectorLine", fallback.sectorLine),
        textValue = valueText,
        textGivenValue = givenText,
        textTouched = color("TouchedText", fallback.textTouched),
        textHighlighted = color("HighlightedText", fallback.textHighlighted),
        textInvalid = color("TextError", fallback.textInvalid),
        textMark = markText,
        textMarkHighlighted = color("HighlightedMarksText", fallback.textMarkHighlighted),
        textSecondaryMark = color("SecondaryMarksText", markText),
        keypadButtonBackground = fallback.keypadButtonBackground,
        keypadButtonContent = fallback.keypadButtonContent,
        activeModeBackground = fallback.activeModeBackground,
        pencilMarksBackground = pencilMarksBg,
        isDark = isDark,
        isEvenBoxShaded = isEvenBoxColored,
        textMarkTouched = color("TouchedMarksText", markText),
        textEvenBoxValue = evenBoxColor("EvenText", valueText, valueText),
        textEvenBoxMark = evenBoxColor("EvenMarksText", markText, markText),
        textEvenBoxGivenValue = evenBoxColor("EvenGivenValueText", givenText, givenText),
        cellEvenBoxGivenBackground = evenBoxColor("EvenGivenValueBackground", givenBackground, givenBackground),
        keypadBackground = color("KeypadBackground", fallback.keypadBackground),
        keypadText = color("KeypadText", fallback.keypadText),
        keypadSelected = storedColor("KeypadSelected")?.let(::colorFromArgbInt)
    )
}

/** Unset, they follow the base theme. */
private val KEYPAD_COLOR_SUFFIXES = listOf("KeypadBackground", "KeypadText", "KeypadSelected")

val ALL_CUSTOM_COLOR_SUFFIXES = listOf(
    "Line",
    "SectorLine",
    "ValueText",
    "MarksText",
    "SecondaryMarksText",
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
) + KEYPAD_COLOR_SUFFIXES
