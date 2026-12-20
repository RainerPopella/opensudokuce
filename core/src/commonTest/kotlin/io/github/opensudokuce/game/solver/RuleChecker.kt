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

import io.github.opensudokuce.game.definition.CellsRule
import io.github.opensudokuce.game.definition.CloneRule
import io.github.opensudokuce.game.definition.DiagonalDirection
import io.github.opensudokuce.game.definition.FlagRule
import io.github.opensudokuce.game.definition.LinesRule
import io.github.opensudokuce.game.definition.NegativeRule
import io.github.opensudokuce.game.definition.OutsideRule
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleType
import kotlin.math.abs

/** Checks a filled grid against a puzzle directly from the wording of the rules, sharing no code with the solver. */
class RuleChecker(private val definition: PuzzleDefinition, private val solution: List<Int>) {
    private val board = definition.board
    private val width = board.width
    private val height = board.height
    private val count = board.digits.length

    /** Numbers shown in the cells. */
    private val numbers = solution.map { if (board.digits[0] == '0') it - 1 else it }
    private val cells = solution.indices

    fun isSolved(): Boolean = fitsStart() && fitsBoard() && definition.rules.all(::isFulfilled)

    private fun fitsStart() = cells.all { cell ->
        val given = definition.givens[cell]
        val marks = definition.givenMarks.getOrElse(cell) { 0 }
        (given == 0 || given == solution[cell]) && (marks == 0 || marks shr (solution[cell] - 1) and 1 == 1)
    }

    private fun fitsBoard() = (cells.groupBy { it / width }.values + cells.groupBy { it % width }.values +
        cells.filter { board.regions[it] >= 0 }.groupBy { board.regions[it] }.values).all(::differ)

    private fun differ(group: List<Int>) = group.distinct().let { distinct -> distinct.map { solution[it] }.toSet().size == distinct.size }

    private fun areNeighbours(a: Int, b: Int) = abs(a / width - b / width) + abs(a % width - b % width) == 1
    private fun allPairs(): List<Pair<Int, Int>> = cells.flatMap { a -> (a + 1..<solution.size).map { a to it } }
    private fun marked(a: Int, b: Int, vararg types: RuleType) =
        definition.rules.any { it is CellsRule && it.type in types && a in it.cells && b in it.cells }

    private fun hasRatio(a: Int, b: Int, ratio: Int) = maxOf(numbers[a], numbers[b]) == ratio * minOf(numbers[a], numbers[b])
    private fun difference(a: Int, b: Int) = abs(numbers[a] - numbers[b])

    fun isFulfilled(rule: PuzzleRule): Boolean = when (rule) {
        is FlagRule -> when (rule.type) {
            RuleType.POSITIVE_DIAGONAL -> differ(cells.filter { it / width + it % width == width - 1 })
            RuleType.NEGATIVE_DIAGONAL -> differ(cells.filter { it / width == it % width })
            RuleType.ANTI_KNIGHT -> allPairs().all { (a, b) ->
                setOf(abs(a / width - b / width), abs(a % width - b % width)) != setOf(1, 2) || solution[a] != solution[b]
            }
            RuleType.ANTI_KING -> allPairs().all { (a, b) ->
                maxOf(abs(a / width - b / width), abs(a % width - b % width)) != 1 || solution[a] != solution[b]
            }
            RuleType.DISJOINT_GROUPS -> PuzzleBoard.create(width, height).regions.let { boxes ->
                boxes.all { it < 0 } || cells.groupBy { boxes[it] }.values.toList().let { all -> all[0].indices.all { i -> differ(all.map { it[i] }) } }
            }
            else -> allPairs().all { (a, b) ->
                !areNeighbours(a, b) || difference(a, b) != 1 || marked(a, b, RuleType.DIFFERENCE, RuleType.RATIO)
            }
        }
        is NegativeRule -> allPairs().filter { (a, b) -> areNeighbours(a, b) }.all { (a, b) ->
            rule.types.all { type ->
                val values = definition.rules.filterIsInstance<CellsRule>().filter { it.type == type }.map { it.value }
                when (type) {
                    RuleType.XV -> marked(a, b, type) || numbers[a] + numbers[b] !in listOf(5, 10)
                    RuleType.RATIO -> marked(a, b, type, RuleType.DIFFERENCE) ||
                        values.ifEmpty { listOf("2") }.none { hasRatio(a, b, (it ?: "2").toInt()) }
                    else -> marked(a, b, type, RuleType.RATIO) || values.ifEmpty { listOf("1") }.none { difference(a, b) == (it ?: "1").toInt() }
                }
            }
        }
        is CellsRule -> isFulfilled(rule)
        is CloneRule -> rule.cells.map { solution[it] } == rule.cloneCells.map { solution[it] }
        is QuadrupleRule -> rule.digits.all { digit -> rule.cells.count { solution[it] == digit } >= rule.digits.count { it == digit } }
        is LinesRule -> rule.lines.all { isLineFulfilled(rule, it) }
        is OutsideRule -> isFulfilled(rule)
        else -> error("No check for $rule")
    }

