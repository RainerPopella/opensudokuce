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

@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.opensudokuce.game.suid

/**
 * Lightweight arbitrary-precision non-negative integer for Kotlin Multiplatform.
 * Supports operations required for Sudoku unique identifier (SUID) generation and decoding.
 */
class BigInteger(val words: UIntArray) : Comparable<BigInteger> {

    constructor(value: String) : this(
        value.fold(ZERO) { acc, c ->
            require(c in '0'..'9') { "Invalid character in BigInteger string: $c" }
            acc * TEN + (c - '0').toBigInteger()
        }.words
    )

    operator fun plus(other: BigInteger): BigInteger {
        val maxLen = maxOf(words.size, other.words.size)
        val result = UIntArray(maxLen + 1)
        var carry = 0uL
        for (i in 0 until maxLen) {
            val w1 = if (i < words.size) words[i].toULong() else 0uL
            val w2 = if (i < other.words.size) other.words[i].toULong() else 0uL
            val sum = w1 + w2 + carry
            result[i] = sum.toUInt()
            carry = sum shr 32
        }
        result[maxLen] = carry.toUInt()
        return BigInteger(normalize(result))
    }

    operator fun minus(other: BigInteger): BigInteger {
        require(this >= other) { "Negative BigInteger not supported" }
        val result = UIntArray(words.size)
        var borrow = 0uL
        for (i in words.indices) {
            val w1 = words[i].toULong()
            val w2 = if (i < other.words.size) other.words[i].toULong() else 0uL
            val diff = w1 - w2 - borrow
            result[i] = diff.toUInt()
            borrow = if (w1 < w2 + borrow) 1uL else 0uL
        }
        return BigInteger(normalize(result))
    }

    operator fun times(other: BigInteger): BigInteger {
        if (words.isEmpty() || other.words.isEmpty()) return ZERO
        val result = UIntArray(words.size + other.words.size)
        for (i in words.indices) {
            var carry = 0uL
            val w1 = words[i].toULong()
            for (j in other.words.indices) {
                val w2 = other.words[j].toULong()
                val prod = w1 * w2 + result[i + j].toULong() + carry
                result[i + j] = prod.toUInt()
                carry = prod shr 32
            }
            var k = i + other.words.size
            while (carry > 0uL) {
                val sum = result[k].toULong() + carry
                result[k] = sum.toUInt()
                carry = sum shr 32
                k++
            }
        }
        return BigInteger(normalize(result))
    }

    fun divideAndRemainder(divisor: BigInteger): Pair<BigInteger, BigInteger> {
        require(divisor != ZERO) { "BigInteger divide by zero" }
        if (this < divisor) return Pair(ZERO, this)
        if (this == divisor) return Pair(ONE, ZERO)

        var quotient = ZERO
        var remainder = ZERO
        val bits = this.bitLength()
        for (i in bits - 1 downTo 0) {
            remainder = remainder shl 1
            if (this.testBit(i)) {
                remainder = remainder or ONE
            }
            if (remainder >= divisor) {
                remainder = remainder - divisor
                quotient = quotient.setBit(i)
            }
        }
        return Pair(quotient, remainder)
    }

    operator fun div(other: BigInteger): BigInteger = divideAndRemainder(other).first
    operator fun rem(other: BigInteger): BigInteger = divideAndRemainder(other).second

    infix fun shl(n: Int): BigInteger {
        require(n >= 0) { "Negative shift count" }
        if (n == 0 || words.isEmpty()) return this
        val wordShift = n / 32
        val bitShift = n % 32
        val result = UIntArray(words.size + wordShift + 1)
        if (bitShift == 0) {
            for (i in words.indices) {
                result[i + wordShift] = words[i]
            }
        } else {
            var carry = 0u
            for (i in words.indices) {
                result[i + wordShift] = (words[i] shl bitShift) or carry
                carry = words[i] shr (32 - bitShift)
            }
            result[words.size + wordShift] = carry
        }
        return BigInteger(normalize(result))
    }

