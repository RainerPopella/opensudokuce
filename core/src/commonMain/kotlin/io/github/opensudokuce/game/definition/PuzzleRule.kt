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

import io.github.opensudokuce.game.io.cbor.CborArray
import io.github.opensudokuce.game.io.cbor.CborValue

/** One rule of a variant puzzle, on top of "every digit once per row, column and region". Cells are `row * width + column`. */
sealed interface PuzzleRule

/** A rule for the whole grid. */
data class FlagRule(val type: RuleType) : PuzzleRule {
    init {
        requireShape(type, RuleShape.FLAG)
    }
}

/** Every pair that fulfils one of [types] is marked in the grid. */
data class NegativeRule(val types: List<RuleType>) : PuzzleRule

/** A rule for a group of cells, with an optional [value] such as a cage's sum, a dot's difference or "X". */
data class CellsRule(val type: RuleType, val cells: List<Int>, val value: String? = null) : PuzzleRule {
    init {
        requireShape(type, RuleShape.CELLS)
    }
}

/** Each cell holds the same digit as the cell at the same place in [cloneCells]. */
data class CloneRule(val cells: List<Int>, val cloneCells: List<Int>) : PuzzleRule {
    init {
        require(cells.size == cloneCells.size) { "Clones must have the same size" }
    }
}

/** The four cells contain all [digits], which may repeat. */
data class QuadrupleRule(val cells: List<Int>, val digits: List<Int>) : PuzzleRule

/**
 * A rule for one or more lines of cells. The order matters: a thermometer starts at its bulb.
 *
 * @property bulb cells of the sum circle or pill of an arrow, empty for other rules
 * @property value optional parameter, e.g. the smallest difference on a whispers line
 */
data class LinesRule(
    val type: RuleType,
    val lines: List<List<Int>>,
    val bulb: List<Int> = emptyList(),
    val value: String? = null
) : PuzzleRule {
    init {
        requireShape(type, RuleShape.LINES)
        require(bulb.isEmpty() || type == RuleType.ARROW) { "Only arrows have a bulb" }
    }
}

enum class DiagonalDirection(val id: Int, val jsonName: String) {
    DOWN_RIGHT(0, "DR"),
    DOWN_LEFT(1, "DL"),
    UP_RIGHT(2, "UR"),
    UP_LEFT(3, "UL")
}

/**
 * A clue written next to the grid. [row] and [column] are 0-based; -1 and the board's height or width lie just outside it.
 *
 * @property direction where a little killer clue points; null for the other rules, which look straight into the grid
 */
data class OutsideRule(
    val type: RuleType,
    val row: Int,
    val column: Int,
    val value: String,
    val direction: DiagonalDirection? = null
) : PuzzleRule {
    init {
        requireShape(type, RuleShape.OUTSIDE)
        require((direction != null) == (type == RuleType.LITTLE_KILLER_SUM)) { "Only little killer clues have a direction" }
    }
}

/** A rule from another app that this app does not know; [content] is kept so that it can be shared again unchanged. */
data class UnknownRule(val jsonName: String, val content: CborValue) : PuzzleRule

/** A stored rule of a type added by a newer version of this app, kept as it is. */
data class NewerRule(val record: CborArray) : PuzzleRule

private fun requireShape(type: RuleType, shape: RuleShape) {
    require(type.shape == shape) { "Wrong data for the rule ${type.jsonName}" }
}
