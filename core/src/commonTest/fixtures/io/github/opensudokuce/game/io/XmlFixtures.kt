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

package io.github.opensudokuce.game.io

import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard

/** XML files with puzzles, as OpenSudoku 4.x and 5.x exported them. */
object XmlFixtures {
    /** One `<game>` element. Further [attributes] are written as they are. */
    class Game(val cellsData: String, val commandStack: String = "", vararg val attributes: Pair<String, Any>)

    fun file(vararg folders: Pair<String, List<Game>>): String = buildString { write(this, folders.asIterable()) }

    fun write(out: Appendable, folders: Iterable<Pair<String, Iterable<Game>>>) {
        out.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<opensudoku version=\"3\">\n")
        for ((name, games) in folders) {
            out.append("  <folder name=\"${escape(name)}\" created=\"1000\">\n")
            for (game in games) {
                out.append("    <game")
                for ((key, value) in game.attributes) out.append(" $key=\"${escape(value.toString())}\"")
                out.append(" cells_data=\"${escape(game.cellsData)}\" command_stack=\"${game.commandStack}\" />\n")
            }
            out.append("  </folder>\n")
        }
        out.append("</opensudoku>\n")
    }

    private fun escape(text: String) =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", "&#10;")

    /**
     * Solves [board] and returns the history as it was saved by versions that stored the pencil marks of all 81 cells
     * with every move, about 50 KB for a game.
     */
    fun solveWithFullMarksHistory(board: SudokuBoard, solution: String): String {
        val commands = StringBuilder()
        var count = 0
        val cells = board.cells.flatten()
        fun appendAllMarks() {
            for (isPrimary in listOf(true, false)) {
                commands.append("81|")
                for (cell in cells) {
                    commands.append("${cell.rowIndex}|${cell.columnIndex}|")
                    (if (isPrimary) cell.primaryMarks else cell.secondaryMarks).serialize(commands)
                }
            }
        }

        commands.append("c0|c3|")
        appendAllMarks()
        board.fillInPrimaryMarks()
        count += 2
        cells.forEachIndexed { index, cell ->
            if (cell.value == 0) {
                val digit = solution[index].digitToInt()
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
        return "$count|$commands"
    }
}
