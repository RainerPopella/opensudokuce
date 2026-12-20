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

package io.github.opensudokuce.game.solver

/**
 * The numbers that the digits stand for, in ascending order, and all sets of digits by their size and sum.
 *
 * @property numbers the number of each digit, usually 1, 2, 3…
 */
internal class DigitNumbers(val numbers: IntArray) {
    val count: Int get() = numbers.size
    val all: Int = (1 shl numbers.size) - 1
    val total: Int = numbers.sum()

    private val setsBySize = arrayOfNulls<Array<IntArray>>(numbers.size + 1)

    /** Sets of [size] digits; the index is their sum. */
    fun setsBySum(size: Int): Array<IntArray> = setsBySize[size] ?: createSets(size).also { setsBySize[size] = it }

    fun sum(set: Int): Int {
        var rest = set
        var sum = 0
        while (rest != 0) {
            sum += numbers[rest.countTrailingZeroBits()]
            rest = rest and (rest - 1)
        }
        return sum
    }

    private fun createSets(size: Int): Array<IntArray> {
        val sets = Array(total + 1) { ArrayList<Int>() }
        for (set in 0..all) if (set.countOneBits() == size) sets[sum(set)].add(set)
        return Array(total + 1) { sets[it].toIntArray() }
    }
}

/** A set of sums from 0 to [limit]. Larger ones are left out. */
internal class SumSet(val limit: Int) {
    private val bits = LongArray(limit / 64 + 1)

    val isEmpty: Boolean get() = bits.all { it == 0L }

    fun clear() = bits.fill(0)

    fun fill() {
        for (sum in 0..limit) add(sum)
    }

    fun add(sum: Int) {
        if (sum in 0..limit) bits[sum shr 6] = bits[sum shr 6] or (1L shl sum)
    }

    operator fun contains(sum: Int): Boolean = sum in 0..limit && bits[sum shr 6] ushr sum and 1L != 0L

    fun set(other: SumSet) {
        other.bits.copyInto(bits)
    }

    fun retain(other: SumSet) {
        for (i in bits.indices) bits[i] = bits[i] and other.bits[i]
    }

    /** Adds every sum of [other] increased by [by]. */
    fun addIncreased(other: SumSet, by: Int) {
        val words = by shr 6
        val shift = by and 63
        for (i in bits.indices.reversed()) {
            if (i < words) break
            var word = other.bits[i - words] shl shift
            if (shift != 0 && i > words) word = word or (other.bits[i - words - 1] ushr (64 - shift))
            bits[i] = bits[i] or word
        }
        trim()
    }

    /** Adds every sum of [other] decreased by [by]. */
    fun addDecreased(other: SumSet, by: Int) {
        val words = by shr 6
        val shift = by and 63
        for (i in 0..<bits.size - words) {
            var word = other.bits[i + words] ushr shift
            if (shift != 0 && i + words + 1 < bits.size) word = word or (other.bits[i + words + 1] shl (64 - shift))
            bits[i] = bits[i] or word
        }
    }

    inline fun forEach(action: (Int) -> Unit) {
        for (i in bits.indices) {
            var rest = bits[i]
            while (rest != 0L) {
                action(i * 64 + rest.countTrailingZeroBits())
                rest = rest and (rest - 1)
            }
        }
    }

    private fun trim() {
        val used = (limit and 63) + 1
        if (used < 64) bits[bits.size - 1] = bits[bits.size - 1] and ((1L shl used) - 1)
    }
}

/** Some cells that contribute a number to a sum. */
internal abstract class SumTerm(val cells: IntArray) {
    abstract val greatestSum: Int

    /** Adds the sums these cells can have to [sums], leaving out those not in [wanted]. */
    abstract fun findSums(grid: SolverGrid, wanted: SumSet?, sums: SumSet)

    /** Removes digits that do not lead to one of the [sums]. */
    abstract fun keepSums(grid: SolverGrid, sums: SumSet): Boolean
}

/** Adds the digits of cells that all differ from each other. */
internal class DifferentDigits(cells: IntArray, private val digits: DigitNumbers) : SumTerm(cells) {
    private val sets = if (cells.size <= digits.count) digits.setsBySum(cells.size) else emptyArray()
    private val filter = SetFilter(cells)

    override val greatestSum = sets.indexOfLast { it.isNotEmpty() }

