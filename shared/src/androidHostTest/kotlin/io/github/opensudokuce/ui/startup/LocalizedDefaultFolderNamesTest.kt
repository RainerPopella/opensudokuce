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

package io.github.opensudokuce.ui.startup

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

/** The language of the device is set with Robolectric, so this runs only on Android. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizedDefaultFolderNamesTest {
    private fun names() = runBlocking { localizedDefaultFolderNames() }

    @Test
    @Config(qualifiers = "es")
    fun spanish() {
        names() shouldBe DefaultFolderNames("Fácil", "Medio", "Difícil")
    }

    @Test
    @Config(qualifiers = "zh-rTW")
    fun traditionalChinese() {
        names() shouldBe DefaultFolderNames("簡單", "中等", "困難")
    }

    @Test
    @Config(qualifiers = "ja")
    fun languageWithoutTranslation() {
        names() shouldBe DefaultFolderNames("Easy", "Medium", "Hard")
    }
}
