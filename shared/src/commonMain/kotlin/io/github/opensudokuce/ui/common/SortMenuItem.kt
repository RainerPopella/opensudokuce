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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.sort_ascending
import opensudoku.shared.generated.resources.sort_descending
import org.jetbrains.compose.resources.stringResource

/** One order in a sort menu; the current one has a check mark. */
@Composable
fun SortMenuItem(
    text: String,
    isSelected: Boolean,
    isEnabled: Boolean = true,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        modifier = Modifier.semantics { selected = isSelected },
        text = {
            Row {
                // The empty box keeps all labels aligned.
                Box(Modifier.width(20.dp)) { if (isSelected) Text("✓") }
                Text(text)
            }
        },
        enabled = isEnabled,
        onClick = onClick
    )
}

/** The last part of a sort menu: the direction, apart from the field to sort by. */
@Composable
fun SortDirectionMenuItems(isAscending: Boolean, onDirectionChanged: (isAscending: Boolean) -> Unit) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    SortMenuItem(
        text = stringResource(Res.string.sort_ascending),
        isSelected = isAscending,
        onClick = { onDirectionChanged(true) }
    )
    SortMenuItem(
        text = stringResource(Res.string.sort_descending),
        isSelected = !isAscending,
        onClick = { onDirectionChanged(false) }
    )
}
