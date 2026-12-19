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

class SudokuBoardSerializationTest {

    @Test
    fun `should deserialize plain 81-character puzzle string`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val (board, version) = SudokuBoard.deserialize(puzzle, false)

        version shouldBe SudokuBoard.DATA_VERSION_PLAIN
        board.getCell(0, 0).value shouldBe 5
        board.getCell(0, 0).isEditable.shouldBeFalse()
        board.getCell(0, 2).value shouldBe 0
        board.getCell(0, 2).isEditable.shouldBeTrue()
    }

    @Test
    fun `should roundtrip serialize and deserialize version 5 board`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        // Set values and marks on an editable cell
        val cell02 = board.getCell(0, 2)
        cell02.primaryMarks = cell02.primaryMarks.addNumber(1).addNumber(4)
        cell02.secondaryMarks = cell02.secondaryMarks.addNumber(2)
        cell02.color = 3

        val serialized = board.serialize()
        SudokuBoard.getDataVersion(serialized) shouldBe SudokuBoard.DATA_VERSION_5

        val (restoredBoard, version) = SudokuBoard.deserialize(serialized, false)
        version shouldBe SudokuBoard.DATA_VERSION_5

        val restoredCell02 = restoredBoard.getCell(0, 2)
        restoredCell02.value shouldBe 0
        restoredCell02.isEditable.shouldBeTrue()
        restoredCell02.primaryMarks.hasNumber(1).shouldBeTrue()
        restoredCell02.primaryMarks.hasNumber(4).shouldBeTrue()
        restoredCell02.secondaryMarks.hasNumber(2).shouldBeTrue()
        restoredCell02.color shouldBe 3

        val restoredCell00 = restoredBoard.getCell(0, 0)
        restoredCell00.value shouldBe 5
        restoredCell00.isEditable.shouldBeFalse()
    }

    @Test
    fun `should detect data versions correctly`() {
        val plain = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        SudokuBoard.getDataVersion(plain) shouldBe SudokuBoard.DATA_VERSION_PLAIN
        SudokuBoard.getDataVersion(null) shouldBe -2
        SudokuBoard.getDataVersion("short") shouldBe -2
        SudokuBoard.getDataVersion("version: unknown\n...") shouldBe -2
    }

    @Test
    fun `should deserialize historical board versions 1 2 3 4`() {
        val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(puzzle, false)

        // Version 1
        val sb1 = StringBuilder("version: 1\n")
        board.cells.forEach { row ->
            row.forEach { cell ->
                sb1.append(cell.value).append("|0|").append(if (cell.isEditable) "1" else "0").append("|")
            }
        }
        val (b1, v1) = SudokuBoard.deserialize(sb1.toString(), false)
        v1 shouldBe SudokuBoard.DATA_VERSION_1
        b1.getCell(0, 0).value shouldBe 5
        b1.getCell(0, 0).isEditable.shouldBeFalse()

        // Version 2
        val sb2 = StringBuilder("version: 2\n")
        board.cells.forEach { row ->
            row.forEach { cell ->
                sb2.append(cell.value).append("|0|").append(if (cell.isEditable) "1" else "0").append("|")
            }
        }
        val (b2, v2) = SudokuBoard.deserialize(sb2.toString(), false)
        v2 shouldBe SudokuBoard.DATA_VERSION_2
        b2.getCell(0, 0).value shouldBe 5

        // Version 3
        val sb3 = StringBuilder("version: 3\n")
        board.cells.forEach { row ->
            row.forEach { cell ->
                sb3.append(cell.value).append("|0|").append(if (cell.isEditable) "1" else "0").append("|")
            }
        }
        val (b3, v3) = SudokuBoard.deserialize(sb3.toString(), false)
        v3 shouldBe SudokuBoard.DATA_VERSION_3
        b3.getCell(0, 0).value shouldBe 5

        // Version 4
        val sb4 = StringBuilder("version: 4\n")
        board.cells.forEach { row ->
            row.forEach { cell ->
                sb4.append(cell.value).append("|0|0|").append(if (cell.isEditable) "1" else "0").append("|")
            }
        }
        val (b4, v4) = SudokuBoard.deserialize(sb4.toString(), false)
        v4 shouldBe SudokuBoard.DATA_VERSION_4
        b4.getCell(0, 0).value shouldBe 5
    }

    @Test
    fun `should deserialize board data containing XML entity encoded newlines`() {
        val rawEncoded = "version: 4&#10;6|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|8|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|9|0|0|0|8|0|0|0|1|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|4|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|6|0|0|0|4|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|5|0|0|0|6|0|0|0|0|0|0|1|0|0|0|1|4|0|0|0|0|0|0|1|0|0|0|1|7|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|3|0|0|0|0|0|0|1|0|0|0|1|3|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|0|0|0|1|1|0|0|0|5|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|2|0|0|0|9|0|0|0|0|0|0|1|6|0|0|0|0|0|0|1|0|0|0|1|6|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|1|0|0|0|7|0|0|0|8|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|7|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|1|0|0|0|"

        SudokuBoard.getDataVersion(rawEncoded) shouldBe SudokuBoard.DATA_VERSION_4

        val (board, version) = SudokuBoard.deserialize(rawEncoded, false)
        version shouldBe SudokuBoard.DATA_VERSION_4
        board.getCell(0, 0).value shouldBe 6
    }
}
