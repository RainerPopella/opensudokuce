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

import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.command.AbstractCommand
import io.github.opensudokuce.game.command.ClearAllColorsCommand
import io.github.opensudokuce.game.command.ClearAllMarksCommand
import io.github.opensudokuce.game.command.ClearAllPrimaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllSecondaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllValuesCommand
import io.github.opensudokuce.game.command.CommandStack
import io.github.opensudokuce.game.command.EditCellPrimaryMarksCommand
import io.github.opensudokuce.game.command.EditCellSecondaryMarksCommand
import io.github.opensudokuce.game.command.FillInMarksCommand
import io.github.opensudokuce.game.command.FillInMarksWithAllValuesCommand
import io.github.opensudokuce.game.command.SetCellColorCommand
import io.github.opensudokuce.game.command.SetCellValueAndRemoveMarksCommand
import io.github.opensudokuce.game.command.SetCellValueCommand
import kotlin.random.Random
import kotlin.test.Test

class TextHistoryConversionTest {
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    private fun copy(board: SudokuBoard) = SudokuBoard.deserialize(board.serialize(), board.isEditMode).first

    private fun textHistory(board: SudokuBoard, text: String, dataVersion: Int = SudokuBoard.CURRENT_DATA_VERSION) =
        CommandStack(board).apply { deserialize(text, dataVersion) }

    /** Checks that undoing the converted history shows the same boards as undoing the text one, and redo goes all the way back. */
    private fun checkConversion(finalBoard: SudokuBoard, text: String, dataVersion: Int = SudokuBoard.CURRENT_DATA_VERSION): HistoryData {
        val textBoard = copy(finalBoard)
        val stack = textHistory(textBoard, text, dataVersion)
        val newBoard = copy(finalBoard)
        val converted = textHistory(newBoard, text, dataVersion).toHistoryData()
        newBoard.serialize() shouldBe finalBoard.serialize() // converting does not touch the board
        HistoryCodec.decode(HistoryCodec.encode(converted), 81, 9) shouldBe converted
        val history = MoveHistory(newBoard, converted)

        val textBoards = mutableListOf(textBoard.serialize())
        while (!stack.isEmpty) {
            stack.undo()
            // An action that changed nothing can be undone in the text history, and is left out of the new one.
            if (textBoard.serialize() != textBoards.last()) textBoards.add(textBoard.serialize())
        }
        val newBoards = mutableListOf(newBoard.serialize())
        while (history.canUndo) {
            history.undo()
            newBoards.add(newBoard.serialize())
        }
        newBoards shouldBe textBoards

        for (board in textBoards.reversed().drop(1)) {
            history.redo()
            newBoard.serialize() shouldBe board
        }
        history.canRedo shouldBe false
        return converted
    }

    /** A game whose moves are kept in a text history, as in older versions of the app. */
    private inner class TextGame(val random: Random = Random(0)) {
        val board = SudokuBoard.fromString(puzzle, false)
        val stack = CommandStack(board)
        val cells = board.cells.flatten()
        val text get() = stack.serialize()

        fun execute(command: AbstractCommand) = stack.execute(command, true)

        fun setValue(row: Int, column: Int, value: Int) = execute(SetCellValueAndRemoveMarksCommand(board.getCell(row, column), value))

        fun randomValueCommand(cell: Cell, value: Int): AbstractCommand = when (random.nextInt(4)) {
            0 -> SetCellValueCommand(cell, value)
            1 -> SetCellValueCommand(cell, value, isKeepingMarks = true)
            else -> SetCellValueAndRemoveMarksCommand(cell, value)
        }

        fun playRandomly(moves: Int) = repeat(moves) {
            val cell = cells.random(random)
            val marks = CellMarks(random.nextInt(512))
            when (random.nextInt(40)) {
                in 0..15 -> if (cell.isEditable) execute(randomValueCommand(cell, random.nextInt(10)))
                in 16..21 -> if (cell.isEditable) execute(EditCellPrimaryMarksCommand(cell, marks))
                in 22..25 -> if (cell.isEditable) execute(EditCellSecondaryMarksCommand(cell, marks))
                in 26..29 -> execute(SetCellColorCommand(cell, random.nextInt(10)))
                30 -> execute(ClearAllMarksCommand())
                31 -> execute(ClearAllPrimaryMarksCommand())
                32 -> execute(ClearAllSecondaryMarksCommand())
                33 -> execute(ClearAllColorsCommand())
                34 -> execute(ClearAllValuesCommand())
                35 -> execute(FillInMarksCommand())
                36 -> execute(FillInMarksWithAllValuesCommand())
                37 -> stack.setCheckpoint()
                else -> stack.undo()
            }
        }
    }

