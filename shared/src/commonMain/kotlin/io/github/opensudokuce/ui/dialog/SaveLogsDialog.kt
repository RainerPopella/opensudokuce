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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.opensudokuce.OpenSudokuVersion
import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.platform.getPlatformDiagnosticInfo
import io.github.opensudokuce.platform.rememberShareService
import io.github.opensudokuce.repository.SudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.close
import opensudoku.shared.generated.resources.debug_logs
import opensudoku.shared.generated.resources.copy
import opensudoku.shared.generated.resources.copied
import opensudoku.shared.generated.resources.generating_diagnostics
import opensudoku.shared.generated.resources.save_share
import opensudoku.shared.generated.resources.system_diagnostics_and_debug_logs_you_can_save_to_files_or_copy_to_clipboard_for_troubleshooting
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator

@Composable
fun SaveLogsDialog(
    repository: SudokuRepository?,
    settingsRepository: GameSettingsRepository?,
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val shareService = rememberShareService()
    val generatingDiagnostics = stringResource(Res.string.generating_diagnostics)
    var isCopied by remember { mutableStateOf(false) }
    var logText by remember { mutableStateOf(generatingDiagnostics) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.Default) {
            generateDebugLogs(repository, settingsRepository)
        }
        logText = result
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "💾",
                    fontSize = 22.sp
                )
                Text(
                    text = stringResource(Res.string.debug_logs),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.uiText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
            ) {
                Text(
                    text = stringResource(Res.string.system_diagnostics_and_debug_logs_you_can_save_to_files_or_copy_to_clipboard_for_troubleshooting),
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(10.dp)
                ) {
                    Text(
                        text = logText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = colors.keypadButtonContent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScrollWithIndicator(),
                        lineHeight = 15.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(logText))
                        isCopied = true
                    }
                ) {
                    Text(
                        text = if (isCopied) stringResource(Res.string.copied) else stringResource(Res.string.copy),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }

                Button(
                    onClick = {
                        val fileName = "opensudoku-log-${currentTimeMillis()}.txt"
                        shareService.shareFile(fileName, logText)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(
                        text = stringResource(Res.string.save_share),
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.close),
                        fontWeight = FontWeight.Normal,
                        color = colors.keypadButtonContent
                    )
                }
            }
        }
    )
}

private fun generateDebugLogs(
    repository: SudokuRepository?,
    settingsRepository: GameSettingsRepository?
): String {
    return buildString {
        appendLine("==========================================")
        appendLine("OpenSudokuCE Debug & Diagnostics Log")
        appendLine("==========================================")
        appendLine("Timestamp (ms): ${currentTimeMillis()}")
        appendLine("App Version: ${OpenSudokuVersion.displayName} (Build ${OpenSudokuVersion.VERSION_CODE})")
        appendLine("Rating Engine Version: ${StrategyIds.RATING_VERSION}")
        appendLine("Implemented Strategies: ${StrategyIds.entries.count { it.isStrategy() }}")
        appendLine()
        appendLine("--- System & Device Information ---")
        append(getPlatformDiagnosticInfo())
        appendLine()
        appendLine("--- User Settings ---")
        if (settingsRepository != null) {
            appendLine("UI Mode: ${settingsRepository.uiMode}")
            appendLine("Theme (Light): ${settingsRepository.theme}")
            appendLine("Theme (Dark): ${settingsRepository.darkTheme}")
            appendLine("Highlight Wrong Values: ${settingsRepository.highlightWrongValues}")
            appendLine("Highlight Touched Cell: ${settingsRepository.highlightTouchedCell}")
            appendLine("Highlight Similar: ${settingsRepository.isHighlightSimilar}")
            appendLine("Keypad Highlighting: ${settingsRepository.isKeypadHighlightingEnabled}")
            appendLine("Validate Pencil Marks: ${settingsRepository.isValidatePencilMarks}")
            appendLine("Double Marks Mode: ${settingsRepository.doubleMarksMode}")
            appendLine("Random Only Unsolved: ${settingsRepository.randomOnlyUnsolved}")
            appendLine("Random Only With Mistakes: ${settingsRepository.randomOnlyWithMistakes}")
            appendLine("Random Only With Hints: ${settingsRepository.randomOnlyWithHints}")
            appendLine("Last Game Puzzle ID: ${settingsRepository.lastGamePuzzleId}")
        } else {
            appendLine("Settings repository: unavailable")
        }
        appendLine()
        appendLine("--- Database Statistics ---")
        if (repository != null) {
            try {
                val folders = repository.getFolderList(withCounts = true)
                appendLine("Total Folders: ${folders.size}")
                folders.forEach { folder ->
                    appendLine("  • Folder #${folder.id}: \"${folder.name}\" - Total: ${folder.puzzleCount}, Solved: ${folder.solvedCount}, Playing: ${folder.playingCount}")
                }
            } catch (e: Exception) {
                appendLine("Error reading folders: ${e.message}")
            }
        } else {
            appendLine("Database repository: unavailable")
        }
        appendLine()
        appendLine("--- End of Diagnostics ---")
    }
}
