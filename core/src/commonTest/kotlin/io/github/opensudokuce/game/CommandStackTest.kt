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
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.command.CommandStack
import io.github.opensudokuce.game.command.SetCellValueCommand
import kotlin.test.Test

class CommandStackTest {

    @Test
    fun `should execute command and undo it`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)
        val stack = CommandStack(board)

        stack.isEmpty.shouldBeTrue()
        stack.undo().shouldBeNull()

        val cell02 = board.getCell(0, 2)
        cell02.value shouldBe 0

        // Execute move
        stack.execute(SetCellValueCommand(cell02, 4), true)
        stack.isEmpty.shouldBeFalse()
        cell02.value shouldBe 4

        // Undo move
        val undoneCell = stack.undo()
        undoneCell shouldBe cell02
        cell02.value shouldBe 0
        stack.isEmpty.shouldBeTrue()
    }

    @Test
    fun `should manage checkpoints correctly`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)
        val stack = CommandStack(board)

        stack.hasCheckpoint().shouldBeFalse()

        val cell02 = board.getCell(0, 2)
        val cell03 = board.getCell(0, 3)

        stack.execute(SetCellValueCommand(cell02, 4), true)
        stack.setCheckpoint()
        stack.hasCheckpoint().shouldBeTrue()

        stack.execute(SetCellValueCommand(cell03, 1), true)
        cell02.value shouldBe 4
        cell03.value shouldBe 1

        // Undo to checkpoint restores state at checkpoint
        stack.undoToCheckpoint()
        cell02.value shouldBe 4
        cell03.value shouldBe 0
        stack.hasCheckpoint().shouldBeTrue()
    }

    @Test
    fun `should roundtrip serialize and deserialize command stack`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)
        val stack = CommandStack(board)

        val cell02 = board.getCell(0, 2)
        val cell03 = board.getCell(0, 3)

        stack.execute(SetCellValueCommand(cell02, 4), true)
        stack.execute(SetCellValueCommand(cell03, 1), true)

        val serialized = stack.serialize()
        serialized.isNotEmpty().shouldBeTrue()

        // Create new stack on board and deserialize
        val newStack = CommandStack(board)
        newStack.deserialize(serialized, SudokuBoard.DATA_VERSION_5)
        newStack.isEmpty.shouldBeFalse()

        // Undo should work on deserialized stack
        val undone = newStack.undo()
        undone shouldBe cell03
        cell03.value shouldBe 0
    }
}
