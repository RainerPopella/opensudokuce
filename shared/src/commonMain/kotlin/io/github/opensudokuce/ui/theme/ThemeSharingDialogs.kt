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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.settings.builtInThemeCode
import io.github.opensudokuce.settings.customColorScheme
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.theme.UnreadableThemeException
import io.github.opensudokuce.ui.board.SudokuBoardCanvas
import io.github.opensudokuce.ui.board.getCellTintColor
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.control.KeypadColorsPreview
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.export_theme
import opensudoku.shared.generated.resources.import_replaces_custom_dark_theme
import opensudoku.shared.generated.resources.import_replaces_custom_light_theme
import opensudoku.shared.generated.resources.import_theme
import opensudoku.shared.generated.resources.import_title
import opensudoku.shared.generated.resources.theme_base_unknown
import opensudoku.shared.generated.resources.theme_custom_dark
import opensudoku.shared.generated.resources.theme_custom_light
import opensudoku.shared.generated.resources.theme_from_newer_version
import opensudoku.shared.generated.resources.theme_name_optional
import opensudoku.shared.generated.resources.theme_unreadable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The message for a theme that could not be read. */
internal fun themeErrorMessage(error: Exception): StringResource =
    if (error is UnreadableThemeException && error.isNewer) Res.string.theme_from_newer_version else Res.string.theme_unreadable

/** Asks for the name of the exported theme, which can be left out. */
@Composable
internal fun ExportThemeDialog(onExport: (name: String?) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.export_theme)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(ThemeSharing.MAX_NAME_LENGTH) },
                label = { Text(stringResource(Res.string.theme_name_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().remoteTextField()
            )
        },
        confirmButton = {
            TextButton(onClick = { onExport(name.trim().ifEmpty { null }) }) {
                Text(stringResource(Res.string.export_theme), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        }
    )
}

/** Shows [theme] on a board and asks whether it should replace the custom theme of the same kind. */
@Composable
internal fun ImportThemeDialog(theme: SharedTheme, onImport: () -> Unit, onDismiss: () -> Unit) {
    val baseTheme = builtInThemeCode(theme.isDark, theme.baseTheme)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.import_theme)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator(isTextOnly = true),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val kind = stringResource(if (theme.isDark) Res.string.theme_custom_dark else Res.string.theme_custom_light)
                Text(theme.name ?: kind, fontWeight = FontWeight.Bold)
                ThemePreview(theme, baseTheme)
                Text(
                    stringResource(
                        if (theme.isDark) Res.string.import_replaces_custom_dark_theme else Res.string.import_replaces_custom_light_theme
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (theme.baseTheme != baseTheme) {
                    Text(stringResource(Res.string.theme_base_unknown), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onImport) {
                Text(stringResource(Res.string.import_title), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        }
    )
}

@Composable
private fun ThemePreview(theme: SharedTheme, baseTheme: String) {
    val board = remember { createThemePreviewBoard() }
    val scheme = remember(theme) { customColorScheme(theme.isDark, baseTheme, theme.isEvenBoxShaded) { theme.colors[it] } }
    val cellColors = remember(theme) {
        (1..9).mapNotNull { number ->
            val color = theme.colors["Value$number"]?.let(::colorFromArgbInt) ?: getCellTintColor(number, theme.isDark)
            color?.let { number to it }
        }.toMap()
    }
    CompositionLocalProvider(LocalSudokuColors provides scheme) {
        SudokuBoardCanvas(
            board = board,
            selectedRow = 2,
            selectedCol = 1,
            touchedRow = 1,
            touchedCol = 3,
            highlightedValue = 3,
            sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
            highlightWrongValues = WrongValueHighlightMode.DIRECT,
            highlightInvalidPencilMarks = true,
            isEvenBoxColoringEnabled = theme.isEvenBoxShaded,
            cellColors = cellColors,
            doubleMarksMode = DoubleMarksMode.WITH_CORNER,
            modifier = Modifier.widthIn(max = 240.dp).fillMaxWidth().aspectRatio(1f).testTag(THEME_PREVIEW_TAG)
        )
        KeypadColorsPreview()
    }
}

internal const val THEME_PREVIEW_TAG = "theme_preview"
