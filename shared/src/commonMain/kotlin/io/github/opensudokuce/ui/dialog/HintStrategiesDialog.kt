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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.hint_strategies_menue_item
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.implemented_strategies_summary
import opensudoku.shared.generated.resources.copy
import opensudoku.shared.generated.resources.copied
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator

@Composable
fun HintStrategiesDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    var isCopied by remember { mutableStateOf(false) }

    val stringResolver = rememberLocalizedSolverStringResolver()
    val rawItems = remember(stringResolver) {
        StrategyIds.getStrategyNameListGroupByLevel(stringResolver)
    }
    val strategyCount = remember { StrategyIds.entries.count { it.isStrategy() } }
    val strategiesSummary = stringResource(Res.string.implemented_strategies_summary, strategyCount)

    val fullText = remember(rawItems, strategiesSummary) {
        buildString {
            appendLine(strategiesSummary)
            appendLine()
            rawItems.forEach { item ->
                appendLine(item.trim())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmojiSizedIcon(SudokuIcons.Hint, null, colors.uiText, 22.sp)
                Text(
                    text = stringResource(Res.string.hint_strategies_menue_item),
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
                    text = strategiesSummary,
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScrollWithIndicator(isTextOnly = true),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rawItems.forEach { rawItem ->
                        val trimmed = rawItem.trim()
                        if (trimmed.startsWith("➠")) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = trimmed,
                                    fontSize = 13.sp,
                                    color = colors.keypadButtonContent
                                )
                            }
                        } else if (trimmed.isNotEmpty()) {
                            // Level category header (e.g. Basic, Intermediate, Advanced, Master)
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.activeModeBackground.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = trimmed,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.activeModeBackground
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(fullText))
                        isCopied = true
                    }
                ) {
                    Text(
                        text = if (isCopied) stringResource(Res.string.copied) else stringResource(Res.string.copy),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.ok),
                        fontWeight = FontWeight.Bold,
                        color = colors.activeModeBackground
                    )
                }
            }
        }
    )
}
