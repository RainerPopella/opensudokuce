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

package io.github.opensudokuce.ui.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.opensudokuce.ui.game.TutorialTarget
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.ui.board.getCellTintColor
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.calculateContrastRatio
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.insert_on_tap_abbr
import opensudoku.shared.generated.resources.popup_abbr
import opensudoku.shared.generated.resources.select_on_tap_abbr
import opensudoku.shared.generated.resources.value_mode
import opensudoku.shared.generated.resources.erase
import opensudoku.shared.generated.resources.primary_pencil_marks
import opensudoku.shared.generated.resources.secondary_pencil_marks
import opensudoku.shared.generated.resources.cell_coloring_mode

private val LocalKeypadButtonHeight = compositionLocalOf { 58.dp }

/** Largest button at which digits and icons have their ordinary size. In bigger buttons (large windows) they grow with the button. */
private val ORDINARY_BUTTON_SIZE_LIMIT = 72.dp

/** How much the content of a keypad button of the given size is enlarged. */
internal fun keypadContentScale(buttonSize: Dp): Float = maxOf(1f, buttonSize / ORDINARY_BUTTON_SIZE_LIMIT)

/**
 * Determines whether a keypad digit should be green-selected (filled background).
 * - In [InputMethodMode.CONTROL_PANEL] ("Select on cell tap"):
 *   - Shows ONLY the values or pencil marks present in the selected cell for the active edit mode.
 * - In [InputMethodMode.INSERT_ON_TAP] ("Insert on tap"):
 *   - Shows the key armed to be inserted (selectedKeypadDigit > 0).
 * - In [InputMethodMode.POPUP_DIAL] ("Pop-up on cell tap"):
 *   - Never fills a keypad digit; the yellow frame indicates the highlighted value.
 */
fun isKeypadDigitSelected(
    digit: Int,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedCell: Cell? = null,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    selectedKeypadDigit: Int = 0
): Boolean {
    return when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> {
            if (selectedCell != null) {
                when (editMode) {
                    SudokuEditMode.VALUE -> selectedCell.value == digit
                    SudokuEditMode.CORNER_NOTE -> selectedCell.primaryMarks.hasNumber(digit)
                    SudokuEditMode.CENTER_NOTE -> selectedCell.secondaryMarks.hasNumber(digit)
                    SudokuEditMode.COLOR -> false
                }
            } else {
                false
            }
        }
        InputMethodMode.INSERT_ON_TAP -> {
            selectedKeypadDigit > 0 && digit == selectedKeypadDigit
        }
        InputMethodMode.POPUP_DIAL -> {
            false
        }
    }
}

/**
 * Determines whether a keypad digit should have the yellow selection frame (border).
 * Frames exactly the digit currently highlighted on the board (via long-press or active value), so the frame
 * never shows when nothing is highlighted on the board.
 */
fun isKeypadDigitBorderHighlighted(
    digit: Int,
    @Suppress("UNUSED_PARAMETER") inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    @Suppress("UNUSED_PARAMETER") selectedKeypadDigit: Int = 0,
    highlightedDigit: Int = 0
): Boolean {
    return highlightedDigit > 0 && digit == highlightedDigit
}

fun isKeypadDigitHighlighted(
    digit: Int,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedKeypadDigit: Int = 0,
    selectedCell: Cell? = null,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    highlightedDigit: Int = 0
): Boolean {
    return isKeypadDigitSelected(digit, inputMethod, selectedCell, editMode, selectedKeypadDigit) ||
        isKeypadDigitBorderHighlighted(digit, inputMethod, selectedKeypadDigit, highlightedDigit)
}

/**
 * 5x3 Virtual Keypad matching the Android OpenSudoku layout:
 * - Columns 0..2: 3x3 numpad for digits 1–9
 * - Column 3: Mode selectors (Value, Corner Pencil Marks, Center Pencil Marks)
 * - Column 4: Clear/Erase, Cell Color Mode, and Reserved slot for cell coloring
 */
