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
 * One condition on some [cells]. It removes digits that cannot be there, and accepts filled cells only if they fulfil the condition.
 * It need not find everything, but must never remove a digit that some solution has.
 */
internal abstract class Propagator(val cells: IntArray) {
    /** Slow ones wait until the fast ones have nothing to do. */
    open val isSlow: Boolean get() = false

    /** Returns false if the condition cannot be fulfilled. */
    abstract fun propagate(grid: SolverGrid): Boolean
}

internal fun isSingle(mask: Int): Boolean = mask and (mask - 1) == 0

/** No digit repeats. If there are as many cells as possible digits, each of the digits has a place. */
internal class AllDifferent(cells: IntArray) : Propagator(cells) {
    override fun propagate(grid: SolverGrid): Boolean {
        if (!removePlaced(grid)) return false
        var once = 0
        var more = 0
        for (cell in cells) {
            val mask = grid.cells[cell]
            more = more or (once and mask)
            once = once or mask
        }
        val digitCount = once.countOneBits()
        if (digitCount < cells.size) return false
        if (!removePairs(grid)) return false
        if (digitCount == cells.size) {
            val onlyPlace = once and more.inv()
            if (onlyPlace != 0) {
                for (cell in cells) {
                    val digits = grid.cells[cell] and onlyPlace
                    if (digits != 0 && (!isSingle(digits) || !grid.keep(cell, digits))) return false
                }
            }
        }
        return true
    }

    private fun removePlaced(grid: SolverGrid): Boolean {
        var placed = 0
        while (true) {
            var new = 0
            for (cell in cells) {
                val mask = grid.cells[cell]
                if (!isSingle(mask) || mask and placed != 0) continue
                if (mask and new != 0) return false
                new = new or mask
            }
            if (new == 0) break
            placed = placed or new
            for (cell in cells) {
                val mask = grid.cells[cell]
                if (mask and new != 0 && !isSingle(mask) && !grid.keep(cell, placed.inv())) return false
            }
        }
        // A digit placed twice in different rounds was skipped above.
        var seen = 0
        for (cell in cells) {
            val mask = grid.cells[cell]
            if (!isSingle(mask)) continue
            if (mask and seen != 0) return false
            seen = seen or mask
        }
        return true
    }

    /** Two cells with the same two digits use them up. */
    private fun removePairs(grid: SolverGrid): Boolean {
        for (i in 0..<cells.size - 1) {
            val pair = grid.cells[cells[i]]
            if (pair.countOneBits() != 2) continue
            for (j in i + 1..<cells.size) {
                if (grid.cells[cells[j]] != pair) continue
                for (k in cells.indices) if (k != i && k != j && !grid.keep(cells[k], pair.inv())) return false
                break
            }
        }
        return true
    }
}

/**
 * Two groups of different digits with [common] cells. If a group needs every digit, a digit that it can only have in the common cells
 * cannot be elsewhere in the other group.
 */
internal class Overlap(
    private val common: IntArray,
    private val onlyFirst: IntArray,
    private val onlySecond: IntArray,
    private val isFirstFull: Boolean,
    private val isSecondFull: Boolean
) : Propagator(common + onlyFirst + onlySecond) {
    override val isSlow get() = true

    override fun propagate(grid: SolverGrid): Boolean =
        (!isFirstFull || removeLocked(grid, onlyFirst, onlySecond)) && (!isSecondFull || removeLocked(grid, onlySecond, onlyFirst))

    private fun removeLocked(grid: SolverGrid, rest: IntArray, other: IntArray): Boolean {
        val possible = digitsOf(grid, rest)
        val locked = digitsOf(grid, common) and possible.inv()
        if (locked.countOneBits() > common.size) return false
        if (locked == 0) return true
        for (cell in other) if (!grid.keep(cell, locked.inv())) return false
        return true
    }

    private fun digitsOf(grid: SolverGrid, cells: IntArray): Int {
        var digits = 0
        for (cell in cells) digits = digits or grid.cells[cell]
        return digits
    }
}

