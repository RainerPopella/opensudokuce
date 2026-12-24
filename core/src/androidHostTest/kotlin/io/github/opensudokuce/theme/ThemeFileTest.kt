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

package io.github.opensudokuce.theme

import io.github.opensudokuce.game.io.ImportFile
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test

class ThemeFileTest {
    private val file = File.createTempFile("theme", ".json")
    private val theme = SharedTheme("Zażółć", isDark = false, baseTheme = "latte", isEvenBoxShaded = false, colors = mapOf("Line" to -1))

    @AfterTest
    fun tearDown() {
        file.delete()
    }

    private fun fileWith(text: String): ImportFile {
        file.writeText(text)
        return ImportFile(file.path, "theme.json", file.length())
    }

    @Test
    fun `theme is recognized by content, also when damaged or too big`() {
        val text = ThemeSharing.write(theme)
        ThemeSharing.isTheme(fileWith(text)) shouldBe true
        ThemeSharing.isTheme(fileWith("\uFEFF\n$text")) shouldBe true
        ThemeSharing.isTheme(fileWith(text.dropLast(5))) shouldBe true
        ThemeSharing.isTheme(fileWith(text + " ".repeat(10 * ThemeSharing.MAX_LENGTH))) shouldBe true

        ThemeSharing.isTheme(fileWith("")) shouldBe false
        ThemeSharing.isTheme(fileWith("""{"format": "opensudoku-puzzle", "title": "opensudoku-theme"}""")) shouldBe false
        ThemeSharing.isTheme(fileWith("<opensudoku>\"opensudoku-theme\"</opensudoku>")) shouldBe false
    }

    @Test
    fun `theme is read from a file, but not from a too big one`() {
        val text = ThemeSharing.write(theme)
        ThemeSharing.read(fileWith(text), listOf("Line")) shouldBe theme
        val tooBig = fileWith(text + " ".repeat(10 * ThemeSharing.MAX_LENGTH))
        shouldThrow<UnreadableThemeException> { ThemeSharing.read(tooBig, listOf("Line")) }
    }
}