    @Test
    fun `random games undo to the same boards`() {
        repeat(40) { seed ->
            val game = TextGame(Random(seed))
            game.playRandomly(150)
            checkConversion(game.board, game.text).records.size shouldBeGreaterThan 20
        }
    }

    @Test
    fun `random games record the same changes as their converted text history`() {
        repeat(20) { seed ->
            // The text history does not store the color a cell had before, so colors are left out here.
            val random = Random(seed)
            val game = TextGame(random)
            val history = MoveHistory(game.board)
            repeat(150) {
                val cell = game.cells.filter { it.isEditable }.random(random)
                when (random.nextInt(8)) {
                    0 -> history.record { game.execute(FillInMarksCommand()) }
                    1, 2 -> CellMarks(random.nextInt(512)).let { marks -> history.record(cell) { game.execute(EditCellPrimaryMarksCommand(cell, marks)) } }
                    3 -> {
                        game.stack.setCheckpoint()
                        history.setCheckpoint()
                    }
                    else -> game.randomValueCommand(cell, random.nextInt(10)).let { command -> history.record(cell) { game.execute(command) } }
                }
            }
            textHistory(copy(game.board), game.text).toHistoryData() shouldBe history.data
        }
    }

    @Test
    fun `checkpoints keep their places`() {
        val game = TextGame()
        game.setValue(0, 2, 4)
        game.stack.setCheckpoint()
        game.setValue(0, 3, 6)
        game.setValue(0, 5, 8)

        val history = checkConversion(game.board, game.text)
        history.records.map { it is HistoryCheckpoint } shouldBe listOf(false, true, false, false)
        history.position shouldBe 4
        (history.records[2] as HistoryAction).focusCell shouldBe 3
    }

    @Test
    fun `history saved with the marks of all 81 cells is converted to changes only`() {
        val board = SudokuBoard.fromString(puzzle, false)
        board.fillInPrimaryMarks()
        val text = buildString {
            append("2|c0|c6|81|")
            board.cells.flatten().forEach { append("${it.rowIndex}|${it.columnIndex}|${it.primaryMarks.binaryValue}|") }
            append("81|")
            board.cells.flatten().forEach { append("${it.rowIndex}|${it.columnIndex}|0|") }
            append("0|2|4|0|")
        }
        val cell = board.getCell(0, 2)
        board.removeMarksForChangedCell(cell, 4)
        cell.primaryMarks = CellMarks.EMPTY
        cell.value = 4

        val action = checkConversion(board, text).records.single() as HistoryAction
        action.focusCell shouldBe 2
        action.changes.filter { it.field == CellField.VALUE } shouldBe listOf(CellChange(CellField.VALUE, 2, 0, 4))
        action.changes.filter { it.field == CellField.PRIMARY_MARKS } shouldHaveSize 13 // every cell that lost a mark
        action.changes.none { it.old == it.new }.shouldBeTrue()
    }

    @Test
    fun `history of older board data without action markers is converted`() {
        val board = SudokuBoard.fromString(puzzle, false)
        board.getCell(0, 2).value = 4
        board.getCell(0, 3).value = 6
        val history = checkConversion(board, "3|c4|0|2|4|0|c5|c4|0|3|6|0|", SudokuBoard.DATA_VERSION_3)
        history.records.map { it is HistoryCheckpoint } shouldBe listOf(false, true, false)
    }

