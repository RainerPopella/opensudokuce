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

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SetCellValuePencilMarksTest {

    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Test
    fun `should clear all primary pencil marks when value is entered with remove marks enabled`() {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = true

        val cell = game.board.getCell(0, 2)
        cell.value shouldBe 0

        // Add primary pencil marks to cell (0, 2)
        game.setCellPrimaryMarks(cell, CellMarks().addNumber(1).addNumber(2).addNumber(4), true)
        cell.primaryMarks.marksValues shouldBe listOf(1, 2, 4)

        // Enter value 4
        game.setCellValue(cell, 4, true)
        cell.value shouldBe 4
        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()

        // Undo move should restore primary marks
        game.undo()
        cell.value shouldBe 0
        cell.primaryMarks.marksValues shouldBe listOf(1, 2, 4)
    }

    @Test
    fun `should clear all secondary pencil marks when value is entered with remove marks enabled`() {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = true

        val cell = game.board.getCell(0, 2)
        cell.value shouldBe 0

        // Add secondary pencil marks to cell (0, 2)
        game.setCellSecondaryMarks(cell, CellMarks().addNumber(3).addNumber(7), true)
        cell.secondaryMarks.marksValues shouldBe listOf(3, 7)

        // Enter value 4
        game.setCellValue(cell, 4, true)
        cell.value shouldBe 4
        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()

        // Undo move should restore secondary marks
        game.undo()
        cell.value shouldBe 0
        cell.secondaryMarks.marksValues shouldBe listOf(3, 7)
    }

    @Test
    fun `should clear both primary and secondary pencil marks when value is entered`() {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = true

        val cell = game.board.getCell(0, 2)
        cell.value shouldBe 0

        // Add both primary and secondary pencil marks to cell (0, 2)
        game.setCellPrimaryMarks(cell, CellMarks().addNumber(1).addNumber(2), true)
        game.setCellSecondaryMarks(cell, CellMarks().addNumber(4).addNumber(6), true)
        cell.primaryMarks.marksValues shouldBe listOf(1, 2)
        cell.secondaryMarks.marksValues shouldBe listOf(4, 6)

        // Enter value 4
        game.setCellValue(cell, 4, true)
        cell.value shouldBe 4
        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()

        // Undo restores both sets of pencil marks
        game.undo()
        cell.value shouldBe 0
        cell.primaryMarks.marksValues shouldBe listOf(1, 2)
        cell.secondaryMarks.marksValues shouldBe listOf(4, 6)
    }

    @Test
    fun `should clear pencil marks when value is entered with remove marks disabled`() {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = false

        val cell = game.board.getCell(0, 2)
        cell.value shouldBe 0

        // Add primary and secondary marks
        game.setCellPrimaryMarks(cell, CellMarks().addNumber(1).addNumber(4), true)
        game.setCellSecondaryMarks(cell, CellMarks().addNumber(2).addNumber(6), true)

        // Peer cell in same row has mark 4
        val peerCell = game.board.getCell(0, 3)
        game.setCellPrimaryMarks(peerCell, CellMarks().addNumber(4).addNumber(7), true)

        // Enter value 4 into cell (0, 2)
        game.setCellValue(cell, 4, true)
        cell.value shouldBe 4
        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()

        // Since removeMarksOnEntry is false, peerCell still has mark 4
        peerCell.primaryMarks.hasNumber(4).shouldBeTrue()

        // Undo move restores cell's marks
        game.undo()
        cell.value shouldBe 0
        cell.primaryMarks.marksValues shouldBe listOf(1, 4)
        cell.secondaryMarks.marksValues shouldBe listOf(2, 6)
    }

    @Test
    fun `should roundtrip serialize and deserialize command stack restoring pencil marks on undo`() {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = false

        val cell = game.board.getCell(0, 2)
        game.setCellPrimaryMarks(cell, CellMarks().addNumber(1).addNumber(4), true)
        game.setCellSecondaryMarks(cell, CellMarks().addNumber(2), true)

        game.setCellValue(cell, 4, true)
        cell.value shouldBe 4
        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()

        val serializedStack = game.commandStack.serialize()
        serializedStack.isNotEmpty().shouldBeTrue()

        // Deserialize stack into a new game with same initial board state
        val game2 = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 }, serializedStack)
        val cell2 = game2.board.getCell(0, 2)
        // Set cell2 to the current board state (value 4, empty marks)
        cell2.value = 4
        cell2.primaryMarks = CellMarks.EMPTY
        cell2.secondaryMarks = CellMarks.EMPTY

        // Undo the setCellValue command
        game2.undo()
        cell2.value shouldBe 0
        cell2.primaryMarks.marksValues shouldBe listOf(1, 4)
        cell2.secondaryMarks.marksValues shouldBe listOf(2)
    }

    private fun gameWithMarks(): SudokuGame {
        val game = SudokuGame({ SudokuBoard.fromString(puzzle, false) to SudokuBoard.DATA_VERSION_5 })
        game.isRemoveMarksOnEntry = true
        game.setCellPrimaryMarks(game.board.getCell(0, 2), CellMarks().addNumber(1).addNumber(4), true)
        game.setCellSecondaryMarks(game.board.getCell(0, 2), CellMarks().addNumber(2), true)
        game.setCellPrimaryMarks(game.board.getCell(0, 3), CellMarks().addNumber(1).addNumber(6), true)
        return game
    }

    @Test
    fun `a value shown as a mistake keeps all pencil marks`() {
        val game = gameWithMarks()
        game.isCheckDirectErrors = true
        game.isCheckIndirectErrors = true
        val cell = game.board.getCell(0, 2)

        game.setCellValue(cell, 1, true) // the solution is 4

        cell.primaryMarks.marksValues shouldBe listOf(1, 4)
        cell.secondaryMarks.marksValues shouldBe listOf(2)
        game.board.getCell(0, 3).primaryMarks.marksValues shouldBe listOf(1, 6)
        game.setCellValue(cell, 0, true)
        cell.primaryMarks.marksValues shouldBe listOf(1, 4)
    }

    @Test
    fun `a value breaking the rules keeps all pencil marks when conflicts are shown`() {
        val game = gameWithMarks()
        game.isCheckDirectErrors = true
        game.isCheckIndirectErrors = false
        val cell = game.board.getCell(0, 2)

        game.setCellValue(cell, 5, true) // 5 is already in the row

        cell.primaryMarks.marksValues shouldBe listOf(1, 4)
        game.board.getCell(0, 3).primaryMarks.marksValues shouldBe listOf(1, 6)
    }

    @Test
    fun `a wrong value that is not shown as a mistake removes pencil marks`() {
        val game = gameWithMarks()
        game.isCheckDirectErrors = true
        game.isCheckIndirectErrors = false
        val cell = game.board.getCell(0, 2)

        game.setCellValue(cell, 1, true) // wrong, but breaks no rule

        cell.primaryMarks.isEmpty.shouldBeTrue()
        cell.secondaryMarks.isEmpty.shouldBeTrue()
        game.board.getCell(0, 3).primaryMarks.marksValues shouldBe listOf(6)
    }
}
