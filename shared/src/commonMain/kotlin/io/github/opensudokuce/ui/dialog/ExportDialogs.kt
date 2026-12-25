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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.DialogButton
import io.github.opensudokuce.ui.common.DialogButtons
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.add_suffix
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.copy_file_content_summary
import opensudoku.shared.generated.resources.copy_to_clipboard
import opensudoku.shared.generated.resources.export_file_title
import opensudoku.shared.generated.resources.file_already_exists
import opensudoku.shared.generated.resources.overwrite
import opensudoku.shared.generated.resources.saving_file
import opensudoku.shared.generated.resources.saving_file_please_wait
import org.jetbrains.compose.resources.stringResource

@Composable
private fun DialogTitle(text: String) =
    Text(text = text, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = LocalSudokuColors.current.uiText)

/** Offers what can be done with an exported file. [options] are [ExportOptionRow]s, which each platform chooses by itself. */
@Composable
internal fun ExportFileDialog(fileName: String, onDismiss: () -> Unit, options: @Composable ColumnScope.() -> Unit) {
    val colors = LocalSudokuColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(stringResource(Res.string.export_file_title, fileName)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = options
            )
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel), fontWeight = FontWeight.SemiBold, color = colors.activeModeBackground)
            }
        },
        containerColor = colors.surface
    )
}

@Composable
internal fun ExportOptionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiSizedIcon(icon, null, colors.uiText, 20.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.uiText)
            Text(text = subtitle, fontSize = 12.sp, color = colors.keypadButtonContent.copy(alpha = 0.7f))
        }
    }
}

@Composable
internal fun CopyFileContentRow(onClick: () -> Unit) = ExportOptionRow(
    icon = SudokuIcons.Copy,
    title = stringResource(Res.string.copy_to_clipboard),
    subtitle = stringResource(Res.string.copy_file_content_summary),
    onClick = onClick
)

@Composable
internal fun SavingFileDialog() {
    val colors = LocalSudokuColors.current
    AlertDialog(
        onDismissRequest = {},
        title = { DialogTitle(stringResource(Res.string.saving_file)) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp), color = colors.activeModeBackground, strokeWidth = 3.dp)
                Text(text = stringResource(Res.string.saving_file_please_wait), fontSize = 14.sp, color = colors.uiText)
            }
        },
        confirmButton = {},
        containerColor = colors.surface
    )
}

/** Asks what to do when the chosen place already has a file with the name of the exported one. */
@Composable
internal fun FileExistsDialog(message: String, onAddSuffix: () -> Unit, onOverwrite: () -> Unit, onCancel: () -> Unit) {
    val colors = LocalSudokuColors.current
    AlertDialog(
        onDismissRequest = onCancel,
        title = { DialogTitle(stringResource(Res.string.file_already_exists)) },
        text = {
            Text(text = message, modifier = Modifier.verticalScrollWithIndicator(isTextOnly = true), fontSize = 14.sp, color = colors.uiText)
        },
        confirmButton = {
            DialogButtons(
                listOf(
                    DialogButton(stringResource(Res.string.add_suffix), onClick = onAddSuffix),
                    DialogButton(stringResource(Res.string.overwrite), onClick = onOverwrite)
                ),
                listOf(DialogButton(stringResource(Res.string.cancel), onClick = onCancel))
            )
        },
        containerColor = colors.surface
    )
}
