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

package io.github.opensudokuce.ui.common

import androidx.compose.runtime.Composable
import io.github.opensudokuce.game.SudokuGame
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.puzzle_generic_title
import opensudoku.shared.generated.resources.puzzle_number_title
import org.jetbrains.compose.resources.stringResource

/** The puzzle's own title, or its number if it has none. */
@Composable
fun puzzleTitle(game: SudokuGame): String = game.title?.takeIf { it.isNotBlank() } ?: puzzleNumber(game)

@Composable
fun puzzleNumber(game: SudokuGame): String =
    if (game.id > 0) stringResource(Res.string.puzzle_number_title, game.id) else stringResource(Res.string.puzzle_generic_title)