@Composable
fun SudokuKeypad(
    digitsPlacedCount: Map<Int, Int> = emptyMap(),
    digitCountMode: DigitCountMode = DigitCountMode.OFF,
    highlightCompletedValues: Boolean = true,
    highlightedDigit: Int = 0,
    selectedCell: Cell? = null,
    selectedKeypadDigit: Int = 0,
    boardVersion: Int = 0,
    editMode: SudokuEditMode = SudokuEditMode.VALUE,
    selectedCellColor: Int = 0,
    isPopupMode: Boolean = false,
    isColoringEnabled: Boolean = true,
    isDoubleMarksEnabled: Boolean = true,
    isEraseActive: Boolean = false,
    onDigitGridBoundsChanged: ((Rect) -> Unit)? = null,
    onTutorialTargetBoundsChanged: ((TutorialTarget, Rect) -> Unit)? = null,
    inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
    selectedFont: String = "123456789",
    modifier: Modifier = Modifier,
    canCycleInputMode: Boolean = true,
    buttonHeight: Dp = Dp.Unspecified,
    isEditMode: Boolean = false,
    isHighlightingEnabled: Boolean = true,
    showHighlightFrame: Boolean = isHighlightingEnabled,
    showOnlyInputModeButton: Boolean = false,
    onDigitClicked: (Int) -> Unit = {},
    onDigitLongClicked: ((Int) -> Unit)? = null,
    onEditModeChanged: (SudokuEditMode) -> Unit = {},
    onEraseClicked: () -> Unit = {},
    onEraseLongClicked: (() -> Unit)? = null,
    onCycleInputMethod: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    // With keypad highlighting off, digits get no long-press (and, by default, no highlight frame).
    val digitLongClicked = if (isHighlightingEnabled) onDigitLongClicked else null

    val isNonModifiableCell = !isEditMode &&
        inputMethod == InputMethodMode.CONTROL_PANEL &&
        selectedCell != null &&
        !selectedCell.isEditable

    // Pencil marks mode stays active on a cell with a value, but there is nothing to input there.
    val isPencilMarksModeOnFilledCell = !isEditMode &&
        inputMethod == InputMethodMode.CONTROL_PANEL &&
        selectedCell != null &&
        selectedCell.value != 0 &&
        (editMode == SudokuEditMode.CORNER_NOTE || editMode == SudokuEditMode.CENTER_NOTE)

    val isValueKeysDimmed = (isNonModifiableCell && editMode != SudokuEditMode.COLOR) || isPencilMarksModeOnFilledCell
    val isEraseEnabled = (!isNonModifiableCell || editMode == SudokuEditMode.COLOR) && !isPencilMarksModeOnFilledCell

    BoxWithConstraints(
        modifier = modifier
    ) {
        val totalKeypadWidth = maxWidth
        val computedButtonWidth = ((totalKeypadWidth - 12.dp - 20.dp) / 5f).coerceAtLeast(32.dp)
        val effectiveButtonHeight = if (buttonHeight != Dp.Unspecified && buttonHeight > 0.dp) {
            buttonHeight
        } else {
            computedButtonWidth
        }
        val rowSpacing = 5.dp
        val density = LocalDensity.current

        CompositionLocalProvider(LocalKeypadButtonHeight provides effectiveButtonHeight) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                @Suppress("UNUSED_EXPRESSION")
                boardVersion // Read to trigger recomposition when board contents change

                if (showOnlyInputModeButton) {
                    // Only the input mode switch, kept in its usual right-most column.
                    if (canCycleInputMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            repeat(4) { Box(modifier = Modifier.weight(1f)) }
                            SwitchInputModeKeypadButton(
                                inputMethod = inputMethod,
                                isEnabled = true,
                                modifier = Modifier.weight(1f).reportTutorialBounds(TutorialTarget.INPUT_METHOD_SWITCH, true, onTutorialTargetBoundsChanged),
                                onClick = onCycleInputMethod
                            )
                        }
                    }
                    return@Column
                }

            // Row 0: [ 1 ] [ 2 ] [ 3 ] [ Value Mode ] [ Erase ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            onDigitGridBoundsChanged?.let { onBoundsChanged ->
                                val position = coordinates.positionInRoot()
                                val spacingPx = with(density) { rowSpacing.toPx() }
                                val digitButtonWidth =
                                    (coordinates.size.width - spacingPx * 4) / 5f
                                val digitGridWidth = digitButtonWidth * 3 + spacingPx * 2
                                val digitGridHeight =
                                    coordinates.size.height * 3f + spacingPx * 2
                                onBoundsChanged(
                                    Rect(
                                        left = position.x,
                                        top = position.y,
                                        right = position.x + digitGridWidth,
                                        bottom = position.y + digitGridHeight
                                    )
                                )
                            }
                        },
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 1,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(1, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(1, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(1) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(1) } }
                    )
                    DigitKeypadButton(
                        digit = 2,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(2, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(2, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(2) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(2) } }
                    )
                    DigitKeypadButton(
                        digit = 3,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(3, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(3, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(3) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(3) } }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.EnterNumber,
                        contentDescription = stringResource(Res.string.value_mode),
                        isSelected = editMode == SudokuEditMode.VALUE,
                        isVisible = !isPopupMode,
                        modifier = Modifier.weight(1f),
                        onClick = { onEditModeChanged(SudokuEditMode.VALUE) }
                    )
                    ActionKeypadButton(
                        icon = SudokuIcons.Eraser,
                        contentDescription = stringResource(Res.string.erase),
                        isSelected = isEraseActive,
                        isVisible = !isPopupMode,
                        isEnabled = isEraseEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = onEraseClicked,
                        onLongClick = onEraseLongClicked
                    )
                }

                // Row 1: [ 4 ] [ 5 ] [ 6 ] [ Corner Pencil Marks ] [ Background Color ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 4,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(4, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(4, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(4) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(4) } }
                    )
                    DigitKeypadButton(
                        digit = 5,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(5, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(5, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(5) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(5) } }
                    )
                    DigitKeypadButton(
                        digit = 6,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(6, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(6, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(6) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(6) } }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.PrimaryMark,
                        contentDescription = stringResource(Res.string.primary_pencil_marks),
                        isSelected = editMode == SudokuEditMode.CORNER_NOTE,
                        isVisible = !isPopupMode,
                        modifier = Modifier.weight(1f).reportTutorialBounds(TutorialTarget.PRIMARY_MARKS, !isPopupMode, onTutorialTargetBoundsChanged),
                        onClick = {
                            onEditModeChanged(SudokuEditMode.CORNER_NOTE)
                        }
                    )
                    ColorModeKeypadButton(
                        isSelected = editMode == SudokuEditMode.COLOR,
                        isVisible = !isPopupMode && isColoringEnabled,
                        modifier = Modifier.weight(1f).reportTutorialBounds(TutorialTarget.COLOR, !isPopupMode && isColoringEnabled, onTutorialTargetBoundsChanged),
                        onClick = {
                            onEditModeChanged(SudokuEditMode.COLOR)
                        }
                    )
                }

                // Row 2: [ 7 ] [ 8 ] [ 9 ] [ Secondary Pencil Marks ] [ Reserved for Cell Coloring ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DigitKeypadButton(
                        digit = 7,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(7, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(7, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(7) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(7) } }
                    )
                    DigitKeypadButton(
                        digit = 8,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(8, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(8, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(8) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(8) } }
                    )
                    DigitKeypadButton(
                        digit = 9,
                        selectedFont = selectedFont,
                        digitsPlacedCount = digitsPlacedCount,
                        digitCountMode = digitCountMode,
                        highlightCompletedValues = highlightCompletedValues,
                        isSelected = isKeypadDigitSelected(9, inputMethod, selectedCell, editMode, selectedKeypadDigit),
                        isBorderHighlighted = showHighlightFrame && isKeypadDigitBorderHighlighted(9, inputMethod, selectedKeypadDigit, highlightedDigit),
                        isDimmed = isValueKeysDimmed,
                        editMode = editMode,
                        selectedCellColor = selectedCellColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClicked(9) },
                        onLongClick = digitLongClicked?.let { lambda -> { lambda(9) } }
                    )
                    ModeKeypadButton(
                        icon = SudokuIcons.SecondaryMark,
                        contentDescription = stringResource(Res.string.secondary_pencil_marks),
                        isSelected = editMode == SudokuEditMode.CENTER_NOTE,
                        isVisible = !isPopupMode && isDoubleMarksEnabled,
                        modifier = Modifier.weight(1f).reportTutorialBounds(TutorialTarget.SECONDARY_MARKS, !isPopupMode && isDoubleMarksEnabled, onTutorialTargetBoundsChanged),
                        onClick = {
                            onEditModeChanged(SudokuEditMode.CENTER_NOTE)
                        }
                    )
                    SwitchInputModeKeypadButton(
                        inputMethod = inputMethod,
                        isEnabled = canCycleInputMode,
                        modifier = Modifier.weight(1f).reportTutorialBounds(TutorialTarget.INPUT_METHOD_SWITCH, true, onTutorialTargetBoundsChanged),
                        onClick = onCycleInputMethod
                    )
                }
            }
        }
    }
}



