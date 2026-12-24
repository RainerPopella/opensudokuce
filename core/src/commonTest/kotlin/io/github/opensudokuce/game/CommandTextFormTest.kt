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

package io.github.opensudokuce.game

import io.github.opensudokuce.game.command.AbstractCellCommand
import io.github.opensudokuce.game.command.AbstractCommand
import io.github.opensudokuce.game.command.ClearAllColorsCommand
import io.github.opensudokuce.game.command.ClearAllPrimaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllSecondaryMarksCommand
import io.github.opensudokuce.game.command.ClearAllValuesCommand
import io.github.opensudokuce.game.command.SetCellColorCommand
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The text form of commands is stored in exported files, so it must never change. */
class CommandTextFormTest {
    private val board = SudokuBoard.fromString("53".padEnd(81, '0'), false).apply {
        getCell(0, 0).color = 7
        getCell(4, 5).color = 9
        getCell(1, 1).value = 4
        getCell(8, 8).value = 6
        getCell(2, 3).primaryMarks = CellMarks.fromIntArray(arrayOf(1, 3))
        getCell(2, 3).secondaryMarks = CellMarks.fromIntArray(arrayOf(2))
    }

    /** Runs [command], checks its text and that undo restores the board, also after reading the text. */
    private fun check(command: AbstractCellCommand, text: String, undoneCell: Cell?) {
        val before = board.serialize()
        command.cells = board
        command.execute()
        val after = board.serialize()
        StringBuilder().also(command::serialize).toString() shouldBe text

        command.undo() shouldBe undoneCell
        board.serialize() shouldBe before

        command.execute()
        board.serialize() shouldBe after
        val restored = AbstractCommand.deserialize(StringTokenizer(text, "|"), SudokuBoard.DATA_VERSION_5) as AbstractCellCommand
        StringBuilder().also(restored::serialize).toString() shouldBe text
        restored.cells = board
        restored.undo() shouldBe undoneCell
        board.serialize() shouldBe before
    }

    @Test
    fun setColor() = check(SetCellColorCommand(board.getCell(3, 2), 8), "c9|3|2|8|", board.getCell(3, 2))

    @Test
    fun clearPrimaryMarks() = check(ClearAllPrimaryMarksCommand(), "c10|1|2|3|5|0|", null)

    @Test
    fun clearSecondaryMarks() = check(ClearAllSecondaryMarksCommand(), "c11|0|1|2|3|2|", null)

    @Test
    fun clearColors() = check(ClearAllColorsCommand(), "c12|2|0|0|7|4|5|9|", null)

    @Test
    fun clearValues() = check(ClearAllValuesCommand(), "c13|2|1|1|4|8|8|6|", board.getCell(8, 8))

    @Test
    fun colorOutOfRange() {
        shouldThrow<IllegalArgumentException> { board.getCell(0, 0).color = 10 }
        shouldThrow<IllegalArgumentException> { board.getCell(0, 0).color = -1 }
        board.getCell(0, 0).color shouldBe 7
    }

    @Test
    fun unknownCommand() {
        shouldThrow<IllegalArgumentException> {
            AbstractCommand.deserialize(StringTokenizer("c99|", "|"), SudokuBoard.DATA_VERSION_5)
        }
    }
}
