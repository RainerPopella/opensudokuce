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

package io.github.opensudokuce.game.state

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import kotlin.test.Test

class MoveHistoryTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val board = SudokuBoard.fromString(puzzle, false)
    private val history = MoveHistory(board)

    private fun enter(row: Int, column: Int, digit: Int) {
        val cell = board.getCell(row, column)
        history.record(cell) {
            board.removeMarksForChangedCell(cell, digit)
            cell.primaryMarks = CellMarks.EMPTY
            cell.value = digit
        }
    }

    @Test
    fun `new history has nothing to undo or redo`() {
        history.canUndo.shouldBeFalse()
        history.canRedo.shouldBeFalse()
        history.undo().shouldBeNull()
        history.redo().shouldBeNull()
        history.lastFocusCell.shouldBeNull()
        history.undoToCheckpoint()
    }

    @Test
    fun `undo and redo restore values and marks of all changed cells`() {
        history.record { board.fillInPrimaryMarks() }
        val withMarks = board.serialize()
        enter(0, 2, 4)
        val withValue = board.serialize()

        history.undo() shouldBe board.getCell(0, 2)
        board.serialize() shouldBe withMarks
        history.redo() shouldBe board.getCell(0, 2)
        board.serialize() shouldBe withValue
        history.undo() shouldBe board.getCell(0, 2)
        history.undo().shouldBeNull() // marks filled in on the whole board
        history.canUndo.shouldBeFalse()
        board.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
    }

    @Test
    fun `new action drops undone actions`() {
        enter(0, 2, 4)
        enter(0, 3, 6)
        history.undo()
        history.undo()
        enter(0, 2, 1)

        history.canRedo.shouldBeFalse()
        history.data.records.size shouldBe 1
        history.lastFocusCell shouldBe board.getCell(0, 2)
    }

    @Test
    fun `action that changes nothing is not recorded and keeps undone actions`() {
        enter(0, 2, 4)
        history.undo()

        history.record { board.getCell(0, 2).primaryMarks = CellMarks.EMPTY }

        history.canUndo.shouldBeFalse()
        history.canRedo.shouldBeTrue()
    }

    @Test
    fun `color is restored on undo`() {
        val cell = board.getCell(0, 0)
        history.record(cell) { cell.color = 3 }
        history.record(cell) { cell.color = 7 }

        history.undo()
        cell.color shouldBe 3
        history.undo()
        cell.color shouldBe 0
        history.redo()
        history.redo()
        cell.color shouldBe 7
    }

    @Test
    fun `undo of all cleared values returns the last of them`() {
        enter(0, 2, 4)
        enter(8, 6, 1)
        history.record { board.cells.forEach { row -> row.forEach { if (it.isEditable) it.value = 0 } } }

        history.undo() shouldBe board.getCell(8, 6)
        history.redo() shouldBe board.getCell(8, 6)
        board.getCell(0, 2).value shouldBe 0
    }

    @Test
    fun `undo to checkpoint stops there and then goes to the one before`() {
        enter(0, 2, 4)
        history.setCheckpoint()
        history.setCheckpoint()
        enter(0, 3, 6)
        history.setCheckpoint()
        enter(0, 5, 8)
        enter(0, 6, 9)
        history.data.records.count { it is HistoryCheckpoint } shouldBe 2

        history.undoToCheckpoint()
        board.getCell(0, 5).value shouldBe 0
        board.getCell(0, 3).value shouldBe 6

        history.undoToCheckpoint()
        board.getCell(0, 3).value shouldBe 0
        board.getCell(0, 2).value shouldBe 4
        history.hasCheckpoint.shouldBeTrue()

        history.undoToCheckpoint()
        board.getCell(0, 2).value shouldBe 4
        history.hasCheckpoint.shouldBeFalse()

        repeat(3) { history.redo() }
        history.canRedo.shouldBeFalse()
        board.getCell(0, 6).value shouldBe 9
        history.hasCheckpoint.shouldBeTrue()
    }

    @Test
    fun `undo to the only checkpoint with no moves after it just removes it`() {
        enter(0, 2, 4)
        history.setCheckpoint()
        enter(0, 3, 6)
        history.undoToCheckpoint()

        history.undoToCheckpoint()
        history.hasCheckpoint.shouldBeFalse()
        board.getCell(0, 2).value shouldBe 4

        history.undo()
        history.redo()
        history.hasCheckpoint.shouldBeFalse()
        history.redo() shouldBe board.getCell(0, 3)
    }

    @Test
    fun `checkpoint set before any move can be removed`() {
        history.setCheckpoint()
        history.undoToCheckpoint()
        history.hasCheckpoint.shouldBeFalse()
    }

    @Test
    fun `checkpoint alone is nothing to undo`() {
        history.setCheckpoint()
        history.hasCheckpoint.shouldBeTrue()
        history.canUndo.shouldBeFalse()
        history.undo().shouldBeNull()
    }

    @Test
    fun `checkpoint set after undo keeps undone actions`() {
        enter(0, 2, 4)
        enter(0, 3, 6)
        history.undo()
        history.setCheckpoint()

        history.redo() shouldBe board.getCell(0, 3)
        history.undoToCheckpoint()
        board.getCell(0, 2).value shouldBe 4
        board.getCell(0, 3).value shouldBe 0
    }

    @Test
    fun `undo to before the first mistake`() {
        board.solutionCount shouldBe 1
        enter(0, 2, 4)
        enter(0, 3, 1) // the solution has 6
        enter(0, 5, 8)

        history.undoToSolvableState()

        board.getCell(0, 2).value shouldBe 4
        board.getCell(0, 3).value shouldBe 0
        board.getCell(0, 5).value shouldBe 0
        history.canRedo.shouldBeTrue()
    }

    @Test
    fun `cells stay editable only while empty in the editor`() {
        val editorBoard = SudokuBoard.createEmpty(true)
        val editorHistory = MoveHistory(editorBoard)
        val cell = editorBoard.getCell(4, 4)
        editorHistory.record(cell) { cell.value = 5 }
        cell.isEditable = false

        editorHistory.undo()
        cell.isEditable.shouldBeTrue()
        editorHistory.redo()
        cell.isEditable.shouldBeFalse()
    }

    @Test
    fun `stored history goes on where it was left`() {
        enter(0, 2, 4)
        enter(0, 3, 6)
        history.undo()
        val bytes = HistoryCodec.encode(history.data)

        val sameBoard = SudokuBoard.deserialize(board.serialize(), false).first
        val restored = MoveHistory(sameBoard, HistoryCodec.decode(bytes, 81, 9))
        restored.redo() shouldBe sameBoard.getCell(0, 3)
        sameBoard.getCell(0, 3).value shouldBe 6
        restored.undo()
        restored.undo()
        sameBoard.serialize() shouldBe SudokuBoard.fromString(puzzle, false).serialize()
    }
}
