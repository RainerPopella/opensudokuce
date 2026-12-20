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
import io.github.opensudokuce.game.definition.NewerRule
import io.github.opensudokuce.game.definition.OutsideRule
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.UnknownRule
import kotlin.math.abs

/**
 * Turns a puzzle into conditions for the solver. This is where the exact meaning of every rule is decided; it follows f-puzzles and, for
 * rules that f-puzzles does not have, the "new constraints" user script that adds them there.
 *
 * Sums, differences, ratios and parity use the number a digit shows, so 0 counts as zero. A rule that needs a number but has none does not
 * demand anything, except that a difference is 1, a ratio is 2 and whispers differ by half the number of digits, rounded up.
 */
internal class RuleTranslator(private val definition: PuzzleDefinition) {
    private val board = definition.board
    private val digits = DigitNumbers(numbersOf(board.digits))

    /** Possible digits of every cell, one bit per digit. */
    val startGrid: IntArray = IntArray(board.cellCount) { cell ->
        val marks = definition.givenMarks.getOrElse(cell) { 0 }
        val given = definition.givens[cell]
        (if (given != 0) 1 shl (given - 1) else digits.all) and (if (marks != 0) marks else digits.all)
    }

    val unsupportedRules: List<PuzzleRule>

    /** Empty if there are unsupported rules. */
    val propagators: List<Propagator>

    private val differentGroups = LinkedHashSet<List<Int>>()

    /** Allowed digits of the second cell for each digit of the first, for pairs of cells with the smaller one first. */
    private val pairs = LinkedHashMap<Pair<Int, Int>, IntArray>()
    private val others = ArrayList<Propagator>()

    /** Sums are built last, when it is known which cells differ. */
    private val sums = LinkedHashSet<SumCondition>()

    private class Cage(val cells: Set<Int>, val sum: Int)

    private val cages = ArrayList<Cage>()

    /** The parts' sums are equal; [joined] cells, if any, show the same sum as one number. */
    private data class SumCondition(val parts: List<List<Int>>, val target: Int? = null, val joined: List<Int> = emptyList())

    init {
        addBoard()
        unsupportedRules = definition.rules.filterNot(::add)
        propagators = if (unsupportedRules.isEmpty()) build() else emptyList()
    }

    private fun addBoard() {
        for (row in 0..<board.height) addDifferent(rowCells(row))
        for (column in 0..<board.width) addDifferent(columnCells(column))
        for (region in regions(board)) addDifferent(region)
    }

    /** Returns false if the rule is unknown or its value cannot be read. */
    private fun add(rule: PuzzleRule): Boolean = when (rule) {
        is FlagRule -> add(rule)
        is NegativeRule -> rule.types.all(::addNegative)
        is CellsRule -> add(rule)
        is CloneRule -> {
            for (i in rule.cells.indices) addEqual(rule.cells[i], rule.cloneCells[i])
            true
        }
        is QuadrupleRule -> {
            others += Contains(rule.cells.distinct().toIntArray(), rule.digits.map { it - 1 })
            true
        }
        is LinesRule -> rule.lines.all { addLine(rule, it) }
        is OutsideRule -> add(rule)
        is UnknownRule, is NewerRule -> false
    }

    private fun add(rule: FlagRule): Boolean {
        when (rule.type) {
            RuleType.POSITIVE_DIAGONAL -> addDifferent(allCells.filter { row(it) + column(it) == board.width - 1 })
            RuleType.NEGATIVE_DIAGONAL -> addDifferent(allCells.filter { row(it) == column(it) })
            RuleType.ANTI_KNIGHT -> addDifferentAfterMoves(listOf(1 to 2, 2 to 1, 1 to -2, 2 to -1))
            RuleType.ANTI_KING -> addDifferentAfterMoves(listOf(1 to 1, 1 to -1))
            // The place in the usual boxes counts, even if the regions are irregular.
            RuleType.DISJOINT_GROUPS -> {
                val boxes = regions(PuzzleBoard.create(board.width, board.height))
                for (place in 0..<(boxes.firstOrNull()?.size ?: 0)) addDifferent(boxes.map { it[place] })
            }
            // A dot between two cells says what their digits are, so the rule does not apply there.
            RuleType.NON_CONSECUTIVE -> forbidUnmarked(markedPairs(RuleType.DIFFERENCE, RuleType.RATIO)) { a, b -> abs(a - b) == 1 }
            else -> return false
        }
        return true
    }

