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
import io.github.opensudokuce.game.io.json.cleanFileName
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * A custom color theme as it is shared between users.
 *
 * @property baseTheme code of the built-in theme that gives the colors missing in [colors], null if the file names none
 * @property colors ARGB values by color name. A color that the author has not set is missing.
 */
data class SharedTheme(
    val name: String?,
    val isDark: Boolean,
    val baseTheme: String?,
    val isEvenBoxShaded: Boolean,
    val colors: Map<String, Int>
)

/** Thrown for a text that is not a theme, is damaged, or (if [isNewer]) needs a newer version of the app. */
class UnreadableThemeException(val isNewer: Boolean = false, cause: Throwable? = null) :
    Exception(if (isNewer) "Theme from a newer version" else "Not a theme or damaged", cause)

/**
 * Reads and writes themes as JSON. Property and color names are permanent, because they are in files that users keep.
 *
 * Unknown properties and colors are ignored, so new ones do not change [VERSION]. It grows only when older versions of the app would read a file wrongly.
 */
object ThemeSharing {
    const val FORMAT = "opensudoku-theme"
    const val VERSION = 1

    /** Far above any real theme. */
    const val MAX_LENGTH = 64 * 1024

    const val MAX_NAME_LENGTH = 60

    private val colorFormat = Regex("#([0-9A-Fa-f]{2})?[0-9A-Fa-f]{6}")

    fun write(theme: SharedTheme): String {
        val properties = buildMap<String, JsonElement> {
            put("format", JsonPrimitive(FORMAT))
            put("version", JsonPrimitive(VERSION))
            cleanName(theme.name)?.let { put("name", JsonPrimitive(it)) }
            put("dark", JsonPrimitive(theme.isDark))
            theme.baseTheme?.let { put("baseTheme", JsonPrimitive(it)) }
            put("evenBoxShading", JsonPrimitive(theme.isEvenBoxShaded))
        }
        val lines = properties.map { (name, value) -> "  ${JsonPrimitive(name)}: $value" }
        val colors = theme.colors.map { (name, argb) -> "    ${JsonPrimitive(name)}: \"${formatColor(argb)}\"" }
        return "{\n" + lines.joinToString(",\n") + ",\n  \"colors\": {\n" + colors.joinToString(",\n") + "\n  }\n}"
    }

    /** Reads a theme with those of its colors that are in [knownColors]. Throws [UnreadableThemeException]. */
    fun read(text: String, knownColors: Collection<String>): SharedTheme {
        if (text.length > MAX_LENGTH) throw UnreadableThemeException()
        val json = parse(text)
        if (json == null || !hasThemeFormat(json)) throw UnreadableThemeException()
        val version = (json["version"] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull
        if (version == null || version < 1) throw UnreadableThemeException()
        if (version > VERSION) throw UnreadableThemeException(isNewer = true)

        val colors = json["colors"] as? JsonObject ?: throw UnreadableThemeException()
        return SharedTheme(
            name = cleanName(json["name"]?.asText()),
            isDark = json["dark"]?.asBoolean() ?: throw UnreadableThemeException(),
            baseTheme = json["baseTheme"]?.asText(),
            isEvenBoxShaded = json["evenBoxShading"]?.asBoolean() ?: false,
            colors = knownColors.mapNotNull { name -> colors[name]?.let { name to parseColor(it.asText()) } }.toMap()
        )
    }

    /** Reads the theme in [file]. Throws [UnreadableThemeException] if it is not one, and other exceptions if the file cannot be read. */
    fun read(file: ImportFile, knownColors: Collection<String>): SharedTheme = read(readStart(file), knownColors)

    /** True if [file] is a theme, also a damaged one. */
    fun isTheme(file: ImportFile): Boolean {
        val text = readStart(file)
        if (text.firstOrNull { !it.isWhitespace() } != '{') return false
        val json = parse(text) ?: return text.contains("\"$FORMAT\"")
        return hasThemeFormat(json)
    }

    fun fileName(theme: SharedTheme): String =
        cleanFileName(theme.name.orEmpty()).ifEmpty { if (theme.isDark) "custom-dark-theme" else "custom-light-theme" } + ".json"

    private fun hasThemeFormat(json: JsonObject) = (json["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content == FORMAT

    private fun parse(text: String): JsonObject? = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: SerializationException) {
        null
    }

    /** The text of [file], cut off a little after [MAX_LENGTH]. */
    private fun readStart(file: ImportFile): String = file.openText().use { reader ->
        val text = StringBuilder()
        while (text.length <= MAX_LENGTH) text.append(reader.next() ?: break)
        text.toString()
    }

    private fun cleanName(name: String?): String? =
        name?.filterNot { it.isISOControl() }?.trim()?.take(MAX_NAME_LENGTH)?.ifEmpty { null }

    private fun formatColor(argb: Int): String = "#" + argb.toUInt().toString(16).padStart(8, '0').uppercase()

    private fun parseColor(text: String): Int {
        if (!colorFormat.matches(text)) throw UnreadableThemeException()
        val digits = text.drop(1)
        return (if (digits.length == 6) "FF$digits" else digits).toUInt(16).toInt()
    }

    private fun JsonElement.asText(): String =
        (this as? JsonPrimitive)?.takeIf { it.isString && it !is JsonNull }?.content ?: throw UnreadableThemeException()

    private fun JsonElement.asBoolean(): Boolean =
        (this as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: throw UnreadableThemeException()
}
