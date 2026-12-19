/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.settings.AndroidSettingsFactory
import io.github.opensudokuce.settings.GameSettingsRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The first start after an upgrade from version 4 keeps the choices that version stored differently. */
@RunWith(AndroidJUnit4::class)
class Version4SettingsMigrationDeviceTest {

    // Separate preference files, so the app's own settings on the device stay untouched.
    private val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences("migration_test_$name", mode)
    }
    private val preferences = context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE)

    private fun openSettings() = GameSettingsRepository(AndroidSettingsFactory(context).createSettings())

    private fun openAfterUpgrade(write: SharedPreferences.Editor.() -> Unit): GameSettingsRepository {
        preferences.edit().clear().putInt("schema_version", 20251001).apply(write).commit()
        openSettings()
        // The second start must not convert the values again.
        return openSettings()
    }

    @Before
    @After
    fun clearPreferences() {
        preferences.edit().clear().commit()
    }

    @Test
    fun theInputMethodStaysTheSame() {
        val expected = mapOf(0 to InputMethodMode.POPUP_DIAL, 1 to InputMethodMode.INSERT_ON_TAP, 2 to InputMethodMode.CONTROL_PANEL)
        for ((saved, method) in expected) {
            assertEquals(method, openAfterUpgrade { putInt("active_input_method_index", saved) }.activeInputMethod)
        }
    }

    @Test
    fun secondaryPencilMarksStayTheSame() {
        assertEquals(DoubleMarksMode.WITH_CORNER, openAfterUpgrade { }.doubleMarksMode)
        assertEquals(DoubleMarksMode.SINGLE, openAfterUpgrade { putString("double_marks_mode", "single") }.doubleMarksMode)
        assertEquals(DoubleMarksMode.WITH_POSITIONAL, openAfterUpgrade { putString("double_marks_mode", "positional") }.doubleMarksMode)
        assertEquals(DoubleMarksMode.SINGLE, openAfterUpgrade { putBoolean("double_marks_enabled", false) }.doubleMarksMode)
    }

    @Test
    fun theStatusFiltersStayTheSame() {
        assertEquals(PuzzleStatusFilter.ALL, openAfterUpgrade { }.puzzleStatusFilter)
        assertEquals(PuzzleStatusFilter.ALL, openAfterUpgrade { putBoolean("filter2", false) }.puzzleStatusFilter)
        assertEquals(
            PuzzleStatusFilter.SOLVED,
            openAfterUpgrade { putBoolean("filter0", false).putBoolean("filter1", false) }.puzzleStatusFilter
        )
    }

    @Test
    fun laterChoicesAndVersion5InstallationsAreNotTouched() {
        openAfterUpgrade { putInt("active_input_method_index", 0) }.activeInputMethod = InputMethodMode.CONTROL_PANEL
        assertEquals(InputMethodMode.CONTROL_PANEL, openSettings().activeInputMethod)

        val version5 = openAfterUpgrade { putBoolean("changelog_5.0.6", true).putInt("active_input_method_index", 2) }
        assertEquals(InputMethodMode.POPUP_DIAL, version5.activeInputMethod)
        assertEquals(DoubleMarksMode.SINGLE, version5.doubleMarksMode)

        preferences.edit().clear().commit()
        assertEquals(DoubleMarksMode.SINGLE, openSettings().doubleMarksMode)
    }
}
