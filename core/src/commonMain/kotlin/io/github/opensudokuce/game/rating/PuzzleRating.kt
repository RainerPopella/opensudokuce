/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.game.rating

import io.github.opensudokuce.game.NextStepHint
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStepStates
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.nextstep.StringResolver

enum class RatingResultState {
    NONE,
    PROBLEM_FOUND,
    RATING_INCOMPLETE,
    RATING_FINISHED,
}

class PuzzleRatingStepData {
    var ratingStepNBr = 0
    var nextStepText = ""
    var nextStepStrategyId = StrategyIds.NONE
    var nextStepStrategyName = ""
    var nextStepRatingValue = 0.0
}

open class PuzzleRating(
    val game: SudokuGame,
    val stringResolver: StringResolver = DefaultStringResolver
) {
    val boardCellsCount = SudokuBoard.SUDOKU_SIZE * SudokuBoard.SUDOKU_SIZE
    private var ratingResultState = RatingResultState.NONE
    private var stepDataList = mutableListOf<PuzzleRatingStepData>()
    private val strategyTextMap = mutableMapOf<StrategyIds, String>()
    private val strategyCountMap = mutableMapOf<StrategyIds, Int>()
    private var ratingValueGame = 0.0
    private var ratingLevelGame = StrategyLevelIds.BASIC

    fun startRatingOriginal(): RatingResultState {
        ratingResultState = RatingResultState.NONE
        stepDataList.clear()
        // Reset game to initial board values
        game.reset()
        // Fill board with primary pencil marks
        game.board.fillInPrimaryMarks()
        return startRatingCurrent()
    }

    fun startRatingCurrent(): RatingResultState {
        stepDataList.clear()
        strategyTextMap.clear()
        strategyCountMap.clear()
        ratingValueGame = 0.0
        ratingLevelGame = StrategyLevelIds.BASIC
        ratingResultState = RatingResultState.NONE

        // Check solution count
        val solutionCount = game.solutionCount
        if (solutionCount == 0) {
            stepDataList.add(PuzzleRatingStepData().apply {
                ratingStepNBr = 0
                nextStepText = stringResolver.getString("puzzle_has_no_solution")
            })
            ratingResultState = RatingResultState.PROBLEM_FOUND
            return ratingResultState
        } else if (solutionCount > 1) {
            stepDataList.add(PuzzleRatingStepData().apply {
                ratingStepNBr = 0
                nextStepText = stringResolver.getString("puzzle_has_multiple_solutions")
            })
            ratingResultState = RatingResultState.PROBLEM_FOUND
            return ratingResultState
        }

        // Solve puzzle step-by-step using human solving strategies
        for (stepNbr in 1..1000) {
            val step = PuzzleRatingStepData().apply { ratingStepNBr = stepNbr }
            stepDataList.add(step)

            val nextStepHint = NextStepHint(stringResolver, game.board, HintLevels.LEVEL4)
            val nextStep = nextStepHint.getNextStepHint()
            step.nextStepText = nextStep.nextStepText
            step.nextStepStrategyId = nextStep.nextStepStrategyId
            step.nextStepStrategyName = nextStep.nextStepStrategyName

            step.nextStepRatingValue = nextStep.nextStepStrategyId.getRatingValue(game.board.valuesCount)
            ratingValueGame += step.nextStepRatingValue

            if (nextStep.nextStepStrategyId.getStrategyLevel() > ratingLevelGame) {
                ratingLevelGame = nextStep.nextStepStrategyId.getStrategyLevel()
            }

            strategyTextMap[nextStep.nextStepStrategyId] = nextStep.nextStepStrategyName
            strategyCountMap[nextStep.nextStepStrategyId] = (strategyCountMap[nextStep.nextStepStrategyId] ?: 0) + 1

            when (nextStep.nextStepState) {
                NextStepStates.PROBLEM_FOUND -> {
                    ratingResultState = RatingResultState.PROBLEM_FOUND
                    return ratingResultState
                }
                NextStepStates.STEP_NOT_FOUND -> {
                    ratingResultState = RatingResultState.RATING_INCOMPLETE
                    return ratingResultState
                }
                NextStepStates.STEP_FOUND -> {
                    if (nextStep.nextStepActionSetValues.isNotEmpty()) {
                        for (valueCells in nextStep.nextStepActionSetValues) {
                            for (cell in valueCells.value) {
                                game.setCellValue(cell, valueCells.key, false)
                            }
                        }
                    }
                    if (nextStep.nextStepActionRemoveCandidates.isNotEmpty()) {
                        for (candidateCells in nextStep.nextStepActionRemoveCandidates) {
                            for (cell in candidateCells.value) {
                                game.removeNumberFromCellPrimaryMarks(cell, candidateCells.key, false)
                            }
                        }
                    }

                    if (game.board.valuesCount >= boardCellsCount) {
                        ratingResultState = RatingResultState.RATING_FINISHED
                        return ratingResultState
                    }
                }
                else -> {
                    throw IllegalStateException("Illegal NextStepState -> check coding!")
                }
            }
        }

        stepDataList.add(PuzzleRatingStepData().apply {
            ratingStepNBr = 1000
            nextStepText = stringResolver.getString("rating_stop_after_n_steps", "1000")
        })
        ratingResultState = RatingResultState.PROBLEM_FOUND
        return ratingResultState
    }

    private fun buildStrategyUsedMap(): Map<StrategyIds, Int> {
        val used = mutableMapOf<StrategyIds, Int>()
        for (e in strategyTextMap.entries.sortedBy { it.key }) {
            used[e.key] = strategyCountMap[e.key] ?: 0
        }
        return used
    }

    fun getStrategyUsedMap(): Map<StrategyIds, Int> = buildStrategyUsedMap()

    fun buildStrategyUsedTable(): String {
        val sb = StringBuilder()
        val used = getStrategyUsedMap()
        for (e in used) {
            val countStr = e.value.toString().padStart(3, ' ')
            sb.append("$countStr * ${e.key.getStrategyName(stringResolver)}\n")
        }
        return sb.toString()
    }

    fun getProblemText(): String {
        if (ratingResultState != RatingResultState.PROBLEM_FOUND)
            throw IllegalStateException("Illegal RatingResultState - Last rating did not run into a problem!")
        var txt = stepDataList.last().nextStepText
        if (stepDataList.last().ratingStepNBr > 1) {
            txt += "\n\n" + stringResolver.getString(
                "rating_stop_after_n_steps",
                stepDataList.last().ratingStepNBr.toString()
            )
        }
        return txt
    }

    fun getIncompleteRatingText(): String {
        if (ratingResultState != RatingResultState.RATING_INCOMPLETE)
            throw IllegalStateException("Illegal RatingResultState - Last rating run was not incomplete!")
        var txt = stringResolver.getString(
            "rating_stop_after_n_steps",
            (stepDataList.last().ratingStepNBr - 1).toString()
        ) + "\n\n"
        txt += stepDataList.last().nextStepText + "\n\n"
        txt += stringResolver.getString("rating_puzzle_used_strategies") + "\n\n"
        txt += buildStrategyUsedTable()
        return txt
    }

    fun getRatingValue(): Int {
        return (ratingValueGame / 60).toInt()
    }

    fun getRatingLevel(): Int {
        return ratingLevelGame.getStrategyLevelId()
    }

    fun getRatingLevelEnum(): StrategyLevelIds {
        return ratingLevelGame
    }

    fun getRatingText(): String {
        if (ratingResultState != RatingResultState.RATING_FINISHED)
            throw IllegalStateException("Illegal RatingResultState - Last rating run did not finish!")
        var txt = stringResolver.getString(
            "rating_puzzle_level",
            ratingLevelGame.getStrategyLevelName(stringResolver)
        ) + "\n"
        txt += stringResolver.getString(
            "rating_puzzle_rating_value",
            "${getRatingValue()}"
        ) + "\n\n"
        txt += stringResolver.getString("rating_puzzle_used_strategies") + "\n\n"
        txt += buildStrategyUsedTable()
        return txt
    }
}
