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
import io.github.opensudokuce.settings.AndroidSettingsFactory
import io.github.opensudokuce.settings.GameSettingsRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Upgrading keeps the choice made under "Experimental Features" in older versions. */
@RunWith(AndroidJUnit4::class)
class ExperimentalFeaturesMigrationDeviceTest {

    // Separate preference files, so the app's own settings on the device stay untouched.
    private val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            super.getSharedPreferences("migration_test_$name", mode)
    }
    private val preferences = context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE)

    private fun isScanPuzzleEnabled() =
        GameSettingsRepository(AndroidSettingsFactory(context).createSettings()).isScanPuzzleEnabled

    @Before
    @After
    fun clearPreferences() {
        preferences.edit().clear().commit()
    }

    @Test
    fun enabledScanningStaysEnabled() {
        preferences.edit().putStringSet("experimental_features_v2", setOf("scan_puzzle")).commit()
        assertEquals(true, isScanPuzzleEnabled())
        assertFalse(preferences.contains("experimental_features_v2"))
        assertEquals(true, isScanPuzzleEnabled())
    }

    @Test
    fun scanningIsOffWhenItWasNotChosen() {
        assertEquals(false, isScanPuzzleEnabled())
        preferences.edit().putStringSet("experimental_features_v2", emptySet()).commit()
        assertEquals(false, isScanPuzzleEnabled())
    }
}
