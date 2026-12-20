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
import io.github.opensudokuce.game.definition.FlagRule
import io.github.opensudokuce.game.definition.LinesRule
import io.github.opensudokuce.game.definition.NegativeRule
import io.github.opensudokuce.game.definition.OutsideRule
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleFixtures
import io.github.opensudokuce.game.definition.PuzzleRule
import io.github.opensudokuce.game.definition.QuadrupleRule
import io.github.opensudokuce.game.definition.RuleType
import io.github.opensudokuce.game.definition.SoloFixtures
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.random.Random
import kotlin.test.Test

class PuzzleSolverTest {
    private val classic = PuzzleFixtures.classic
    private val solved = classic.solution!!

    @Test
    fun `generated puzzles have exactly their solution`() {
        for (fixture in SoloFixtures.all + PuzzleFixtures.singleRules + classic) withClue(fixture.name) {
            PuzzleSolver.solve(fixture.definition) shouldBe SolverResult.Unique(fixture.solution!!)
        }
    }

    @Test
    fun `every fixture gets a correct answer`() {
        for (fixture in PuzzleFixtures.all - PuzzleFixtures.unknownRule) withClue(fixture.name) {
            val result = PuzzleSolver.solve(fixture.definition)
            checkAnswer(fixture.definition, result)
            if (fixture.solution != null) result shouldNotBe SolverResult.NoSolution
        }
    }

    @Test
    fun `puzzles with a rule that contradicts the givens have no solution`() {
        val broken: List<PuzzleRule> = listOf(
            FlagRule(RuleType.POSITIVE_DIAGONAL), FlagRule(RuleType.NEGATIVE_DIAGONAL), FlagRule(RuleType.ANTI_KNIGHT),
            FlagRule(RuleType.ANTI_KING), FlagRule(RuleType.DISJOINT_GROUPS), FlagRule(RuleType.NON_CONSECUTIVE),
            NegativeRule(listOf(RuleType.RATIO)), NegativeRule(listOf(RuleType.XV)),
            CellsRule(RuleType.ODD, listOf(2)), CellsRule(RuleType.EVEN, listOf(3, 4)),
            CellsRule(RuleType.MINIMUM, listOf(6)), CellsRule(RuleType.MAXIMUM, listOf(7)),
            CellsRule(RuleType.EXTRA_REGION, listOf(2, 16)), CloneRule(listOf(2, 3), listOf(20, 21)),
            QuadrupleRule(listOf(2, 3, 11, 12), listOf(8)), QuadrupleRule(listOf(2, 3, 11, 12), listOf(4, 4)),
            CellsRule(RuleType.DIFFERENCE, listOf(2, 3), "1"), CellsRule(RuleType.RATIO, listOf(2, 3), "2"),
            CellsRule(RuleType.XV, listOf(2, 3), "V"), CellsRule(RuleType.GREATER_THAN, listOf(2, 3)),
            LinesRule(RuleType.THERMOMETER, listOf(listOf(3, 2))), LinesRule(RuleType.SLOW_THERMOMETER, listOf(listOf(3, 2))),
            LinesRule(RuleType.ARROW, listOf(listOf(2, 3, 12)), bulb = listOf(2)),
            LinesRule(RuleType.PALINDROME, listOf(listOf(2, 3))), LinesRule(RuleType.RENBAN, listOf(listOf(2, 3))),
            LinesRule(RuleType.WHISPERS, listOf(listOf(2, 3))), LinesRule(RuleType.REGION_SUM_LINE, listOf(listOf(2, 3))),
            LinesRule(RuleType.BETWEEN_LINE, listOf(listOf(2, 3, 11))), LinesRule(RuleType.ENTROPIC_LINE, listOf(listOf(11, 12, 13))),
            LinesRule(RuleType.MODULAR_LINE, listOf(listOf(11, 12, 20))), LinesRule(RuleType.ZIPPER_LINE, listOf(listOf(2, 3, 12))),
            LinesRule(RuleType.DOUBLE_ARROW, listOf(listOf(2, 3, 12))), LinesRule(RuleType.NABNER, listOf(listOf(2, 3, 5, 6))),
            CellsRule(RuleType.KILLER_CAGE, listOf(2, 3), "11"), CellsRule(RuleType.KILLER_CAGE, listOf(2, 16)),
        ) + listOf(
            RuleType.LITTLE_KILLER_SUM to "51", RuleType.SANDWICH_SUM to "14", RuleType.X_SUM to "26", RuleType.SKYSCRAPER to "6"
        ).map { (type, value) ->
            PuzzleFixtures.singleRules.flatMap { it.definition.rules }.filterIsInstance<OutsideRule>().single { it.type == type }.copy(value = value)
        } + listOf(
            CellsRule(RuleType.ROW_INDEXER, listOf(2)), CellsRule(RuleType.COLUMN_INDEXER, listOf(2)), CellsRule(RuleType.BOX_INDEXER, listOf(2))
        )
        for (rule in broken) withClue(rule) {
            val definition = classic.definition.copy(rules = listOf(rule))
            RuleChecker(definition, solved).isSolved() shouldBe false
            PuzzleSolver.solve(definition) shouldBe SolverResult.NoSolution
        }
    }

