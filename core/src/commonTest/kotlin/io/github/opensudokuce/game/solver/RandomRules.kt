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
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleShape
import io.github.opensudokuce.game.definition.RuleType
import kotlin.math.abs
import kotlin.random.Random

/** Makes random rules with sensible shapes. Their values are random too, so most of them do not fit a given grid. */
class RandomRules(private val board: PuzzleBoard, private val random: Random) {
    private val width = board.width
    private val count = board.digits.length

    fun next(type: RuleType): PuzzleRule = when (type.shape) {
        RuleShape.FLAG -> FlagRule(type)
        RuleShape.NEGATIVE -> NegativeRule(listOf(RuleType.RATIO, RuleType.XV, RuleType.DIFFERENCE).shuffled(random).take(random.nextInt(1, 3)))
        RuleShape.CELLS -> cells(type)
        RuleShape.CLONE -> path(2).let { (a, b) ->
            // A domino and the same domino elsewhere.
            val step = b - a
            val others = (0..<board.cellCount).filter { it != a && it != b && it + step != a && areNeighbours(it, it + step) }
            val other = others.randomOrNull(random) ?: a
            CloneRule(listOf(a, b), listOf(other, other + step))
        }
        RuleShape.QUADRUPLE -> {
            val corner = random.nextInt(board.height - 1) * width + random.nextInt(width - 1)
            QuadrupleRule(listOf(corner, corner + 1, corner + width, corner + width + 1), List(random.nextInt(1, 4)) { random.nextInt(1, count + 1) })
        }
        RuleShape.LINES -> line(type)
        RuleShape.OUTSIDE -> outside(type)
    }

    private fun cells(type: RuleType): PuzzleRule = when (type) {
        RuleType.DIFFERENCE, RuleType.RATIO -> CellsRule(type, path(2), listOf(null, "1", "2", "3").random(random))
        RuleType.XV -> CellsRule(type, path(2), listOf("X", "V").random(random))
        RuleType.GREATER_THAN -> CellsRule(type, path(2))
        RuleType.KILLER_CAGE -> path(random.nextInt(1, 5)).let { cells ->
            CellsRule(type, cells, if (random.nextInt(5) == 0) null else random.nextInt(cells.size * count).toString())
        }
        RuleType.EXTRA_REGION -> CellsRule(type, path(random.nextInt(2, count + 1)))
        else -> CellsRule(type, List(random.nextInt(1, 3)) { random.nextInt(board.cellCount) }.distinct())
    }

    private fun line(type: RuleType): PuzzleRule {
        if (type == RuleType.ARROW) {
            val bulb = path(random.nextInt(1, 3)).sorted()
            val line = path(random.nextInt(2, 5), start = bulb.random(random), without = bulb)
            return LinesRule(type, listOf(line), bulb)
        }
        val value = if (type == RuleType.WHISPERS && random.nextBoolean()) random.nextInt(1, 4).toString() else null
        return LinesRule(type, List(random.nextInt(1, 3)) { path(random.nextInt(2, 6), isDiagonalAllowed = true) }, value = value)
    }

    private fun outside(type: RuleType): PuzzleRule {
        val value = random.nextInt(count * 3).toString()
        if (type == RuleType.LITTLE_KILLER_SUM) {
            val direction = DiagonalDirection.entries.random(random)
            val isDown = direction == DiagonalDirection.DOWN_LEFT || direction == DiagonalDirection.DOWN_RIGHT
            val column = if (direction == DiagonalDirection.DOWN_RIGHT || direction == DiagonalDirection.UP_RIGHT) random.nextInt(-1, width - 1)
            else random.nextInt(1, width + 1)
            return OutsideRule(type, if (isDown) -1 else board.height, column, value, direction)
        }
        return if (random.nextBoolean()) OutsideRule(type, random.nextInt(board.height), if (random.nextBoolean()) -1 else width, value)
        else OutsideRule(type, if (random.nextBoolean()) -1 else board.height, random.nextInt(width), value)
    }

    private fun areNeighbours(a: Int, b: Int, isDiagonalAllowed: Boolean = false): Boolean {
        if (b !in 0..<board.cellCount) return false
        val rows = abs(a / width - b / width)
        val columns = abs(a % width - b % width)
        return if (isDiagonalAllowed) maxOf(rows, columns) == 1 else rows + columns == 1
    }

    /** Connected cells without repeats; fewer than [length] if the way is blocked. Two are always possible. */
    private fun path(
        length: Int, start: Int = random.nextInt(board.cellCount), without: List<Int> = emptyList(), isDiagonalAllowed: Boolean = false
    ): List<Int> {
        val path = mutableListOf(start)
        while (path.size < length) {
            path += (0..<board.cellCount).filter { it !in path && it !in without && areNeighbours(path.last(), it, isDiagonalAllowed) }
                .randomOrNull(random) ?: break
        }
        return path
    }
}
