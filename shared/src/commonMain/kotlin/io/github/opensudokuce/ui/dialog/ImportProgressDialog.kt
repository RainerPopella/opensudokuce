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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.ui.common.localizedImportStrategyTitle
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import kotlin.math.max
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.importing_puzzles
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.import_folder_label
import opensudoku.shared.generated.resources.import_processed_progress
import opensudoku.shared.generated.resources.import_imported_count
import opensudoku.shared.generated.resources.import_duplicates_count
import opensudoku.shared.generated.resources.import_updated_count
import opensudoku.shared.generated.resources.import_summary_header
import opensudoku.shared.generated.resources.import_was_cancelled
import opensudoku.shared.generated.resources.import_summary_new_puzzles
import opensudoku.shared.generated.resources.import_summary_duplicates
import opensudoku.shared.generated.resources.import_summary_updated
import opensudoku.shared.generated.resources.import_cancelled
import opensudoku.shared.generated.resources.import_complete
import opensudoku.shared.generated.resources.import_strategy_label
import opensudoku.shared.generated.resources.open_folder
import io.github.opensudokuce.game.FolderInfo
import org.jetbrains.compose.resources.pluralStringResource

data class ImportProgressState(
    val targetFolderName: String,
    val total: Int,
    val current: Int = 0,
    val importedCount: Int = 0,
    val duplicatesCount: Int = 0,
    val updatedCount: Int = 0,
    val strategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    val isComplete: Boolean = false,
    val isCancelled: Boolean = false,
    /** The folder all the imported and updated puzzles are in. Null when there are several, or none. */
    val singleFolder: FolderInfo? = null
)

@Composable
fun ImportProgressDialog(
    state: ImportProgressState,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    /** Opens the folder that received all the puzzles. Null when there is no such folder, or it is already open. */
    onOpenFolder: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current

    val progress = if (state.total > 0) {
        (state.current.toFloat() / state.total).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percentage = (progress * 100).toInt()

    if (!state.isComplete) {
        AlertDialog(
            onDismissRequest = { /* Prevent dismiss on outside touch during import */ },
            title = {
                Text(stringResource(Res.string.importing_puzzles), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(Res.string.import_folder_label, state.targetFolderName),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.keypadButtonContent
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = colors.activeModeBackground,
                        trackColor = colors.keypadButtonBackground
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(
                            Res.string.import_processed_progress,
                            state.current,
                            state.total,
                            percentage
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val progressDetails = buildList {
                        add(stringResource(Res.string.import_imported_count, state.importedCount))
                        if (state.duplicatesCount > 0) {
                            add(stringResource(Res.string.import_duplicates_count, state.duplicatesCount))
                        }
                        if (state.updatedCount > 0) {
                            add(stringResource(Res.string.import_updated_count, state.updatedCount))
                        }
                    }.joinToString("  •  ")

                    Text(
                        text = progressDetails,
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onCancel) {
                    Text(stringResource(Res.string.cancel), color = colors.textInvalid)
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDone,
            title = {
                Text(
                    text = stringResource(
                        if (state.isCancelled) Res.string.import_cancelled else Res.string.import_complete
                    ),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator(isTextOnly = true)) {
                    val summary = buildList {
                        if (state.isCancelled) {
                            add(stringResource(Res.string.import_was_cancelled))
                        } else {
                            add(stringResource(Res.string.import_summary_header, state.targetFolderName))
                        }
                        add("")
                        add(
                            "• " + pluralStringResource(
                                Res.plurals.import_summary_new_puzzles,
                                state.importedCount,
                                state.importedCount
                            )
                        )
                        if (state.duplicatesCount > 0) {
                            add(
                                "• " + pluralStringResource(
                                    Res.plurals.import_summary_duplicates,
                                    state.duplicatesCount,
                                    state.duplicatesCount
                                )
                            )
                        }
                        if (state.updatedCount > 0) {
                            add(
                                "• " + pluralStringResource(
                                    Res.plurals.import_summary_updated,
                                    state.updatedCount,
                                    state.updatedCount
                                )
                            )
                        }
                        add("")
                        add(stringResource(Res.string.import_strategy_label, localizedImportStrategyTitle(state.strategy)))
                    }.joinToString("\n")
                    Text(
                        text = summary,
                        fontSize = 14.sp,
                        color = colors.keypadButtonContent
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(stringResource(Res.string.ok))
                }
            },
            dismissButton = onOpenFolder?.let {
                {
                    TextButton(onClick = it) {
                        Text(stringResource(Res.string.open_folder))
                    }
                }
            }
        )
    }
}
