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

import androidx.compose.ui.graphics.Color
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.ui.board.getCellTintColor
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SharedThemeSettingsTest {
    private val author = GameSettingsRepository(MapSettings())
    private val receiver = GameSettingsRepository(MapSettings())

    private fun share(isDark: Boolean): SharedTheme =
        ThemeSharing.read(ThemeSharing.write(author.getSharedTheme(isDark, "Mine")), SHARED_THEME_COLORS)

    /** Fills the custom theme of the receiver, so that anything left over shows. */
    private fun fillReceiver(isDark: Boolean) {
        receiver.setCustomBaseTheme(isDark, if (isDark) "ruby" else "emerald")
        receiver.setEvenBoxColoringEnabled(isDark, true)
        for (suffix in SHARED_THEME_COLORS) receiver.setCustomColor(isDark, suffix, Color.Magenta)
    }

    private fun shouldLookTheSame(isDark: Boolean) {
        receiver.getCustomColorScheme(isDark) shouldBe author.getCustomColorScheme(isDark)
        for (digit in 1..9) getCellTintColor(digit, isDark, receiver) shouldBe getCellTintColor(digit, isDark, author)
    }

    @Test
    fun `theme with every color set looks the same after an import`() {
        for (isDark in listOf(false, true)) withClue("dark: $isDark") {
            author.setCustomBaseTheme(isDark, if (isDark) "forest" else "latte")
            author.setEvenBoxColoringEnabled(isDark, true)
            SHARED_THEME_COLORS.forEachIndexed { index, suffix -> author.setCustomColor(isDark, suffix, Color(index * 8, 255 - index, index, 100 + index)) }
            fillReceiver(isDark)
            receiver.importTheme(share(isDark))
            shouldLookTheSame(isDark)
        }
    }

    @Test
    fun `unset colors still follow the others after an import`() {
        for (isDark in listOf(false, true)) for (isShaded in listOf(false, true)) withClue("dark: $isDark, shaded: $isShaded") {
            author.setEvenBoxColoringEnabled(isDark, isShaded)
            author.setCustomColor(isDark, "MarksText", Color.Red)
            fillReceiver(isDark)
            val shared = share(isDark)
            shared.colors.keys shouldBe setOf("MarksText")
            receiver.importTheme(shared)
            shouldLookTheSame(isDark)

            receiver.setCustomColor(isDark, "MarksText", Color.Blue)
            receiver.getCustomColorScheme(isDark).textMarkTouched shouldBe Color.Blue
        }
    }

    @Test
    fun `import changes only the theme of its kind and selects it`() {
        author.setCustomColor(true, "Line", Color.Red)
        fillReceiver(isDark = false)
        val light = receiver.getCustomColorScheme(isDark = false)
        val uiMode = receiver.uiMode
        receiver.markLowContrastNoticeSeen(isDark = true)

        receiver.importTheme(share(isDark = true))
        receiver.getCustomColorScheme(isDark = false) shouldBe light
        receiver.theme shouldBe THEME_OPENSUDOKU
        receiver.darkTheme shouldBe THEME_CUSTOM_DARK
        receiver.uiMode shouldBe uiMode
        receiver.isLowContrastNoticeSeen(isDark = true) shouldBe false
    }

    @Test
    fun `base theme that is not a built-in one of that kind becomes the default one`() {
        author.setCustomBaseTheme(true, THEME_CUSTOM_DARK)
        author.getSharedTheme(true, null).baseTheme shouldBe THEME_AMOLED

        receiver.importTheme(SharedTheme(null, isDark = false, baseTheme = "ruby", isEvenBoxShaded = false, colors = emptyMap()))
        receiver.getCustomBaseTheme(isDark = false) shouldBe THEME_OPENSUDOKU
    }
}
