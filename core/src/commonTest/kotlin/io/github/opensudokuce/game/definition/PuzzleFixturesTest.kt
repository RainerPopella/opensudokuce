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

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.test.Test

/** Checks that the fixtures are real puzzles: their solutions fit the givens, the board and the rules. */
class PuzzleFixturesTest {
    @Test
    fun `there is a fixture for every rule`() {
        val types = (PuzzleFixtures.singleRules + PuzzleFixtures.gridRules).flatMap { it.definition.rules }.map {
            when (it) {
                is FlagRule -> it.type
                is NegativeRule -> RuleType.NEGATIVE
                is CellsRule -> it.type
                is CloneRule -> RuleType.CLONE
                is QuadrupleRule -> RuleType.QUADRUPLE
                is LinesRule -> it.type
                is OutsideRule -> it.type
                is UnknownRule, is NewerRule -> null
            }
        }
        types.toSet() shouldBe RuleType.entries.toSet()
    }

    @Test
    fun `solutions follow the givens the board and the rules`() {
        for (fixture in PuzzleFixtures.all) withClue(fixture.name) {
            val solution = fixture.solution ?: continue
            val definition = fixture.definition
            val board = definition.board
            definition.givens.indices.all { definition.givens[it] == 0 || definition.givens[it] == solution[it] } shouldBe true
            definition.givenMarks.indices.all { definition.givenMarks[it] ushr (solution[it] - 1) and 1 == 1 } shouldBe true
            val houses = solution.indices.groupBy { it / board.width }.values +
                solution.indices.groupBy { it % board.width }.values +
                solution.indices.filter { board.regions[it] >= 0 }.groupBy { board.regions[it] }.values
            houses.all { isWithoutRepeats(it, solution) } shouldBe true
            for (rule in definition.rules) withClue(rule) { isFulfilled(rule, board, solution) shouldBe true }
        }
    }

    private fun isWithoutRepeats(cells: List<Int>, solution: List<Int>): Boolean = cells.map { solution[it] }.toSet().size == cells.size

    private fun isFulfilled(rule: PuzzleRule, board: PuzzleBoard, solution: List<Int>): Boolean = when (rule) {
        is FlagRule -> when (rule.type) {
            RuleType.POSITIVE_DIAGONAL -> isWithoutRepeats(solution.indices.filter { it / board.width + it % board.width == board.width - 1 }, solution)
            RuleType.NEGATIVE_DIAGONAL -> isWithoutRepeats(solution.indices.filter { it / board.width == it % board.width }, solution)
            else -> error("No check for ${rule.type}")
        }
        is CellsRule -> isFulfilled(rule, rule.cells.map { solution[it] }, solution)
        is CloneRule -> rule.cells.map { solution[it] } == rule.cloneCells.map { solution[it] }
        is QuadrupleRule -> rule.cells.map { solution[it] }.containsAll(rule.digits)
        is LinesRule -> rule.lines.all { line -> isLineFulfilled(rule, line, solution) }
        is OutsideRule -> isFulfilled(rule, solution)
        else -> error("No check for $rule")
    }

    private fun isFulfilled(rule: CellsRule, values: List<Int>, solution: List<Int>): Boolean = when (rule.type) {
        RuleType.ODD -> values.all { it % 2 == 1 }
        RuleType.EVEN -> values.all { it % 2 == 0 }
        RuleType.MINIMUM -> rule.cells.all { cell -> neighbours(cell).all { solution[it] > solution[cell] } }
        RuleType.MAXIMUM -> rule.cells.all { cell -> neighbours(cell).all { solution[it] < solution[cell] } }
        RuleType.EXTRA_REGION -> values.toSet() == (1..9).toSet()
        RuleType.DIFFERENCE -> abs(values[0] - values[1]) == rule.value?.toInt()
        RuleType.RATIO -> values.max() == values.min() * (rule.value?.toInt() ?: 0)
        RuleType.XV -> values.sum() == (if (rule.value == "X") 10 else 5)
        RuleType.GREATER_THAN -> values[0] > values[1]
        RuleType.KILLER_CAGE -> values.sum() == rule.value?.toInt() && values.toSet().size == values.size
        RuleType.ROW_INDEXER -> rule.cells.all { solution[(solution[it] - 1) * 9 + it % 9] == it / 9 + 1 }
        RuleType.COLUMN_INDEXER -> rule.cells.all { solution[it / 9 * 9 + solution[it] - 1] == it % 9 + 1 }
        RuleType.BOX_INDEXER -> rule.cells.all { cell ->
            val box = (0..<81).filter { it / 27 == cell / 27 && it % 9 / 3 == cell % 9 / 3 }
            solution[box[solution[cell] - 1]] == box.indexOf(cell) + 1
        }
        else -> error("No check for ${rule.type}")
    }

