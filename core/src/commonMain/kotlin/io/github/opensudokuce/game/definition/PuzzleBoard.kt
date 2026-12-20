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

package io.github.opensudokuce.game.definition

/**
 * Shape of a puzzle's grid.
 *
 * @property digits symbols used in the puzzle, e.g. "123456789"; values are numbers from 1 (the first symbol), 0 is an empty cell
 * @property regions region number of every cell in row order, numbered by first appearance; [NO_REGION] for cells outside any region
 */
@ConsistentCopyVisibility
data class PuzzleBoard private constructor(val width: Int, val height: Int, val digits: String, val regions: List<Int>) {
    val cellCount: Int get() = width * height

    /** True if the regions are the usual boxes of this size, or if there are none on a size without usual boxes. */
    val hasStandardRegions: Boolean get() = regions == standardRegions(width, height)

    companion object {
        const val MAX_SIZE = 16
        const val MAX_DIGITS = 16
        const val NO_REGION = -1

        /** Region numbers are stored in one byte, together with [NO_REGION]. */
        private const val MAX_REGIONS = 255

        private const val SYMBOLS = "123456789ABCDEFG"

        /** The usual 9×9 board. */
        val CLASSIC = create(9, 9)

        /**
         * @param digits null for 1, 2, 3… up to the longer side (letters after 9)
         * @param regions null for the usual boxes; any numbers may name the regions, negative ones mean no region
         */
        fun create(width: Int, height: Int, digits: String? = null, regions: List<Int>? = null): PuzzleBoard {
            require(width in 1..MAX_SIZE && height in 1..MAX_SIZE) { "Unsupported board size $width×$height" }
            val symbols = digits ?: SYMBOLS.take(maxOf(width, height))
            require(symbols.length in 1..MAX_DIGITS && symbols.toSet().size == symbols.length && symbols.none { it.isWhitespace() }) {
                "Wrong digits \"$symbols\""
            }
            require(regions == null || regions.size == width * height) { "Regions must cover all cells" }
            return PuzzleBoard(width, height, symbols, regions?.let(::renumber) ?: standardRegions(width, height))
        }

        private fun renumber(regions: List<Int>): List<Int> {
            val numbers = HashMap<Int, Int>()
            return regions.map { if (it < 0) NO_REGION else numbers.getOrPut(it) { numbers.size } }
                .also { require(numbers.size <= MAX_REGIONS) { "Too many regions" } }
        }

        /** Boxes as close to a square as possible and never higher than wide, e.g. 3 wide and 2 high on 6×6. */
        private fun standardRegions(width: Int, height: Int): List<Int> {
            val boxHeight = (1..width).last { it * it <= width && width % it == 0 }
            if (width != height || boxHeight == 1) return List(width * height) { NO_REGION }
            val boxWidth = width / boxHeight
            return List(width * height) { cell ->
                val row = cell / width
                val column = cell % width
                row / boxHeight * boxHeight + column / boxWidth
            }
        }
    }
}
