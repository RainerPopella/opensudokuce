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

package io.github.opensudokuce.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor

/** Button of [DialogButtons]. The primary one is filled with the accent color. */
internal class DialogButton(
    val text: String,
    val icon: ImageVector? = null,
    val isPrimary: Boolean = false,
    val contentColor: Color = Color.Unspecified,
    val onClick: () -> Unit
)

/**
 * Buttons of a dialog that has too many of them for one line. Each row takes the full width, and its buttons have equal widths and heights,
 * also when a long translation wraps. Pass it as the confirm button.
 */
@Composable
internal fun DialogButtons(vararg rows: List<DialogButton>) {
    val colors = LocalSudokuColors.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.filter { it.isNotEmpty() }.forEach { buttons ->
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.forEach { button ->
                    val container = if (button.isPrimary) colors.activeModeBackground else colors.keypadButtonBackground
                    val content = if (button.isPrimary) getContrastingContentColor(container) else colors.keypadButtonContent
                    Button(
                        onClick = button.onClick,
                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = button.contentColor.takeOrElse { content }),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        if (button.icon != null) {
                            IconLabel(button.icon, button.text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        } else {
                            Text(button.text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