    @Test
    fun `contradicting givens have no solution`() {
        val twice = classic.definition.givens.toMutableList().also { it[2] = 5 }
        PuzzleSolver.solve(classic.definition.copy(givens = twice)) shouldBe SolverResult.NoSolution
        val marks = List(81) { if (it == 0) 1 else 0 }
        PuzzleSolver.solve(classic.definition.copy(givenMarks = marks)) shouldBe SolverResult.NoSolution
    }

    @Test
    fun `ambiguous puzzles give two solutions`() {
        for (size in listOf(4, 6, 9, 12, 16)) withClue(size) {
            val empty = PuzzleDefinition(PuzzleBoard.create(size, size), List(size * size) { 0 })
            checkAnswer(empty, PuzzleSolver.solve(empty).shouldBeInstanceOf<SolverResult.Multiple>())
        }
        // Without its cages or lines, a puzzle with few givens is ambiguous.
        val killer = SoloFixtures.all.first().definition.copy(rules = emptyList())
        checkAnswer(killer, PuzzleSolver.solve(killer).shouldBeInstanceOf<SolverResult.Multiple>())
    }

    /** Every rule on small boards, compared with trying all grids. */
    @Test
    fun `answers agree with checking all grids`() {
        val random = Random(1)
        val boards = listOf(
            PuzzleBoard.create(4, 4),
            PuzzleBoard.create(4, 4, regions = "AAABABBBCCCDCDDD".map { it - 'A' }),
            PuzzleBoard.create(4, 4, digits = "0123"),
            PuzzleBoard.create(4, 3, digits = "12345", regions = listOf(0, 0, 1, 1, 0, 0, 1, 1, -1, -1, -1, -1)),
            PuzzleBoard.create(5, 5),
            PuzzleBoard.create(6, 6)
        )
        val counts = RuleType.entries.associateWith { IntArray(2) }
        for (board in boards) {
            val rules = RandomRules(board, random)
            val randomStarts = List(15) { randomStart(board, fill(board, List(board.cellCount) { 0 }, 1, random).single(), random) }
            // Hardly any random grid follows these rules.
            val special = if (board.width != 5) emptyMap() else mapOf(
                RuleType.NON_CONSECUTIVE to "1352435241524132413541352",
                RuleType.ANTI_KNIGHT to "1352435241524132413541352",
                RuleType.ANTI_KING to "1352424135352414135252413"
            ).mapValues { (_, grid) -> grid.map { it.digitToInt() } }
            for (type in RuleType.entries) repeat(15) { attempt ->
                val (givens, grids) = special[type]?.let { randomStart(board, it, random) } ?: randomStarts[attempt]
                val others = List(random.nextInt(3)) { rules.next(RuleType.entries.random(random)) }
                val definition = PuzzleDefinition(board, givens, rules = others + rules.next(type))
                val solutions = grids.filter { RuleChecker(definition, it).isSolved() }
                withClue(definition) {
                    when (val result = PuzzleSolver.solve(definition)) {
                        is SolverResult.Unique -> solutions shouldBe listOf(result.solution)
                        is SolverResult.Multiple -> {
                            (result.first != result.second && result.first in solutions && result.second in solutions) shouldBe true
                        }
                        SolverResult.NoSolution -> solutions shouldBe emptyList()
                        else -> error("Not solved: $result")
                    }
                }
                counts.getValue(type)[if (solutions.isEmpty()) 0 else 1]++
            }
        }
        // Puzzles with and without a solution must both occur, or the comparison says little.
        for ((type, count) in counts) withClue("$type ${count.toList()}") { count.all { it > 0 } shouldBe true }
    }