    private fun isFulfilled(rule: CellsRule): Boolean {
        val values = rule.cells.map { numbers[it] }
        val sameMarks = definition.rules.filter { it is CellsRule && it.type == rule.type }.flatMap { (it as CellsRule).cells }
        fun neighbours(cell: Int) = cells.filter { areNeighbours(it, cell) && it !in sameMarks }.map { numbers[it] }
        fun pointsAt(cell: Int, group: List<Int>) =
            group.getOrNull(solution[cell] - 1)?.let { solution[it] == group.indexOf(cell) + 1 } == true
        return when (rule.type) {
            RuleType.ODD -> values.all { it % 2 == 1 }
            RuleType.EVEN -> values.all { it % 2 == 0 }
            RuleType.MINIMUM -> rule.cells.all { cell -> neighbours(cell).all { it > numbers[cell] } }
            RuleType.MAXIMUM -> rule.cells.all { cell -> neighbours(cell).all { it < numbers[cell] } }
            RuleType.EXTRA_REGION -> differ(rule.cells)
            RuleType.DIFFERENCE -> difference(rule.cells[0], rule.cells[1]) == (rule.value ?: "1").toInt()
            RuleType.RATIO -> hasRatio(rule.cells[0], rule.cells[1], (rule.value ?: "2").toInt())
            RuleType.XV -> rule.value == null || values.sum() == (if (rule.value == "X") 10 else 5)
            RuleType.GREATER_THAN -> values[0] > values[1]
            RuleType.KILLER_CAGE -> differ(rule.cells) && (rule.value == null || values.sum() == rule.value.toInt())
            RuleType.ROW_INDEXER -> rule.cells.all { cell -> pointsAt(cell, cells.filter { it % width == cell % width }) }
            RuleType.COLUMN_INDEXER -> rule.cells.all { cell -> pointsAt(cell, cells.filter { it / width == cell / width }) }
            RuleType.BOX_INDEXER -> rule.cells.all { cell ->
                board.regions[cell] < 0 || pointsAt(cell, cells.filter { board.regions[it] == board.regions[cell] })
            }
            else -> error("No check for ${rule.type}")
        }
    }

    private fun isLineFulfilled(rule: LinesRule, line: List<Int>): Boolean {
        val values = line.map { numbers[it] }
        val steps = values.zipWithNext()
        return when (rule.type) {
            RuleType.THERMOMETER -> steps.all { it.first < it.second }
            RuleType.SLOW_THERMOMETER -> steps.all { it.first <= it.second }
            RuleType.ARROW -> rule.bulb.joinToString("") { numbers[it].toString() }.toInt() == values.drop(1).sum()
            RuleType.PALINDROME -> values == values.reversed()
            RuleType.RENBAN -> differ(line) && values.max() - values.min() == line.distinct().size - 1
            RuleType.WHISPERS -> steps.all { abs(it.first - it.second) >= (rule.value?.toInt() ?: ((count + 1) / 2)) }
            RuleType.REGION_SUM_LINE -> {
                val sums = mutableListOf<Int>()
                var last: Int? = null
                for (cell in line) {
                    val region = board.regions[cell]
                    if (region >= 0) if (region == last) sums[sums.size - 1] += numbers[cell] else sums += numbers[cell]
                    last = region
                }
                sums.distinct().size <= 1
            }
            RuleType.BETWEEN_LINE -> values.drop(1).dropLast(1).all {
                it > minOf(values.first(), values.last()) && it < maxOf(values.first(), values.last())
            }
            RuleType.ENTROPIC_LINE -> {
                val sizes = when (count % 3) {
                    0 -> listOf(count / 3, count / 3)
                    1 -> listOf(count / 3, count / 3 + 1)
                    else -> listOf(count / 3 + 1, count / 3)
                }
                haveThreeKinds(line.map { if (solution[it] <= sizes[0]) 0 else if (solution[it] <= sizes.sum()) 1 else 2 })
            }
            RuleType.MODULAR_LINE -> haveThreeKinds(values.map { it % 3 })
            RuleType.ZIPPER_LINE -> values.indices.map { if (it * 2 == values.size - 1) values[it] else values[it] + values[values.size - 1 - it] }
                .toSet().size == 1
            RuleType.DOUBLE_ARROW -> line.size < 3 || values.first() + values.last() == values.drop(1).dropLast(1).sum()
            RuleType.NABNER -> differ(line) && line.all { a -> line.all { a == it || difference(a, it) != 1 } }
            else -> error("No check for ${rule.type}")
        }
    }

    private fun haveThreeKinds(kinds: List<Int>) =
        kinds.windowed(3).all { it.toSet().size == 3 } && (kinds.size != 2 || kinds[0] != kinds[1])

    private fun isFulfilled(rule: OutsideRule): Boolean {
        val target = rule.value.toIntOrNull() ?: return true
        val line = when {
            rule.direction != null -> {
                val down = if (rule.direction == DiagonalDirection.DOWN_LEFT || rule.direction == DiagonalDirection.DOWN_RIGHT) 1 else -1
                val right = if (rule.direction == DiagonalDirection.UP_RIGHT || rule.direction == DiagonalDirection.DOWN_RIGHT) 1 else -1
                cells.filter { cell ->
                    val distance = (cell / width - rule.row) * down
                    distance > 0 && (cell % width - rule.column) * right == distance
                }
            }
            rule.row in 0..<height -> cells.filter { it / width == rule.row }.let { if (rule.column < 0) it else it.reversed() }
            else -> cells.filter { it % width == rule.column }.let { if (rule.row < 0) it else it.reversed() }
        }
        val values = line.map { numbers[it] }
        return target == when (rule.type) {
            RuleType.LITTLE_KILLER_SUM -> values.sum()
            RuleType.SANDWICH_SUM -> {
                val ends = line.indices.filter { solution[line[it]] == 1 || solution[line[it]] == count }
                if (ends.size == 2) values.subList(ends[0] + 1, ends[1]).sum() else -1
            }
            RuleType.X_SUM -> if (values[0] <= values.size) values.take(values[0]).sum() else -1
            else -> values.indices.count { i -> values.take(i).all { it < values[i] } }
        }
    }
}