private fun Modifier.reportTutorialBounds(
    target: TutorialTarget,
    isShown: Boolean,
    onBoundsChanged: ((TutorialTarget, Rect) -> Unit)?
): Modifier =
    if (onBoundsChanged == null || !isShown) this
    else onGloballyPositioned { onBoundsChanged(target, it.boundsInRoot()) }

@Composable
private fun DigitKeypadButton(
    digit: Int,
    selectedFont: String = "123456789",
    digitsPlacedCount: Map<Int, Int>,
    digitCountMode: DigitCountMode,
    highlightCompletedValues: Boolean = true,
    isSelected: Boolean = false,
    isBorderHighlighted: Boolean = false,
    isDimmed: Boolean = false,
    editMode: SudokuEditMode,
    selectedCellColor: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current
    val contentScale = keypadContentScale(buttonHeight)
    val isColorMode = editMode == SudokuEditMode.COLOR
    val placed = digitsPlacedCount[digit] ?: 0
    val isCompleted = highlightCompletedValues && placed >= 9 && !isColorMode
    val isColorSelected = isColorMode && selectedCellColor == digit
    val settingsRepo = io.github.opensudokuce.settings.LocalGameSettingsRepository.current
    val colorTint = if (isColorMode) getCellTintColor(digit, colors.isDark, settingsRepo) else null
    val isEffectivelyDimmed = isDimmed || isCompleted

    val buttonBackground = when {
        colorTint != null -> colorTint
        isSelected && isEffectivelyDimmed -> colors.activeModeBackground.copy(alpha = 0.35f)
        isSelected -> colors.activeModeBackground
        isEffectivelyDimmed -> colors.keypadButtonBackground.copy(alpha = 0.4f)
        else -> colors.keypadButtonBackground
    }

    val activeTextColor = if (colorTint != null) {
        getContrastingContentColor(colorTint)
    } else {
        getContrastingContentColor(colors.activeModeBackground)
    }

    val contentColor = when {
        isSelected && isEffectivelyDimmed -> activeTextColor.copy(alpha = 0.5f)
        isSelected -> activeTextColor
        colorTint != null -> activeTextColor
        isEffectivelyDimmed -> colors.keypadButtonContent.copy(alpha = 0.35f)
        else -> colors.keypadButtonContent
    }

    val borderModifier = when {
        isColorSelected || (isBorderHighlighted && !isColorMode) -> {
            val borderColor = if (isEffectivelyDimmed) colors.cellSelectedBorder.copy(alpha = 0.65f) else colors.cellSelectedBorder
            Modifier.border(2.dp, borderColor, RoundedCornerShape(8.dp))
        }
        else -> Modifier
    }

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { if (!isDimmed) onClick() },
            onLongClick = onLongClick
        )
    } else if (isDimmed) {
        Modifier
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(buttonBackground)
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val digitFontSize = when {
                buttonHeight < 45.dp -> 19.sp
                buttonHeight < 58.dp -> 23.sp
                else -> 27.sp * contentScale
            }
            Text(
                text = io.github.opensudokuce.ui.board.formatSudokuDigit(digit, selectedFont),
                fontSize = digitFontSize,
                lineHeight = digitFontSize,
                fontWeight = if (isSelected || isColorSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
            if (isColorMode) {
                if (isColorSelected) {
                    Text(
                        text = "●",
                        fontSize = if (buttonHeight < 45.dp) 7.sp else 9.sp * contentScale,
                        lineHeight = if (buttonHeight < 45.dp) 8.sp else 10.sp * contentScale,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            } else if (digitCountMode != DigitCountMode.OFF && placed > 0) {
                Text(
                    text = if (isCompleted) "✓" else "${digitCountMode.countFor(placed)}",
                    fontSize = if (buttonHeight < 45.dp) 10.sp else 12.sp * contentScale,
                    lineHeight = if (buttonHeight < 45.dp) 11.sp else 13.sp * contentScale,
                    fontWeight = FontWeight.Medium,
                    color = if (isCompleted) contentColor.copy(alpha = 0.7f) else contentColor
                )
            }
        }
    }
}

@Composable
private fun ModeKeypadButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    isVisible: Boolean,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected && isEnabled) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val baseContentColor = if (isSelected && isEnabled) activeContentColor else colors.keypadButtonContent
    val iconTint = if (isEnabled) baseContentColor else colors.keypadButtonContent.copy(alpha = 0.35f)

    val borderModifier = if (isSelected && isEnabled) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    val clickModifier = if (isEnabled) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(if (isEnabled) backgroundColor else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else if (buttonHeight >= 60.dp) 28.dp * keypadContentScale(buttonHeight) else 24.dp)
        )
    }
}