    /** Rules that a 9×9 grid fulfils never make the solver lose that grid. */
    @Test
    fun `true rules keep the solution`() {
        val random = Random(2)
        val grids = listOf(solved, SoloFixtures.all[0].solution!!, SoloFixtures.all[1].solution!!)
        val rules = RandomRules(PuzzleBoard.CLASSIC, random)
        repeat(150) {
            val grid = grids.random(random)
            val blank = PuzzleDefinition(PuzzleBoard.CLASSIC, List(81) { 0 })
            val fitting = generateSequence { rules.next(RuleType.entries.random(random)) }
                .filter { RuleChecker(blank.copy(rules = listOf(it)), grid).isSolved() }.take(12).toList()
            // Rules about unmarked pairs depend on the other rules.
            val definition = blank.copy(givens = grid.map { if (random.nextInt(4) == 0) it else 0 }, rules = fitting)
            if (!RuleChecker(definition, grid).isSolved()) return@repeat
            withClue(definition) {
                val result = PuzzleSolver.solve(definition)
                checkAnswer(definition, result)
                if (result is SolverResult.Unique) result.solution shouldBe grid else result.shouldBeInstanceOf<SolverResult.Multiple>()
            }
        }
    }

    @Test
    fun `unknown rules are reported even if the givens contradict each other`() {
        val unknown = PuzzleFixtures.unknownRule.definition
        PuzzleSolver.solve(unknown) shouldBe SolverResult.Unsupported(unknown.rules)
        PuzzleSolver.solve(unknown.copy(givens = List(81) { 1 })) shouldBe SolverResult.Unsupported(unknown.rules)
    }

