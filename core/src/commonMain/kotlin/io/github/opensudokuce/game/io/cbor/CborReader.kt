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

/**
 * Reads CBOR data items one after another. Accepts everything in RFC 8949 except integers beyond 64-bit signed range;
 * tags are ignored. The data may come from a foreign file, so every length is checked against the remaining bytes.
 */
internal class CborReader(private val bytes: ByteArray) {
    private var position = 0

    val isAtEnd: Boolean get() = position >= bytes.size

    fun requireEnd() {
        if (!isAtEnd) fail("Unexpected data after the end")
    }

    /** True if the next item is null, which is then read. */
    fun readNull(): Boolean {
        val next = peek()
        val isNull = next == ((CBOR_SIMPLE shl 5) or CBOR_NULL) || next == ((CBOR_SIMPLE shl 5) or CBOR_UNDEFINED)
        if (isNull) position++
        return isNull
    }

    fun readLong(): Long {
        val head = readHead()
        return when (head ushr 5) {
            CBOR_UNSIGNED -> readArgument(head)
            CBOR_NEGATIVE -> -1 - readArgument(head)
            else -> fail("Expected an integer")
        }
    }

    fun readInt(): Int {
        val value = readLong()
        if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) fail("Integer out of range")
        return value.toInt()
    }

    fun readBytes(): ByteArray = readString(CBOR_BYTES)

    fun readText(): String = decodeText(readString(CBOR_TEXT))

    /** Starts an array and returns its length, or -1 if it ends with a break ([readBreak]). */
    fun readArrayHeader(): Int = readContainerHeader(CBOR_ARRAY)

    /** Starts a map and returns its number of pairs, or -1 if it ends with a break ([readBreak]). */
    fun readMapHeader(): Int = readContainerHeader(CBOR_MAP)

    /** True if the next byte ends an array or map of indefinite length; it is then read. */
    fun readBreak(): Boolean {
        val isBreak = peek() == 0xFF
        if (isBreak) position++
        return isBreak
    }

    /** Passes over one data item of any type. */
    fun skip() {
        readValue()
    }

    fun readValue(): CborValue = readValue(0)

    private fun readValue(depth: Int): CborValue {
        if (depth > MAX_DEPTH) fail("Nested too deeply")
        val type = peekSkippingTags() ushr 5
        return when (type) {
            CBOR_UNSIGNED, CBOR_NEGATIVE -> CborInt(readLong())
            CBOR_BYTES -> CborBytes(readBytes())
            CBOR_TEXT -> CborText(readText())
            CBOR_ARRAY -> {
                val items = ArrayList<CborValue>()
                readItems(readArrayHeader()) { items.add(readValue(depth + 1)) }
                CborArray(items)
            }
            CBOR_MAP -> {
                val entries = LinkedHashMap<CborValue, CborValue>()
                readItems(readMapHeader()) {
                    val key = readValue(depth + 1)
                    if (entries.put(key, readValue(depth + 1)) != null) fail("Repeated map key")
                }
                CborMap(entries)
            }
            else -> readSimple()
        }
    }

    private inline fun readItems(length: Int, readItem: () -> Unit) {
        if (length >= 0) {
            repeat(length) { readItem() }
        } else {
            while (!readBreak()) readItem()
        }
    }

    private fun readSimple(): CborValue {
        val head = readHead()
        return when (head and 0x1F) {
            CBOR_FALSE -> CborBool(false)
            CBOR_TRUE -> CborBool(true)
            CBOR_NULL, CBOR_UNDEFINED -> CborNull
            25 -> CborFloat(halfToDouble(readBigEndian(2).toInt()))
            26 -> CborFloat(Float.fromBits(readBigEndian(4).toInt()).toDouble())
            27 -> CborFloat(Double.fromBits(readBigEndian(8)))
            else -> fail("Unsupported simple value")
        }
    }

    private fun halfToDouble(half: Int): Double {
        val sign = if (half and 0x8000 != 0) -1.0 else 1.0
        val exponent = (half ushr 10) and 0x1F
        val fraction = half and 0x3FF
        return sign * when (exponent) {
            0 -> fraction / 16777216.0
            31 -> if (fraction == 0) Double.POSITIVE_INFINITY else Double.NaN
            else -> (1024 + fraction) * (1L shl exponent) / 33554432.0
        }
    }

    private fun readContainerHeader(type: Int): Int {
        val head = readHead()
        if (head ushr 5 != type) fail(if (type == CBOR_ARRAY) "Expected an array" else "Expected a map")
        if (head and 0x1F == CBOR_INDEFINITE) return -1
        return readLength(head)
    }

    private fun readString(type: Int): ByteArray {
        val head = readHead()
        if (head ushr 5 != type) fail(if (type == CBOR_BYTES) "Expected bytes" else "Expected text")
        if (head and 0x1F != CBOR_INDEFINITE) return readRaw(readLength(head))
        val chunks = ArrayList<ByteArray>()
        while (!readBreak()) {
            val chunkHead = readByte()
            if (chunkHead ushr 5 != type || chunkHead and 0x1F == CBOR_INDEFINITE) fail("Wrong string chunk")
            chunks.add(readRaw(readLength(chunkHead)))
        }
        val result = ByteArray(chunks.sumOf { it.size })
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, offset)
            offset += chunk.size
        }
        return result
    }

    private fun decodeText(data: ByteArray): String = try {
        data.decodeToString(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        fail("Text is not UTF-8")
    }

    /** Every item takes at least one byte, so a length beyond the remaining bytes is always wrong. */
    private fun readLength(head: Int): Int {
        val length = readArgument(head)
        if (length > bytes.size - position) fail("Length beyond the end")
        return length.toInt()
    }

    private fun readArgument(head: Int): Long {
        val value = when (val info = head and 0x1F) {
            in 0..23 -> info.toLong()
            24 -> readBigEndian(1)
            25 -> readBigEndian(2)
            26 -> readBigEndian(4)
            27 -> readBigEndian(8)
            else -> fail("Wrong length or number")
        }
        if (value < 0) fail("Number out of range")
        return value
    }

    private fun readBigEndian(byteCount: Int): Long {
        var value = 0L
        repeat(byteCount) { value = (value shl 8) or readByte().toLong() }
        return value
    }

    private fun readRaw(length: Int): ByteArray {
        val result = bytes.copyOfRange(position, position + length)
        position += length
        return result
    }

    /** First byte of the next item, after any tags. */
    private fun readHead(): Int {
        peekSkippingTags()
        return readByte()
    }

    private fun peekSkippingTags(): Int {
        while (peek() ushr 5 == CBOR_TAG) readArgument(readByte())
        return peek()
    }

    private fun peek(): Int {
        if (isAtEnd) fail("Unexpected end of data")
        return bytes[position].toInt() and 0xFF
    }

    private fun readByte(): Int = peek().also { position++ }

    private fun fail(message: String): Nothing = throw CborException("$message (byte $position)")

    private companion object {
        const val MAX_DEPTH = 32
    }
}
