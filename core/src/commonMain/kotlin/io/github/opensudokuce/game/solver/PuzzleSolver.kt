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

import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleRule

/** What is known about the solutions of a puzzle. A solution has the value of every cell in row order, as [PuzzleDefinition.givens]. */
sealed interface SolverResult {
    data class Unique(val solution: List<Int>) : SolverResult

    data object NoSolution : SolverResult

    /** The puzzle is ambiguous; [first] and [second] are two of its solutions. */
    data class Multiple(val first: List<Int>, val second: List<Int>) : SolverResult

    /** The app does not know all rules of the puzzle or cannot read their values, so nothing can be said about its solutions. */
    data class Unsupported(val rules: List<PuzzleRule>) : SolverResult

    /** The solver was cancelled or reached its limit. [found] is a solution, if there was time to find one; there may be others. */
    data class Interrupted(val found: List<Int>?) : SolverResult
}

/**
 * Solves puzzles of any size with any rules the app knows. The exact meaning of every rule is in [RuleTranslator].
 *
 * It keeps the possible digits of every cell, lets each rule remove the impossible ones until nothing changes, and then tries out a digit.
 */
object PuzzleSolver {
    /** Enough for about a second on a desktop computer. */
    const val DEFAULT_MAX_STEPS = 10_000_000L

    /**
     * @param maxSteps how many times a rule may be applied before giving up; the same limit gives the same result on every device
     * @param isCancelled asked again and again while solving, from the same thread; true stops the solver within a few milliseconds
     */
    fun solve(definition: PuzzleDefinition, maxSteps: Long = DEFAULT_MAX_STEPS, isCancelled: () -> Boolean = { false }): SolverResult {
        val translator = RuleTranslator(definition)
        if (translator.unsupportedRules.isNotEmpty()) return SolverResult.Unsupported(translator.unsupportedRules)
        return SolutionSearch(translator.startGrid, translator.propagators, maxSteps, isCancelled).run()
    }
}