    private fun addNegative(type: RuleType): Boolean {
        when (type) {
            RuleType.RATIO -> {
                val ratios = usedValues(type, DEFAULT_RATIO) ?: return false
                forbidUnmarked(markedPairs(RuleType.DIFFERENCE, RuleType.RATIO)) { a, b -> ratios.any { isRatio(a, b, it) } }
            }
            RuleType.DIFFERENCE -> {
                val differences = usedValues(type, DEFAULT_DIFFERENCE) ?: return false
                forbidUnmarked(markedPairs(RuleType.DIFFERENCE, RuleType.RATIO)) { a, b -> abs(a - b) in differences }
            }
            RuleType.XV -> forbidUnmarked(markedPairs(RuleType.XV)) { a, b -> a + b == X_SUM || a + b == V_SUM }
            else -> return false
        }
        return true
    }

    private fun add(rule: CellsRule): Boolean {
        val cells = rule.cells
        when (rule.type) {
            RuleType.ODD -> cells.forEach { keepDigits(it) { number -> number % 2 == 1 } }
            RuleType.EVEN -> cells.forEach { keepDigits(it) { number -> number % 2 == 0 } }
            // Neighbours with the same mark are not compared.
            RuleType.MINIMUM -> addExtremes(rule) { own, neighbour -> own < neighbour }
            RuleType.MAXIMUM -> addExtremes(rule) { own, neighbour -> own > neighbour }
            RuleType.EXTRA_REGION -> addDifferent(cells)
            RuleType.DIFFERENCE -> {
                val difference = readNumber(rule.value, DEFAULT_DIFFERENCE) ?: return false
                return addDot(cells) { a, b -> abs(a - b) == difference }
            }
            RuleType.RATIO -> {
                val ratio = readNumber(rule.value, DEFAULT_RATIO) ?: return false
                return addDot(cells) { a, b -> isRatio(a, b, ratio) }
            }
            RuleType.XV -> {
                if (rule.value.isNullOrBlank()) return true
                val sum = when (rule.value.trim().uppercase()) {
                    "X" -> X_SUM
                    "V" -> V_SUM
                    else -> return false
                }
                return addDot(cells) { a, b -> a + b == sum }
            }
            RuleType.GREATER_THAN -> return addDot(cells) { a, b -> a > b }
            RuleType.KILLER_CAGE -> {
                addDifferent(cells)
                if (rule.value.isNullOrBlank()) return true
                val sum = rule.value.trim().toIntOrNull() ?: return false
                sums += SumCondition(listOf(cells.distinct()), sum)
                cages += Cage(cells.toSet(), sum)
            }
            // The cell in row R with digit V says that the cell in row V of the same column holds R; the others work in the same way.
            RuleType.ROW_INDEXER -> cells.forEach { addIndexer(it, columnCells(column(it))) }
            RuleType.COLUMN_INDEXER -> cells.forEach { addIndexer(it, rowCells(row(it))) }
            RuleType.BOX_INDEXER -> for (cell in cells) {
                val region = board.regions[cell]
                if (region != PuzzleBoard.NO_REGION) addIndexer(cell, allCells.filter { board.regions[it] == region })
            }
            else -> return false
        }
        return true
    }

    private fun addLine(rule: LinesRule, line: List<Int>): Boolean {
        val steps = line.zipWithNext()
        when (rule.type) {
            RuleType.THERMOMETER -> for ((a, b) in steps) addPair(a, b) { x, y -> x < y }
            RuleType.SLOW_THERMOMETER -> for ((a, b) in steps) addPair(a, b) { x, y -> x <= y }
            // A line starts in the circle, so its first cell is not added up.
            RuleType.ARROW -> addSums(listOf(line.drop(1)), joined = rule.bulb)
            RuleType.PALINDROME -> for (i in 0..<line.size / 2) addEqual(line[i], line[line.size - 1 - i])
            RuleType.RENBAN -> addRenban(line.distinct())
            RuleType.WHISPERS -> {
                val difference = readNumber(rule.value, (digits.count + 1) / 2) ?: return false
                for ((a, b) in steps) addPair(a, b) { x, y -> abs(x - y) >= difference }
            }
            RuleType.REGION_SUM_LINE -> addSums(partsByRegion(line))
            RuleType.BETWEEN_LINE ->
                if (line.size > 2) others += Between(line.first(), line.last(), line.subList(1, line.size - 1).toIntArray())
            RuleType.ENTROPIC_LINE -> addThreeKinds(line, ::entropicKind)
            RuleType.MODULAR_LINE -> addThreeKinds(line) { it % 3 }
            // On a line with an even number of cells the pairs only have the same sum as each other.
            RuleType.ZIPPER_LINE -> addSums(List((line.size + 1) / 2) { listOf(line[it], line[line.size - 1 - it]).distinctPlaces(it, line) })
            RuleType.DOUBLE_ARROW ->
                if (line.size > 2) addSums(listOf(listOf(line.first(), line.last()), line.subList(1, line.size - 1)))
            RuleType.NABNER -> {
                val cells = line.distinct()
                for (i in cells.indices) for (j in 0..<i) addPair(cells[i], cells[j]) { a, b -> abs(a - b) > 1 }
            }
            else -> return false
        }
        return true
    }