    override fun findSums(grid: SolverGrid, wanted: SumSet?, sums: SumSet) {
        if (cells.size == 1) {
            var rest = grid.cells[cells[0]]
            while (rest != 0) {
                sums.add(digits.numbers[rest.countTrailingZeroBits()])
                rest = rest and (rest - 1)
            }
            return
        }
        filter.start(grid)
        for (sum in 0..minOf(greatestSum, sums.limit)) {
            if (wanted != null && sum !in wanted) continue
            for (set in sets[sum]) {
                if (filter.isPossible(set)) {
                    sums.add(sum)
                    break
                }
            }
        }
    }

    override fun keepSums(grid: SolverGrid, sums: SumSet): Boolean {
        filter.start(grid)
        for (sum in 0..minOf(greatestSum, sums.limit)) {
            if (sum !in sums) continue
            for (set in sets[sum]) if (filter.isPossible(set)) filter.add(set)
        }
        return filter.apply(grid)
    }
}

/** The numbers of the cells written one after another: 1 and 5 make 15, 1 and 12 make 112. */
internal class JoinedDigits(cells: IntArray, private val digits: DigitNumbers) : SumTerm(cells) {
    private val allowed = IntArray(cells.size)
    override val greatestSum = Int.MAX_VALUE

    override fun findSums(grid: SolverGrid, wanted: SumSet?, sums: SumSet) {
        visit(grid, 0, 0, sums.limit) { sum ->
            if (wanted == null || sum in wanted) sums.add(sum)
            false
        }
    }

    override fun keepSums(grid: SolverGrid, sums: SumSet): Boolean {
        allowed.fill(0)
        visit(grid, 0, 0, sums.limit) { it in sums }
        for (i in cells.indices) if (!grid.keep(cells[i], allowed[i])) return false
        return true
    }

    /** Calls [isAccepted] for every number up to [limit] and allows the digits of those accepted. */
    private fun visit(grid: SolverGrid, index: Int, number: Int, limit: Int, isAccepted: (Int) -> Boolean): Boolean {
        if (index == cells.size) return isAccepted(number)
        var hasAccepted = false
        var rest = grid.cells[cells[index]]
        while (rest != 0) {
            val bit = rest.takeLowestOneBit()
            rest = rest xor bit
            val digit = digits.numbers[bit.countTrailingZeroBits()]
            val joined = number * (if (digit < 10) 10 else 100) + digit
            if (joined <= limit && visit(grid, index + 1, joined, limit, isAccepted)) {
                allowed[index] = allowed[index] or bit
                hasAccepted = true
            }
        }
        return hasAccepted
    }
}

/**
 * All [parts] have the same sum, which is [target] if it is given. Every part is a list of terms to add up.
 */
internal class EqualSums(parts: List<List<SumTerm>>, target: Int? = null) :
    Propagator(parts.flatten().flatMap { it.cells.asList() }.distinct().toIntArray()) {
    /** No part can have a greater sum than the part with the smallest limit. */
    private val limit: Int = parts.minOf { part -> part.sumOf { it.greatestSum.toLong() } }.coerceIn(0, MAX_SUM).toInt()
    private val targets = SumSet(limit).apply { if (target != null) add(target) else fill() }
    private val common = SumSet(limit)
    private val chains = parts.map { Chain(it) }
    override val isSlow get() = true

    override fun propagate(grid: SolverGrid): Boolean {
        common.set(targets)
        for (chain in chains) {
            chain.findSums(grid, common)
            common.retain(chain.total)
        }
        if (common.isEmpty) return false
        for (chain in chains) if (!chain.keepSums(grid)) return false
        return true
    }

    private inner class Chain(private val terms: List<SumTerm>) {
        private val sums = List(terms.size) { SumSet(limit) }

        /** Sums of the first terms. */
        private val before = List(terms.size + 1) { SumSet(limit) }
        private val allowed = SumSet(limit)
        private val needed = SumSet(limit)
        private val nextNeeded = SumSet(limit)

        val total: SumSet get() = before.last()

        init {
            before[0].add(0)
        }

        fun findSums(grid: SolverGrid, wanted: SumSet) {
            for (i in terms.indices) {
                sums[i].clear()
                terms[i].findSums(grid, if (terms.size == 1) wanted else null, sums[i])
                before[i + 1].clear()
                sums[i].forEach { before[i + 1].addIncreased(before[i], it) }
            }
        }

        fun keepSums(grid: SolverGrid): Boolean {
            needed.set(common)
            for (i in terms.indices.reversed()) {
                allowed.clear()
                nextNeeded.clear()
                sums[i].forEach { sum ->
                    other.clear()
                    other.addDecreased(needed, sum)
                    other.retain(before[i])
                    if (!other.isEmpty) {
                        allowed.add(sum)
                        nextNeeded.addIncreased(other, 0)
                    }
                }
                if (!terms[i].keepSums(grid, allowed)) return false
                needed.set(nextNeeded)
            }
            return true
        }

        private val other = SumSet(limit)
    }

    private companion object {
        /** The greatest sum of a whole 16×16 grid. */
        const val MAX_SUM = 4096L
    }
}

