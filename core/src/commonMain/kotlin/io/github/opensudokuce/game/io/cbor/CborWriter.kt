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

internal const val CBOR_UNSIGNED = 0
internal const val CBOR_NEGATIVE = 1
internal const val CBOR_BYTES = 2
internal const val CBOR_TEXT = 3
internal const val CBOR_ARRAY = 4
internal const val CBOR_MAP = 5
internal const val CBOR_TAG = 6
internal const val CBOR_SIMPLE = 7

internal const val CBOR_FALSE = 20
internal const val CBOR_TRUE = 21
internal const val CBOR_NULL = 22
internal const val CBOR_UNDEFINED = 23
internal const val CBOR_INDEFINITE = 31

/**
 * Writes CBOR in a deterministic form: shortest integers, definite lengths, sorted map keys.
 * Equal data always gives equal bytes.
 */
internal class CborWriter(initialCapacity: Int = 64) {
    private var buffer = ByteArray(initialCapacity)
    private var size = 0

    fun toByteArray(): ByteArray = buffer.copyOf(size)

    fun writeInt(value: Int) = writeInt(value.toLong())

    fun writeInt(value: Long) {
        if (value >= 0) writeHead(CBOR_UNSIGNED, value) else writeHead(CBOR_NEGATIVE, -1 - value)
    }

    fun writeNull() = writeByte((CBOR_SIMPLE shl 5) or CBOR_NULL)

    fun writeBool(value: Boolean) = writeByte((CBOR_SIMPLE shl 5) or (if (value) CBOR_TRUE else CBOR_FALSE))

    /** Writes 32 bits if they hold the exact value, otherwise 64. */
    fun writeFloat(value: Double) {
        val float = value.toFloat()
        if (value.isNaN() || float.toDouble() == value) {
            writeByte((CBOR_SIMPLE shl 5) or 26)
            writeBigEndian(float.toBits().toLong(), 4)
        } else {
            writeByte((CBOR_SIMPLE shl 5) or 27)
            writeBigEndian(value.toBits(), 8)
        }
    }

    fun writeBytes(value: ByteArray) {
        writeHead(CBOR_BYTES, value.size.toLong())
        writeRaw(value)
    }

    fun writeText(value: String) {
        val bytes = value.encodeToByteArray()
        writeHead(CBOR_TEXT, bytes.size.toLong())
        writeRaw(bytes)
    }

    /** Starts an array; the caller writes exactly [length] items after it. */
    fun writeArrayHeader(length: Int) = writeHead(CBOR_ARRAY, length.toLong())

    /** Starts a map; the caller writes exactly [length] pairs of key and value, in ascending order of keys. */
    fun writeMapHeader(length: Int) = writeHead(CBOR_MAP, length.toLong())

    fun writeValue(value: CborValue) {
        when (value) {
            is CborNull -> writeNull()
            is CborBool -> writeBool(value.value)
            is CborInt -> writeInt(value.value)
            is CborFloat -> writeFloat(value.value)
            is CborText -> writeText(value.value)
            is CborBytes -> writeBytes(value.value)
            is CborArray -> {
                writeArrayHeader(value.items.size)
                value.items.forEach { writeValue(it) }
            }
            is CborMap -> {
                writeMapHeader(value.entries.size)
                value.entries
                    .map { it.key.encode() to it.value }
                    .sortedWith { a, b -> compareBytes(a.first, b.first) }
                    .forEach { (key, item) ->
                        writeRaw(key)
                        writeValue(item)
                    }
            }
        }
    }

    private fun writeHead(majorType: Int, argument: Long) {
        val type = majorType shl 5
        when {
            argument < 24 -> writeByte(type or argument.toInt())
            argument <= 0xFF -> {
                writeByte(type or 24)
                writeBigEndian(argument, 1)
            }
            argument <= 0xFFFF -> {
                writeByte(type or 25)
                writeBigEndian(argument, 2)
            }
            argument <= 0xFFFFFFFFL -> {
                writeByte(type or 26)
                writeBigEndian(argument, 4)
            }
            else -> {
                writeByte(type or 27)
                writeBigEndian(argument, 8)
            }
        }
    }

    private fun writeBigEndian(value: Long, byteCount: Int) {
        for (i in byteCount - 1 downTo 0) writeByte((value ushr (8 * i)).toInt())
    }

    private fun writeByte(value: Int) {
        ensureCapacity(1)
        buffer[size++] = value.toByte()
    }

    private fun writeRaw(bytes: ByteArray) {
        ensureCapacity(bytes.size)
        bytes.copyInto(buffer, size)
        size += bytes.size
    }

    private fun ensureCapacity(extra: Int) {
        if (size + extra > buffer.size) buffer = buffer.copyOf(maxOf(buffer.size * 2, size + extra))
    }
}

/** Compares unsigned bytes from the start; a prefix comes before the longer array. */
internal fun compareBytes(a: ByteArray, b: ByteArray): Int {
    for (i in 0..<minOf(a.size, b.size)) {
        val difference = (a[i].toInt() and 0xFF) - (b[i].toInt() and 0xFF)
        if (difference != 0) return difference
    }
    return a.size - b.size
}
