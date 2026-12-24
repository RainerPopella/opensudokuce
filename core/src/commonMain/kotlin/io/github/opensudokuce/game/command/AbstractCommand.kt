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
import kotlin.reflect.KClass

/**
 * Generic interface for command in application.
 */
abstract class AbstractCommand {
    protected open fun deserialize(data: StringTokenizer, dataVersion: Int) {}
    open fun serialize(data: StringBuilder) {
        val type = commandTypes.find { it.commandClass == this::class }
        requireNotNull(type) { "Unknown command class '${this::class.simpleName}'." }
        data.append(type.code).append("|")
    }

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

    /** A kind of command and its [code] in the text form, which must never change. */
    private class CommandType(val code: String, val commandClass: KClass<out AbstractCommand>, val create: () -> AbstractCommand)

    companion object {
        private inline fun <reified T : AbstractCommand> type(code: String, noinline create: () -> T) =
            CommandType(code, T::class, create)

        private val commandTypes = listOf(
            type("c0") { ManualActionCommand() },
            type("c1") { ClearAllMarksCommand() },
            type("c2") { EditCellPrimaryMarksCommand() },
            type("c3") { FillInMarksCommand() },
            type("c4") { SetCellValueCommand() },
            type("c5") { CheckpointCommand() },
            type("c6") { SetCellValueAndRemoveMarksCommand() },
            type("c7") { FillInMarksWithAllValuesCommand() },
            type("c8") { EditCellSecondaryMarksCommand() },
            type("c9") { SetCellColorCommand() },
            type("c10") { ClearAllPrimaryMarksCommand() },
            type("c11") { ClearAllSecondaryMarksCommand() },
            type("c12") { ClearAllColorsCommand() },
            type("c13") { ClearAllValuesCommand() },
        )

        fun deserialize(data: StringTokenizer, dataVersion: Int): AbstractCommand {
            val code = data.nextToken()
            val type = commandTypes.find { it.code == code }
            requireNotNull(type) { "Unknown command class '$code'." }
            return type.create().also { it.deserialize(data, dataVersion) }
        }
    }
}
