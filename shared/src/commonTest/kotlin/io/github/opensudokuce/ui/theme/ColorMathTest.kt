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

package io.github.opensudokuce.ui.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ColorMathTest {

    @Test
    fun testArgbIntRoundTrip() {
        val original = Color(0xFF123456)
        val argb = original.toArgbInt()
        argb shouldBe 0xFF123456.toInt()

        val converted = colorFromArgbInt(argb)
        converted shouldBe original

        // With alpha
        val withAlpha = Color(0x80ABCDEF)
        val argbAlpha = withAlpha.toArgbInt()
        colorFromArgbInt(argbAlpha) shouldBe withAlpha
    }

    @Test
    fun testHexConversionAndParsing() {
        val color = Color(0xFF1E88E5)
        color.toHex(includeAlpha = false) shouldBe "#1E88E5"

        val parsed = parseHexColor("#1E88E5")
        parsed shouldBe color

        // With alpha
        val alphaColor = Color(0xAA1E88E5)
        alphaColor.toHex(includeAlpha = true) shouldBe "#AA1E88E5"
        val parsedAlpha = parseHexColor("#AA1E88E5")
        parsedAlpha shouldBe alphaColor

        // Case insensitivity & without hash
        parseHexColor("1e88e5") shouldBe color
        parseHexColor("INVALID") shouldBe null
    }

    @Test
    fun testHslRoundTrip() {
        // Pure red
        val redHsl = Color.Red.toHsl()
        redHsl.hue shouldBe (0f plusOrMinus 1f)
        redHsl.saturation shouldBe (1f plusOrMinus 0.05f)
        redHsl.lightness shouldBe (0.5f plusOrMinus 0.05f)
        val redRecovered = redHsl.toColor()
        (redRecovered.red) shouldBe (1f plusOrMinus 0.02f)
        (redRecovered.green) shouldBe (0f plusOrMinus 0.02f)
        (redRecovered.blue) shouldBe (0f plusOrMinus 0.02f)

        // Pure green
        val greenHsl = Color.Green.toHsl()
        greenHsl.hue shouldBe (120f plusOrMinus 1f)

        // Pure blue
        val blueHsl = Color.Blue.toHsl()
        blueHsl.hue shouldBe (240f plusOrMinus 1f)
    }

    @Test
    fun testShiftColorLightnessAndSaturation() {
        val baseHsl = Color(0xFF808080).toHsl() // 50% lightness, 0% saturation
        val lighter = baseHsl.shiftLightness(0.2f).toColor()
        val darker = baseHsl.shiftLightness(-0.2f).toColor()

        (lighter.toHsl().lightness) shouldBe (0.7f plusOrMinus 0.05f)
        (darker.toHsl().lightness) shouldBe (0.3f plusOrMinus 0.05f)

        val saturated = Color(0xFF804040).toHsl().shiftSaturation(0.2f).toColor()
        (saturated.toHsl().saturation > Color(0xFF804040).toHsl().saturation) shouldBe true
    }

    @Test
    fun testColorOnBackgroundContrast() {
        val darkBg = Color(0xFF000000)
        val lightBg = Color(0xFFFFFFFF)

        colorOnBackground(darkBg) shouldBe Color.White
        colorOnBackground(lightBg) shouldBe Color(0xFF111111)
    }

    @Test
    fun testGenerateThemeFromPrimaryColorLight() {
        val primary = Color(0xFF3F51B5) // Indigo
        val theme = generateThemeFromPrimaryColor(primary, isDark = false)

        theme["HighlightedBackground"] shouldBe primary
        // Background should be bright / light
        theme["Background"]?.toHsl()?.lightness shouldBe (1f plusOrMinus 0.05f)
        // Text should be dark
        theme["ValueText"]?.toHsl()?.lightness shouldBe (0.07f plusOrMinus 0.05f)
        // Cell backgrounds 1..9 should be generated
        for (i in 1..9) {
            (theme["Value$i"] != null) shouldBe true
        }
    }

    @Test
    fun testGenerateThemeFromPrimaryColorDark() {
        val primary = Color(0xFF3F51B5) // Indigo
        val theme = generateThemeFromPrimaryColor(primary, isDark = true)

        theme["HighlightedBackground"] shouldBe primary
        // Background should be black
        theme["Background"] shouldBe Color.Black
        // Text should be bright
        theme["ValueText"] shouldBe Color.White
        // Cell backgrounds 1..9 should be generated
        for (i in 1..9) {
            (theme["Value$i"] != null) shouldBe true
        }
    }
}
