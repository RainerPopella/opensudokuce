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

import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.command.AbstractCommand
import io.github.opensudokuce.game.command.CommandStack
import io.github.opensudokuce.game.command.EditCellPrimaryMarksCommand
import io.github.opensudokuce.game.command.FillInMarksCommand
import io.github.opensudokuce.game.command.FillInMarksWithAllValuesCommand
import io.github.opensudokuce.game.command.SetCellValueAndRemoveMarksCommand
import kotlin.test.Test

/**
 * Commands that change pencil marks in many cells store the previous marks of the changed cells only (issue #260).
 */
class MultiMarksCommandStorageTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private val solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"

    private fun marks(vararg digits: Int) = CellMarks.fromIntArray(digits.toTypedArray())

    /** Board with primary marks on 3 cells, as in the documented example. */
    private fun exampleBoard(): SudokuBoard {
        val board = SudokuBoard.fromString(puzzle, false)
        board.getCell(0, 2).primaryMarks = marks(1, 2, 4)
        board.getCell(0, 3).primaryMarks = marks(1, 2, 4)
        board.getCell(1, 1).primaryMarks = marks(4, 6)
        return board
    }

    /** Board with filled-in primary marks, some secondary marks and colors. */
    private fun markedBoard(): SudokuBoard {
        val board = SudokuBoard.fromString(puzzle, false)
        board.fillInPrimaryMarks()
        board.getCell(0, 5).secondaryMarks = marks(1, 4)
        board.getCell(2, 0).secondaryMarks = marks(4, 7)
        board.getCell(4, 4).secondaryMarks = marks(5)
        board.getCell(0, 7).color = 3
        return board
    }

    private fun undoAll(stack: CommandStack) {
        while (!stack.isEmpty) stack.undo()
    }

    @Test
    fun `value entry stores only the cells whose marks changed`() {
        val board = exampleBoard()
        val stack = CommandStack(board)

        stack.execute(SetCellValueAndRemoveMarksCommand(board.getCell(0, 2), 4), true)

        stack.serialize() shouldBe "2|c0|c6|3|0|2|11|0|3|11|1|1|40|0|0|2|4|0|"
        board.getCell(0, 2).primaryMarks shouldBe CellMarks.EMPTY
        board.getCell(0, 3).primaryMarks shouldBe marks(1, 2)
        board.getCell(1, 1).primaryMarks shouldBe marks(6)
    }

    @Test
    fun `undo restores the whole board for each multi-marks command`() {
        val commands: List<(SudokuBoard) -> AbstractCommand> = listOf(
            { SetCellValueAndRemoveMarksCommand(it.getCell(0, 2), 4) },
            { FillInMarksCommand() },
            { FillInMarksWithAllValuesCommand() },
        )
        for (createCommand in commands) {
            val board = markedBoard()
            val before = board.serialize()
            val stack = CommandStack(board)

            stack.execute(createCommand(board), true)
            stack.undo()

            board.serialize() shouldBe before
        }
    }

    @Test
    fun `deserialized stack undoes a whole game back to the start`() {
        val board = markedBoard()
        val before = board.serialize()
        val stack = CommandStack(board)
        stack.execute(FillInMarksCommand(), true)
        playToSolution(board, stack)

        val restored = CommandStack(board)
        restored.deserialize(stack.serialize(), SudokuBoard.DATA_VERSION_5)
        undoAll(restored)

        board.serialize() shouldBe before
    }

    @Test
    fun `stack of a whole game stays small`() {
        val board = SudokuBoard.fromString(puzzle, false)
        val stack = CommandStack(board)
        stack.execute(FillInMarksCommand(), true)
        playToSolution(board, stack)

        // The format that stored all 81 cells per command took about 52 KB for this game.
        stack.serialize().length shouldBeLessThan 3000
    }

    @Test
    fun `stack that stores all 81 cells still loads and undoes`() {
        val board = markedBoard()
        val before = board.serialize()
        val cell = board.getCell(0, 2)
        val legacyStack = StringBuilder().apply {
            append("2|c0|c6|81|")
            board.cells.forEach { row -> row.forEach { append("${it.rowIndex}|${it.columnIndex}|"); it.primaryMarks.serialize(this) } }
            append("81|")
            board.cells.forEach { row -> row.forEach { append("${it.rowIndex}|${it.columnIndex}|"); it.secondaryMarks.serialize(this) } }
            append("0|2|4|0|")
        }.toString()
        board.removeMarksForChangedCell(cell, 4)
        cell.primaryMarks = CellMarks.EMPTY
        cell.secondaryMarks = CellMarks.EMPTY
        cell.value = 4

        val stack = CommandStack(board)
        stack.deserialize(legacyStack, SudokuBoard.DATA_VERSION_5)
        stack.undo()

        board.serialize() shouldBe before
    }

    @Test
    fun `loading a stack that stores all 81 cells keeps only changed cells`() {
        // Same game played with the current commands, for the expected compact history.
        val compactBoard = markedBoard()
        val compactStack = CommandStack(compactBoard)
        compactStack.execute(FillInMarksCommand(), true)
        compactStack.execute(EditCellPrimaryMarksCommand(compactBoard.getCell(0, 2), marks(4)), true)
        playToSolution(compactBoard, compactStack)

        val board = markedBoard()
        val before = board.serialize()
        val legacyStack = playLegacyGame(board)

        val stack = CommandStack(board)
        stack.deserialize(legacyStack, SudokuBoard.DATA_VERSION_5)

        stack.serialize() shouldBe compactStack.serialize()
        board.serialize() shouldBe compactBoard.serialize() // loading does not change the board
        undoAll(stack)
        board.serialize() shouldBe before
    }

    @Test
    fun `loading a compact stack leaves it unchanged`() {
        val board = markedBoard()
        val stack = CommandStack(board)
        stack.execute(FillInMarksCommand(), true)
        playToSolution(board, stack)
        val serialized = stack.serialize()

        val restored = CommandStack(board)
        restored.deserialize(serialized, SudokuBoard.DATA_VERSION_5)

        restored.serialize() shouldBe serialized
    }

    /** Builds a history the way it was saved before issue #260 (marks of all 81 cells) while playing the moves on [board]. */
    private fun playLegacyGame(board: SudokuBoard): String {
        val commands = StringBuilder()
        var count = 0
        fun appendAllMarks() {
            commands.append("81|")
            board.cells.forEach { row -> row.forEach { commands.append("${it.rowIndex}|${it.columnIndex}|"); it.primaryMarks.serialize(commands) } }
            commands.append("81|")
            board.cells.forEach { row -> row.forEach { commands.append("${it.rowIndex}|${it.columnIndex}|"); it.secondaryMarks.serialize(commands) } }
        }

        commands.append("c0|c3|")
        appendAllMarks()
        board.fillInPrimaryMarks()
        count += 2

        val edited = board.getCell(0, 2)
        commands.append("c0|c2|0|2|")
        marks(4).serialize(commands)
        edited.primaryMarks.serialize(commands)
        edited.primaryMarks = marks(4)
        count += 2

        board.cells.forEach { row ->
            row.forEach { cell ->
                if (cell.value == 0) {
                    val digit = solution[cell.rowIndex * 9 + cell.columnIndex].digitToInt()
                    commands.append("c0|c6|")
                    appendAllMarks()
                    commands.append("${cell.rowIndex}|${cell.columnIndex}|$digit|0|")
                    board.removeMarksForChangedCell(cell, digit)
                    cell.primaryMarks = CellMarks.EMPTY
                    cell.secondaryMarks = CellMarks.EMPTY
                    cell.value = digit
                    count += 2
                }
            }
        }
        return "$count|$commands"
    }

    private fun playToSolution(board: SudokuBoard, stack: CommandStack) {
        board.cells.forEach { row ->
            row.forEach { cell ->
                if (cell.value == 0) {
                    val digit = solution[cell.rowIndex * 9 + cell.columnIndex].digitToInt()
                    stack.execute(SetCellValueAndRemoveMarksCommand(cell, digit), true)
                }
            }
        }
    }
}
