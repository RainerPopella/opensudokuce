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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.ui.board.ORDINARY_DIGITS
import io.github.opensudokuce.ui.board.SymbolCenter
import io.github.opensudokuce.ui.board.getCellTintColor
import io.github.opensudokuce.ui.board.rememberSymbolCenter
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.control.drawMarksArea
import io.github.opensudokuce.ui.control.modeColor
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.done
import opensudoku.shared.generated.resources.erase
import opensudoku.shared.generated.resources.cell_coordinates
import opensudoku.shared.generated.resources.current_cell_value
import opensudoku.shared.generated.resources.empty_cell
import opensudoku.shared.generated.resources.value_mode
import opensudoku.shared.generated.resources.primary_pencil_marks
import opensudoku.shared.generated.resources.secondary_pencil_marks
import opensudoku.shared.generated.resources.cell_coloring_mode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuPopupDial(
    cell: Cell,
    editMode: SudokuEditMode,
    boardVersion: Int = 0,
    digitsPlacedCount: Map<Int, Int> = emptyMap(),
    digitCountMode: DigitCountMode = DigitCountMode.OFF,
    highlightCompletedValues: Boolean = true,
    isColoringEnabled: Boolean = true,
    isDoubleMarksEnabled: Boolean = true,
    selectedFont: String = "123456789",
    onDismiss: () -> Unit,
    onDigitSelected: (Int) -> Unit,
    onEditModeChanged: (SudokuEditMode) -> Unit,
    onEraseClicked: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val textMeasurer = rememberTextMeasurer()
    val symbolCenter = rememberSymbolCenter(textMeasurer, selectedFont)
    val countCenter = rememberSymbolCenter(textMeasurer, ORDINARY_DIGITS)

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.background,
            tonalElevation = 6.dp,
            modifier = Modifier.width(300.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScrollWithIndicator(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Cell coordinates & active value
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            Res.string.cell_coordinates,
                            cell.rowIndex + 1,
                            cell.columnIndex + 1
                        ),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.uiText
                    )

                    Text(
                        text = if (cell.value != 0) {
                            stringResource(Res.string.current_cell_value, cell.value)
                        } else {
                            stringResource(Res.string.empty_cell)
                        },
                        fontSize = 12.sp,
                        color = colors.uiTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val arePencilMarksAllowed = cell.value == 0

                // Mode Selector Bar (Value, Primary Pencil Marks, Secondary Pencil Marks, Color)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialModeTab(
                        icon = SudokuIcons.EnterNumber,
                        mode = SudokuEditMode.VALUE,
                        contentDescription = stringResource(Res.string.value_mode),
                        selected = editMode == SudokuEditMode.VALUE,
                        onClick = { onEditModeChanged(SudokuEditMode.VALUE) }
                    )
                    DialModeTab(
                        icon = SudokuIcons.PrimaryMark,
                        mode = SudokuEditMode.CORNER_NOTE,
                        contentDescription = stringResource(Res.string.primary_pencil_marks),
                        selected = editMode == SudokuEditMode.CORNER_NOTE && arePencilMarksAllowed,
                        enabled = arePencilMarksAllowed,
                        onClick = { onEditModeChanged(SudokuEditMode.CORNER_NOTE) }
                    )
                    if (isDoubleMarksEnabled) {
                        DialModeTab(
                            icon = SudokuIcons.SecondaryMark,
                            mode = SudokuEditMode.CENTER_NOTE,
                            contentDescription = stringResource(Res.string.secondary_pencil_marks),
                            selected = editMode == SudokuEditMode.CENTER_NOTE && arePencilMarksAllowed,
                            enabled = arePencilMarksAllowed,
                            onClick = { onEditModeChanged(SudokuEditMode.CENTER_NOTE) }
                        )
                    }
                    if (isColoringEnabled) {
                        val frameColor = if (editMode == SudokuEditMode.COLOR) {
                            getContrastingContentColor(colors.activeModeBackground)
                        } else {
                            colors.keypadButtonContent.copy(alpha = 0.7f)
                        }
                        DialModeTab(
                            painter = rememberVectorPainter(SudokuIcons.backgroundColorVector(frameColor)),
                            mode = SudokuEditMode.COLOR,
                            contentDescription = stringResource(Res.string.cell_coloring_mode),
                            selected = editMode == SudokuEditMode.COLOR,
                            onClick = { onEditModeChanged(SudokuEditMode.COLOR) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // 3x3 Dial Grid
                @Suppress("UNUSED_EXPRESSION")
                boardVersion
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind { drawMarksArea(colors, editMode) }
                        .padding(vertical = 7.dp)
                ) {
                    for (row in 0..2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (col in 0..2) {
                                val digit = row * 3 + col + 1
                                val isSelected = when (editMode) {
                                    SudokuEditMode.VALUE -> cell.value == digit
                                    SudokuEditMode.CORNER_NOTE -> cell.primaryMarks.hasNumber(digit)
                                    SudokuEditMode.CENTER_NOTE -> cell.secondaryMarks.hasNumber(digit)
                                    SudokuEditMode.COLOR -> cell.color == digit
                                }
                                val placed = digitsPlacedCount[digit] ?: 0
                                val isCompleted = highlightCompletedValues && placed >= 9 && editMode != SudokuEditMode.COLOR
                                val settingsRepo = io.github.opensudokuce.settings.LocalGameSettingsRepository.current
                                val colorTint = if (editMode == SudokuEditMode.COLOR) getCellTintColor(digit, colors.isDark, settingsRepo) else null

                                DialButton(
                                    digit = digit,
                                    selectedFont = selectedFont,
                                    symbolCenter = symbolCenter,
                                    countCenter = countCenter,
                                    isSelected = isSelected,
                                    selectedColor = colors.modeColor(editMode),
                                    isCompleted = isCompleted,
                                    digitCount = if (editMode != SudokuEditMode.COLOR) digitCountMode.countFor(placed) else null,
                                    colorTint = colorTint,
                                    modifier = if (digit == 5) Modifier.remoteInitialFocus() else Modifier,
                                    onClick = { onDigitSelected(digit) }
                                )
                            }
                        }
                        if (row < 2) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))
                HorizontalDivider(color = colors.keypadButtonContent.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(6.dp))

                // Bottom actions: Erase & Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onEraseClicked
                    ) {
                        IconLabel(
                            icon = SudokuIcons.Backspace,
                            text = stringResource(Res.string.erase),
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text(
                            text = "✓ " + stringResource(Res.string.done),
                            fontWeight = FontWeight.Bold,
                            color = colors.activeModeBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialModeTab(
    icon: ImageVector? = null,
    painter: Painter? = null,
    mode: SudokuEditMode,
    contentDescription: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val selectedColor = colors.modeColor(mode)
    val activeContentColor = getContrastingContentColor(selectedColor)

    val baseContentColor = if (selected && enabled) {
        activeContentColor
    } else {
        colors.keypadButtonContent.copy(alpha = 0.7f)
    }
    val tint = if (enabled) baseContentColor else colors.keypadButtonContent.copy(alpha = 0.25f)

    val borderModifier = if (selected && enabled) {
        Modifier.border(1.5.dp, colors.cellSelectedBorder, RoundedCornerShape(6.dp))
    } else Modifier

    val clickModifier = if (enabled) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected && enabled) selectedColor else Color.Transparent)
            .then(borderModifier)
            .then(clickModifier)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        } else if (painter != null) {
            Icon(
                painter = painter,
                contentDescription = contentDescription,
                tint = Color.Unspecified,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun DialButton(
    digit: Int,
    selectedFont: String = "123456789",
    symbolCenter: SymbolCenter,
    countCenter: SymbolCenter,
    isSelected: Boolean,
    selectedColor: Color,
    isCompleted: Boolean,
    isDimmed: Boolean = false,
    digitCount: Int?,
    colorTint: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val isEffectivelyDimmed = isDimmed || isCompleted

    val bg = when {
        colorTint != null -> colorTint
        isSelected && isEffectivelyDimmed -> selectedColor.copy(alpha = 0.35f)
        isSelected -> selectedColor
        isEffectivelyDimmed -> colors.keypadButtonBackground.copy(alpha = 0.4f)
        else -> colors.keypadButtonBackground
    }

    val activeTextColor = if (colorTint != null) {
        getContrastingContentColor(colorTint)
    } else {
        getContrastingContentColor(selectedColor)
    }

    val textColor = when {
        isSelected && isEffectivelyDimmed -> activeTextColor.copy(alpha = 0.5f)
        isSelected -> activeTextColor
        colorTint != null -> activeTextColor
        isEffectivelyDimmed -> colors.keypadButtonContent.copy(alpha = 0.35f)
        else -> colors.keypadButtonContent
    }

    val borderModifier = if (isSelected) {
        val borderColor = if (isEffectivelyDimmed) colors.cellSelectedBorder.copy(alpha = 0.65f) else colors.cellSelectedBorder
        Modifier.border(2.5.dp, borderColor, RoundedCornerShape(10.dp))
    } else Modifier

    val clickModifier = if (isDimmed) Modifier else Modifier.clickable(onClick = onClick)

    Box(
        modifier = modifier
            .size(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(borderModifier)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = io.github.opensudokuce.ui.board.formatSudokuDigit(digit, selectedFont),
                modifier = symbolCenter.center(25.sp),
                fontSize = 25.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            if (digitCount != null && digitCount in 1..8) {
                Text(
                    text = "$digitCount",
                    modifier = countCenter.center(12.sp),
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    color = textColor
                )
            } else if (isCompleted) {
                Text(
                    text = "✓",
                    modifier = countCenter.center(10.sp),
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor.copy(alpha = 0.7f)
                )
            }
        }
    }
}