@Composable
private fun ColorModeKeypadButton(
    isSelected: Boolean,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val frameColor = if (isSelected) activeContentColor else colors.keypadButtonContent

    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = rememberVectorPainter(SudokuIcons.backgroundColorVector(frameColor)),
            contentDescription = stringResource(Res.string.cell_coloring_mode),
            tint = Color.Unspecified,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 20.dp else if (buttonHeight >= 60.dp) 28.dp * keypadContentScale(buttonHeight) else 24.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActionKeypadButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    isVisible: Boolean,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    if (!isVisible) {
        Box(modifier = modifier.height(buttonHeight).alpha(0f))
        return
    }

    val backgroundColor = if (isSelected && isEnabled) colors.activeModeBackground else colors.keypadButtonBackground
    val activeContentColor = getContrastingContentColor(colors.activeModeBackground)
    val baseContentColor = if (isSelected && isEnabled) activeContentColor else colors.keypadButtonContent
    val iconTint = if (isEnabled) baseContentColor else colors.keypadButtonContent.copy(alpha = 0.35f)

    val borderModifier = if (isSelected && isEnabled) {
        Modifier.border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(8.dp))
    } else Modifier

    val clickModifier = if (isEnabled) {
        if (onLongClick != null) {
            Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
        } else {
            Modifier.clickable(onClick = onClick)
        }
    } else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .then(borderModifier)
            .background(if (isEnabled) backgroundColor else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (buttonHeight < 45.dp) 19.dp else if (buttonHeight >= 60.dp) 26.dp * keypadContentScale(buttonHeight) else 22.dp)
        )
    }
}

