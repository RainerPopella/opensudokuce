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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.board.ORDINARY_DIGITS
import io.github.opensudokuce.ui.board.formatSudokuDigit
import io.github.opensudokuce.ui.board.getCellTintColor
import io.github.opensudokuce.ui.board.rememberSymbolCenter
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.colorOnBackground
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cell_background_colors
import opensudoku.shared.generated.resources.close
import opensudoku.shared.generated.resources.customize_background_colors_for_cell_coloring_mode_19
import opensudoku.shared.generated.resources.reset
import opensudoku.shared.generated.resources.choose_color_for_digit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CellBackgroundColorsDialog(
    isDark: Boolean,
    settingsRepository: GameSettingsRepository?,
    onColorsChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val sudokuColors = LocalSudokuColors.current
    var editingDigit by remember { mutableIntStateOf(0) }
    var changeVersion by remember { mutableIntStateOf(0) }

    val selectedFont = settingsRepository?.selectedFont ?: ORDINARY_DIGITS
    val symbolCenter = rememberSymbolCenter(rememberTextMeasurer(), selectedFont)

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(sudokuColors.surface)
                .padding(20.dp)
                .verticalScrollWithIndicator()
        ) {
            Text(
                text = stringResource(Res.string.cell_background_colors),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = sudokuColors.uiText
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.customize_background_colors_for_cell_coloring_mode_19),
                fontSize = 13.sp,
                color = sudokuColors.uiTextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3x3 Grid of digit buttons
            changeVersion // read to recompose on changes
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0..2) {
                            val digit = row * 3 + col + 1
                            val currentColor = getCellTintColor(digit, isDark, settingsRepository) ?: Color.Gray

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.2f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(currentColor)
                                    .border(1.5.dp, sudokuColors.gridLine, RoundedCornerShape(8.dp))
                                    .clickable {
                                        editingDigit = digit
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatSudokuDigit(digit, selectedFont),
                                    modifier = symbolCenter.center(20.sp),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorOnBackground(currentColor)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Actions: Reset & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        settingsRepository?.resetCustomCellColors(isDark)
                        changeVersion++
                        onColorsChanged()
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.reset),
                        color = Color(0xFFE53935),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.close),
                        color = sudokuColors.activeModeBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (editingDigit in 1..9) {
        val currentDigit = editingDigit
        val initialColor = getCellTintColor(currentDigit, isDark, settingsRepository) ?: Color.Gray

        ColorPickerDialog(
            title = stringResource(Res.string.choose_color_for_digit, currentDigit),
            initialColor = initialColor,
            allowAlpha = false,
            onColorSelected = { newColor ->
                settingsRepository?.setCustomCellColor(currentDigit, isDark, newColor)
                changeVersion++
                onColorsChanged()
                editingDigit = 0
            },
            onDismiss = { editingDigit = 0 }
        )
    }
}
