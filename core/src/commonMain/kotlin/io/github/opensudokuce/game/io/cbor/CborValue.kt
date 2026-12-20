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

package io.github.opensudokuce.game.io.cbor

/** Thrown when data is not valid CBOR or not what the reader expects. */
class CborException(message: String) : IllegalArgumentException(message)

/** One CBOR data item (RFC 8949). `toString` gives the diagnostic notation. */
sealed interface CborValue {
    fun encode(): ByteArray = CborWriter().also { it.writeValue(this) }.toByteArray()

    companion object {
        /** Reads exactly one data item. Throws [CborException] if [bytes] hold anything else. */
        fun decode(bytes: ByteArray): CborValue {
            val reader = CborReader(bytes)
            val value = reader.readValue()
            reader.requireEnd()
            return value
        }
    }
}

data object CborNull : CborValue {
    override fun toString() = "null"
}

data class CborBool(val value: Boolean) : CborValue {
    override fun toString() = value.toString()
}

data class CborInt(val value: Long) : CborValue {
    constructor(value: Int) : this(value.toLong())

    override fun toString() = value.toString()
}

data class CborFloat(val value: Double) : CborValue {
    override fun toString() = value.toString()
}

data class CborText(val value: String) : CborValue {
    override fun toString() = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

class CborBytes(val value: ByteArray) : CborValue {
    override fun equals(other: Any?) = other is CborBytes && value.contentEquals(other.value)
    override fun hashCode() = value.contentHashCode()
    override fun toString() = "h'${value.toHexString()}'"
}

data class CborArray(val items: List<CborValue>) : CborValue {
    constructor(vararg items: CborValue) : this(items.toList())

    override fun toString() = items.joinToString(", ", "[", "]")
}

/** A map. Its entries are always written sorted by key, so equal maps give equal bytes. */
data class CborMap(val entries: Map<CborValue, CborValue>) : CborValue {
    operator fun get(key: Int): CborValue? = entries[CborInt(key)]

    override fun toString() = entries.entries.joinToString(", ", "{", "}") { "${it.key}: ${it.value}" }
}
