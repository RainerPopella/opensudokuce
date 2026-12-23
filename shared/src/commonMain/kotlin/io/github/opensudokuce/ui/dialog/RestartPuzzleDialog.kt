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

package io.github.opensudokuce.ui.dialog

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.DialogButton
import io.github.opensudokuce.ui.common.DialogButtons
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.restart
import opensudoku.shared.generated.resources.restart_and_clear_time
import opensudoku.shared.generated.resources.restart_and_keep_time
import opensudoku.shared.generated.resources.restart_confirm
import org.jetbrains.compose.resources.stringResource

/** Asks before clearing everything entered in the puzzle, and whether the time played so far is cleared too. */
@Composable
fun RestartPuzzleDialog(puzzleTitle: String, onRestart: (isTimeKept: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.restart)) },
        text = { Text(puzzleTitle + "\n\n" + stringResource(Res.string.restart_confirm)) },
        confirmButton = {
            val red = Color(0xFFD32F2F)
            DialogButtons(
                listOf(DialogButton(stringResource(Res.string.restart_and_clear_time), contentColor = red) { onRestart(false) }),
                listOf(DialogButton(stringResource(Res.string.restart_and_keep_time), contentColor = red) { onRestart(true) }),
                listOf(DialogButton(stringResource(Res.string.cancel), onClick = onDismiss))
            )
        }
    )
}