/** A condition on two cells: [secondFor] and [firstFor] hold the digits allowed in the other cell for each digit. */
internal class PairRule(
    private val first: Int,
    private val second: Int,
    private val secondFor: IntArray,
    private val firstFor: IntArray
) : Propagator(intArrayOf(first, second)) {
    override fun propagate(grid: SolverGrid): Boolean =
        grid.keep(second, allowed(grid.cells[first], secondFor, grid.cells[second])) &&
            grid.keep(first, allowed(grid.cells[second], firstFor, grid.cells[first]))

    private fun allowed(digits: Int, table: IntArray, wanted: Int): Int {
        var rest = digits
        var result = 0
        while (rest != 0 && result and wanted != wanted) {
            result = result or table[rest.countTrailingZeroBits()]
            rest = rest and (rest - 1)
        }
        return result
    }
}

/** The cells hold one of the [sets] of digits, each digit once. There are as many digits in a set as cells. */
internal class OneOfSets(cells: IntArray, private val sets: IntArray) : Propagator(cells) {
    private val filter = SetFilter(cells)
    override val isSlow get() = true

    override fun propagate(grid: SolverGrid): Boolean {
        filter.start(grid)
        for (set in sets) if (filter.isPossible(set)) filter.add(set)
        return filter.apply(grid)
    }
}

/** Finds which sets of digits fit into cells without repeats, and what they leave possible in the cells. */
internal class SetFilter(private val cells: IntArray) {
    private val masks = IntArray(cells.size)
    private var placed = 0
    private var union = 0
    private var inSome = 0
    private var inAll = 0

    fun start(grid: SolverGrid) {
        placed = 0
        union = 0
        inSome = 0
        inAll = -1
        for (i in cells.indices) {
            val mask = grid.cells[cells[i]]
            masks[i] = mask
            union = union or mask
            if (isSingle(mask)) placed = placed or mask
        }
    }

    fun isPossible(set: Int): Boolean {
        if (placed and set.inv() != 0 || set and union.inv() != 0) return false
        for (mask in masks) if (mask and set == 0) return false
        return true
    }

    fun add(set: Int) {
        inSome = inSome or set
        inAll = inAll and set
    }

    fun apply(grid: SolverGrid): Boolean {
        if (inSome == 0) return cells.isEmpty()
        var once = 0
        var more = 0
        for (mask in masks) {
            more = more or (once and mask)
            once = once or mask
        }
        val onlyPlace = inAll and once and more.inv()
        for (i in cells.indices) {
            val forced = masks[i] and onlyPlace
            if (!isSingle(forced) || !grid.keep(cells[i], if (forced != 0) forced else inSome)) return false
        }
        return true
    }
}

/** The cells contain [digits], as many times as they are listed. */
internal class Contains(cells: IntArray, digits: List<Int>) : Propagator(cells) {
    private val wanted = digits.distinct().toIntArray()
    private val counts = IntArray(wanted.size) { i -> digits.count { it == wanted[i] } }

    override fun propagate(grid: SolverGrid): Boolean {
        var open = cells.count { !isSingle(grid.cells[it]) }
        var missing = 0
        var missingDigits = 0
        for (i in wanted.indices) {
            val bit = 1 shl wanted[i]
            var left = counts[i]
            var possible = 0
            for (cell in cells) {
                val mask = grid.cells[cell]
                if (mask == bit) left-- else if (mask and bit != 0) possible++
            }
            if (left <= 0) continue
            if (possible < left) return false
            missing += left
            missingDigits = missingDigits or bit
            if (possible == left) {
                for (cell in cells) if (grid.cells[cell] and bit != 0 && !grid.keep(cell, bit)) return false
                missing -= left
                missingDigits = missingDigits and bit.inv()
                open -= left
            }
        }
        if (missing > open) return false
        if (missing == open && missing > 0) {
            for (cell in cells) if (!isSingle(grid.cells[cell]) && !grid.keep(cell, missingDigits)) return false
        }
        return true
    }
}

/** The digits of [inner] lie between those of the two ends, whichever of them is greater. */
internal class Between(private val end1: Int, private val end2: Int, private val inner: IntArray) : Propagator(intArrayOf(end1, end2) + inner) {
    private var ends1 = 0
    private var ends2 = 0
    private var middle = 0

