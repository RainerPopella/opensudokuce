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
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin representation of an HSL color for multiplatform color manipulation.
 * Hue: 0..360, Saturation: 0..1, Lightness: 0..1, Alpha: 0..1.
 */
data class HSLColor(
    val hue: Float,
    val saturation: Float,
    val lightness: Float,
    val alpha: Float = 1f
) {
    fun withHue(h: Float): HSLColor = copy(hue = ((h % 360f) + 360f) % 360f)
    fun shiftHue(shift: Float): HSLColor = withHue(hue + shift)

    fun withSaturation(s: Float): HSLColor = copy(saturation = s.coerceIn(0f, 1f))
    fun shiftSaturation(shift: Float): HSLColor = withSaturation(saturation + shift)

    fun withLightness(l: Float): HSLColor = copy(lightness = l.coerceIn(0f, 1f))
    fun shiftLightness(shift: Float): HSLColor = withLightness(lightness + shift)

    fun toColor(): Color = hslToColor(hue, saturation, lightness, alpha)
}

/**
 * Converts a Compose [Color] to [HSLColor].
 */
fun Color.toHsl(): HSLColor {
    val r = red
    val g = green
    val b = blue
    val a = alpha

    val maxVal = max(r, max(g, b))
    val minVal = min(r, min(g, b))
    val delta = maxVal - minVal

    val l = (maxVal + minVal) / 2f
    val s = if (delta == 0f) {
        0f
    } else {
        delta / (1f - abs(2f * l - 1f))
    }

    var h = when {
        delta == 0f -> 0f
        maxVal == r -> 60f * (((g - b) / delta) % 6f)
        maxVal == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    if (h < 0f) h += 360f

    return HSLColor(
        hue = h,
        saturation = s.coerceIn(0f, 1f),
        lightness = l.coerceIn(0f, 1f),
        alpha = a
    )
}

/**
 * Converts HSL components to a Compose [Color].
 */
fun hslToColor(hue: Float, saturation: Float, lightness: Float, alpha: Float = 1f): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)

    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
    val m = l - c / 2f

    val (rPrime, gPrime, bPrime) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }

    return Color(
        red = (rPrime + m).coerceIn(0f, 1f),
        green = (gPrime + m).coerceIn(0f, 1f),
        blue = (bPrime + m).coerceIn(0f, 1f),
        alpha = alpha.coerceIn(0f, 1f)
    )
}

/**
 * Converts a Compose [Color] to 32-bit ARGB [Int].
 */
