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

import io.github.opensudokuce.game.io.cbor.CborMap
import io.github.opensudokuce.game.io.cbor.CborValue

/**
 * Everything about a puzzle that playing it never changes. The puzzle's name is stored separately.
 *
 * @property givens value of every cell in row order, 0 for an empty cell
 * @property givenMarks pencil marks that belong to the puzzle, one bit per digit (bit 0 = the first) for every cell; empty if there are none
 */
data class PuzzleDefinition(
    val board: PuzzleBoard,
    val givens: List<Int>,
    val givenMarks: List<Int> = emptyList(),
    val rules: List<PuzzleRule> = emptyList(),
    val cosmetics: List<Cosmetic> = emptyList(),
    val metadata: PuzzleMetadata = PuzzleMetadata()
) {
    init {
        require(givens.size == board.cellCount) { "Givens must cover all cells" }
        require(givens.all { it in 0..board.digits.length }) { "A given is not one of the digits" }
        require(givenMarks.isEmpty() || givenMarks.size == board.cellCount) { "Given pencil marks must cover all cells" }
        require(givenMarks.all { it >= 0 && it ushr board.digits.length == 0 }) { "A given pencil mark is not one of the digits" }
        rules.forEach(::requireInsideBoard)
    }

    /** True for a 9×9 puzzle without additional rules, the only kind that can be played. */
    val hasClassicRules: Boolean
        get() = board == PuzzleBoard.CLASSIC && rules.isEmpty() && givenMarks.all { it == 0 }

    /** True if the givens alone describe the puzzle, so no definition has to be stored. */
    val isPlainClassic: Boolean
        get() = hasClassicRules && cosmetics.isEmpty() && metadata == PuzzleMetadata()

    /** The givens as text, one character per cell, which is stored with every puzzle. An empty cell is `0`, or `.` if 0 is a digit. */
    val givensText: String
        get() {
            val empty = if ('0' in board.digits) '.' else '0'
            return givens.joinToString("") { (if (it == 0) empty else board.digits[it - 1]).toString() }
        }

    private fun requireInsideBoard(rule: PuzzleRule) {
        val cells = when (rule) {
            is CellsRule -> rule.cells
            is CloneRule -> rule.cells + rule.cloneCells
            is QuadrupleRule -> {
                require(rule.digits.all { it in 1..board.digits.length }) { "Wrong digit in a quadruple" }
                rule.cells
            }
            is LinesRule -> rule.lines.flatten() + rule.bulb
            is OutsideRule -> {
                require(rule.row in -1..board.height && rule.column in -1..board.width) { "Outside clue too far away" }
                require(rule.row !in 0..<board.height || rule.column !in 0..<board.width) { "Outside clue inside the grid" }
                return
            }
            is FlagRule, is NegativeRule, is UnknownRule, is NewerRule -> return
        }
        require(cells.isNotEmpty() && cells.all { it in 0..<board.cellCount }) { "A rule's cells are not in the grid" }
    }
}

enum class CosmeticType(val id: Int, val jsonName: String) {
    LINE(1, "line"),
    CIRCLE(2, "circle"),
    RECTANGLE(3, "rectangle"),
    TEXT(4, "text"),
    CAGE(5, "cage")
}

/** A shape that is only drawn. [content] holds its JSON properties (cells, colors, size) as they were. */
data class Cosmetic(val type: CosmeticType, val content: CborMap)

data class PuzzleAuthor(val name: String, val urls: List<String> = emptyList())

/** Where a puzzle comes from: [type] is "website", "book" or "newspaper". */
data class PuzzleSource(val type: String, val title: String? = null, val url: String? = null, val date: String? = null)

/** A difficulty as rated by [system], e.g. "Sudoku Explainer" and "7.2". */
data class PuzzleRatingInfo(val system: String, val value: String)

/** @property extras other properties of an imported puzzle, kept as they were */
data class PuzzleMetadata(
    val authors: List<PuzzleAuthor> = emptyList(),
    val source: PuzzleSource? = null,
    val license: String? = null,
    val rulesText: String? = null,
    val ratings: List<PuzzleRatingInfo> = emptyList(),
    val extras: Map<String, CborValue> = emptyMap()
)
