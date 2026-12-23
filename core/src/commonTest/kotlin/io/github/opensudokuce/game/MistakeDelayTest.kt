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

package io.github.opensudokuce.game

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class MistakeDelayTest {
    private val game = SudokuGame(SudokuBoard.fromString("530070000600195000098000060800060003400803001700020006060000280000419005000080079", false)).apply {
        mistakeDelay = 3.seconds
        start()
    }
    private var shownCount = 0
    private val cell = game.board.getCell(0, 2) // its solution is 4
    private val other = game.board.getCell(0, 3) // its solution is 6

    init {
        game.onInvalidDigitEnteredListener = { shownCount++ }
    }

    private fun settleAll() = game.pendingEntries.forEach { game.settleEntry(it) }

    private fun checkCounted(count: Int) {
        game.mistakeCounter shouldBe count
        shownCount shouldBe count
    }

    @Test
    fun `without the delay a mistake counts at once and stays counted`() {
        game.mistakeDelay = Duration.ZERO
        game.setCellValue(cell, 5, true)
        checkCounted(1)
        game.pendingEntries.size shouldBe 0
        game.undo()
        game.redo()
        settleAll()
        checkCounted(1)
    }

    @Test
    fun `a wrong value counts and is shown after the delay`() {
        game.setCellValue(cell, 5, true)
        checkCounted(0)
        game.board.unsettledCells shouldBe setOf(cell)
        settleAll()
        checkCounted(1)
        game.board.unsettledCells shouldBe emptySet()
    }

    @Test
    fun `a wrong value undone erased or replaced in time does not count`() {
        val waysBack = listOf<() -> Unit>(
            { game.undo() },
            { game.setCellValue(cell, 0, true) },
            { game.setCellValue(cell, 4, true) },
            { game.clearAllValuesManual() },
            { game.undoToBeforeMistake() },
            { game.undoToCheckpoint() }
        )
        for (takeBack in waysBack) {
            game.setCellValue(cell, 0, true)
            game.setCellValue(cell, 5, true)
            val entry = game.pendingEntries.single()
            takeBack()
            (entry in game.pendingEntries) shouldBe false
            game.settleEntry(entry)
            checkCounted(0)
        }
    }

    @Test
    fun `a wrong value replaced with another wrong one counts once`() {
        game.setCellValue(cell, 5, true)
        game.setCellValue(cell, 3, true)
        settleAll()
        checkCounted(1)
    }

    @Test
    fun `a slip brought back by redo or undo waits again and counts once`() {
        game.setCellValue(cell, 5, true)
        game.undo()
        game.redo()
        checkCounted(0)
        game.setCellValue(cell, 0, true)
        game.undo()
        cell.value shouldBe 5
        settleAll()
        checkCounted(1)
        game.undo()
        game.redo()
        game.pendingEntries.size shouldBe 0
        settleAll()
        checkCounted(1)
    }

    @Test
    fun `a slip redone after the puzzle was closed and opened again counts`() {
        game.setCellValue(cell, 5, true)
        game.undo()
        game.pause()
        val reopened = SudokuGame(game.originalValues, game.savedProgress).apply {
            mistakeDelay = 3.seconds
            state = SudokuGame.GAME_STATE_PLAYING
            resume()
        }
        reopened.redo()
        reopened.board.getCell(0, 2).value shouldBe 5
        reopened.pause()
        reopened.mistakeCounter shouldBe 1
    }

    @Test
    fun `entering the same wrong value again counts once`() {
        game.setCellValue(cell, 5, true)
        game.setCellValue(cell, 0, true)
        game.setCellValue(cell, 5, true)
        game.pendingEntries.size shouldBe 1
        settleAll()
        checkCounted(1)
    }

    @Test
    fun `a pause counts the mistake at once without a sound`() {
        game.setCellValue(cell, 5, true)
        game.pause()
        game.mistakeCounter shouldBe 1
        shownCount shouldBe 0
        game.resume()
        game.undo()
        game.mistakeCounter shouldBe 1
    }

    @Test
    fun `a hidden mistake shows no conflict with other values`() {
        game.isCheckIndirectErrors = false
        game.setCellValue(cell, 6, true) // conflicts with the clue in its box
        game.board.hasVisibleConflict(other, 6) shouldBe false
        game.setCellValue(other, 6, true) // the right value, conflicting only with the hidden one
        game.setCellValue(cell, 0, true)
        settleAll()
        checkCounted(0)
    }

    @Test
    fun `a slip corrected by the last move is not counted in the solved puzzle`() {
        game.board.solutionCount shouldBe 1
        game.board.cells.flatten().filter { it.value == 0 && it !== cell }.forEach { game.setCellValue(it, it.solution, true) }
        game.setCellValue(cell, 5, true)
        game.setCellValue(cell, 4, true)
        game.state shouldBe SudokuGame.GAME_STATE_COMPLETED
        checkCounted(0)
    }

    @Test
    fun `a restart forgets pending mistakes`() {
        game.setCellValue(cell, 5, true)
        game.reset()
        game.pendingEntries.size shouldBe 0
        game.board.unsettledCells shouldBe emptySet()
    }

    private fun marks(vararg digits: Int) = digits.fold(CellMarks()) { marks, digit -> marks.addNumber(digit) }

    private fun mark(marked: Cell, vararg digits: Int) = game.setCellPrimaryMarks(marked, marks(*digits), true)

    private fun reopen() = SudokuGame(game.originalValues, game.savedProgress).apply {
        mistakeDelay = 3.seconds
        state = SudokuGame.GAME_STATE_PLAYING
        resume()
    }

    @Test
    fun `pencil marks look the same for a right and a wrong value until it is settled`() {
        for ((digit, isRight) in listOf(4 to true, 1 to false)) {
            game.reset()
            game.start()
            mark(cell, 1, 2, 4)
            mark(other, 4, 6, 1)
            game.setCellSecondaryMarks(other, marks(1, 4), true)
            game.setCellValue(cell, digit, true)
            cell.primaryMarks shouldBe marks(1, 2, 4)
            other.primaryMarks shouldBe marks(1, 4, 6)

            settleAll()
            cell.primaryMarks shouldBe if (isRight) marks() else marks(1, 2, 4)
            other.primaryMarks shouldBe if (isRight) marks(1, 6) else marks(1, 4, 6)
            other.secondaryMarks shouldBe if (isRight) marks(1) else marks(1, 4)

            game.undo()
            cell.value shouldBe 0
            cell.primaryMarks shouldBe marks(1, 2, 4)
            other.primaryMarks shouldBe marks(1, 4, 6)
            other.secondaryMarks shouldBe marks(1, 4)
            game.redo()
            cell.value shouldBe digit
            other.primaryMarks shouldBe if (isRight) marks(1, 6) else marks(1, 4, 6)
        }
    }

    @Test
    fun `with removing marks off only the marks of the cell itself are removed`() {
        game.isRemoveMarksOnEntry = false
        mark(cell, 2, 4)
        mark(other, 4, 6)
        game.setCellValue(cell, 4, true)
        settleAll()
        cell.primaryMarks shouldBe marks()
        other.primaryMarks shouldBe marks(4, 6)
    }

    @Test
    fun `moves made while a value waits can be undone and redone after it is settled`() {
        val third = game.board.getCell(0, 5)
        mark(other, 4, 6)
        mark(third, 4)
        game.setCellValue(cell, 4, true)
        mark(other, 4, 6, 8) // keeps the obsolete mark
        mark(third) // only removes the obsolete mark, so nothing is left of this move
        mark(third, 8)
        game.undo() // the last move waits for redo
        settleAll()
        other.primaryMarks shouldBe marks(6, 8)
        third.primaryMarks shouldBe marks()

        game.redo()
        third.primaryMarks shouldBe marks(8)
        game.undo()
        game.undo()
        other.primaryMarks shouldBe marks(6)
        cell.value shouldBe 4
        game.undo()
        cell.value shouldBe 0
        other.primaryMarks shouldBe marks(4, 6)
        third.primaryMarks shouldBe marks(4)
        repeat(3) { game.redo() }
        other.primaryMarks shouldBe marks(6, 8)
        third.primaryMarks shouldBe marks(8)
    }

    @Test
    fun `a mark added by the player after the value stays`() {
        game.setCellValue(cell, 4, true)
        mark(other, 4)
        settleAll()
        other.primaryMarks shouldBe marks(4)
    }

    @Test
    fun `a right value redone after reopening removes the marks`() {
        mark(other, 4, 6)
        game.setCellValue(cell, 4, true)
        game.undo()
        val reopened = reopen()
        reopened.redo()
        reopened.settlePendingEntries()
        reopened.board.getCell(0, 3).primaryMarks shouldBe marks(6)
        reopened.mistakeCounter shouldBe 0
    }

    @Test
    fun `a value saved before it was settled waits again after reopening`() {
        game.setCellValue(cell, 5, true)
        val reopened = reopen()
        reopened.pendingEntries.size shouldBe 1
        reopened.settlePendingEntries()
        reopened.mistakeCounter shouldBe 1
    }

    @Test
    fun `the signal for a finished digit comes after the delay`() {
        val finished = mutableListOf<Int>()
        game.onDigitFinishedManuallyListener = { finished += it }
        game.board.solutionCount
        game.board.cells.flatten().filter { it.value == 0 && it.solution == 8 }.forEach { game.setCellValue(it, 8, true) }
        finished.size shouldBe 0
        game.pendingEntries.dropLast(1).forEach { game.settleEntry(it) }
        finished.toSet() shouldBe setOf(8)
    }

    @Test
    fun `values are settled at once when mistakes are not shown`() {
        game.isCheckDirectErrors = false
        game.isCheckIndirectErrors = false
        game.setCellValue(cell, 5, true)
        game.pendingEntries.size shouldBe 0
    }
}