    infix fun shr(n: Int): BigInteger {
        require(n >= 0) { "Negative shift count" }
        if (n == 0 || words.isEmpty()) return this
        val wordShift = n / 32
        val bitShift = n % 32
        if (wordShift >= words.size) return ZERO
        val resultLen = words.size - wordShift
        val result = UIntArray(resultLen)
        if (bitShift == 0) {
            for (i in 0 until resultLen) {
                result[i] = words[i + wordShift]
            }
        } else {
            for (i in 0 until resultLen) {
                val low = words[i + wordShift] shr bitShift
                val high = if (i + wordShift + 1 < words.size) words[i + wordShift + 1] shl (32 - bitShift) else 0u
                result[i] = low or high
            }
        }
        return BigInteger(normalize(result))
    }

    infix fun or(other: BigInteger): BigInteger {
        val maxLen = maxOf(words.size, other.words.size)
        val result = UIntArray(maxLen)
        for (i in 0 until maxLen) {
            val w1 = if (i < words.size) words[i] else 0u
            val w2 = if (i < other.words.size) other.words[i] else 0u
            result[i] = w1 or w2
        }
        return BigInteger(normalize(result))
    }

    infix fun and(other: BigInteger): BigInteger {
        val minLen = minOf(words.size, other.words.size)
        val result = UIntArray(minLen)
        for (i in 0 until minLen) {
            result[i] = words[i] and other.words[i]
        }
        return BigInteger(normalize(result))
    }

    fun bitLength(): Int {
        if (words.isEmpty()) return 0
        val top = words.last()
        return (words.size - 1) * 32 + (32 - top.countLeadingZeroBits())
    }

    fun testBit(n: Int): Boolean {
        val wordIdx = n / 32
        if (wordIdx >= words.size) return false
        val bitIdx = n % 32
        return ((words[wordIdx] shr bitIdx) and 1u) != 0u
    }

    fun setBit(n: Int): BigInteger {
        val wordIdx = n / 32
        val bitIdx = n % 32
        val newLen = maxOf(words.size, wordIdx + 1)
        val result = UIntArray(newLen)
        words.copyInto(result)
        result[wordIdx] = result[wordIdx] or (1u shl bitIdx)
        return BigInteger(normalize(result))
    }

    fun toInt(): Int = if (words.isEmpty()) 0 else words[0].toInt()

    override fun compareTo(other: BigInteger): Int {
        if (words.size != other.words.size) {
            return words.size.compareTo(other.words.size)
        }
        for (i in words.size - 1 downTo 0) {
            if (words[i] != other.words[i]) {
                return words[i].compareTo(other.words[i])
            }
        }
        return 0
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BigInteger) return false
        return words.contentEquals(other.words)
    }

    override fun hashCode(): Int = words.contentHashCode()

    override fun toString(): String {
        if (this == ZERO) return "0"
        var tmp = this
        val digits = StringBuilder()
        while (tmp > ZERO) {
            val (q, r) = tmp.divideAndRemainder(TEN)
            digits.append(r.toInt())
            tmp = q
        }
        return digits.reverse().toString()
    }

    companion object {
        val ZERO = BigInteger(UIntArray(0))
        val ONE = BigInteger(uintArrayOf(1u))
        val TEN = BigInteger(uintArrayOf(10u))

        private fun normalize(words: UIntArray): UIntArray {
            var len = words.size
            while (len > 0 && words[len - 1] == 0u) {
                len--
            }
            return if (len == words.size) words else words.copyOf(len)
        }
    }
}

fun Int.toBigInteger(): BigInteger = when {
    this == 0 -> BigInteger.ZERO
    this == 1 -> BigInteger.ONE
    this > 0 -> BigInteger(uintArrayOf(this.toUInt()))
    else -> error("Negative BigInteger values not supported")
}

fun Long.toBigInteger(): BigInteger = when {
    this == 0L -> BigInteger.ZERO
    this == 1L -> BigInteger.ONE
    this > 0L -> {
        val low = this.toUInt()
        val high = (this ushr 32).toUInt()
        if (high == 0u) BigInteger(uintArrayOf(low)) else BigInteger(uintArrayOf(low, high))
    }
    else -> error("Negative BigInteger values not supported")
}
