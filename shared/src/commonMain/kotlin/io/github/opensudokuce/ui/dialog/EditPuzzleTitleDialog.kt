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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.edit_title
import opensudoku.shared.generated.resources.save
import opensudoku.shared.generated.resources.title_optional
import org.jetbrains.compose.resources.stringResource

private const val MAX_TITLE_LENGTH = 100

/** Changes the title of a puzzle. [onSave] gets null when the title is removed. */
@Composable
fun EditPuzzleTitleDialog(initialTitle: String?, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    val colors = LocalSudokuColors.current
    var title by remember { mutableStateOf(initialTitle.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.edit_title), fontWeight = FontWeight.Bold) },
        text = { PuzzleTitleField(title = title, onTitleChanged = { title = it }) },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim().ifEmpty { null }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(Res.string.save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
fun PuzzleTitleField(title: String, onTitleChanged: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalSudokuColors.current
    OutlinedTextField(
        value = title,
        // An imported title may be longer; it can be kept or shortened.
        onValueChange = { if (it.length <= maxOf(MAX_TITLE_LENGTH, title.length)) onTitleChanged(it) },
        label = { Text(stringResource(Res.string.title_optional)) },
        singleLine = true,
        modifier = modifier.fillMaxWidth().remoteTextField(),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.activeModeBackground,
            focusedLabelColor = colors.activeModeBackground,
            unfocusedBorderColor = colors.keypadButtonContent.copy(alpha = 0.3f),
            focusedTextColor = colors.uiText,
            unfocusedTextColor = colors.uiText
        )
    )
}
