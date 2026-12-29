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

package io.github.opensudokuce.ui.puzzle

import io.github.opensudokuce.game.SudokuGame

/**
 * All rows of a list, of which only some pages are loaded: the other rows are null. Every page but the last has [pageSize] rows.
 * An instance never changes. It equals only itself, because comparing the rows of a large folder one by one would take too long.
 */
internal class PagedPuzzles(
    override val size: Int,
    private val pageSize: Int,
    private val pages: Map<Int, List<SudokuGame?>>
) : AbstractList<SudokuGame?>() {
    val loadedPages: Set<Int> get() = pages.keys

    override fun get(index: Int): SudokuGame? {
        if (index !in 0..<size) throw IndexOutOfBoundsException("Row $index of $size")
        return pages[index / pageSize]?.getOrNull(index % pageSize)
    }

    /** The pages that hold [rows], as far as the list has them. */
    fun pagesOf(rows: IntRange): IntRange =
        if (size == 0) IntRange.EMPTY else rows.first.coerceIn(0, size - 1) / pageSize..rows.last.coerceIn(0, size - 1) / pageSize

    /**
     * Adds a page and drops those more than [keptDistance] pages away from it. When the puzzles have changed since another page was read,
     * a puzzle can be in both; it stays only in the new one, because the list must not show it twice.
     */
    fun withPage(page: Int, rows: List<SudokuGame>, keptDistance: Int): PagedPuzzles {
        val ids = rows.mapTo(HashSet()) { it.id }
        val kept = pages.filterKeys { it != page && it in page - keptDistance..page + keptDistance }
            .mapValues { (_, old) -> if (old.any { it != null && it.id in ids }) old.map { game -> game?.takeIf { it.id !in ids } } else old }
        return PagedPuzzles(size, pageSize, kept + (page to rows))
    }

    override fun equals(other: Any?): Boolean = this === other

    override fun hashCode(): Int = 31 * size + pages.keys.hashCode()
}
