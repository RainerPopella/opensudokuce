/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2023 by original authors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.opensudokuce.game

/** @property name empty for a virtual folder, whose name is a text of the app */
class FolderInfo(val id: Long, val name: String, val created: Long) {
    /** Null for a stored folder. */
    val virtualFolder: VirtualFolder?
        get() = VirtualFolder.of(id)

    /**
     * Total count of puzzles in the folder.
     */
    var puzzleCount = 0

    /**
     * Count of solved puzzles in the folder.
     */
    var solvedCount = 0

    /**
     * Count of puzzles in "playing" state in the folder.
     */
    var playingCount = 0
}