/**
 * Bottom-right button for cycling input modes, matching Android OpenSudoku (im_keypad.xml).
 * Always visible across all input methods (including Popup mode) to allow switching back.
 * Shows a pictogram of the input order instead of text, so the label never has to fit a
 * translated phrase; the phrase stays available as the accessibility description.
 */
@Composable
private fun SwitchInputModeKeypadButton(
    inputMethod: InputMethodMode,
    isEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val buttonHeight = LocalKeypadButtonHeight.current

    val description = when (inputMethod) {
        InputMethodMode.CONTROL_PANEL -> stringResource(Res.string.select_on_tap_abbr)
        InputMethodMode.INSERT_ON_TAP -> stringResource(Res.string.insert_on_tap_abbr)
        InputMethodMode.POPUP_DIAL -> stringResource(Res.string.popup_abbr)
    }
    val contentColor = colors.keypadButtonContent
    // The highlighted part (selected cell or armed digit) uses the theme accent, unless it would
    // be hard to see on the button background.
    val accentColor = colors.activeModeBackground.takeIf {
        calculateContrastRatio(it, colors.keypadButtonBackground) >= 2f
    } ?: contentColor

    val clickModifier = if (isEnabled) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .height(buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEnabled) colors.keypadButtonBackground else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .then(clickModifier)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(buttonHeight * 0.62f)
                .alpha(if (isEnabled) 1f else 0.4f)
        ) {
            drawInputModeIcon(inputMethod, contentColor, accentColor)
        }
    }
}

