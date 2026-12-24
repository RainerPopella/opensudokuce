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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ThemeSharingTest {
    private val knownColors = listOf("Line", "ValueText", "TouchedBackground", "Value1")

    private val sampleTheme = SharedTheme(
        name = "Sea \"blue\"",
        isDark = true,
        baseTheme = "midnight_blue",
        isEvenBoxShaded = true,
        colors = mapOf("Line" to 0xFF102030.toInt(), "TouchedBackground" to 0x734BAFA6, "Value1" to 0x00FFFFFF)
    )

    private val sampleFile = """
        {
          "format": "opensudoku-theme",
          "version": 1,
          "name": "Sea \"blue\"",
          "dark": true,
          "baseTheme": "midnight_blue",
          "evenBoxShading": true,
          "colors": {
            "Line": "#FF102030",
            "TouchedBackground": "#734BAFA6",
            "Value1": "#00FFFFFF"
          }
        }
    """.trimIndent()

    private fun read(text: String) = ThemeSharing.read(text, knownColors)

    private fun failure(text: String) = shouldThrow<UnreadableThemeException> { read(text) }

    /** Files with this text are kept by users. If this test fails, the change of the format is wrong, not the test. */
    @Test
    fun `stored form stays the same`() {
        ThemeSharing.write(sampleTheme) shouldBe sampleFile
        read(sampleFile) shouldBe sampleTheme
    }

    @Test
    fun `theme without a name or colors is read back`() {
        val theme = SharedTheme(null, isDark = false, baseTheme = null, isEvenBoxShaded = false, colors = emptyMap())
        read(ThemeSharing.write(theme)) shouldBe theme
    }

    @Test
    fun `unknown properties and colors of newer versions are ignored`() {
        val text = sampleFile
            .replace("\"dark\"", "\"keypad\": {\"shape\": [1, 2]}, \"dark\"")
            .replace("\"Line\"", "\"KeypadText\": {\"any\": null}, \"Line\"")
        read(text) shouldBe sampleTheme
    }

    @Test
    fun `color without alpha is opaque`() {
        read(sampleFile.replace("#FF102030", "#102030")) shouldBe sampleTheme
    }

    @Test
    fun `file of a newer version is told apart from a damaged one`() {
        failure(sampleFile.replace("\"version\": 1", "\"version\": 2").replace("\"colors\"", "\"palette\"")).isNewer shouldBe true
    }

    @Test
    fun `damaged files are refused`() {
        val damaged = listOf(
            "", "abc", "[]", "{}", "null", sampleFile.dropLast(3), sampleFile + "x",
            sampleFile.replace("opensudoku-theme", "opensudoku-puzzle"),
            sampleFile.replace("\"version\": 1", "\"version\": 0"),
            sampleFile.replace("\"version\": 1", "\"version\": \"1\""),
            sampleFile.replace("  \"version\": 1,\n", ""),
            sampleFile.replace("\"dark\": true", "\"dark\": \"true\""),
            sampleFile.replace("  \"dark\": true,\n", ""),
            sampleFile.replace("\"evenBoxShading\": true", "\"evenBoxShading\": 1"),
            sampleFile.replace("\"midnight_blue\"", "7"),
            sampleFile.replace("\"colors\"", "\"palette\""),
            sampleFile.replace("\"#FF102030\"", "null"),
            sampleFile.replace("\"#FF102030\"", "4279246896"),
            sampleFile.replace("#FF102030", "FF102030"),
            sampleFile.replace("#FF102030", "#FF10203"),
            sampleFile.replace("#FF102030", "#+F102030"),
            sampleFile.replace("#FF102030", "#GF102030")
        )
        for (text in damaged) withClue(text) { failure(text).isNewer shouldBe false }
    }

    @Test
    fun `too long and deeply nested texts are refused`() {
        failure(sampleFile + " ".repeat(ThemeSharing.MAX_LENGTH))
        failure("[".repeat(ThemeSharing.MAX_LENGTH))
        failure("{\"a\":".repeat(ThemeSharing.MAX_LENGTH / 5))
    }

    @Test
    fun `name is shortened and freed of control characters`() {
        read(sampleFile.replace("Sea \\\"blue\\\"", " a\\n\\u0007b" + "c".repeat(100))).name shouldBe "ab" + "c".repeat(58)
        read(sampleFile.replace("Sea \\\"blue\\\"", " \\n ")).name shouldBe null
    }

    @Test
    fun `file name comes from the name of the theme`() {
        ThemeSharing.fileName(sampleTheme) shouldBe "Sea _blue.json"
        ThemeSharing.fileName(sampleTheme.copy(name = "../..")) shouldBe "custom-dark-theme.json"
        ThemeSharing.fileName(sampleTheme.copy(name = null, isDark = false)) shouldBe "custom-light-theme.json"
    }
}