    /** The boards seen while undoing all moves of [text], from [finalBoard] on: value, primary and secondary marks of the cells in [watched]. */
    private fun undoneCells(finalBoard: SudokuBoard, text: String, vararg watched: Cell): List<List<String>> {
        val history = MoveHistory(finalBoard, textHistory(finalBoard, text).toHistoryData())
        fun watchedCells() = watched.map { "${it.value} ${it.primaryMarks.binaryValue} ${it.secondaryMarks.binaryValue}" }
        return buildList {
            add(watchedCells())
            while (history.canUndo) {
                history.undo()
                add(watchedCells())
            }
        }
    }

    @Test
    fun `branches and moves to redo after the last move are left out`() {
        // Written by the original Open Sudoku 5.1.3: a checkpoint with a branch that holds two branches itself, then two moves to redo.
        val moves = "9|c0|c2|0|3|34|0|c0|c8|0|3|32|0|c0|c4|0|2|4|0|c5|c0|c4|0|3|6|0|"
        val branches = "1|6|0|2|1|1|3|c0|c4|0|3|6|0|c5|1|2|0|3|2|1|2|c0|c4|0|5|1|0|0|2|2|c0|c4|0|5|8|0|0|"
        val redo = "2|2|c0|c9|0|5|2|2|c0|c4|0|5|8|0|"
        for (rest in listOf("", branches, branches + redo, "0|$redo", "1|-1|0|3|0|")) {
            val board = SudokuBoard.fromString(puzzle, false)
            val first = board.getCell(0, 2).apply { value = 4 }
            val second = board.getCell(0, 3).apply {
                value = 6
                primaryMarks = CellMarks(34)
                secondaryMarks = CellMarks(32)
            }
            undoneCells(board, moves + rest, first, second) shouldBe listOf(
                listOf("4 0 0", "6 34 32"),
                listOf("4 0 0", "0 34 32"),
                listOf("0 0 0", "0 34 32"),
                listOf("0 0 0", "0 34 0"),
                listOf("0 0 0", "0 0 0")
            )
        }
    }

    @Test
    fun `history with only moves to redo has nothing to undo`() {
        val board = SudokuBoard.fromString(puzzle, false)
        textHistory(board, "0|0|1|2|c0|c6|0|0|0|2|4|0|").toHistoryData().records shouldHaveSize 0
    }

    @Test
    fun `old marks written with a value come back`() {
        for ((marks, undone) in listOf("34|32|" to "0 34 32", "34|" to "0 34 0", "" to "0 0 0")) {
            val board = SudokuBoard.fromString(puzzle, false)
            val cell = board.getCell(0, 2).apply { value = 4 }
            val other = board.getCell(0, 3).apply { value = 6 }
            val last = "2|c0|c4|0|2|4|0|$marks"
            val followed = "4|c0|c4|0|2|4|0|${marks}c0|c4|0|3|6|0|"
            undoneCells(board, last, cell).last() shouldBe listOf(undone)
            cell.primaryMarks = CellMarks.EMPTY
            cell.secondaryMarks = CellMarks.EMPTY
            cell.value = 4
            undoneCells(board, followed, cell, other).last() shouldBe listOf(undone, "0 0 0")
        }
    }

    @Test
    fun `damaged history keeps the newest moves`() {
        val board = SudokuBoard.fromString(puzzle, false)
        board.getCell(0, 2).value = 4
        // The first move is in a cell outside the board.
        val stack = textHistory(board, "4|c0|c4|9|9|1|0|0|0|c0|c4|0|2|4|0|0|0|")
        stack.toHistoryData().records shouldBe listOf(HistoryAction.of(2, listOf(CellChange(CellField.VALUE, 2, 0, 4))))
    }

    @Test
    fun `whole game takes less space than its text`() {
        val game = TextGame()
        game.board.solutionCount shouldBe 1
        game.execute(FillInMarksCommand())
        var largestState = 0
        for (cell in game.cells.filter { it.isEditable }) {
            game.setValue(cell.rowIndex, cell.columnIndex, cell.solution)
            largestState = maxOf(largestState, BoardStateCodec.encode(BoardState.of(game.board), 9)!!.size)
        }
        val text = game.text
        val history = checkConversion(game.board, text)
        val size = HistoryCodec.encode(history)!!.size

        (history.records.size == 52).shouldBeTrue()
        size shouldBeLessThan text.length * 2 / 3
        largestState shouldBeLessThan 145
    }
}
