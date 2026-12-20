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
import io.github.opensudokuce.game.StringTokenizer

/**
 * Generic interface for command in application.
 */
abstract class AbstractCommand {
    protected open fun deserialize(data: StringTokenizer, dataVersion: Int) {}
    open fun serialize(data: StringBuilder) {
        val cmdLongName = commandClass
        for (cmdDef in commands) {
            if (cmdDef.longName == cmdLongName) {
                data.append(cmdDef.shortName)
                    .append("|")
                return
            }
        }
        throw IllegalArgumentException("Unknown command class '$cmdLongName'.")
    }

    private val commandClass: String
        get() = this::class.simpleName ?: ""

    /**
     * Executes the command.
     */
    abstract fun execute()

    /**
     * Undo this command.
     */
    abstract fun undo(): Cell?

    /** The cell in which the player made this command, or null for a command on the whole board. */
    open val focusCell: Cell? get() = null

    private interface CommandCreatorFunction {
        fun create(): AbstractCommand
    }

    private class CommandDef(var longName: String, var shortName: String, var creator: CommandCreatorFunction) {
        fun create(): AbstractCommand = creator.create()
    }

    companion object {
        private val commands = arrayOf(
            CommandDef(ManualActionCommand::class.simpleName ?: "ManualActionCommand", "c0",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ManualActionCommand()
                }),
            CommandDef(ClearAllMarksCommand::class.simpleName ?: "ClearAllMarksCommand", "c1",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ClearAllMarksCommand()
                }),
            CommandDef(EditCellPrimaryMarksCommand::class.simpleName ?: "EditCellPrimaryMarksCommand", "c2",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = EditCellPrimaryMarksCommand()
                }),
            CommandDef(FillInMarksCommand::class.simpleName ?: "FillInMarksCommand", "c3",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = FillInMarksCommand()
                }),
            CommandDef(SetCellValueCommand::class.simpleName ?: "SetCellValueCommand", "c4",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = SetCellValueCommand()
                }),
            CommandDef(CheckpointCommand::class.simpleName ?: "CheckpointCommand", "c5",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = CheckpointCommand()
                }),
            CommandDef(SetCellValueAndRemoveMarksCommand::class.simpleName ?: "SetCellValueAndRemoveMarksCommand", "c6",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = SetCellValueAndRemoveMarksCommand()
                }),
            CommandDef(FillInMarksWithAllValuesCommand::class.simpleName ?: "FillInMarksWithAllValuesCommand", "c7",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = FillInMarksWithAllValuesCommand()
                }),
            CommandDef(EditCellSecondaryMarksCommand::class.simpleName ?: "EditCellSecondaryMarksCommand", "c8",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = EditCellSecondaryMarksCommand()
                }),
            CommandDef(SetCellColorCommand::class.simpleName ?: "SetCellColorCommand", "c9",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = SetCellColorCommand()
                }),
            CommandDef(ClearAllPrimaryMarksCommand::class.simpleName ?: "ClearAllPrimaryMarksCommand", "c10",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ClearAllPrimaryMarksCommand()
                }),
            CommandDef(ClearAllSecondaryMarksCommand::class.simpleName ?: "ClearAllSecondaryMarksCommand", "c11",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ClearAllSecondaryMarksCommand()
                }),
            CommandDef(ClearAllColorsCommand::class.simpleName ?: "ClearAllColorsCommand", "c12",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ClearAllColorsCommand()
                }),
            CommandDef(ClearAllValuesCommand::class.simpleName ?: "ClearAllValuesCommand", "c13",
                object : CommandCreatorFunction {
                    override fun create(): AbstractCommand = ClearAllValuesCommand()
                })
        )

        fun deserialize(data: StringTokenizer, dataVersion: Int): AbstractCommand {
            val cmdShortName = data.nextToken()
            for (cmdDef in commands) {
                if (cmdDef.shortName == cmdShortName) {
                    val cmd = cmdDef.create()
                    cmd.deserialize(data, dataVersion)
                    return cmd
                }
            }
            throw IllegalArgumentException("Unknown command class '$cmdShortName'.")
        }
    }
}
