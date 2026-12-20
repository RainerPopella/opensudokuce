/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.game.command

import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.StringTokenizer
import io.github.opensudokuce.game.state.HistoryAction
import io.github.opensudokuce.game.state.HistoryCheckpoint
import io.github.opensudokuce.game.state.HistoryData
import io.github.opensudokuce.game.state.HistoryRecord
import io.github.opensudokuce.game.state.MoveHistory

/**
 * Undo history in the text form that XML files use. The app only reads it, converting it with [toHistoryData];
 * playing and writing the text are there for the tests of that conversion.
 */
class CommandStack(private val board: SudokuBoard) {

    private val commandStack = ArrayDeque<AbstractCommand>()
    var isEmpty = true // true if no commands are recorded on this CommandStack
        private set

    fun serialize(): String {
        val sb = StringBuilder()
        serialize(sb)
        return "$sb"
    }

    fun serialize(data: StringBuilder) {
        data.append(commandStack.size).append("|")
        commandStack.forEach { it.serialize(data) }
    }

    fun execute(command: AbstractCommand, isManual: Boolean) {
        board.beginBatchUpdate()
        if (isManual) {
            push(ManualActionCommand())
        }
        push(command)
        command.execute()
        board.endBatchUpdate()
    }

    fun undo(): Cell? {
        if (isEmpty) {
            return null
        }

        board.beginBatchUpdate()
        var lastCommand: AbstractCommand
        var cellUndone: Cell? = null

        do {
            lastCommand = pop()
            if (lastCommand !is ManualActionCommand && lastCommand !is CheckpointCommand) {
                cellUndone = lastCommand.undo()
            }
        } while (!isEmpty && lastCommand !is ManualActionCommand)

        board.endBatchUpdate()
        board.validateAllCells()
        return cellUndone
    }

    fun setCheckpoint() {
        if (!isEmpty && commandStack.lastOrNull() is CheckpointCommand) return // the checkpoint is already there
        push(CheckpointCommand())
    }

    private fun push(command: AbstractCommand) {
        if (command is AbstractCellCommand) {
            command.cells = board
        }
        commandStack.addLast(command)
        if (command !is CheckpointCommand) {
            isEmpty = false
        }
    }

    private fun pop(): AbstractCommand {
        val lastCommand = commandStack.removeLast()
        isEmpty = commandStack.isEmpty()
        return lastCommand
    }

    fun deserialize(data: String?, dataVersion: Int) {
        if (data == null || data == "") {
            return
        }
        val st = StringTokenizer(data, "|")
        clean()
        val stackSize = st.nextToken().toInt()
        (0..<stackSize).forEach { i ->
            val command: AbstractCommand = AbstractCommand.deserialize(st, dataVersion)
            if (dataVersion < SudokuBoard.DATA_VERSION_4 && command !is ManualActionCommand) {
                push(ManualActionCommand())
            }
            push(command)
        }
    }

    /**
     * Converts this history to the new form by undoing it on a copy of the board and comparing the board before and after
     * each action, so undoing the result gives exactly the same boards. Actions that changed nothing are left out.
     * If the history turns out to be damaged, the actions made after the damaged one are kept.
     */
    fun toHistoryData(): HistoryData {
        val scratch = SudokuBoard.deserialize(board.serialize(), board.isEditMode).first
        val cellCommands = commandStack.filterIsInstance<AbstractCellCommand>()
        cellCommands.forEach { it.cells = scratch }
        val newestFirst = ArrayList<HistoryRecord>()
        var after = MoveHistory.snapshot(scratch)
        var focusCell: Cell? = null

        fun finishAction() {
            val before = MoveHistory.snapshot(scratch)
            val changes = MoveHistory.changesBetween(before, after)
            if (changes.isNotEmpty()) {
                newestFirst.add(HistoryAction.of(focusCell?.let { it.rowIndex * SudokuBoard.SUDOKU_SIZE + it.columnIndex }, changes))
            }
            after = before
            focusCell = null
        }

        try {
            for (command in commandStack.asReversed()) {
                when (command) {
                    is ManualActionCommand -> finishAction()
                    is CheckpointCommand -> {
                        finishAction()
                        if (newestFirst.lastOrNull() !is HistoryCheckpoint) newestFirst.add(HistoryCheckpoint)
                    }
                    else -> {
                        if (focusCell == null) focusCell = command.focusCell
                        command.undo()
                    }
                }
            }
            finishAction()
        } catch (_: Exception) {
            // The records made so far are correct.
        } finally {
            cellCommands.forEach { it.cells = board }
        }
        return HistoryData(newestFirst.reversed(), newestFirst.size)
    }

    fun clean() {
        commandStack.clear()
        isEmpty = true
    }
}
