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

package io.github.opensudokuce.ui.board

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SymbolCenterAndroidTest {
    private val checks = SymbolCenterChecks(createFontFamilyResolver(RuntimeEnvironment.getApplication()))

    @Test
    fun `digits of a font with uneven space are centered on a common baseline`() {
        val file = File.createTempFile("uneven", ".ttf").apply { deleteOnExit() }
        file.writeBytes(UNEVEN_FONT)
        checks.unevenFontIsCentered(FontFamily(Font(file)))
    }

    @Test
    fun `digits of the default font stay in place`() = checks.defaultFontStaysInPlace()
}