    override fun propagate(grid: SolverGrid): Boolean {
        ends1 = 0
        ends2 = 0
        middle = 0
        var lowestNeeded = 0
        var highestNeeded = 31
        for (cell in inner) {
            val mask = grid.cells[cell]
            highestNeeded = minOf(highestNeeded, highestBit(mask))
            lowestNeeded = maxOf(lowestNeeded, mask.countTrailingZeroBits())
        }
        val mask1 = grid.cells[end1]
        val mask2 = grid.cells[end2]
        val below = (1 shl highestNeeded) - 1
        val above = -1 shl (lowestNeeded + 1)
        if (addCase(grid, mask1 and below, mask2 and above)) {
            ends1 = ends1 or (mask1 and below)
            ends2 = ends2 or (mask2 and above)
        }
        if (addCase(grid, mask2 and below, mask1 and above)) {
            ends1 = ends1 or (mask1 and above)
            ends2 = ends2 or (mask2 and below)
        }
        return grid.keep(end1, ends1) && grid.keep(end2, ends2) && inner.all { grid.keep(it, middle) }
    }

    private fun addCase(grid: SolverGrid, lower: Int, upper: Int): Boolean {
        if (lower == 0 || upper == 0) return false
        val between = ((1 shl highestBit(upper)) - 1) and (-1 shl (lower.countTrailingZeroBits() + 1))
        for (cell in inner) if (grid.cells[cell] and between == 0) return false
        middle = middle or between
        return true
    }

    private fun highestBit(mask: Int) = 31 - mask.countLeadingZeroBits()
}

/** [cells] seen in this order contain [count] digits that are greater than all before them. */
internal class Skyscraper(cells: IntArray, private val count: Int, private val digitCount: Int) : Propagator(cells) {
    /** For every position and greatest digit so far: the possible numbers of visible cells, as bits. */
    private val before = Array(cells.size + 1) { IntArray(digitCount + 1) }
    private val after = Array(cells.size + 1) { IntArray(digitCount + 1) }
    override val isSlow get() = true

    override fun propagate(grid: SolverGrid): Boolean {
        if (count !in 1..cells.size) return false
        before[0][0] = 1
        for (i in cells.indices) {
            val mask = grid.cells[cells[i]]
            val from = before[i]
            val to = before[i + 1]
            to.fill(0)
            var lower = 0
            for (digit in 1..digitCount) {
                lower = lower or from[digit - 1]
                // Hidden behind this height, or the new greatest digit. The digits differ, so the greatest grows with the position.
                if (mask and ((1 shl (digit - 1)) - 1) != 0) to[digit] = from[digit]
                if (mask ushr (digit - 1) and 1 != 0) to[digit] = to[digit] or (lower shl 1)
                if (digit <= i) to[digit] = 0
            }
        }
        // after[i][h] holds the numbers of cells seen among the first i, with which the rest can still fulfil the rule.
        after[cells.size].fill(1 shl count)
        for (i in cells.indices.reversed()) {
            val mask = grid.cells[cells[i]]
            var allowed = 0
            val next = after[i + 1]
            val here = after[i]
            here.fill(0)
            for (height in 0..digitCount) {
                val reachable = before[i][height]
                if (reachable == 0) continue
                val hidden = mask and ((1 shl maxOf(height - 1, 0)) - 1)
                if (hidden != 0) {
                    here[height] = next[height]
                    if (reachable and next[height] != 0) allowed = allowed or hidden
                }
                for (digit in height + 1..digitCount) {
                    if (mask ushr (digit - 1) and 1 == 0) continue
                    val seen = next[digit] ushr 1
                    here[height] = here[height] or seen
                    if (reachable and seen != 0) allowed = allowed or (1 shl (digit - 1))
                }
            }
            if (!grid.keep(cells[i], allowed)) return false
        }
        return true
    }
}

/** The digit in [cell] tells which of [targets] holds the digit [position] (a bit). */
internal class Indexer(private val cell: Int, private val targets: IntArray, private val position: Int) :
    Propagator((targets + cell).distinct().toIntArray()) {
    override fun propagate(grid: SolverGrid): Boolean {
        var allowed = 0
        for (i in targets.indices) if (grid.cells[targets[i]] and position != 0) allowed = allowed or (1 shl i)
        if (!grid.keep(cell, allowed)) return false
        val mask = grid.cells[cell]
        return !isSingle(mask) || grid.keep(targets[mask.countTrailingZeroBits()], position)
    }
}