    private fun isLineFulfilled(rule: LinesRule, line: List<Int>, solution: List<Int>): Boolean {
        val values = line.map { solution[it] }
        val steps = values.zipWithNext()
        val isConnected = line.zipWithNext().all { (a, b) -> a != b && abs(a / 9 - b / 9) <= 1 && abs(a % 9 - b % 9) <= 1 }
        return isConnected && when (rule.type) {
            RuleType.THERMOMETER -> steps.all { it.first < it.second }
            RuleType.SLOW_THERMOMETER -> steps.all { it.first <= it.second }
            RuleType.ARROW -> line.first() in rule.bulb && values.drop(1).sum() == rule.bulb.fold(0) { sum, cell -> sum * 10 + solution[cell] }
            RuleType.PALINDROME -> values == values.reversed()
            RuleType.RENBAN -> values.toSet().size == values.size && values.max() - values.min() == values.size - 1
            RuleType.WHISPERS -> steps.all { abs(it.first - it.second) >= (rule.value?.toInt() ?: 5) }
            RuleType.REGION_SUM_LINE -> line.groupBy { PuzzleBoard.CLASSIC.regions[it] }.values
                .map { part -> part.sumOf { solution[it] } }.let { sums -> sums.size > 1 && sums.toSet().size == 1 }
            RuleType.BETWEEN_LINE -> values.drop(1).dropLast(1).all { it > minOf(values.first(), values.last()) && it < maxOf(values.first(), values.last()) }
            RuleType.ENTROPIC_LINE -> values.windowed(3).all { part -> part.map { (it - 1) / 3 }.toSet().size == 3 }
            RuleType.MODULAR_LINE -> values.windowed(3).all { part -> part.map { it % 3 }.toSet().size == 3 }
            RuleType.ZIPPER_LINE -> (0..<values.size / 2).all { values[it] + values[values.size - 1 - it] == values[values.size / 2] }
            RuleType.DOUBLE_ARROW -> values.drop(1).dropLast(1).sum() == values.first() + values.last()
            RuleType.NABNER -> values.indices.all { a -> (0..<a).all { b -> abs(values[a] - values[b]) > 1 } }
            else -> error("No check for ${rule.type}")
        }
    }

    /** Clues of this kind in the fixtures stand left of a row or in the top left corner. */
    private fun isFulfilled(rule: OutsideRule, solution: List<Int>): Boolean {
        val row = if (rule.row >= 0) solution.subList(rule.row * 9, rule.row * 9 + 9) else emptyList()
        val result = when (rule.type) {
            RuleType.LITTLE_KILLER_SUM -> (0..<9).sumOf { solution[it * 10] }
            RuleType.SANDWICH_SUM -> {
                val ends = listOf(row.indexOf(1), row.indexOf(9)).sorted()
                row.subList(ends[0] + 1, ends[1]).sum()
            }
            RuleType.X_SUM -> row.take(row.first()).sum()
            RuleType.SKYSCRAPER -> row.indices.count { i -> row.take(i).all { it < row[i] } }
            else -> error("No check for ${rule.type}")
        }
        return result == rule.value.toInt()
    }

    private fun neighbours(cell: Int): List<Int> = listOfNotNull(
        (cell - 9).takeIf { it >= 0 }, (cell + 9).takeIf { it < 81 },
        (cell - 1).takeIf { cell % 9 > 0 }, (cell + 1).takeIf { cell % 9 < 8 }
    )
}
