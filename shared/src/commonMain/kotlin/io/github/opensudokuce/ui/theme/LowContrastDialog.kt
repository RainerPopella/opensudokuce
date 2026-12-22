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

package io.github.opensudokuce.ui.theme

import androidx.compose.ui.Modifier
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.fix_automatically
import opensudoku.shared.generated.resources.keep_my_colors
import opensudoku.shared.generated.resources.low_contrast_fix_question
import opensudoku.shared.generated.resources.low_contrast_colors
import opensudoku.shared.generated.resources.low_contrast_title
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.settings.GameSettingsRepository

/** Lists the custom theme's hard to read colors and offers to fix them. */
@Composable
internal fun LowContrastDialog(checks: List<ContrastCheck>, onFix: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(Res.string.low_contrast_title)) },
        text = {
            Text(
                text = lowContrastMessage(checks) + "\n\n" +
                        stringResource(Res.string.low_contrast_fix_question),
                modifier = Modifier.verticalScrollWithIndicator(isTextOnly = true)
            )
        },
        confirmButton = {
            TextButton(onClick = onFix) {
                Text(stringResource(Res.string.fix_automatically), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onKeep) {
                Text(stringResource(Res.string.keep_my_colors))
            }
        }
    )
}

@Composable
internal fun lowContrastMessage(checks: List<ContrastCheck>): String {
    val names = checks.map { "• " + stringResource(it.title) }
    return stringResource(Res.string.low_contrast_colors) + "\n" + names.joinToString("\n")
}

/**
 * Shows [LowContrastDialog] in a game played with a hard to read custom theme, unless the user has already answered it.
 */
@Composable
internal fun LowContrastNotice(
    settingsRepository: GameSettingsRepository?,
    isCustomTheme: Boolean,
    settingsVersion: Int,
    onSettingsChanged: () -> Unit,
    onOpenChanged: (Boolean) -> Unit
) {
    if (settingsRepository == null || !isCustomTheme) return

    val isDark = LocalSudokuColors.current.isDark
    val checks = remember(isDark, settingsVersion) { settingsRepository.getLowContrastChecks(isDark) }
    if (checks.isEmpty()) return

    var isSeen by remember(isDark) { mutableStateOf(settingsRepository.isLowContrastNoticeSeen(isDark)) }
    if (isSeen) return

    val currentOnOpenChanged by rememberUpdatedState(onOpenChanged)
    DisposableEffect(Unit) {
        currentOnOpenChanged(true)
        onDispose { currentOnOpenChanged(false) }
    }

    val markSeen = {
        settingsRepository.markLowContrastNoticeSeen(isDark)
        isSeen = true
    }
    LowContrastDialog(
        checks = checks,
        onFix = {
            settingsRepository.fixLowContrast(isDark, checks)
            markSeen()
            onSettingsChanged()
        },
        onKeep = markSeen
    )
}
