/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.game

/**
 * A list of puzzles that a query collects from all folders. The puzzles stay in their own folders.
 *
 * @property id takes the place of a folder's ID when puzzles are listed and counted. It is negative, so it is never the ID of a stored folder.
 */
enum class VirtualFolder(val id: Long) {
    /** All puzzles that were started and are not solved yet. */
    IN_PROGRESS(-102L),
    FAVORITES(-101L),

    /** Every puzzle of every folder, to find some by their difficulty, strategy or status. */
    ALL_PUZZLES(-103L);

    companion object {
        fun of(folderId: Long): VirtualFolder? = entries.find { it.id == folderId }
    }
}