/**
 * The digits between the lowest and the highest digit in the line of [cells] add up to [target]. Both digits are in the line.
 */
internal class Sandwich(cells: IntArray, private val target: Int, private val digits: DigitNumbers) : Propagator(cells) {
    private val lowest = 1
    private val highest = 1 shl (digits.count - 1)
    private val allowed = IntArray(cells.size)
    override val isSlow get() = true

    /** Possible fillings by the number of cells between the two digits. */
    private val fillings = List(maxOf(cells.size - 1, 0)) { size ->
        if (size > digits.count || target !in 0..digits.total) IntArray(0)
        else digits.setsBySum(size)[target].filter { it and (lowest or highest) == 0 }.toIntArray()
    }

    override fun propagate(grid: SolverGrid): Boolean {
        allowed.fill(0)
        for (first in 0..<cells.size - 1) {
            val firstEnds = grid.cells[cells[first]] and (lowest or highest)
            if (firstEnds == 0) continue
            for (last in first + 1..<cells.size) {
                val lastEnds = grid.cells[cells[last]] and (lowest or highest)
                if (lastEnds and lowest != 0 && firstEnds and highest != 0) addCase(grid, first, last, highest, lowest)
                if (lastEnds and highest != 0 && firstEnds and lowest != 0) addCase(grid, first, last, lowest, highest)
            }
        }
        for (i in cells.indices) if (!grid.keep(cells[i], allowed[i])) return false
        return true
    }

    private fun addCase(grid: SolverGrid, first: Int, last: Int, firstDigit: Int, lastDigit: Int) {
        val inside = first + 1..<last
        var filling = 0
        var isPossible = false
        for (set in fillings[last - first - 1]) {
            if (inside.any { grid.cells[cells[it]] and set == 0 }) continue
            filling = filling or set
            isPossible = true
        }
        val notEnd = (lowest or highest).inv()
        if (!isPossible || cells.indices.any { (it < first || it > last) && grid.cells[cells[it]] and notEnd == 0 }) return
        for (i in cells.indices) {
            allowed[i] = allowed[i] or when (i) {
                first -> firstDigit
                last -> lastDigit
                in inside -> filling
                else -> notEnd
            }
        }
    }
}

/** The first digit in the line of [cells] tells how many of them, itself included, add up to [target]. */
internal class XSum(cells: IntArray, private val target: Int, private val digits: DigitNumbers) : Propagator(cells) {
    private val allowed = IntArray(cells.size)
    override val isSlow get() = true

    override fun propagate(grid: SolverGrid): Boolean {
        allowed.fill(0)
        for (digit in 0..<digits.count) {
            if (grid.cells[cells[0]] ushr digit and 1 != 0) addCase(grid, digit)
        }
        for (i in cells.indices) if (!grid.keep(cells[i], allowed[i])) return false
        return true
    }

    private fun addCase(grid: SolverGrid, digit: Int) {
        val count = digits.numbers[digit]
        if (count > cells.size) return
        val bit = 1 shl digit
        var others = 0
        if (count == 0) {
            if (target != 0) return
        } else {
            val rest = target - count
            if (rest !in 0..digits.total || count - 1 > digits.count) return
            var isPossible = false
            for (set in digits.setsBySum(count - 1)[rest]) {
                if (set and bit != 0 || (1..<count).any { grid.cells[cells[it]] and set == 0 }) continue
                others = others or set
                isPossible = true
            }
            if (!isPossible) return
        }
        allowed[0] = allowed[0] or bit
        for (i in 1..<cells.size) allowed[i] = allowed[i] or (if (i < count) others else bit.inv())
    }
}
