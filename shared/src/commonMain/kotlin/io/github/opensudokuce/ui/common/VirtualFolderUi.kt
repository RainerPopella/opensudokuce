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
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.ui.control.SudokuIcons
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.add_to_favorites
import opensudoku.shared.generated.resources.added_to_favorites
import opensudoku.shared.generated.resources.all_puzzles
import opensudoku.shared.generated.resources.favorites
import opensudoku.shared.generated.resources.in_progress
import opensudoku.shared.generated.resources.no_favorite_puzzles
import opensudoku.shared.generated.resources.no_puzzles_in_folder
import opensudoku.shared.generated.resources.no_puzzles_in_progress
import opensudoku.shared.generated.resources.remove_from_favorites
import opensudoku.shared.generated.resources.removed_from_favorites
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val VirtualFolder.title: StringResource
    get() = when (this) {
        VirtualFolder.IN_PROGRESS -> Res.string.in_progress
        VirtualFolder.FAVORITES -> Res.string.favorites
        VirtualFolder.ALL_PUZZLES -> Res.string.all_puzzles
    }

internal val VirtualFolder.icon: ImageVector
    get() = when (this) {
        VirtualFolder.IN_PROGRESS -> SudokuIcons.Timer
        VirtualFolder.FAVORITES -> SudokuIcons.StarFilled
        VirtualFolder.ALL_PUZZLES -> SudokuIcons.Layers
    }

/** Shown in place of the list when the virtual folder is empty. */
internal val VirtualFolder.emptyText: StringResource
    get() = when (this) {
        VirtualFolder.IN_PROGRESS -> Res.string.no_puzzles_in_progress
        VirtualFolder.FAVORITES -> Res.string.no_favorite_puzzles
        VirtualFolder.ALL_PUZZLES -> Res.string.no_puzzles_in_folder
    }

/** The menu item that adds a puzzle to the favorites or removes it from them. */
@Composable
internal fun FavoriteMenuItem(isFavorite: Boolean, onClick: () -> Unit) = DropdownMenuItem(
    text = {
        MenuItemLabel(
            icon = if (isFavorite) SudokuIcons.StarFilled else SudokuIcons.Star,
            text = stringResource(if (isFavorite) Res.string.remove_from_favorites else Res.string.add_to_favorites)
        )
    },
    onClick = onClick
)

/** Tells about a change of the favorites. */
internal fun favoriteChangedMessage(isFavorite: Boolean) =
    LocalizedUiMessage(if (isFavorite) Res.string.added_to_favorites else Res.string.removed_from_favorites, prefix = "✓ ")
