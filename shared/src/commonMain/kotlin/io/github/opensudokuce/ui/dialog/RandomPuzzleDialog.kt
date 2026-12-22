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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.only_unsolved_puzzles
import opensudoku.shared.generated.resources.play
import opensudoku.shared.generated.resources.play_random_puzzle_2
import opensudoku.shared.generated.resources.select_puzzle_selection_criteria
import opensudoku.shared.generated.resources.with_recorded_mistakes
import opensudoku.shared.generated.resources.with_used_hints
import opensudoku.shared.generated.resources.exclude_solved_puzzles
import opensudoku.shared.generated.resources.puzzles_with_mistakes
import opensudoku.shared.generated.resources.puzzles_with_hints

@Composable
fun RandomPuzzleDialog(
    initialUnsolved: Boolean = true,
    initialWithMistakes: Boolean = false,
    initialWithHints: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (unsolved: Boolean, withMistakes: Boolean, withHints: Boolean) -> Unit
) {
    val colors = LocalSudokuColors.current

    var unsolved by remember { mutableStateOf(initialUnsolved) }
    var withMistakes by remember { mutableStateOf(initialWithMistakes) }
    var withHints by remember { mutableStateOf(initialWithHints) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🎲 ", fontSize = 20.sp)
                Text(text = stringResource(Res.string.play_random_puzzle_2), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.select_puzzle_selection_criteria),
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Option 1: Unsolved only
                FilterCheckboxRow(
                    label = stringResource(Res.string.only_unsolved_puzzles),
                    description = stringResource(Res.string.exclude_solved_puzzles),
                    checked = unsolved,
                    onCheckedChange = { unsolved = it }
                )

                // Option 2: With mistakes
                FilterCheckboxRow(
                    label = stringResource(Res.string.with_recorded_mistakes),
                    description = stringResource(Res.string.puzzles_with_mistakes),
                    checked = withMistakes,
                    onCheckedChange = { withMistakes = it }
                )

                // Option 3: With hints
                FilterCheckboxRow(
                    label = stringResource(Res.string.with_used_hints),
                    description = stringResource(Res.string.puzzles_with_hints),
                    checked = withHints,
                    onCheckedChange = { withHints = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(unsolved, withMistakes, withHints) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(Res.string.play), fontWeight = FontWeight.Bold)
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
private fun FilterCheckboxRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.activeModeBackground
            )
        )
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.uiText
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = colors.uiTextSecondary
            )
        }
    }
}
