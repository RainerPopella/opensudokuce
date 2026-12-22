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

package io.github.opensudokuce.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.add_custom_hints_personal_strategy_memos_or_remarks_for_this_puzzle
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.clear
import opensudoku.shared.generated.resources.edit_user_note
import opensudoku.shared.generated.resources.input_your_note_here
import opensudoku.shared.generated.resources.save

@Composable
fun EditUserNoteDialog(
    initialNote: String,
    puzzleTitle: String? = null,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalSudokuColors.current
    var noteText by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "📝 ", fontSize = 20.sp)
                    Text(text = stringResource(Res.string.edit_user_note), fontWeight = FontWeight.Bold)
                }
                if (!puzzleTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = puzzleTitle,
                        fontSize = 13.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.add_custom_hints_personal_strategy_memos_or_remarks_for_this_puzzle),
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.input_your_note_here),
                            color = colors.keypadButtonContent.copy(alpha = 0.4f)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.activeModeBackground,
                        unfocusedBorderColor = colors.keypadButtonContent.copy(alpha = 0.3f),
                        focusedTextColor = colors.uiText,
                        unfocusedTextColor = colors.uiText
                    ),
                    maxLines = 6
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteText.trim()) },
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (noteText.isNotBlank()) {
                    TextButton(onClick = { noteText = "" }) {
                        Text(stringResource(Res.string.clear), color = Color(0xFFD32F2F))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        }
    )
}