/** Draws the input mode pictogram on a 32×32 grid scaled to the canvas size. */
private fun DrawScope.drawInputModeIcon(inputMethod: InputMethodMode, contentColor: Color, accentColor: Color) {
    val u = size.minDimension / 32f
    fun stroke(width: Float) = Stroke(width = width * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun box(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Color, width: Float) = drawRoundRect(
        color = color,
        topLeft = Offset(x * u, y * u),
        size = Size(w * u, h * u),
        cornerRadius = CornerRadius(radius * u),
        style = stroke(width)
    )
    // Key cap with the digit 1, drawn as a path so it does not depend on the font.
    fun digitKey(x: Float, color: Color, width: Float) {
        box(x, 10f, 10f, 11f, 2.5f, color, width)
        val cx = x + 5f
        val one = Path().apply {
            moveTo((cx - 1.6f) * u, 13.6f * u)
            lineTo((cx + 0.4f) * u, 12.4f * u)
            lineTo((cx + 0.4f) * u, 18.6f * u)
        }
        drawPath(one, color, style = stroke(1.6f))
    }
    fun arrow(x: Float) {
        val path = Path().apply {
            moveTo(x * u, 15.5f * u)
            lineTo((x + 4f) * u, 15.5f * u)
            moveTo((x + 2.5f) * u, 13.5f * u)
            lineTo((x + 4.5f) * u, 15.5f * u)
            lineTo((x + 2.5f) * u, 17.5f * u)
        }
        drawPath(path, contentColor, style = stroke(1.6f))
    }

    when (inputMethod) {
        // Cell first: selected cell, then the digit.
        InputMethodMode.CONTROL_PANEL -> {
            box(2f, 10f, 11f, 11f, 1.5f, accentColor, 2.4f)
            arrow(15f)
            digitKey(21f, contentColor, 1.5f)
        }
        // Digit first: armed digit, then the cell.
        InputMethodMode.INSERT_ON_TAP -> {
            digitKey(1f, accentColor, 2.2f)
            arrow(13f)
            box(20f, 10f, 11f, 11f, 1.5f, contentColor, 1.5f)
        }
        // Pop-up: tapped cell with a keypad bubble above it.
        InputMethodMode.POPUP_DIAL -> {
            box(2f, 20f, 10f, 10f, 1.5f, accentColor, 2.4f)
            val bubble = Path().apply {
                moveTo(15f * u, 2f * u)
                lineTo(28f * u, 2f * u)
                quadraticTo(30.5f * u, 2f * u, 30.5f * u, 4.5f * u)
                lineTo(30.5f * u, 16.5f * u)
                quadraticTo(30.5f * u, 19f * u, 28f * u, 19f * u)
                lineTo(18f * u, 19f * u)
                lineTo(13f * u, 22.5f * u)
                lineTo(15f * u, 19f * u)
                quadraticTo(12.5f * u, 19f * u, 12.5f * u, 16.5f * u)
                lineTo(12.5f * u, 4.5f * u)
                quadraticTo(12.5f * u, 2f * u, 15f * u, 2f * u)
                close()
            }
            drawPath(bubble, contentColor, style = stroke(1.5f))
            for (row in 0..2) for (col in 0..2) {
                drawCircle(contentColor, radius = 1.3f * u, center = Offset((16.8f + col * 4.7f) * u, (6f + row * 4.5f) * u))
            }
        }
    }
}
