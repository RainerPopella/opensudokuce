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

/** What data a rule carries; decides which [PuzzleRule] class holds it. */
enum class RuleShape { FLAG, NEGATIVE, CELLS, CLONE, QUADRUPLE, LINES, OUTSIDE }

/**
 * Known rules of Sudoku variants.
 *
 * @property id stored in the database and in backups: never change or reuse an ID
 * @property jsonName name in shared JSON, the same as in f-puzzles where it has the rule
 * @property isOrdered whether the order of the cells matters
 */
enum class RuleType(val id: Int, val jsonName: String, val shape: RuleShape, val isOrdered: Boolean = false) {
    POSITIVE_DIAGONAL(1, "diagonal+", RuleShape.FLAG),
    NEGATIVE_DIAGONAL(2, "diagonal-", RuleShape.FLAG),
    ANTI_KNIGHT(3, "antiknight", RuleShape.FLAG),
    ANTI_KING(4, "antiking", RuleShape.FLAG),
    DISJOINT_GROUPS(5, "disjointgroups", RuleShape.FLAG),
    NON_CONSECUTIVE(6, "nonconsecutive", RuleShape.FLAG),
    /** All pairs that fulfil the listed rules are marked, so an unmarked pair does not. */
    NEGATIVE(7, "negative", RuleShape.NEGATIVE),

    ODD(10, "odd", RuleShape.CELLS),
    EVEN(11, "even", RuleShape.CELLS),
    MINIMUM(12, "minimum", RuleShape.CELLS),
    MAXIMUM(13, "maximum", RuleShape.CELLS),
    EXTRA_REGION(14, "extraregion", RuleShape.CELLS),
    CLONE(15, "clone", RuleShape.CLONE, isOrdered = true),
    QUADRUPLE(16, "quadruple", RuleShape.QUADRUPLE),

    DIFFERENCE(20, "difference", RuleShape.CELLS),
    RATIO(21, "ratio", RuleShape.CELLS),
    XV(22, "xv", RuleShape.CELLS),
    /** The first cell is greater than the second. */
    GREATER_THAN(23, "greaterthan", RuleShape.CELLS, isOrdered = true),

    THERMOMETER(30, "thermometer", RuleShape.LINES, isOrdered = true),
    SLOW_THERMOMETER(31, "slowthermometer", RuleShape.LINES, isOrdered = true),
    ARROW(32, "arrow", RuleShape.LINES, isOrdered = true),
    PALINDROME(33, "palindrome", RuleShape.LINES, isOrdered = true),
    RENBAN(34, "renban", RuleShape.LINES, isOrdered = true),
    WHISPERS(35, "whispers", RuleShape.LINES, isOrdered = true),
    REGION_SUM_LINE(36, "regionsumline", RuleShape.LINES, isOrdered = true),
    BETWEEN_LINE(37, "betweenline", RuleShape.LINES, isOrdered = true),
    ENTROPIC_LINE(38, "entropicline", RuleShape.LINES, isOrdered = true),
    MODULAR_LINE(39, "modularline", RuleShape.LINES, isOrdered = true),
    ZIPPER_LINE(40, "zipperline", RuleShape.LINES, isOrdered = true),
    DOUBLE_ARROW(41, "doublearrow", RuleShape.LINES, isOrdered = true),
    NABNER(42, "nabner", RuleShape.LINES, isOrdered = true),

    KILLER_CAGE(50, "killercage", RuleShape.CELLS),

    LITTLE_KILLER_SUM(60, "littlekillersum", RuleShape.OUTSIDE),
    SANDWICH_SUM(61, "sandwichsum", RuleShape.OUTSIDE),
    X_SUM(62, "xsum", RuleShape.OUTSIDE),
    SKYSCRAPER(63, "skyscraper", RuleShape.OUTSIDE),

    ROW_INDEXER(70, "rowindexer", RuleShape.CELLS),
    COLUMN_INDEXER(71, "columnindexer", RuleShape.CELLS),
    BOX_INDEXER(72, "boxindexer", RuleShape.CELLS);

    companion object {
        private val byId = entries.associateBy { it.id }
        private val byJsonName = entries.associateBy { it.jsonName }

        fun fromId(id: Int): RuleType? = byId[id]
        fun fromJsonName(name: String): RuleType? = byJsonName[name]
    }
}
