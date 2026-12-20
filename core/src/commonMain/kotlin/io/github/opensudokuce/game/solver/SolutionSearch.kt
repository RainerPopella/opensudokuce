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
 * Possible digits of every cell, one bit per digit, and the rules waiting to be applied because one of their cells changed.
 */
internal class SolverGrid(start: IntArray, private val propagators: List<Propagator>) {
    val cells: IntArray = start.copyOf()

    /** Number of times a rule was applied. */
    var steps = 0L
        private set

    /** The rule that found the last contradiction. */
    var failed: Propagator? = null
        private set

    private val propagatorsOfCell: Array<IntArray> = Array(start.size) { cell ->
        propagators.indices.filter { cell in propagators[it].cells }.toIntArray()
    }
    private val isWaiting = BooleanArray(propagators.size)
    private val fastQueue = Queue(propagators.size)
    private val slowQueue = Queue(propagators.size)

    /** Leaves only the digits of [mask] in [cell]. Returns false if none is left. */
    fun keep(cell: Int, mask: Int): Boolean {
        val old = cells[cell]
        val new = old and mask
        if (new != old) {
            cells[cell] = new
            if (new == 0) return false
            for (index in propagatorsOfCell[cell]) wake(index)
        }
        return true
    }

    fun wakeAll() {
        for (index in propagators.indices) wake(index)
    }

    private fun wake(index: Int) {
        if (isWaiting[index]) return
        isWaiting[index] = true
        (if (propagators[index].isSlow) slowQueue else fastQueue).add(index)
    }

    /** Applies the waiting rules until nothing changes. Returns false on a contradiction, or when [maxSteps] is reached. */
    fun propagate(maxSteps: Long): Boolean {
        while (true) {
            val queue = if (!fastQueue.isEmpty) fastQueue else slowQueue
            if (queue.isEmpty) return true
            val index = queue.remove()
            isWaiting[index] = false
            if (++steps > maxSteps) return false
            if (!propagators[index].propagate(this)) {
                failed = propagators[index]
                clearQueues()
                return false
            }
        }
    }

    private fun clearQueues() {
        while (!fastQueue.isEmpty) isWaiting[fastQueue.remove()] = false
        while (!slowQueue.isEmpty) isWaiting[slowQueue.remove()] = false
    }

    /** First in, first out. Never holds more than [capacity] items. */
    private class Queue(private val capacity: Int) {
        private val items = IntArray(capacity)
        private var first = 0
        private var size = 0

        val isEmpty get() = size == 0

        fun add(item: Int) {
            items[(first + size++) % capacity] = item
        }

        fun remove(): Int {
            val item = items[first]
            first = (first + 1) % capacity
            size--
            return item
        }
    }
}

/** Looks for up to two solutions by trying out digits. */
internal class SolutionSearch(
    start: IntArray,
    propagators: List<Propagator>,
    private val maxSteps: Long,
    private val isCancelled: () -> Boolean
) {
    private val grid = SolverGrid(start, propagators)
    private val size = start.size

    /** States to return to, with the digit that was tried there. Every guess fills a cell, so there are never more than cells. */
    private val savedGrids = arrayOfNulls<IntArray>(size)
    private val guessedCells = IntArray(size)
    private val guessedDigits = IntArray(size)
    private var guesses = 0

    /** Cells of rules that failed often are tried first, because they decide the most. */
    private val conflicts = DoubleArray(size) { 1.0 }
    private var conflictWeight = 1.0

    fun run(): SolverResult {
        if (grid.cells.any { it == 0 }) return SolverResult.NoSolution
        var found: List<Int>? = null
        grid.wakeAll()
        var isConsistent = grid.propagate(maxSteps)
        while (true) {
            if (grid.steps > maxSteps || isCancelled()) return SolverResult.Interrupted(found)
            if (isConsistent) {
                val cell = chooseCell()
                if (cell >= 0) {
                    isConsistent = guess(cell)
                    continue
                }
                val solution = grid.cells.map { it.countTrailingZeroBits() + 1 }
                if (found != null) return SolverResult.Multiple(found, solution)
                found = solution
            } else {
                rememberConflict()
            }
            if (guesses == 0) return found?.let { SolverResult.Unique(it) } ?: SolverResult.NoSolution
            isConsistent = takeBack()
        }
    }

    /** An open cell with few digits and many conflicts, -1 if all are filled. */
    private fun chooseCell(): Int {
        var best = -1
        var bestScore = 0.0
        for (cell in 0..<size) {
            val count = grid.cells[cell].countOneBits()
            if (count == 1) continue
            val score = conflicts[cell] / count
            if (score > bestScore) {
                best = cell
                bestScore = score
            }
        }
        return best
    }

    private fun guess(cell: Int): Boolean {
        val digit = grid.cells[cell].takeLowestOneBit()
        val saved = savedGrids[guesses] ?: IntArray(size).also { savedGrids[guesses] = it }
        grid.cells.copyInto(saved)
        guessedCells[guesses] = cell
        guessedDigits[guesses] = digit
        guesses++
        return grid.keep(cell, digit) && grid.propagate(maxSteps)
    }

    /** Returns to the state before the last guess and rules the guessed digit out. */
    private fun takeBack(): Boolean {
        guesses--
        savedGrids[guesses]!!.copyInto(grid.cells)
        return grid.keep(guessedCells[guesses], guessedDigits[guesses].inv()) && grid.propagate(maxSteps)
    }

    /** Newer conflicts count more. */
    private fun rememberConflict() {
        for (cell in grid.failed?.cells ?: return) conflicts[cell] += conflictWeight
        conflictWeight *= 1.02
        if (conflictWeight > 1e100) {
            for (cell in 0..<size) conflicts[cell] = conflicts[cell] / 1e100 + 1e-100
            conflictWeight /= 1e100
        }
    }
}
