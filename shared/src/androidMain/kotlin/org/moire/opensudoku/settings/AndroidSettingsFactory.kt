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

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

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
        migrateExperimentalFeatures(sp)
        migrateLegacyTutorialProgress(sp)
        return SharedPreferencesSettings(sp)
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
