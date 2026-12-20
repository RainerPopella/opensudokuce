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

package io.github.opensudokuce.game.io.json

import io.github.opensudokuce.game.io.cbor.CborArray
import io.github.opensudokuce.game.io.cbor.CborBool
import io.github.opensudokuce.game.io.cbor.CborBytes
import io.github.opensudokuce.game.io.cbor.CborFloat
import io.github.opensudokuce.game.io.cbor.CborInt
import io.github.opensudokuce.game.io.cbor.CborMap
import io.github.opensudokuce.game.io.cbor.CborNull
import io.github.opensudokuce.game.io.cbor.CborText
import io.github.opensudokuce.game.io.cbor.CborValue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** The deepest nesting that is read, below the limit of the stored form. */
private const val MAX_DEPTH = 20

/** Thrown when JSON does not describe a puzzle. */
internal class PuzzleJsonException(message: String) : IllegalArgumentException(message)

internal fun fail(message: String): Nothing = throw PuzzleJsonException(message)

/** JSON that the app only keeps, in the form in which it is stored. */
internal fun JsonElement.toCbor(depth: Int = 0): CborValue {
    if (depth > MAX_DEPTH) fail("Nested too deeply")
    return when (this) {
        is JsonNull -> CborNull
        is JsonPrimitive -> when {
            isString -> CborText(content)
            booleanOrNull != null -> CborBool(booleanOrNull!!)
            longOrNull != null -> CborInt(longOrNull!!)
            else -> CborFloat(doubleOrNull?.takeIf { it.isFinite() } ?: fail("Wrong number"))
        }
        is JsonArray -> CborArray(map { it.toCbor(depth + 1) })
        is JsonObject -> CborMap(entries.associate { (key, value) -> CborText(key) to value.toCbor(depth + 1) })
    }
}

/** The opposite of [toCbor]. */
internal fun CborValue.toJson(): JsonElement = when (this) {
    is CborNull -> JsonNull
    is CborText -> JsonPrimitive(value)
    is CborBool -> JsonPrimitive(value)
    is CborInt -> JsonPrimitive(value)
    is CborFloat -> JsonPrimitive(value)
    is CborBytes -> JsonPrimitive(value.toHexString())
    is CborArray -> JsonArray(items.map { it.toJson() })
    is CborMap -> JsonObject(entries.entries.associate { (key, value) -> ((key as? CborText)?.value ?: key.toString()) to value.toJson() })
}

internal fun jsonTexts(values: List<String>) = JsonArray(values.map { JsonPrimitive(it) })

internal fun JsonElement.asObject(): JsonObject = this as? JsonObject ?: fail("Expected an object")
internal fun JsonElement.asArray(): JsonArray = this as? JsonArray ?: fail("Expected an array")

/** A text or a number as text. Null for JSON null and for nothing but spaces. */
internal fun JsonElement.asText(): String? =
    if (this is JsonNull) null else (this as? JsonPrimitive ?: fail("Expected text")).content.trim().ifEmpty { null }

internal fun JsonObject.text(key: String): String? = get(key)?.asText()
internal fun JsonObject.list(key: String): List<JsonElement> = get(key)?.takeIf { it !is JsonNull }?.asArray().orEmpty()

internal fun JsonElement.asInt(): Int = (this as? JsonPrimitive)?.content?.toIntOrNull() ?: fail("Expected a number")