    /** The middle of a line is its own partner and counts once. */
    private fun List<Int>.distinctPlaces(index: Int, line: List<Int>) = if (index == line.size - 1 - index) take(1) else this

    private fun add(rule: OutsideRule): Boolean {
        val line = (if (rule.direction != null) diagonalFrom(rule.row, rule.column, rule.direction) else lineFrom(rule.row, rule.column))
        if (line.isEmpty()) return false
        if (rule.value.isBlank()) return true
        val value = rule.value.trim().toIntOrNull() ?: return false
        when (rule.type) {
            RuleType.LITTLE_KILLER_SUM -> sums += SumCondition(listOf(line), value)
            RuleType.SANDWICH_SUM -> others += Sandwich(line.toIntArray(), value, digits)
            RuleType.X_SUM -> others += XSum(line.toIntArray(), value, digits)
            RuleType.SKYSCRAPER -> others += Skyscraper(line.toIntArray(), value, digits.count)
            else -> return false
        }
        return true
    }

    // Conditions

    private fun addDifferent(cells: List<Int>) {
        if (cells.size > 1) differentGroups += cells.distinct()
    }

    private fun addDifferentAfterMoves(moves: List<Pair<Int, Int>>) {
        for (cell in allCells) for ((down, right) in moves) {
            val other = cellAt(row(cell) + down, column(cell) + right) ?: continue
            addPair(cell, other) { a, b -> a != b }
        }
    }

    private fun addEqual(first: Int, second: Int) = addPair(first, second) { a, b -> a == b }

    /** The digits' numbers in the two cells must fulfil [isAllowed]. */
    private fun addPair(first: Int, second: Int, isAllowed: (Int, Int) -> Boolean) {
        if (first == second) return keepDigits(first) { isAllowed(it, it) }
        val isSwapped = first > second
        val table = pairs.getOrPut(minOf(first, second) to maxOf(first, second)) { IntArray(digits.count) { digits.all } }
        for (a in table.indices) for (b in table.indices) {
            val x = digits.numbers[a]
            val y = digits.numbers[b]
            if (!(if (isSwapped) isAllowed(y, x) else isAllowed(x, y))) table[a] = table[a] and (1 shl b).inv()
        }
    }

    private fun addDot(cells: List<Int>, isAllowed: (Int, Int) -> Boolean): Boolean {
        if (cells.size != 2) return false
        addPair(cells[0], cells[1], isAllowed)
        return true
    }

    private fun keepDigits(cell: Int, isAllowed: (Int) -> Boolean) {
        for (digit in 0..<digits.count) if (!isAllowed(digits.numbers[digit])) startGrid[cell] = startGrid[cell] and (1 shl digit).inv()
    }

    private fun addExtremes(rule: CellsRule, isAllowed: (Int, Int) -> Boolean) {
        val marked = definition.rules.filterIsInstance<CellsRule>().filter { it.type == rule.type }.flatMap { it.cells }.toSet()
        for (cell in rule.cells) for (neighbour in neighbours(cell)) if (neighbour !in marked) addPair(cell, neighbour, isAllowed)
    }

    private fun forbidUnmarked(marked: Set<Set<Int>>, isForbidden: (Int, Int) -> Boolean) {
        for (cell in allCells) for (neighbour in neighbours(cell)) {
            if (neighbour > cell && setOf(cell, neighbour) !in marked) addPair(cell, neighbour) { a, b -> !isForbidden(a, b) }
        }
    }

    private fun markedPairs(vararg types: RuleType): Set<Set<Int>> =
        definition.rules.filterIsInstance<CellsRule>().filter { it.type in types }.map { it.cells.toSet() }.toSet()

    /** Values of all dots of this [type], or the default if there are none. Null if one cannot be read. */
    private fun usedValues(type: RuleType, default: Int): Set<Int>? =
        definition.rules.filterIsInstance<CellsRule>().filter { it.type == type }
            .map { readNumber(it.value, default) ?: return null }
            .ifEmpty { listOf(default) }.toSet()

