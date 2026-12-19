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

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter

class AndroidSettingsFactory(private val context: Context) : SettingsFactory {
    override fun createSettings(): Settings {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        if (sp.contains("selected_input_modes")) {
            try {
                val modes = sp.getStringSet("selected_input_modes", null)
                if (modes != null) {
                    sp.edit()
                        .putBoolean("im_popup", modes.contains("im_popup"))
                        .putBoolean("insert_on_tap", modes.contains("insert_on_tap"))
                        .putBoolean("select_on_tap", modes.contains("select_on_tap"))
                        .remove("selected_input_modes")
                        .apply()
                }
            } catch (_: Exception) {
            }
        }
        migrateVersion4Settings(sp)
        migrateExperimentalFeatures(sp)
        migrateLegacyTutorialProgress(sp)
        return SharedPreferencesSettings(sp)
    }

    // Version 4 stored some choices differently. They are converted once, on the first start after an upgrade:
    // installations that already ran version 5 have its "changelog_5..." mark and may have made new choices.
    private fun migrateVersion4Settings(sp: SharedPreferences) {
        val isUpgrade = sp.contains(SCHEMA_VERSION) && !sp.contains(VERSION_4_MIGRATED) && sp.all.keys.none { it.startsWith("changelog_5") }
        if (!isUpgrade) return
        val editor = sp.edit().putBoolean(VERSION_4_MIGRATED, true)

        when (sp.getInt(ACTIVE_INPUT_METHOD_INDEX, -1)) {
            0 -> editor.putInt(ACTIVE_INPUT_METHOD_INDEX, InputMethodMode.POPUP_DIAL.id)
            1 -> editor.putInt(ACTIVE_INPUT_METHOD_INDEX, InputMethodMode.INSERT_ON_TAP.id)
            2 -> editor.putInt(ACTIVE_INPUT_METHOD_INDEX, InputMethodMode.CONTROL_PANEL.id)
        }

        // Secondary pencil marks were on, with corners first, unless the user chose otherwise.
        val marksMode = when {
            sp.contains(LEGACY_DOUBLE_MARKS_ENABLED) ->
                if (sp.getBoolean(LEGACY_DOUBLE_MARKS_ENABLED, true)) DoubleMarksMode.WITH_CORNER else DoubleMarksMode.SINGLE
            else -> when (sp.getString(DOUBLE_MARKS_MODE_KEY, null)) {
                "single" -> DoubleMarksMode.SINGLE
                "positional" -> DoubleMarksMode.WITH_POSITIONAL
                else -> DoubleMarksMode.WITH_CORNER
            }
        }
        editor.putString(DOUBLE_MARKS_MODE_KEY, marksMode.toPreferenceValue()).remove(LEGACY_DOUBLE_MARKS_ENABLED)

        // Version 4 could show any combination of statuses; one shown status is kept, any other combination shows all.
        val legacyStatusStates = mapOf(
            PuzzleStatusFilter.NOT_STARTED to SudokuGame.GAME_STATE_NOT_STARTED,
            PuzzleStatusFilter.PLAYING to SudokuGame.GAME_STATE_PLAYING,
            PuzzleStatusFilter.SOLVED to SudokuGame.GAME_STATE_COMPLETED
        )
        val shownStatuses = legacyStatusStates.filterValues { sp.getBoolean(LEGACY_STATUS_FILTER_PREFIX + it, true) }.keys
        if (shownStatuses.size == 1) editor.putString(PUZZLE_STATUS_FILTER, shownStatuses.first().name)
        editor.apply()
    }

    // Older versions stored the enabled experimental features as a set of names.
    private fun migrateExperimentalFeatures(sp: SharedPreferences) {
        if (!sp.contains(LEGACY_EXPERIMENTAL_FEATURES)) return
        val features = try {
            sp.getStringSet(LEGACY_EXPERIMENTAL_FEATURES, null).orEmpty()
        } catch (_: ClassCastException) {
            emptySet()
        }
        sp.edit()
            .putBoolean(SCAN_PUZZLE_ENABLED, "scan_puzzle" in features)
            .remove(LEGACY_EXPERIMENTAL_FEATURES)
            .apply()
    }

    // Moves tutorial progress stored in the separate "hints" preferences file into the main settings.
    private fun migrateLegacyTutorialProgress(sp: SharedPreferences) {
        val legacy = context.getSharedPreferences(LEGACY_HINTS_PREFS, Context.MODE_PRIVATE)
        if (legacy.all.isEmpty()) return
        val editor = sp.edit()
        for ((legacyKey, step) in LEGACY_TUTORIAL_STEPS) {
            if (legacy.getBoolean(legacyKey, false)) {
                editor.putBoolean(TUTORIAL_STARTED, true)
                editor.putBoolean(TUTORIAL_STEP_PREFIX + step, true)
                if (legacyKey.startsWith("hint_IM")) {
                    editor.putBoolean(TUTORIAL_STEP_PREFIX + "switch_input_method_note", true)
                    editor.putBoolean(TUTORIAL_STEP_PREFIX + "pencil_marks_note", true)
                }
            }
        }
        editor.apply()
        legacy.edit().clear().apply()
    }

    private companion object {
        const val SCHEMA_VERSION = "schema_version"
        const val VERSION_4_MIGRATED = "version_4_settings_migrated"
        const val LEGACY_DOUBLE_MARKS_ENABLED = "double_marks_enabled"
        const val LEGACY_STATUS_FILTER_PREFIX = "filter"
        const val LEGACY_EXPERIMENTAL_FEATURES = "experimental_features_v2"
        const val LEGACY_HINTS_PREFS = "hints"
        val LEGACY_TUTORIAL_STEPS = mapOf(
            "hint_welcome" to "welcome",
            "hint_IMSelectOnTap" to "CONTROL_PANEL",
            "hint_IMInsertOnTap" to "INSERT_ON_TAP",
            "hint_IMPopup" to "POPUP_DIAL",
            "hint_thatIsAll" to "that_is_all"
        )
    }
}