    @Test
    fun `rules that cannot be read are reported`() {
        val rules = listOf(
            CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), "?"), CellsRule(RuleType.XV, listOf(0, 1), "L"),
            CellsRule(RuleType.DIFFERENCE, listOf(0, 1, 2), "1"), CellsRule(RuleType.RATIO, listOf(0, 1), "1/2"),
            LinesRule(RuleType.WHISPERS, listOf(listOf(0, 1)), value = "a"), NegativeRule(listOf(RuleType.THERMOMETER)),
            OutsideRule(RuleType.SANDWICH_SUM, 0, -1, "x"), OutsideRule(RuleType.X_SUM, -1, -1, "5")
        )
        PuzzleSolver.solve(classic.definition.copy(rules = rules)) shouldBe SolverResult.Unsupported(rules)
    }

    @Test
    fun `rules without a value`() {
        val rules = listOf(
            CellsRule(RuleType.KILLER_CAGE, listOf(0, 1), " "), CellsRule(RuleType.XV, listOf(0, 1), ""),
            CellsRule(RuleType.DIFFERENCE, listOf(0, 9)), CellsRule(RuleType.RATIO, listOf(2, 11)),
            OutsideRule(RuleType.SANDWICH_SUM, 0, -1, ""), OutsideRule(RuleType.SKYSCRAPER, 0, -1, "")
        )
        PuzzleSolver.solve(classic.definition.copy(rules = rules)) shouldBe SolverResult.Unique(solved)
    }

    @Test
    fun `arrow circles with large digits are read as written`() {
        val board = PuzzleBoard.create(16, 16, regions = List(256) { PuzzleBoard.NO_REGION })
        // 1 and 12 make 112, the sum of seven sixteens.
        val arrow = LinesRule(RuleType.ARROW, listOf(listOf(0) + List(7) { 17 * (it + 2) }), bulb = listOf(0, 1))
        val givens = List(256) { if (it % 17 == 0 && it / 17 in 2..8) 16 else if (it == 0) 1 else 0 }
        val result = PuzzleSolver.solve(PuzzleDefinition(board, givens, rules = listOf(arrow))).shouldBeInstanceOf<SolverResult.Multiple>()
        listOf(result.first[1], result.second[1]) shouldBe listOf(12, 12)
    }

    @Test
    fun `a limit and cancelling stop the solver`() {
        val definition = SoloFixtures.all.first().definition
        PuzzleSolver.solve(definition, maxSteps = 10) shouldBe SolverResult.Interrupted(null)
        PuzzleSolver.solve(definition, isCancelled = { true }) shouldBe SolverResult.Interrupted(null)
        var questions = 0
        val empty = PuzzleDefinition(PuzzleBoard.CLASSIC, List(81) { 0 })
        PuzzleSolver.solve(empty, isCancelled = { ++questions > 10 }) shouldBe SolverResult.Interrupted(null)
    }

    private fun checkAnswer(definition: PuzzleDefinition, result: SolverResult) {
        when (result) {
            is SolverResult.Unique -> RuleChecker(definition, result.solution).isSolved() shouldBe true
            is SolverResult.Multiple -> {
                result.first shouldNotBe result.second
                listOf(result.first, result.second).all { RuleChecker(definition, it).isSolved() } shouldBe true
            }
            SolverResult.NoSolution -> Unit
            else -> error("Not solved: $result")
        }
    }

    /** Givens from [grid] that leave at most [MAX_GRIDS] grids without other rules, and these grids. */
    private fun randomStart(board: PuzzleBoard, grid: List<Int>, random: Random): Pair<List<Int>, List<List<Int>>> {
        var givens = List(board.cellCount) { 0 }
        for (cell in grid.indices.shuffled(random)) {
            val grids = fill(board, givens, MAX_GRIDS + 1)
            if (grids.size <= MAX_GRIDS) return givens to grids
            givens = givens.toMutableList().also { it[cell] = grid[cell] }
        }
        return givens to listOf(grid)
    }

    /** Up to [limit] ways to fill a grid following only rows, columns and regions. */
    private fun fill(board: PuzzleBoard, givens: List<Int>, limit: Int, random: Random? = null): List<List<Int>> {
        val grid = givens.toMutableList()
        val found = mutableListOf<List<Int>>()
        val peers = grid.indices.map { a ->
            grid.indices.filter { b ->
                a != b && (a / board.width == b / board.width || a % board.width == b % board.width ||
                    board.regions[a] >= 0 && board.regions[a] == board.regions[b])
            }
        }
        fun next(cell: Int) {
            if (found.size >= limit) return
            if (cell == grid.size) {
                found += grid.toList()
                return
            }
            if (givens[cell] != 0) return next(cell + 1)
            for (digit in (1..board.digits.length).let { if (random != null) it.shuffled(random) else it.toList() }) {
                if (peers[cell].any { grid[it] == digit }) continue
                grid[cell] = digit
                next(cell + 1)
                grid[cell] = 0
            }
        }
        next(0)
        return found
    }

    private companion object {
        const val MAX_GRIDS = 60
    }
}