    private fun addIndexer(cell: Int, targets: List<Int>) {
        val place = targets.indexOf(cell)
        others += Indexer(cell, targets.take(digits.count).toIntArray(), if (place < digits.count) 1 shl place else 0)
    }

    private fun addRenban(cells: List<Int>) {
        addDifferent(cells)
        val windows = (0..digits.count - cells.size)
            .filter { digits.numbers[it + cells.size - 1] - digits.numbers[it] == cells.size - 1 }
            .map { ((1 shl cells.size) - 1) shl it }
        others += OneOfSets(cells.toIntArray(), windows.toIntArray())
    }

    /** Three cells in a row have digits of three kinds, and two cells always have different ones. */
    private fun addThreeKinds(line: List<Int>, kind: (Int) -> Int) {
        for (distance in 1..2) for (i in 0..<line.size - distance) addPair(line[i], line[i + distance]) { a, b -> kind(a) != kind(b) }
    }

    /** Low, middle or high. If the digits cannot be divided by three, the middle group has a different size. */
    private fun entropicKind(number: Int): Int {
        val outer = if (digits.count % 3 == 1) digits.count / 3 else (digits.count + 2) / 3
        val index = digits.numbers.indexOf(number)
        return if (index < outer) 0 else if (index < digits.count - outer) 1 else 2
    }

    /** A line that comes back to a region starts a new part. Cells outside the regions are not added up. */
    private fun partsByRegion(line: List<Int>): List<List<Int>> {
        val parts = ArrayList<MutableList<Int>>()
        line.forEachIndexed { i, cell ->
            if (i == 0 || board.regions[cell] != board.regions[line[i - 1]]) parts.add(ArrayList())
            parts.last().add(cell)
        }
        return parts.filter { board.regions[it.first()] != PuzzleBoard.NO_REGION }
    }

    private fun addSums(parts: List<List<Int>>, joined: List<Int> = emptyList()) {
        val filled = parts.filter { it.isNotEmpty() }
        if (filled.size + (if (joined.isEmpty()) 0 else 1) > 1) sums += SumCondition(filled, joined = joined)
    }

    private fun isRatio(a: Int, b: Int, ratio: Int) = a * ratio == b || b * ratio == a

    private fun readNumber(text: String?, default: Int): Int? = if (text.isNullOrBlank()) default else text.trim().toIntOrNull()

    // Building

    private fun build(): List<Propagator> {
        val differs = Array(board.cellCount) { BooleanArray(board.cellCount) }
        for (group in differentGroups) for (a in group) for (b in group) if (a != b) differs[a][b] = true
        for ((cells, table) in pairs) {
            if (table.indices.all { table[it] ushr it and 1 == 0 }) {
                differs[cells.first][cells.second] = true
                differs[cells.second][cells.first] = true
            }
        }
        addSumsOfHouses()

        val result = ArrayList<Propagator>()
        differentGroups.mapTo(result) { AllDifferent(it.toIntArray()) }
        for ((cells, table) in pairs) {
            val reversed = IntArray(table.size) { b -> table.indices.fold(0) { bits, a -> bits or ((table[a] ushr b and 1) shl a) } }
            result += PairRule(cells.first, cells.second, table, reversed)
        }
        result += others
        sums.mapTo(result) { condition ->
            val parts = condition.parts.map { part -> splitIntoDifferent(part, differs).map { DifferentDigits(it.toIntArray(), digits) } }
            EqualSums(if (condition.joined.isEmpty()) parts else parts.plusElement(listOf(termFor(condition.joined))), condition.target)
        }
        result += overlaps()
        return result
    }

    private fun termFor(bulb: List<Int>): SumTerm =
        if (bulb.size == 1) DifferentDigits(bulb.toIntArray(), digits) else JoinedDigits(bulb.toIntArray(), digits)

    /** Splits cells into groups without repeated digits, which narrows their sums down better than single cells do. */
    private fun splitIntoDifferent(cells: List<Int>, differs: Array<BooleanArray>): List<List<Int>> {
        val groups = ArrayList<MutableList<Int>>()
        for (cell in cells) {
            val group = groups.filter { it.size < digits.count }.find { group -> group.all { differs[it][cell] } }
            if (group != null) group.add(cell) else groups.add(mutableListOf(cell))
        }
        return groups
    }

