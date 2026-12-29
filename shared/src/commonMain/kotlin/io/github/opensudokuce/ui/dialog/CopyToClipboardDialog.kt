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

import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.game.io.json.PuzzleSharing
import opensudoku.shared.generated.resources.f_puzzles_link
import opensudoku.shared.generated.resources.f_puzzles_link_description
import opensudoku.shared.generated.resources.puzzle_json
import opensudoku.shared.generated.resources.puzzle_json_description
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.cannot_generate_suid
import opensudoku.shared.generated.resources.copy
import opensudoku.shared.generated.resources.copy_to_clp
import opensudoku.shared.generated.resources.includes_user_entered_numbers
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.puzzle_value_current
import opensudoku.shared.generated.resources.puzzle_value_initial
import opensudoku.shared.generated.resources.puzzle_value_suid
import opensudoku.shared.generated.resources.starting_puzzle_clues_only
import opensudoku.shared.generated.resources.unique_identifier_for_valid_sudoku
import opensudoku.shared.generated.resources.copied_to_clipboard
import opensudoku.shared.generated.resources.puzzle_cannot_be_assigned_suid
import opensudoku.shared.generated.resources.puzzle_has_multiple_solutions_cannot_assign_suid
import opensudoku.shared.generated.resources.puzzle_has_no_solution_cannot_assign_suid

enum class PuzzleCopyFormat {
    CURRENT_VALUES,
    INITIAL_VALUES,
    SUID,
    JSON,
    F_PUZZLES_LINK
}

@Composable
fun CopyToClipboardDialog(
    game: SudokuGame,
    onDismiss: () -> Unit,
    onCopied: (message: String) -> Unit,
    onUpdatePuzzleSuid: ((puzzleId: Long, suid: String) -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val copiedMessage = "✓ " + stringResource(Res.string.copied_to_clipboard)
    val noSolutionMessage = stringResource(Res.string.puzzle_has_no_solution_cannot_assign_suid)
    val multipleSolutionsMessage = stringResource(Res.string.puzzle_has_multiple_solutions_cannot_assign_suid)
    val cannotAssignSuidMessage = stringResource(Res.string.puzzle_cannot_be_assigned_suid)
    // Without entered values the current values are the clues, so only that option is offered.
    val hasEnteredValues = remember(game) {
        game.isPlayable && (0..8).any { row -> (0..8).any { col -> game.board.getCell(row, col).let { it.isEditable && it.value != 0 } } }
    }
    // Null if the format cannot hold the puzzle.
    val fPuzzlesLink = remember(game) { PuzzleSharing.toFPuzzlesLink(game) }
    var selectedFormat by remember {
        mutableStateOf(
            when {
                !game.isPlayable -> PuzzleCopyFormat.JSON
                hasEnteredValues -> PuzzleCopyFormat.CURRENT_VALUES
                else -> PuzzleCopyFormat.INITIAL_VALUES
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = {
                Text(
                    text = stringResource(Res.string.cannot_generate_suid),
                    fontWeight = FontWeight.Bold,
                    color = colors.uiText
                )
            },
            text = {
                Text(
                    text = errorMessage.orEmpty(),
                    fontSize = 14.sp,
                    color = colors.keypadButtonContent
                )
            },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text(
                        text = stringResource(Res.string.ok),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }
            },
            containerColor = colors.surface
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.copy_to_clp),
                fontWeight = FontWeight.Bold,
                color = colors.uiText
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CopyFormatOption(
                    title = stringResource(Res.string.puzzle_value_current),
                    subtitle = stringResource(Res.string.includes_user_entered_numbers),
                    selected = selectedFormat == PuzzleCopyFormat.CURRENT_VALUES,
                    enabled = hasEnteredValues,
                    onClick = { selectedFormat = PuzzleCopyFormat.CURRENT_VALUES }
                )

                CopyFormatOption(
                    title = stringResource(Res.string.puzzle_value_initial),
                    subtitle = stringResource(Res.string.starting_puzzle_clues_only),
                    selected = selectedFormat == PuzzleCopyFormat.INITIAL_VALUES,
                    enabled = game.isPlayable,
                    onClick = { selectedFormat = PuzzleCopyFormat.INITIAL_VALUES }
                )

                CopyFormatOption(
                    title = stringResource(Res.string.puzzle_value_suid),
                    subtitle = stringResource(Res.string.unique_identifier_for_valid_sudoku),
                    selected = selectedFormat == PuzzleCopyFormat.SUID,
                    enabled = game.isPlayable,
                    onClick = { selectedFormat = PuzzleCopyFormat.SUID }
                )

                CopyFormatOption(
                    title = stringResource(Res.string.puzzle_json),
                    subtitle = stringResource(Res.string.puzzle_json_description),
                    selected = selectedFormat == PuzzleCopyFormat.JSON,
                    onClick = { selectedFormat = PuzzleCopyFormat.JSON }
                )

                CopyFormatOption(
                    title = stringResource(Res.string.f_puzzles_link),
                    subtitle = stringResource(Res.string.f_puzzles_link_description),
                    selected = selectedFormat == PuzzleCopyFormat.F_PUZZLES_LINK,
                    enabled = fPuzzlesLink != null,
                    onClick = { selectedFormat = PuzzleCopyFormat.F_PUZZLES_LINK }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (selectedFormat) {
                        PuzzleCopyFormat.CURRENT_VALUES -> {
                            val serialized = game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN)
                            clipboardManager.setText(AnnotatedString(serialized))
                            onCopied(copiedMessage)
                            onDismiss()
                        }

                        PuzzleCopyFormat.INITIAL_VALUES -> {
                            val initial = game.board.originalValues.ifEmpty {
                                game.board.serialize(SudokuBoard.DATA_VERSION_PLAIN)
                            }
                            clipboardManager.setText(AnnotatedString(initial))
                            onCopied(copiedMessage)
                            onDismiss()
                        }

                        PuzzleCopyFormat.JSON -> {
                            clipboardManager.setText(AnnotatedString(PuzzleSharing.toJson(game)))
                            onCopied(copiedMessage)
                            onDismiss()
                        }

                        PuzzleCopyFormat.F_PUZZLES_LINK -> {
                            if (fPuzzlesLink != null) {
                                clipboardManager.setText(AnnotatedString(fPuzzlesLink))
                                onCopied(copiedMessage)
                                onDismiss()
                            }
                        }

                        PuzzleCopyFormat.SUID -> {
                            val workingBoard = game.board.copyOriginal(false)
                            val solCount = workingBoard.solutionCount
                            when {
                                solCount == 0 -> {
                                    errorMessage = noSolutionMessage
                                }
                                solCount > 1 -> {
                                    errorMessage = multipleSolutionsMessage
                                }
                                else -> {
                                    val encoded = game.suid ?: SuidGenerator3F().encode(workingBoard)
                                    if (encoded.isNotEmpty()) {
                                        if (game.suid == null && game.id > 0) {
                                            game.suid = encoded
                                            onUpdatePuzzleSuid?.invoke(game.id, encoded)
                                        }
                                        clipboardManager.setText(AnnotatedString("SUID:$encoded"))
                                        onCopied(copiedMessage)
                                        onDismiss()
                                    } else {
                                        errorMessage = cannotAssignSuidMessage
                                    }
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text(stringResource(Res.string.copy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.cancel),
                    color = colors.activeModeBackground,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        containerColor = colors.surface
    )
}

@Composable
private fun CopyFormatOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.activeModeBackground,
                unselectedColor = colors.keypadButtonContent.copy(alpha = 0.6f)
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = colors.uiText
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.uiTextSecondary
            )
        }
    }
}