fun Color.toArgbInt(): Int {
    val a = (alpha * 255f).roundToInt().coerceIn(0, 255)
    val r = (red * 255f).roundToInt().coerceIn(0, 255)
    val g = (green * 255f).roundToInt().coerceIn(0, 255)
    val b = (blue * 255f).roundToInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

/**
 * Converts a 32-bit ARGB [Int] to a Compose [Color].
 */
fun colorFromArgbInt(argb: Int): Color {
    val a = ((argb ushr 24) and 0xFF) / 255f
    val r = ((argb ushr 16) and 0xFF) / 255f
    val g = ((argb ushr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    return Color(red = r, green = g, blue = b, alpha = a)
}

/**
 * Formats [Color] as a hex string (e.g. "#RRGGBB" or "#AARRGGBB").
 */
fun Color.toHexString(includeAlpha: Boolean = true): String {
    val argb = toArgbInt()
    return if (includeAlpha) {
        val a = ((argb ushr 24) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val r = ((argb ushr 16) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val g = ((argb ushr 8) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val b = (argb and 0xFF).toString(16).padStart(2, '0').uppercase()
        "#$a$r$g$b"
    } else {
        val r = ((argb ushr 16) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val g = ((argb ushr 8) and 0xFF).toString(16).padStart(2, '0').uppercase()
        val b = (argb and 0xFF).toString(16).padStart(2, '0').uppercase()
        "#$r$g$b"
    }
}

/**
 * Formats [Color] as a hex string (alias for [toHexString]).
 */
fun Color.toHex(includeAlpha: Boolean = true): String = toHexString(includeAlpha)

/**
 * Parses a hex string into a Compose [Color]. Supports formats like "#RGB", "#RRGGBB", "#AARRGGBB".
 */
fun parseHexColor(hexString: String): Color? {
    val cleaned = hexString.trim().removePrefix("#")
    return try {
        when (cleaned.length) {
            3 -> { // RGB -> RRGGBB
                val r = cleaned.substring(0, 1).repeat(2).toInt(16)
                val g = cleaned.substring(1, 2).repeat(2).toInt(16)
                val b = cleaned.substring(2, 3).repeat(2).toInt(16)
                Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
            }
            6 -> { // RRGGBB
                val r = cleaned.substring(0, 2).toInt(16)
                val g = cleaned.substring(2, 4).toInt(16)
                val b = cleaned.substring(4, 6).toInt(16)
                Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
            }
            8 -> { // AARRGGBB
                val a = cleaned.substring(0, 2).toInt(16)
                val r = cleaned.substring(2, 4).toInt(16)
                val g = cleaned.substring(4, 6).toInt(16)
                val b = cleaned.substring(6, 8).toInt(16)
                Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = a / 255f)
            }
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Selects contrasting text color (pure White or near-black) for a given background color using WCAG luminance.
 */
fun colorOnBackground(backgroundColor: Color): Color {
    val lum = backgroundColor.luminance()
    val contrastWithWhite = 1.05f / (lum + 0.05f)
    val contrastWithBlack = (lum + 0.05f) / 0.05f
    return if (contrastWithBlack >= contrastWithWhite) Color(0xFF111111) else Color.White
}

/**
 * Algorithmic generator ported from Android's `createCustomThemeFromSingleColor`.
 * Given a primary color, generates a complementary, cohesive palette across board elements and cell background colors.
 */
fun generateThemeFromPrimaryColor(primaryColor: Color, isDark: Boolean): Map<String, Color> {
    val primaryHsl = primaryColor.toHsl()
    val colorSecondary = primaryHsl.shiftHue(340f).toColor()
    val colorTertiary = primaryHsl.shiftLightness(if (!isDark) -0.2f else 0.2f).toColor()

    val colorValueText = if (!isDark) Color(0xFF111111) else Color.White
    val colorBackground = if (!isDark) Color.White else Color.Black
    val colorGivenValueBackground = primaryHsl.shiftSaturation(-0.4f).shiftLightness(if (!isDark) 0.4f else -0.4f).toColor()
    val colorGivenValueText = colorOnBackground(colorGivenValueBackground)
    val colorTouchedText = colorOnBackground(colorSecondary)
    val colorHighlightedText = colorOnBackground(primaryColor)

    val map = mutableMapOf<String, Color>(
        "Line" to colorTertiary,
        "SectorLine" to colorTertiary,
        "ValueText" to colorValueText,
        "MarksText" to colorValueText,
        "SecondaryMarksText" to secondaryMarksColor(colorValueText, colorBackground),
        "Background" to colorBackground,
        "GivenValueText" to colorGivenValueText,
        "GivenValueBackground" to colorGivenValueBackground,
        "TouchedText" to colorTouchedText,
        "TouchedMarksText" to colorTouchedText,
        "TouchedBackground" to colorSecondary,
        "SelectedBackground" to colorTertiary,
        "HighlightedText" to colorHighlightedText,
        "HighlightedBackground" to primaryColor,
        "HighlightedMarksText" to colorHighlightedText,
        "HighlightedMarksBackground" to primaryColor,
        "TextError" to if (!isDark) Color(0xFFC62828) else Color(0xFFEF5350),
        "BackgroundError" to if (!isDark) Color(0xFFFFEBEE) else Color(0xFF3E1818),
        "EvenText" to colorValueText,
        "EvenMarksText" to colorValueText,
        "EvenBackground" to (if (!isDark) Color(0xFFF1F3F4) else Color(0xFF1A1A1A)),
        "EvenGivenValueText" to colorGivenValueText,
        "EvenGivenValueBackground" to colorGivenValueBackground
    )

    // Cell coloring digits 1..9 spread hues
    for (i in 1..9) {
        val hue = (i - 1) * 40f
        val color = if (!isDark) {
            hslToColor(hue = hue, saturation = 0.4f, lightness = 0.9f)
        } else {
            hslToColor(hue = hue, saturation = 0.6f, lightness = 0.2f)
        }
        map["Value$i"] = color
    }

    return map
}

/**
 * Returns the code of the built-in theme whose primary accent color ([SudokuColorScheme.activeModeBackground]) is closest to [primaryColor].
 * Used as the base theme of a generated custom theme, so UI elements the generator does not cover (keypad, buttons) match its colors.
 */
fun closestBuiltInThemeCode(primaryColor: Color, isDark: Boolean): String {
    val themes = if (isDark) BuiltInDarkThemes else BuiltInLightThemes
    val target = primaryColor.toHsl()
    return themes.minBy { theme ->
        val accent = theme.colors.activeModeBackground.toHsl()
        val rawHueDiff = kotlin.math.abs(target.hue - accent.hue)
        val hueDiff = minOf(rawHueDiff, 360f - rawHueDiff) / 180f
        // Hue matters only as much as both colors are saturated; grays are compared by saturation and lightness alone.
        val hueWeight = minOf(target.saturation, accent.saturation)
        hueDiff * hueWeight * 2f +
            kotlin.math.abs(target.saturation - accent.saturation) * 0.5f +
            kotlin.math.abs(target.lightness - accent.lightness) * 0.5f
    }.code
}