    /**
     * Whole rows, columns and regions have known sums. Together with the cages in them this gives the sum of the cells left over, and
     * together with the cages that cover them the sum of the cells that stick out.
     */
    private fun addSumsOfHouses() {
        if (cages.isEmpty()) return
        val rows = List(board.height) { rowCells(it) }
        val columns = List(board.width) { columnCells(it) }
        val areas = ArrayList<List<List<Int>>>()
        for (lines in listOf(rows, columns)) {
            for (first in lines.indices) for (last in first..<lines.size) areas += lines.subList(first, last + 1)
        }
        regions(board).mapTo(areas) { listOf(it) }
        for (houses in areas) {
            if (houses.any { it.size != digits.count }) continue
            val area = houses.flatten().toSet()
            val sum = houses.size * digits.total
            val rest = area.toMutableSet()
            var restSum = sum
            val outside = LinkedHashSet<Int>()
            val uncovered = area.toMutableSet()
            var outsideSum = -sum
            for (cage in cages) {
                if (rest.containsAll(cage.cells)) {
                    rest -= cage.cells
                    restSum -= cage.sum
                }
                val sticksOut = cage.cells - area
                if (sticksOut.size < cage.cells.size && uncovered.containsAll(cage.cells - sticksOut) && sticksOut.none { it in outside }) {
                    uncovered -= cage.cells
                    outside += sticksOut
                    outsideSum += cage.sum
                }
            }
            if (rest.size in 1..digits.count && rest.size < area.size) sums += SumCondition(listOf(rest.sorted()), restSum)
            if (uncovered.isEmpty() && outside.size in 1..digits.count) sums += SumCondition(listOf(outside.sorted()), outsideSum)
        }
    }

    private fun overlaps(): List<Overlap> {
        val groups = differentGroups.map { it.toSet() }
        val result = ArrayList<Overlap>()
        for (i in groups.indices) for (j in 0..<i) {
            val first = groups[i]
            val second = groups[j]
            val isFirstFull = first.size == digits.count
            val isSecondFull = second.size == digits.count
            if (!isFirstFull && !isSecondFull) continue
            val common = first intersect second
            if (common.size < 2) continue
            result += Overlap(
                common.toIntArray(), (first - common).toIntArray(), (second - common).toIntArray(), isFirstFull, isSecondFull
            )
        }
        return result
    }

    // Cells

    private val allCells: IntRange get() = 0..<board.cellCount
    private fun row(cell: Int) = cell / board.width
    private fun column(cell: Int) = cell % board.width
    private fun rowCells(row: Int) = List(board.width) { row * board.width + it }
    private fun columnCells(column: Int) = List(board.height) { it * board.width + column }

    private fun cellAt(row: Int, column: Int): Int? =
        if (row in 0..<board.height && column in 0..<board.width) row * board.width + column else null

    private fun neighbours(cell: Int) =
        listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).mapNotNull { (down, right) -> cellAt(row(cell) + down, column(cell) + right) }

    private fun regions(board: PuzzleBoard): List<List<Int>> =
        board.regions.indices.filter { board.regions[it] != PuzzleBoard.NO_REGION }.groupBy { board.regions[it] }.values.toList()

    /** The row or column next to which a clue stands, starting at the clue. Empty for a clue in a corner. */
    private fun lineFrom(row: Int, column: Int): List<Int> = when {
        row in 0..<board.height -> rowCells(row).let { if (column < 0) it else it.reversed() }
        column in 0..<board.width -> columnCells(column).let { if (row < 0) it else it.reversed() }
        else -> emptyList()
    }

    private fun diagonalFrom(row: Int, column: Int, direction: DiagonalDirection): List<Int> {
        val down = if (direction == DiagonalDirection.DOWN_LEFT || direction == DiagonalDirection.DOWN_RIGHT) 1 else -1
        val right = if (direction == DiagonalDirection.DOWN_RIGHT || direction == DiagonalDirection.UP_RIGHT) 1 else -1
        return generateSequence(1) { it + 1 }.map { cellAt(row + it * down, column + it * right) }.takeWhile { it != null }.filterNotNull().toList()
    }

    private companion object {
        const val DEFAULT_DIFFERENCE = 1
        const val DEFAULT_RATIO = 2
        const val X_SUM = 10
        const val V_SUM = 5

        /** Decimal digits are numbers themselves. Other symbols count up from the first one, which is 0 or 1. */
        fun numbersOf(symbols: String): IntArray {
            if (symbols.all { it in '0'..'9' } && symbols.zipWithNext().all { (a, b) -> a < b }) return symbols.map { it.digitToInt() }.toIntArray()
            val first = if (symbols[0] == '0') 0 else 1
            return IntArray(symbols.length) { it + first }
        }
    }
}
